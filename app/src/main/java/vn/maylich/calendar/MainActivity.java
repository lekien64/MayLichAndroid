package vn.maylich.calendar;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.webkit.WebViewAssetLoader;
import androidx.core.view.WindowCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import java.io.OutputStream;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int FILE_PICK = 4102;
    private static final int BACKUP_CREATE = 4103;
    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;
    private String backupText;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.setStatusBarColor(Color.rgb(16, 19, 29));
        w.setNavigationBarColor(Color.rgb(16, 19, 29));
        w.getDecorView().setSystemUiVisibility(0);
        WindowCompat.setDecorFitsSystemWindows(w, false);
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(16, 19, 29));
        ViewCompat.setOnApplyWindowInsetsListener(webView, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(true);
        webView.getSettings().setJavaScriptCanOpenWindowsAutomatically(false);
        webView.addJavascriptInterface(new Bridge(this), "AndroidBridge");
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        webView.setWebViewClient(new WebViewClient() {
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                if ("https".equals(u.getScheme()) || "http".equals(u.getScheme())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                    return true;
                }
                return true;
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                String[] accepts = params.getAcceptTypes();
                if (accepts != null && accepts.length == 1 && accepts[0] != null && accepts[0].contains("/*")) intent.setType(accepts[0]);
                if (params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                startActivityForResult(intent, FILE_PICK);
                return true;
            }
        });
        setContentView(webView);
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html");
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_PICK && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount(); result = new Uri[n];
                    for (int i=0;i<n;i++) result[i] = data.getClipData().getItemAt(i).getUri();
                } else if (data.getData() != null) result = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(result); fileCallback = null;
        } else if (requestCode == BACKUP_CREATE) {
            boolean ok = false; String message = "Không lưu được bản sao lưu.";
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    if (out != null) { out.write(backupText.getBytes(java.nio.charset.StandardCharsets.UTF_8)); ok = true; }
                } catch (Exception e) { message = e.getMessage(); }
            }
            final boolean saved = ok; final String resultMessage = message;
            if (webView != null) webView.evaluateJavascript("window.NativeFiles&&NativeFiles.backupResult("+saved+","+JSONObject.quote(resultMessage)+")", null);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (webView != null) webView.postDelayed(() -> webView.evaluateJavascript("window.AntiGem&&AntiGem._resume()", null), 150);
    }
    @Override protected void onPause() {
        if (webView != null) webView.evaluateJavascript("window.AntiGem&&AntiGem._pause()", null);
        super.onPause();
    }
    @Override public void onBackPressed() {
        if (webView == null) { super.onBackPressed(); return; }
        webView.evaluateJavascript("window.AntiGem?AntiGem._handleBack():false", value -> { if (!"true".equals(value)) finish(); });
    }

    public final class Bridge {
        private final Context context;
        Bridge(Context c) { context = c.getApplicationContext(); }
        @JavascriptInterface public void storeValue(String key, String value) {
            android.content.SharedPreferences prefs=context.getSharedPreferences("maylich", MODE_PRIVATE);
            prefs.edit().putString("web_"+key, value).apply();
            try {
                JSONObject state=new JSONObject(prefs.getString("widget_state","{}"));
                if("widgetPrefs".equals(key)) {
                    JSONObject p=new JSONObject(value);
                    state.put("personal",p.optString("personalText",""));
                    state.put("showLunar",p.optBoolean("showLunar",true));
                    state.put("showWeek",p.optBoolean("showWeek",true));
                    state.put("showCity",p.optBoolean("showCity",true));
                    state.put("showPet",p.optBoolean("showPet",false));
                    state.put("accent",p.optString("accent","mint"));
                } else if("petState".equals(key)) {
                    JSONObject p=new JSONObject(value);
                    state.put("petHappiness",p.optInt("happiness",5));
                    state.put("petLastInteraction",p.optLong("lastInteraction",System.currentTimeMillis()));
                    state.put("petProcessedTicks",p.optInt("processedTicks",0));
                    state.put("petTapCount",p.optInt("tapCount",0));
                    state.put("petEatenTicks",p.optInt("eatenTicks",0));
                }
                prefs.edit().putString("widget_state",state.toString()).apply();
                runOnUiThread(()->MayLichWidget.updateAll(context));
            } catch(Exception ignored) {}
        }
        @JavascriptInterface public String getStoredValue(String key) {
            return context.getSharedPreferences("maylich", MODE_PRIVATE).getString("web_"+key, null);
        }
        @JavascriptInterface public void removeValue(String key) {
            context.getSharedPreferences("maylich", MODE_PRIVATE).edit().remove("web_"+key).apply();
        }
        @JavascriptInterface public void syncWidgetState(String value) {
            android.content.SharedPreferences prefs=context.getSharedPreferences("maylich", MODE_PRIVATE);
            try {
                JSONObject incoming=new JSONObject(value);
                JSONObject previous=new JSONObject(prefs.getString("widget_state","{}"));
                incoming.put("petHappiness",previous.optInt("petHappiness",5));
                incoming.put("petLastInteraction",previous.optLong("petLastInteraction",System.currentTimeMillis()));
                incoming.put("petProcessedTicks",previous.optInt("petProcessedTicks",0));
                incoming.put("petTapCount",previous.optInt("petTapCount",0));
                incoming.put("petEatenTicks",previous.optInt("petEatenTicks",0));
                prefs.edit().putString("widget_state",incoming.toString()).apply();
            } catch(Exception ignored) { prefs.edit().putString("widget_state",value).apply(); }
            runOnUiThread(() -> MayLichWidget.updateAll(context));
        }
        @JavascriptInterface public void pinWidget() {
            runOnUiThread(() -> {
                AppWidgetManager manager = AppWidgetManager.getInstance(MainActivity.this);
                ComponentName provider = new ComponentName(MainActivity.this, MayLichWidget.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported()) {
                    manager.requestPinAppWidget(provider, null, null);
                } else Toast.makeText(MainActivity.this, "Nhấn giữ màn hình chính → Widget → Mây Lịch để thêm.", Toast.LENGTH_LONG).show();
            });
        }
        @JavascriptInterface public void haptic(String kind) {
            try {
                Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (v != null && v.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(16, VibrationEffect.DEFAULT_AMPLITUDE));
                    else v.vibrate(16);
                }
            } catch (Exception ignored) {}
        }
        @JavascriptInterface public void saveBackup(String filename, String text) {
            backupText = text;
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/octet-stream");
                i.putExtra(Intent.EXTRA_TITLE, filename); startActivityForResult(i, BACKUP_CREATE);
            });
        }
    }
}
