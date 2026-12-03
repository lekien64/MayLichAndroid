package vn.maylich.calendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public class MayLichWidget extends AppWidgetProvider {
    private static final String ACTION_PET_TAP = "vn.maylich.calendar.action.PET_TAP";
    private static final long PET_STEP_MS = 30L * 60L * 1000L;
    private static final int[] CELLS={R.id.day_cell0,R.id.day_cell1,R.id.day_cell2,R.id.day_cell3,R.id.day_cell4,R.id.day_cell5,R.id.day_cell6};
    private static final int[] DAYS={R.id.day0,R.id.day1,R.id.day2,R.id.day3,R.id.day4,R.id.day5,R.id.day6};
    private static final int[] SOLAR={R.id.solar0,R.id.solar1,R.id.solar2,R.id.solar3,R.id.solar4,R.id.solar5,R.id.solar6};
    private static final int[] LUNAR={R.id.lunar0,R.id.lunar1,R.id.lunar2,R.id.lunar3,R.id.lunar4,R.id.lunar5,R.id.lunar6};

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for(int id:ids) update(context,manager,id);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context,intent);
        String action=intent.getAction();
        if(ACTION_PET_TAP.equals(action)) {
            interactWithPet(context);
            updateAll(context);
        } else if(Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            updateAll(context);
        }
    }

    static void updateAll(Context c) {
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        int[] ids=m.getAppWidgetIds(new ComponentName(c,MayLichWidget.class));
        for(int id:ids) update(c,m,id);
    }

    private static void interactWithPet(Context c) {
        android.content.SharedPreferences prefs=c.getSharedPreferences("maylich",Context.MODE_PRIVATE);
        try {
            JSONObject pet=new JSONObject(prefs.getString("web_petState","{}"));
            long now=System.currentTimeMillis();
            if(!pet.has("lastInteraction")) pet.put("lastInteraction",now);
            int happiness=Math.max(0,Math.min(5,pet.optInt("happiness",5)));
            int taps=Math.max(0,pet.optInt("tapCount",0))+1;
            int eaten=Math.max(0,pet.optInt("eatenTicks",0));
            if(eaten>0) eaten--;
            if(taps>=10) {
                taps=0;
                happiness=Math.min(5,happiness+1);
            }
            pet.put("lastInteraction",now);
            pet.put("processedTicks",0);
            pet.put("tapCount",taps);
            pet.put("eatenTicks",eaten);
            pet.put("happiness",happiness);
            prefs.edit().putString("web_petState",pet.toString()).apply();

            JSONObject state=new JSONObject(prefs.getString("widget_state","{}"));
            state.put("petHappiness",happiness);
            state.put("petLastInteraction",now);
            state.put("petProcessedTicks",0);
            state.put("petTapCount",taps);
            state.put("petEatenTicks",eaten);
            prefs.edit().putString("widget_state",state.toString()).apply();
        } catch(Exception ignored) {}
    }

    private static void applyPetDecay(Context c, JSONObject state) {
        long now=System.currentTimeMillis();
        long last=state.optLong("petLastInteraction",now);
        int processed=Math.max(0,state.optInt("petProcessedTicks",0));
        int elapsed=(int)Math.max(0,(now-last)/PET_STEP_MS);
        int pending=Math.max(0,elapsed-processed);
        if(pending==0) return;
        int happiness=Math.max(0,Math.min(5,state.optInt("petHappiness",5)));
        int eaten=Math.max(0,state.optInt("petEatenTicks",0));
        for(int i=0;i<pending;i++) {
            if(happiness>0) happiness--;
            else eaten++;
        }
        try {
            state.put("petHappiness",happiness);
            state.put("petEatenTicks",eaten);
            state.put("petProcessedTicks",elapsed);
        } catch (org.json.JSONException ignored) {
            return;
        }
        android.content.SharedPreferences prefs=c.getSharedPreferences("maylich",Context.MODE_PRIVATE);
        prefs.edit().putString("widget_state",state.toString()).apply();
        try {
            JSONObject pet=new JSONObject(prefs.getString("web_petState","{}"));
            pet.put("happiness",happiness);
            pet.put("eatenTicks",eaten);
            pet.put("processedTicks",elapsed);
            prefs.edit().putString("web_petState",pet.toString()).apply();
        } catch(Exception ignored) {}
    }

    private static void setFreshSolarFallback(RemoteViews v) {
        Calendar today=Calendar.getInstance();
        v.setTextViewText(R.id.widget_date,new SimpleDateFormat("EEEE, dd/MM/yyyy",new Locale("vi","VN")).format(new Date()));
        v.setTextViewText(R.id.widget_lunar,"Mở Mây Lịch để đồng bộ ngày âm");
        v.setTextViewText(R.id.widget_city,"");
        v.setViewVisibility(R.id.widget_city,View.GONE);
        v.setTextViewText(R.id.widget_weather_temp,"—°");
        v.setTextViewText(R.id.widget_range,"Mở app để cập nhật thời tiết");
        String[] labels={"CN","T2","T3","T4","T5","T6","T7"};
        for(int i=0;i<7;i++) {
            Calendar d=(Calendar)today.clone();d.add(Calendar.DAY_OF_MONTH,i);
            v.setInt(CELLS[i],"setBackgroundResource",i==0?R.drawable.widget_day_today:R.drawable.widget_day);
            v.setTextViewText(DAYS[i],labels[d.get(Calendar.DAY_OF_WEEK)-1]);
            v.setTextViewText(SOLAR[i],String.valueOf(d.get(Calendar.DAY_OF_MONTH)));
            v.setTextViewText(LUNAR[i],"");
        }
    }

    private static void update(Context c, AppWidgetManager manager, int id) {
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_may_lich);
        v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        Intent petIntent=new Intent(c,MayLichWidget.class).setAction(ACTION_PET_TAP).setData(android.net.Uri.parse("maylich://pet/"+id));
        PendingIntent petPending=PendingIntent.getBroadcast(c,10000+id,petIntent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widget_pet,petPending);

        JSONObject state=null;
        try {
            String s=c.getSharedPreferences("maylich",Context.MODE_PRIVATE).getString("widget_state","");
            if(!s.isEmpty()) state=new JSONObject(s);
        } catch(Exception ignored) {}
        if(state==null) setFreshSolarFallback(v);
        if(state!=null) {
            applyPetDecay(c,state);
            v.setTextViewText(R.id.widget_date,state.optString("date","Mây Lịch"));
            v.setTextViewText(R.id.widget_lunar,state.optString("lunar",""));
            v.setViewVisibility(R.id.widget_lunar,state.optBoolean("showLunar",true)?View.VISIBLE:View.GONE);
            v.setViewVisibility(R.id.widget_week,state.optBoolean("showWeek",true)?View.VISIBLE:View.GONE);
            String personal=state.optString("personal","");
            v.setTextViewText(R.id.widget_personal,personal);
            v.setViewVisibility(R.id.widget_personal,personal.isEmpty()?View.GONE:View.VISIBLE);
            boolean showCity=state.optBoolean("showCity",true);
            v.setTextViewText(R.id.widget_city,"⌖ "+state.optString("city",""));
            v.setViewVisibility(R.id.widget_city,showCity?View.VISIBLE:View.GONE);

            boolean showPet=state.optBoolean("showPet",false);
            v.setViewVisibility(R.id.widget_pet_group,showPet?View.VISIBLE:View.GONE);
            if(showPet) {
                int happiness=Math.max(0,Math.min(5,state.optInt("petHappiness",5)));
                int taps=Math.max(0,state.optInt("petTapCount",0));
                String mood=happiness>=4?"Miu vui":happiness>=2?"Miu ổn":"Miu đói";
                v.setTextViewText(R.id.widget_pet_mood,mood+" · "+taps+"/10");
                v.setImageViewResource(R.id.widget_pet,happiness<=1?R.drawable.widget_pet_cat_sleep:R.drawable.widget_pet_cat);
            }

            JSONObject weather=state.optJSONObject("weather");
            if(weather!=null) {
                int code=weather.optInt("code",2);
                String icon=code==0?(weather.optBoolean("day",true)?"☀":"☾"):code<3?"⛅":code<50?"☁":code<70?"🌦":code<90?"🌧":"⛈";
                v.setTextViewText(R.id.widget_weather_icon,icon);
                v.setTextViewText(R.id.widget_weather_temp,weather.optInt("temp",0)+"°");
                v.setTextViewText(R.id.widget_range,"↑ "+weather.optInt("max",0)+"°  ·  ↓ "+weather.optInt("min",0)+"°");
            } else {
                v.setTextViewText(R.id.widget_weather_icon,"☁");
                v.setTextViewText(R.id.widget_weather_temp,"—°");
                v.setTextViewText(R.id.widget_range,"Mở app để cập nhật thời tiết");
            }
            JSONArray days=state.optJSONArray("days");
            if(days!=null) for(int i=0;i<Math.min(7,days.length());i++) try {
                JSONObject d=days.getJSONObject(i);
                v.setInt(CELLS[i],"setBackgroundResource",i==0?R.drawable.widget_day_today:R.drawable.widget_day);
                v.setTextViewText(DAYS[i],d.optString("weekday",""));
                v.setTextViewText(SOLAR[i],String.valueOf(d.optInt("solar")));
                v.setTextViewText(LUNAR[i],String.valueOf(d.optInt("lunar"))+(d.optInt("lunar")==1?"/"+d.optInt("month"):""));
            } catch(Exception ignored) {}
        }
        manager.updateAppWidget(id,v);
    }
}