# Canto I · Dungeon theo seed

Vòng review V4 lấy nhịp không gian từ bản phác của chủ dự án. Tuyến qua dungeon có sảnh lớn, hành lang đổi hướng, các ngách nhỏ và đường vòng. Hai vùng dùng lại bộ tile, sprite và lớp môi trường của Canto I.

## Bố cục của chuyến đi

Java tạo 16–21 phòng từ seed khi Embark. Ancient Ruins có sảnh cột, hầm xương, điện lưu vật, bể chứa, hành lang sập và đài quan nguyệt. Tidecaves có miệng hang, lạch, hồ ngập, thềm đá, lán thợ và khe Dust. Phòng boss giữ tranh và cửa tây–đông đã duyệt. Những lối vòng trước boss mở thêm đường đến mốc và trại. Cần qua boss rồi hoàn thành mục tiêu mới tới lối rút.

Nhánh khám phá có tuần tra, bẫy, vật tư, dấu tích phụ, hòm có thể dùng dầu đèn để kiểm tra và một chỗ nghỉ xa tuyến chính. Mốc từng hợp đồng dùng chi tiết trong Lore Bible và các beat Canto I, gồm rễ luồn qua hốc hài cốt, hướng đến cửa trời Quan Nguyệt, vạch triều và Dust dâng từ khe đá. Mỗi vùng có cách bố trí theo công năng. Tên và nội dung dấu tích có cả tiếng Việt và tiếng Anh.

## Tile và chuyển động

Java gửi `room_seed` của phòng qua projection. Godot tạo chiều rộng, cao, dạng sàn, nhánh hành lang, bờ nước, dải lát và cụm đạo cụ tại camera gameplay 640×360. Các socket chừa chân đáp phía trong. Nước và Dust dùng hiệu ứng hiện có. Trại dùng lại ba frame lửa và ánh sáng cục bộ. Collider lấy trực tiếp từ lưới đã sinh và giữ khi quay về phòng. Quái chỉ xuất hiện trong Expedition theo hợp đồng, tính năng phòng và tiến trình encounter đã có.

Seed mới được cấp một lần mỗi profile local bằng bộ đếm lưu trên đĩa và một phép hoán vị 32 bit. Cùng seed và cùng phiên bản tái tạo cùng dungeon để replay. Một seed mới tạo cấu hình khác theo cụm phòng, lưới bề mặt và cửa. Kiểm định tính trùng chỉ áp dụng cho phạm vi mẫu đã chạy.

## Phạm vi kiểm tra

- Java quét 4.096 tuyến trên cả bốn boss với seed âm, dương và cực trị. Không trùng đồ thị trong từng hợp đồng ở mẫu. Kiểm liên thông, cửa hai chiều, lối vòng, vai trò nhánh và hai chốt boss/mục tiêu. Replay v1–v4 được kiểm lại.
- Godot kiểm 288 mẫu phòng/kiểu cửa, kích thước footprint tại chân đáp, thay seed và giữ node khi chỉ cập nhật view. Chạy lại test map mặt đất và 36 cặp ráp tile Ruins.
- Bản Windows chạy hết campaign với seed 1 và 11, qua 8 lần full extraction tổng cộng. Đã dùng trại, dầu đèn và hồi máu theo thao tác hợp lệ trong lượt kiểm.
- [Ảnh phòng và tile, so seed 1 với seed 11](../../../old_files/art/ref/environment/canto-dungeon-v4/godot.png) · [Sơ đồ cửa giữa các phòng](../../../old_files/art/ref/environment/canto-dungeon-v4/so-do.png)

New Game mở tuyến Canto I trong bản đóng gói. Trong hosted Sanctuary, tổ đội chọn một trong bốn tuyến Canto I tại màn hình chuẩn bị. Server dùng cùng bộ sinh V4 và gửi room_seed cho phòng V4. Replay cũ tiếp tục dùng phiên bản layout đã lưu. [Bằng chứng solo và hosted](https://github.com/TronkIshere/Luna-Dust/issues/291#issuecomment-7231100901).
