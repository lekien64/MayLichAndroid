# Mây Lịch Android

Ứng dụng Android bọc giao diện hiện có bằng WebView cục bộ; dữ liệu không cần máy chủ. APK có **App Widget native 4×2** để kéo ra màn hình chính. Nhấn “Thêm widget” trong tab Widget để Android hiện hộp thoại ghim widget; nếu launcher không hỗ trợ ghim trực tiếp, vào màn hình chính → Widget → Mây Lịch.

## Cách phát hành APK trực tiếp cho mọi người

Dự án đã có GitHub Actions tại `.github/workflows/android.yml`:

- Mỗi lần push lên nhánh `main`, Actions tạo APK thử nghiệm `MayLich-debug.apk` để cài và kiểm tra.
- Để phát hành bản cập nhật có thể cài đè mà vẫn giữ dữ liệu, ký bằng một keystore cố định. Tạo keystore một lần bằng Android Studio **Build → Generate Signed Bundle / APK → APK**, hoặc bằng `keytool`, rồi sao lưu ở nơi an toàn. Không commit keystore lên GitHub.
- Trong GitHub → **Settings → Secrets and variables → Actions**, thêm các secret `SIGNING_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Mã hóa keystore thành base64 trước khi lưu secret, ví dụ trên Linux/macOS: `base64 -w 0 maylich-release.jks` (trên macOS có thể dùng `base64 maylich-release.jks | tr -d '\n'`).
- Tạo tag `v1.0.0` để GitHub Actions build APK đã ký và đính kèm vào GitHub Release. Người dùng tải APK từ mục **Assets** rồi cài. Khi có bản mới, tăng `versionCode` và `versionName` trong `app/build.gradle`, sau đó tạo tag mới.

Không mất keystore hoặc mật khẩu: APK mới ký bằng khóa khác sẽ không cài đè lên bản đã cài. Sao lưu khóa riêng ngoại tuyến; chỉ lưu bản mã hóa trong GitHub Secrets.

## Tạo repo và chạy build

Tạo repo GitHub (repo công khai nếu muốn mọi người tải trực tiếp từ Releases), đưa toàn bộ thư mục này lên nhánh `main`, rồi mở **Actions → Build Mây Lịch APK → Run workflow**. APK thử nghiệm có trong **Artifacts** của lần chạy. Sau khi cấu hình secrets ký, tạo tag `v1.0.0` để phát hành.

Có thể mở dự án trong Android Studio; Android SDK API 36 và JDK 17 được khai báo trong cấu hình. Google Play có yêu cầu riêng về tài khoản nhà phát triển, AAB, nội dung/chính sách và quy trình xét duyệt; quy trình GitHub Release ở trên phân phối file APK cài trực tiếp.

## Dữ liệu và riêng tư

- Nhật ký tiếp tục mã hóa bằng mật khẩu riêng trong ứng dụng. Android Auto Backup tắt để dữ liệu nhật ký không tự rời thiết bị; dùng nút sao lưu thủ công trong app để lưu tệp mã hóa.
- QR donate được giữ trong APK theo yêu cầu; QR chứa thông tin nhận tiền. Khi repo công khai, người tải mã nguồn cũng có thể xem QR.
- Thời tiết dùng Open-Meteo như phiên bản hiện tại.
