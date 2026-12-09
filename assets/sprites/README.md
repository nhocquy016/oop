# Sprite Winter Survivors

Bộ pixel art gốc cho gameplay, dùng nền tuyết xanh nhạt, viền đậm và màu nhấn để phân biệt nhân vật, quái, đạn và vật phẩm. [Bảng xem trước](../../docs/member-5-sprite-preview.png) hiển thị sprite ở tỉ lệ phóng to và trên nền tuyết.

- `players/` và `enemies/` có tám dải PNG ngang. Nhân vật và quái thường có khung 32 × 32 px (dải 128 × 32 px). Winter Lord có khung 48 × 48 px (dải 192 × 48 px). Thứ tự bốn khung là **đứng yên, bước A, bước B, trúng đòn**. Dùng chuỗi `1 → 0 → 2 → 0` khi di chuyển, với chỉ số khung bắt đầu từ 0. Có thể lật ngang để đổi hướng.
- `projectiles/` và `pickups/` có sáu ảnh tĩnh 16 × 16 px. Các đạn định hướng được vẽ với mũi hướng sang phải. `ember_bolt` màu cam là đạn của Ice Mage.
- `tiles/` có hai tile nền tuyết kín góc và hai ảnh trang trí 32 × 32 px có alpha. `snow` và `snow_drift` có cùng màu viền để lát kề nhau. Vai trò vật cản và vùng va chạm do bản đồ quyết định.

[manifest.csv](manifest.csv) kê khai đường dẫn tương đối tính từ `assets/sprites/`, kích thước từng khung và điểm neo. Cắt khung `i` tại `x = i × frame_width_px`, `y = 0`. Điểm neo là tọa độ trong từng khung, dùng để đặt ảnh vào vị trí thế giới. Khi lật ngang, phản chiếu ảnh quanh điểm neo. Vùng va chạm dùng dữ liệu gameplay.

| `MonsterType` | Tên hiển thị | Tệp trong `enemies/` |
| --- | --- | --- |
| `CHASER` | Frost Walker | `chaser.png` |
| `RUNNER` | Ice Wolf | `runner.png` |
| `TANK` | Snow Golem | `tank.png` |
| `RANGED` | Ice Mage | `ranged.png` |
| `FROST_BOSS` | Winter Lord | `frost_boss.png` |

Phóng nguyên lần bằng nearest-neighbor để giữ cạnh pixel. Với Java Swing, dùng `ImageIO.read` và `RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR`.
