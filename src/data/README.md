# Chỉ số khởi điểm Winter Survivors

Các giá trị dưới đây dùng để tích hợp và chơi thử vòng đầu. CSV dùng UTF-8, dấu phẩy giữa cột và dấu chấm cho phần thập phân. Đơn vị `px` tính theo pixel logic của game. Các cột ID sprite tham chiếu [manifest sprite](../../assets/sprites/manifest.csv).

| Tệp | Cách dùng |
| --- | --- |
| [players.csv](players.csv) | Chỉ số và hai vũ khí đầu lượt của SVBK, Knight và Villager. Đặt HP ban đầu bằng `max_hp`. |
| [enemies.csv](enemies.csv) | Chỉ số của Frost Walker, Ice Wolf, Snow Golem, Ice Mage và Winter Lord. Cột `id` khớp tên enum `MonsterType`; `sprite_id` khớp manifest. Tầm đánh và trường đạn chỉ có ở Ice Mage. `xp_drop` là EXP nhận khi nhặt tinh thể của quái. |
| [weapons.csv](weapons.csv) | Sát thương, hồi chiêu, tốc độ, bán kính và thời gian tồn tại của đạn. `max_targets` là số mục tiêu khác nhau tối đa mỗi viên đạn được phép trúng. |
| [melee_weapons.csv](melee_weapons.csv) | Sát thương, hồi chiêu, tầm và góc quét của đòn cận chiến. |
| [pickups.csv](pickups.csv) | Mỗi quái rơi một tinh thể EXP với giá trị lấy từ `enemies.csv`. Hộp cứu thương có xác suất rơi thêm và hồi tối đa đến `max_hp`. |
| [upgrades.csv](upgrades.csv) | Mỗi hàng là lượng cộng vào chỉ số hiện tại. Một nâng cấp có thể xuất hiện ở nhiều lần lên cấp. Nâng cấp HP cũng hồi lượng máu tương ứng, giới hạn ở HP tối đa mới. |
| [waves.csv](waves.csv) | Dùng wave có `start_elapsed_s` lớn nhất đã đạt. Các cột `*_weight` áp dụng cho quái thường, theo tên enum viết thường. Wave 5 bắt đầu từ 260 giây và có một lần sinh Winter Lord qua `boss_id`. |
| [boss_phases.csv](boss_phases.csv) | Ngưỡng % HP, hệ số sát thương và tốc độ, loại quái được triệu hồi, số lượng và khoảng cách giữa các lần triệu hồi của Winter Lord. |
| [run.csv](run.csv) | Thời gian bất tử sau khi nhận sát thương, level và EXP đầu lượt, cấp số nhân EXP và số lựa chọn mỗi lần lên cấp. |

## Mốc cân bằng đề xuất

- Hồi chiêu thực tế bằng `cooldown_s / attack_speed_mult`. Sát thương thực tế bằng `damage × damage_mult`. Các nâng cấp hệ số cộng dồn theo phép cộng. Hai lần tăng sát thương cho hệ số `1.24`.
- EXP cần để đi từ level `L` lên level `L + 1` bằng `ceil(next_level_exp_base × next_level_exp_growth^(L - 1))`. Giữ EXP dư sau khi trừ ngưỡng. Với dữ liệu đầu, các ngưỡng đầu là 15, 20 và 26 EXP. Mỗi lần lên cấp chọn ba nâng cấp khác nhau.
- Với Snow Bolt mặc định, Frost Walker cần 3 phát trúng, Ice Wolf cần 2, Snow Golem cần 7, Ice Mage cần 4 và Winter Lord cần 48. Năm Frost Walker cho đúng 15 EXP. Tốc độ sinh quái thường trước giới hạn tăng từ khoảng 0,65 lên 1,29 quái/giây qua năm wave.

## Wave và Winter Lord

- Frost Walker có mặt từ đầu. Ice Wolf, Snow Golem và Ice Mage lần lượt vào danh sách sinh ở 45, 100 và 175 giây. Trong mỗi đợt, chọn quái thường theo trọng số cho từng chỗ còn trống. `max_alive` tính cả boss và quái được triệu hồi.
- Ở mốc 260 giây, ưu tiên dành một chỗ cho Winter Lord. Nếu đủ chỗ, sinh boss ngay khi vào wave 5. Nếu đã chạm giới hạn, sinh boss khi có chỗ. Boss xuất hiện một lần mỗi lượt và dữ liệu wave 5 tiếp tục được dùng trong thời gian lượt chơi còn diễn ra.
- Winter Lord bắt đầu ở pha 1 và chuyển pha ở mức 60% và 30% HP. Khi mất nhiều HP trong một đòn, áp dụng trực tiếp pha cao nhất đã đạt. Các hệ số của pha nhân với chỉ số gốc và thay thế hệ số của pha trước.
- Pha 2 triệu hồi tối đa hai Frost Walker mỗi 9 giây. Pha 3 triệu hồi tối đa ba Ice Wolf mỗi 7 giây. Tính thời gian triệu hồi từ lúc vào pha. Giới hạn số lượng mỗi lần theo chỗ còn trống, và kết thúc triệu hồi khi boss bị hạ.
