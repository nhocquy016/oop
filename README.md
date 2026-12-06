# WINTER SURVIVORS — UI Edition

Project giao diện độc lập cho bài tập lớn OOP, Java 11+ / Swing / Eclipse, không dùng thư viện ngoài. Đây là bản UI-only, không chứa gameplay, combat, enemy AI, wave hay HUD trong trận.

## Chạy trên Windows

- Nếu có JDK 11 trở lên: mở `WinterSurvivors_UI.jar` (file tải riêng), hoặc CMD: `java -jar WinterSurvivors_UI.jar`.
- Với source: giải nén ZIP, vào Eclipse → File → Import → General → Existing Projects into Workspace → chọn thư mục WinterSurvivorsUI → Finish. Mở `src/game/ui/Main.java` → Run As → Java Application.
- Hoặc nhấp `run.bat` (cần JDK và lệnh java/javac có trong PATH).

## Giao diện

| Màn hình | Chức năng |
| --- | --- |
| Main menu | New Game, Instruction, Settings, icon Exit, kỷ lục, footer “GROUP 5” |
| Character | SVBK, Knight, Villager, đổi nhân vật vòng lặp, thanh chỉ số, Start, Back |
| Instruction | Hai trang hướng dẫn mẫu, Back, Prev, Next |
| Settings | Kéo thanh Music/Sound, bật/tắt GIF, reset có xác nhận, tự lưu |
| Pause | Continue, Settings, Main Menu có xác nhận |
| Game Over/Victory | Điểm, best, wave, kills, chơi lại hoặc về menu |
| UI Preview | Màn hình trống thay cho gameplay để thử Pause, Game Over, Victory |

Điều hướng: chuột; Tab/Shift+Tab (hoặc lên/xuống) đổi mục, Enter/Space kích hoạt mục đã focus, Esc quay lại hoặc tạm dừng/tiếp tục, trái/phải đổi nhân vật/trang hướng dẫn hoặc chỉnh slider khi có focus. Cửa sổ thay đổi kích thước giữ tỷ lệ 16:9.

Các hình nhân vật được tách từ ảnh Canva mới nhất; GIF 48 frame lấy từ bản trước, tạo từ nền núi tuyết người dùng cung cấp. Các thành phần còn lại được vẽ lại bằng Java, không phải toàn bộ màn hình Canva phẳng. Font pixel 5×7 trong `Pixel.java` không cần cài font. Chỉ số mặc định là tỷ lệ ước lượng từ ảnh Canva, không phải dữ liệu gameplay. Hướng dẫn, tên, mô tả nhân vật, màn hình Victory và dữ liệu xem thử là nội dung mẫu có thể đổi theo nhóm. Music/click là tài nguyên âm thanh mẫu từ prototype trước; nếu máy không hỗ trợ Java Sound, UI vẫn chạy. Không có game ingame. Tùy chọn và kỷ lục lưu bằng Java Preferences trên máy, không đồng bộ mạng.

## Các file

- `src/game/ui/Main.java`: cửa sổ chạy UI độc lập.
- `GameUI.java`: màn hình, control, điều hướng, sự kiện, tùy chọn và API tích hợp. Các phương thức `menu`, `character`, `instructionScreen`, `settingsScreen`, `pauseScreen`, `result` phụ trách vẽ từng màn hình; `rebuild` xác định vùng tương tác.
- `GifBackground.java`: đọc GIF thực và các frame delay.
- `Pixel.java`: font bitmap tiêu đề/nút.
- `MenuAudio.java`: nhạc nền và tiếng click, tùy chọn.
- `assets/ui/`: GIF và PNG nhân vật tách nền; `assets/audio/`: WAV mẫu.
- `tests/game/ui/UiSmokeTest.java`: kiểm thử UI và tạo ảnh chụp.
- `INTEGRATION.md`: hướng dẫn nối UI với gameplay nhóm mà không thay code gameplay.

## Kiểm thử

`test.bat` biên dịch Java 11 và chạy test headless, lưu ảnh các màn hình tại `previews/`. Test này kiểm tra GIF, điều hướng, callback, chuột, bàn phím, reset, điểm, thay đổi kích thước. Không thay thế kiểm thử thủ công trên Windows hoặc kiểm thử cân bằng gameplay. 


## Ghi chú bản chỉnh sửa mới

- Nút thoát ở góc trên bên phải của trang chủ đã đổi từ chữ sang icon exit.
- Ở trang chủ, footer cũ đã bị xóa; chỉ còn chữ `GROUP 5` ở góc dưới bên trái, không còn dòng hướng dẫn ở góc dưới bên phải.
- Phần này được tổ chức lại theo hướng OOP hơn bằng cách bổ sung `ControlType` để tách riêng cách biểu diễn nút thường, slider và nút icon.

- Toàn bộ footer ở tất cả màn hình đã được đồng nhất: chỉ còn `GROUP 5` ở góc dưới bên trái, không còn nội dung hướng dẫn ở góc dưới bên phải.
