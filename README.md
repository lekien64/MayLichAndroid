# Mây Lịch for Android

Mây Lịch giữ giao diện và nhật ký hiện có trong một ứng dụng Android độc lập, đồng thời cung cấp **widget màn hình chính native**. Widget khai báo kích thước mục tiêu 4×2; launcher có thể điều chỉnh kích thước theo lưới của máy.

## Dùng thử và phát hành

1. Đưa dự án này lên GitHub. Mỗi lần chạy workflow, GitHub Actions tạo APK thử nghiệm để cài trên điện thoại.
2. Để phát hành APK có thể cài đè qua các bản sau, tạo một keystore Android và lưu các thông tin ký trong GitHub Actions Secrets theo [hướng dẫn tiếng Việt](README_BUILD_VI.md).
3. Tạo tag dạng `v1.0.0` để workflow build và đính kèm APK đã ký vào GitHub Release. Người dùng tải APK rồi cài.

Trong ứng dụng, mở tab **Widget** và chạm **Thêm widget** để Android ghim widget; hoặc nhấn giữ màn hình chính → **Widget** → **Mây Lịch**.

## Nội dung

- `app/src/main/assets/`: giao diện Mây Lịch, nhật ký mã hóa và ảnh QR donate.
- `app/src/main/java/`: activity Android, cầu nối WebView và widget 4×2.
- `.github/workflows/android.yml`: build APK tự động.

Nhật ký không được Android tự sao lưu. Hãy dùng tính năng sao lưu thủ công trong app; bản sao xuất ra được mã hóa bằng mật khẩu riêng.
