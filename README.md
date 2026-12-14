# Wake on LAN (Android - Kotlin & Jetpack Compose)

Ứng dụng bật máy tính từ xa trong mạng LAN qua Magic Packet (UDP Broadcast), hỗ trợ kiểm tra trạng thái Online/Offline bằng Ping, Widget màn hình chính (Jetpack Glance) và xác thực vân tay/PIN (`BiometricPrompt`).

## Cách 1: Xuất file APK bằng Android Studio (Khuyên dùng)
1. Giải nén file `WakeOnLan-Android-Project.zip`.
2. Mở **Android Studio** -> chọn **Open** -> trỏ tới thư mục vừa giải nén.
3. Chờ Android Studio tải thư viện (Gradle Sync) hoàn tất.
4. Trên thanh menu chọn **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
5. Bấm **locate** ở góc dưới bên phải để lấy file `app-debug.apk` và cài lên điện thoại.

## Cách 2: Tự động build APK trên GitHub (Không cần cài Android Studio)
1. Tạo một repository mới trên [GitHub](https://github.com).
2. Tải toàn bộ các file đã giải nén lên repository đó (bao gồm cả thư mục ẩn `.github`).
3. Vào tab **Actions** trên GitHub -> chọn workflow **Build Android Debug APK** -> chờ khoảng 3 phút.
4. Kéo xuống mục **Artifacts** ở cuối trang run để tải `WakeOnLan-debug.apk` về máy.

## Cấu hình trên Flyme 11 (Meizu) để Widget hoạt động ổn định
1. **Bảo mật -> Quản lý quyền -> Quản lý tự khởi động**: Bật **Cho phép tự khởi động** và **Cho phép khởi chạy liên kết** cho `Wake on LAN`.
2. **Cài đặt -> Quản lý ứng dụng -> Wake on LAN -> Pin**: Chọn **Không hạn chế / Cho phép chạy nền**.
3. **Cài đặt -> Quản lý ứng dụng -> Wake on LAN -> Quản lý quyền**: Bật **Hiển thị cửa sổ bật lên khi chạy trong nền** (để bấm nút nguồn từ Widget có thể mở hộp thoại vân tay).
