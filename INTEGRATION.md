# Handoff — tích hợp UI với gameplay nhóm

Không cần sao chép project demo toàn bộ vào gameplay. Nếu nhóm sử dụng Swing, thêm package `game.ui` (trừ `Main.java` nếu đã có main riêng) và các tài nguyên `assets/ui`, `assets/audio` vào classpath. Nếu nhóm dùng JavaFX/LibGDX, cần chuyển lớp vẽ và input sang framework đó; không thể gắn Swing panel trực tiếp theo API dưới đây.

## Mô hình

- UI là `JPanel`, không có dependency `game.play`.
- Gameplay thuộc quyền quản lý của controller nhóm. UI không tự cập nhật logic gameplay.
- Dùng `CardLayout` hoặc bộ chuyển màn hình hiện có để hiển thị panel UI hoặc panel gameplay.
- Khởi tạo, chuyển màn hình và gọi API UI trên Swing EDT. Game loop nên thông báo về EDT bằng `SwingUtilities.invokeLater`.

Ví dụ sơ đồ tích hợp (đổi các hàm gameplay theo code thật của nhóm):

```java
// Trong controller của nhóm, trên EDT
GameUI ui = new GameUI();
ui.setPreviewMode(false);
ui.setMenuAudioEnabled(false); // nếu nhóm đã có audio manager

ui.setListener(new GameUI.Listener() {
    @Override
    public void onStart(GameUI.CharacterData character) {
        // 1. Tạo phiên gameplay theo character.name (dùng stats gameplay thật)
        // 2. Chuyển CardLayout sang panel gameplay
    }
    @Override
    public void onResume() {
        // Tiếp tục game loop và hiện panel gameplay
    }
    @Override
    public void onQuitGame() {
        // Dừng và giải phóng phiên gameplay
    }
    @Override
    public void onVolumeChanged(int music, int sound) {
        // Cập nhật audio manager của nhóm (0..100)
    }
    @Override
    public void onExit() {
        // Dọn dẹp và đóng ứng dụng
    }
});
```

Khi gameplay muốn pause: controller dừng vòng lặp, gọi `ui.showPause()` rồi hiển thị panel UI. Khi người chơi Continue, callback `onResume()` chạy. `onPause()` chỉ được phát khi người dùng gọi pause từ màn hình preview; `showPause()` là lệnh trực tiếp của controller, không phát callback để tránh vòng lặp. Nút Settings trên Pause trở về Pause khi Done/Back. Nút Main Menu trên Pause yêu cầu xác nhận và gọi `onQuitGame()`.

Khi gameplay kết thúc:

```java
SwingUtilities.invokeLater(() -> {
    ui.showGameOver(score, wave, kills); // hoặc ui.showVictory(...)
    // Chuyển CardLayout về panel UI ở đây.
});
```

`ui.showGameOver(score)` cũng hợp lệ nếu game không có wave/kills. Các chỉ số này sẽ hiển thị dấu gạch nếu không có dữ liệu. Đóng ứng dụng: gọi `ui.shutdown()` để dừng timer/đóng audio. `ui.getMusic()` và `ui.getSound()` cho phép lấy tùy chọn đã lưu ngay khi khởi động. Nếu dùng nhạc menu có sẵn, gọi `ui.startAudio()` sau khi khởi tạo.

## Chỉnh nội dung

`ui.setCharacterData(0, new GameUI.CharacterData("SVBK", "STUDENT", "Description", 50, 100, 50, 100));` — các giá trị là % hiển thị, calculus âm nghĩa là không hiện hàng này. Dùng index 0/1/2 theo thứ tự SVBK/Knight/Villager. Ảnh nhân vật tương ứng ở `assets/ui`.

`ui.setInstructionPages(new String[][] {{"Move", "WASD", "Pause", "Esc"}, {"Objective", "Your objective"}});` — mỗi trang gồm cặp label/value, tối đa 5 cặp; text dài có thể thu nhỏ hoặc rút gọn.

## GitHub

Tạo branch riêng (ví dụ `feature/game-ui`), thêm `src`, `assets`, tài liệu, test và cấu hình Eclipse nếu nhóm dùng Eclipse. Không ghi đè các package gameplay; không commit `bin`, `.class` hoặc file ZIP. Nếu đã có thư mục `game/ui`, đối chiếu và tích hợp có chủ đích trước khi merge. Kiểm tra lại đường dẫn tài nguyên và framework với nhóm.
