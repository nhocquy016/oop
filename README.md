**Tên đề tài:** Revenant Raiders — Game 2D Pixel art sinh tồn diệt quái phong cách Roguelike

**Nhóm:** 05

**Giảng viên hướng dẫn:** Trần Nhật Hóa

**Thành viên:**
| STT | Họ và tên | MSSV | Vai trò |
| :---: | --- | :---: | --- |
| 1 | Nguyễn Văn Lợi | 20235139 | Nhóm trưởng - Core Loop, Player & Tích hợp Git |
| 2 | Bế Trí Kiên | 202416539 | Thành viên - Enemy & Wave Spawner |
| 3 | Phạm Chí Hiếu | 202416490 | Thành viên - Combat, Upgrade & Roguelike Loop |
| 4 | Quách Trần Vũ | 202516293 | Thành viên - UI/UX, Bản đồ & Âm thanh |
| 5 | Nguyễn Phú Trọng | 202400075 | Thành viên - Pixel Art, Cân bằng chỉ số & QA |

**Giới thiệu:**

Revenant Raiders là trò chơi hành động sinh tồn góc nhìn từ trên xuống (top-down) xây dựng bằng ngôn ngữ Java , lấy cảm hứng từ thể loại roguelike sinh tồn theo từng lượt chơi. 

Trong game, người chơi điều khiển nhân vật di chuyển linh hoạt trên bản đồ, né tránh các đợt quái vật ngày càng đông và mạnh hơn, đồng thời thu thập kinh nghiệm để mở khóa hoặc nâng cấp trang bị/chỉ số ngẫu nhiên. 

Mỗi lượt chơi vận hành như một phiên độc lập: khi nhân vật hết máu (GAME_OVER), toàn bộ trạng thái và thực thể của lượt cũ được đặt lại sạch sẽ để bước vào lượt mới, kết hợp yếu tố ngẫu nhiên trong lựa chọn nâng cấp và nhịp độ xuất hiện quái giúp trải nghiệm qua từng lượt luôn thay đổi. 

**Thiết kế hướng đối tượng (OOP) và kiến trúc hệ thống:**

Để 5 thành viên có thể phát triển song song, dễ kiểm thử và hạn chế xung đột mã nguồn, nhóm tổ chức dự án theo kiến trúc phân lớp rõ ràng kết hợp các nguyên lý cốt lõi của OOP: 

Tổ chức thư mục và phân tách trách nhiệm (Separation of Concerns): 

src/core: Điều phối vòng lặp game (deltaTime), chuyển đổi trạng thái ván chơi (GamePhase) và quản lý dữ liệu/reset từng lượt (RunContext). 

src/entities: Chứa các lớp thực thể trong game như Player và các lớp quái vật/đối tượng liên quan. 

src/systems: Xử lý các hệ thống logic chuyên biệt như tìm đường/di chuyển quái (AStarPathfinder), sinh đợt quái (WaveSpawner), chiến đấu, va chạm và nâng cấp roguelike. 

src/ui và src/data: Phụ trách hiển thị giao diện (Menu, HUD, bảng chọn nâng cấp, Game Over), bản đồ, âm thanh và các bảng cấu hình/chỉ số cân bằng. 

assets và tests: Lưu trữ tài nguyên hình ảnh/âm thanh (sprites, audio) cùng các lớp chạy thử nghiệm (sandbox/test) phục vụ kiểm thử từng phân hệ. 

Đóng gói (Encapsulation): Mỗi lớp tự quản lý trạng thái nội tại và phương thức cập nhật/hiển thị của riêng mình (ví dụ Player tự quản lý máu, thời gian bất tử sau khi nhận sát thương, kinh nghiệm/lên cấp và di chuyển 8 hướng chuẩn hóa vector), tránh để các lớp khác can thiệp bừa bãi vào dữ liệu bên trong. 

Kế thừa và Đa hình (Inheritance & Polymorphism): Các thực thể, loại quái, hành vi tấn công hoặc nhóm nâng cấp có thể xây dựng dựa trên lớp cơ sở/giao diện chung để tái sử dụng thuộc tính chung và mở rộng hành vi riêng biệt mà không phải sửa lại toàn bộ khung điều khiển chính. 

