# Study League - Android
1. Giải nén, tạo repository mới (nên để Private), tải TOÀN BỘ nội dung bên trong lên (không tải file zip).
2. Nếu thiếu thư mục .github (thư mục ẩn): Add file > Create new file, đặt tên .github/workflows/main.yml và dán nội dung.
3. Tab Actions > Build APK > chờ dấu xanh > tải Artifacts "StudyLeague-apk" > giải nén > cài app-debug.apk.

Đổi giao diện/nội dung: thay app/src/main/assets/index.html (giữ dòng <script src="bridge.js"></script>).
app/debug.p12 là khoá ký thử nghiệm, chỉ dùng cá nhân, không dùng để phát hành.

## Gói học
Thư mục packs/ phải nằm trong repository công khai. Thêm bài: sửa packs/<mã>.json, tăng "version" ở cả file đó và index.json. Mỗi từ: ["từ","cách đọc","nghĩa tiếng Việt"].
