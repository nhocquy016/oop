# Nhật ký QA và bàn giao của thành viên 5

**Dự án** Winter Survivors  
**Ngày kiểm tra** 08/12/2026  
**Mốc mã nguồn** `main` tại `834333a`, có thư mục khung và chưa có gameplay. Kiểm tra thêm bản giao diện ở `origin/game-ui` tại `30b0bf1`.

## Kết quả đã kiểm tra

| Mã | Kiểm tra | Kết quả |
| --- | --- | --- |
| ART-01 | Nạp PNG bằng Java 21 ImageIO, đối chiếu kích thước, điểm neo, số khung, alpha và màu biên tile với manifest. | Đạt. 18 PNG, 42 khung. Năm tên tệp quái khớp `MonsterType` trong ảnh nhóm cung cấp. Khung khi đứng yên, di chuyển và trúng đòn có nội dung riêng trong từng dải. Hai tile tuyết có biên cùng màu và lớp nền kín. |
| ART-02 | Xem ảnh phóng theo bội số nguyên và đặt thử các loại sprite trên nền tuyết. | Đạt. Kiểm tra tĩnh bằng [ảnh xem trước](member-5-sprite-preview.png). |
| DATA-01 | Đọc CSV, đối chiếu số cột, tên enum, ID sprite, trọng số wave, tham chiếu boss và loại quái triệu hồi. | Đạt trên 8 bảng, 27 hàng dữ liệu. Tổng trọng số quái thường là 100 mỗi wave. Winter Lord có một wave xuất hiện, ba pha theo thứ tự ngưỡng HP và hai loại quái được triệu hồi. |
| DATA-02 | Tính lại số phát trúng, ngưỡng EXP và phép cộng dồn từ CSV. | Đạt. Snow Bolt cần lần lượt 3, 2, 7, 4 và 48 phát cho Frost Walker, Ice Wolf, Snow Golem, Ice Mage và Winter Lord. Ngưỡng EXP đầu là 15, 20, 26. Hai lần tăng sát thương cho hệ số 1,24. |
| UI-01 | Biên dịch các tệp Java tại gốc nhánh UI rồi khởi tạo `GameUI(false)` bằng Java 21 trong chế độ headless. | Biên dịch thành công. Khởi tạo thất bại với lỗi ở [UI-01](#ui-01--giao-diện-thiếu-tài-nguyên-ảnh-nền). |
| UI-02 | Đối chiếu đường dẫn trong `run.bat` và `test.bat` với cây tệp trong nhánh UI. | Sai đường dẫn nguồn, chi tiết ở [UI-02](#ui-02--script-ui-tìm-mã-nguồn-sai-thư-mục). |

## Lỗi đã ghi nhận

### UI-01 · Giao diện thiếu tài nguyên ảnh nền

**Mức độ** Cao, chặn khởi tạo giao diện trên bản checkout sạch.

**Tái hiện** Tại commit `30b0bf1`, biên dịch trực tiếp năm tệp Java ở thư mục gốc và khởi tạo `new GameUI(false)` với classpath của bản checkout. Màn hình kỳ vọng khởi tạo ở `MENU`.

**Quan sát** `GifBackground` tìm `/ui/background.gif` hoặc `/ui/background_source.png`, nhưng cả hai đường dẫn đều vắng trong bản checkout.

```text
java.lang.IllegalStateException: Cannot load background
    at game.ui.GifBackground.<init>(GifBackground.java:23)
    at game.ui.GameUI.<init>(GameUI.java:32)
Caused by: java.lang.IllegalArgumentException: input == null!
```

**Kiểm tra lại** Khi tài nguyên UI được bổ sung, xác nhận `GameUI` mở tới Menu. Cây tệp hiện tại cũng thiếu ba ảnh chân dung mà màn hình chọn nhân vật nạp từ classpath.

### UI-02 · Script UI tìm mã nguồn sai thư mục

**Mức độ** Cao, chặn biên dịch qua script trên bản checkout sạch.

**Tái hiện** Tại commit `30b0bf1`, đối chiếu lệnh `for /r src %%f in (*.java)` trong `run.bat` và `test.bat` với kết quả `git ls-tree -r --name-only 30b0bf1`.

**Quan sát** Các tệp Java nằm ở thư mục gốc, còn `src/` chỉ chứa các tệp giữ thư mục. `test.bat` gọi `game.ui.UiSmokeTest`, lớp này cũng vắng trong commit.

**Kiểm tra lại** Chạy cả hai script trên bản checkout sạch sau khi cập nhật đường dẫn nguồn và bổ sung lớp test.

## Ca cần chạy trên bản tích hợp

Tất cả ca dưới đây đang chờ gameplay. Giá trị kỳ vọng lấy từ [bảng chỉ số khởi điểm](../src/data/README.md). Khi chạy, ghi commit, nhân vật, wave hoặc thời điểm xảy ra, kết quả thực tế và ảnh hoặc log nếu có lỗi.

| Mã | Thao tác | Kỳ vọng |
| --- | --- | --- |
| RUN-01 | Từ Menu, bắt đầu lượt với từng nhân vật. Di chuyển ngang, dọc, chéo và thử chạm biên. | Đúng sprite, HP và tốc độ theo nhân vật. Đi chéo có cùng độ lớn tốc độ, người chơi ở trong biên map. |
| RUN-02 | Chơi qua mốc 45, 100 và 175 giây. Quan sát loại quái và số lượng còn sống. | Frost Walker xuất hiện từ đầu. Ice Wolf, Snow Golem và Ice Mage lần lượt vào danh sách sinh ở ba mốc. Ice Wolf có tốc độ cao nhất trong nhóm quái thường, Snow Golem có nhiều HP nhất, Ice Mage giữ khoảng cách và bắn đạn. Số quái sống nằm trong giới hạn wave. |
| RUN-03 | Dùng Snow Bolt mặc định, đếm riêng các phát trúng từng loại quái. Thử lại với Ice Shard hoặc Frost Orb nếu nhận được. | Số phát trúng khớp DATA-02. Đạn nhiều mục tiêu gây sát thương một lần trên mỗi mục tiêu và dừng khi đủ số mục tiêu tối đa hoặc hết thời gian tồn tại. |
| RUN-04 | Nhận hai đòn từ hai nguồn trong 0,65 giây rồi nhận đòn tiếp theo sau khoảng đó. | HP giảm ở đòn đầu, giữ nguyên trong giai đoạn bất tử và giảm khi đòn tiếp theo đến sau giai đoạn này. |
| RUN-05 | Hạ và nhặt tinh thể của năm Frost Walker. Ở lần lên cấp sau, thử nhặt tinh thể làm EXP vượt ngưỡng. | 15 EXP mở lần lên cấp đầu. Ba lựa chọn trong cùng màn hình có ID khác nhau. EXP dư được giữ cho cấp kế tiếp. |
| RUN-06 | Chọn cùng nâng cấp sát thương ở hai lần lên cấp khác nhau. Nhặt hộp cứu thương khi HP gần đầy. | Hệ số sát thương thành 1,24. HP hồi tối đa 20 và dừng ở HP tối đa. |
| RUN-07 | Thua khi còn quái, đạn và vật phẩm trên sân. Chọn chơi lại. Lặp lại sau khi Winter Lord xuất hiện. | Lượt mới bắt đầu từ wave 1, level 1, EXP và kills bằng 0, HP đầy. Quái, đạn, vật phẩm và nâng cấp của lượt cũ được xóa. Lượt mới có thể sinh Winter Lord đúng mốc. |
| RUN-08 | Sống qua 260 giây và tiếp tục chơi trong wave 5. | Winter Lord sinh một lần với sprite khung 48 × 48 px. Tổng số quái sống, gồm boss và quái triệu hồi, tối đa 40. Nhịp sinh quái thường dùng thông số wave 5. |
| RUN-09 | Đưa HP của Winter Lord lần lượt qua 60% và 30%. Giữ boss sống đủ một chu kỳ triệu hồi ở mỗi pha. | Pha 2 tăng chỉ số và thử triệu hồi hai Frost Walker sau 9 giây. Pha 3 áp dụng hệ số mới và thử triệu hồi ba Ice Wolf sau 7 giây. Khi đầy sân, chỉ triệu hồi theo số chỗ còn trống. |
| RUN-10 | Tạo một đòn hạ HP Winter Lord từ trên 60% xuống dưới 30%, sau đó hạ boss. | Chuyển trực tiếp sang pha 3. Khi boss bị hạ, đợt triệu hồi dừng, tinh thể boss cho 36 EXP và boss xuất hiện tối đa một lần trong lượt. |

## Nội dung dùng cho báo cáo

Thành viên 5 thiết kế 18 tệp PNG pixel art theo chủ đề Winter Survivors, gồm tám dải khung cho ba nhân vật và năm loại quái, cùng mười ảnh tĩnh cho đạn, vật phẩm, tile và vật trang trí. Bộ chỉ số khởi điểm gồm 8 bảng CSV, trong đó có cấu hình wave và ba pha của Winter Lord. Kiểm tra độc lập đã xác nhận ảnh đọc được bằng Java ImageIO và các bảng dữ liệu nhất quán. Hai lỗi khởi chạy đã được ghi nhận trên nhánh giao diện. Cân bằng dựa trên chơi thử sẽ được đánh giá khi có bản gameplay tích hợp.

Tài liệu bàn giao cho nhóm gồm [quy cách sprite](../assets/sprites/README.md), [ảnh xem trước](member-5-sprite-preview.png) và [quy ước đọc bảng chỉ số](../src/data/README.md).
