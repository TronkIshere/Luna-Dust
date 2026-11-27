# Canto I · Rà map và hội quán MMO

Vòng này xuất phát từ `835b3b9`. Phần online và tuyến mở đầu local có entry point riêng. Hai client Godot đăng nhập staging và dùng Z5 làm hội quán chung. Chiến dịch `--canto-campaign` đi qua cả tám map để rà đường mở đầu và vào dungeon.

## Tỷ lệ, collider và hình ở 1×

Camera render 640×360. Hình nhân vật theo Knight đã duyệt cao 38,25 world px, đo vùng alpha. Grid mặt đất 32 px. Chân nhân vật kiểm điểm giữa, hai bên ±6 px và trước sau ±4 px. Lối qua vòm Z0 rộng gần một ô phía sâu và thoáng ở thềm bên ngoài. Quầy 86×35 px, bàn 52×21 px, cột 39×73 px, NPC 38 px trước scale. Origin của đồ đặt và NPC ở điểm tiếp đất. Bóng và tường cao không quyết định kích thước hitbox của chân.

| Map | Đã kiểm cạnh nhân vật và đã chỉnh |
| --- | --- |
| Z0 Cliff Outcrop | Hai trụ, vòm trên, tường nối sườn đá, lòng hốc và thềm là các lớp rời. Đưa trigger sang trong lòng vòm và điểm đáp trở về trước cửa. Biển dịch nhẹ theo pixel. |
| Z1a Ruin Court | Bậc sân, nền lát dở, tường và mô-đun dưới Julian, Alice. Hai NPC dùng sprite gothic mới. Mở cửa bắc bằng kiểm tra đống than. |
| Z1b Fallen Shrine | Trục đá, hai đoạn tường, đế thờ và thùng đồ nhìn rõ riêng ở 1×. Kiểm chân cạnh bậc và lối ngang ra hành lang. Mảnh giáp mở đường. |
| Z1c Collapsed Corridor | Dải lát đứt theo từng đoạn, chân vách cho lối rẽ và mốc kiểm tra ở cuối hành lang. |
| Z2 Hill Road | Nền đường núi nối liền, chân vách tách lớp, xe gỗ và bia có collider thấp. Mảnh Dust tách sprite và biến mất sau khi nhặt. |
| Z3 Hill Foot | Điểm dừng có thương nhân 38 px, quầy, đèn và dải đường lên khu dân cư. Kiểm cửa hai chiều và khoảng đứng E. |
| Z4 Poor Quarter | Thêm hai nhà vá, NPC đứng trong phố và footprint cửa hàng để tạo khoảng cho ngõ và giếng. Khu quanh giếng vẫn còn khá thưa ở camera 1×. |
| Z5 Guild Hall | Quầy quản sự, chỗ nghỉ, tuyển mộ, dãy bàn và cột. Các lối đi qua đời sống hội quán được kiểm collider giữa server và client. |

[Bảng ảnh tám map ở camera thật](../../../art/ref/environment/canto-mmo/maps-640.png) · [Video ngắn chuyển động dưới dạng GIF](../../../art/ref/environment/canto-mmo/guild-motion.gif)

## Luồng online và tự động hóa

- Server gửi danh tính layout và chỉ nhận bước đi hợp lệ theo cùng `z5_guild_hall.json` được đóng gói cho Godot. Server giới hạn tốc độ rồi quét từng pixel dọc bước đi. Kiểm reconnect ở vị trí hợp lệ, seq cũ, bảy khe spawn và chọn lối vòng qua bàn khi bước thẳng bị chặn. Client cũng kiểm bước chân trước khi dự đoán và dùng vị trí server gửi khi cần sửa.
- Đăng nhập đến Hội quán. Ba NPC có cử chỉ nghỉ hai frame. Dùng E gần quầy để mở phần chuẩn bị chuyến đi, nghỉ hoặc tuyển mộ đang có. Hai avatar online dùng SpriteFrames 8 hướng đã duyệt của Knight và Người Tỉnh Dậy. Lửa có ba frame tại cùng baseline. Khi bật giảm nhấp nháy trước lúc vào cảnh, lửa và nước dùng frame tĩnh.
- Godot/HTTP/PostgreSQL staging thử hai tài khoản, thấy nhau di chuyển, mời và chấp nhận, cùng nhận trạng thái Embark và đi vào Expedition. Có hai lệnh bắt đầu expedition trong cơ sở dữ liệu. Kiểm thử này dùng hai expedition độc lập theo contract hiện hành. [Hội quán với hai tài khoản](../../../art/ref/environment/canto-mmo/online-guild.png) · [Cửa dungeon trong lượt online](../../../art/ref/environment/canto-mmo/online-expedition-entry.png)
- Tuyến local chạy T01–T15 qua mặt đất an toàn, rồi bốn hợp đồng boss và epilogue. Ba trận tutorial cũ không còn được gắn vào trigger khi đi ngoài mặt đất. Giữ định nghĩa trận cũ để các fixture chiến đấu còn đọc được.
- `canto_maps_test.gd` quét các cạnh giữa tâm ô theo từng pixel và footprint, kiểm mọi điểm chính, cửa hai chiều và 16 phương án layout bổ sung. Đã render tám vị trí xuất phát, tám landmark và tám overview. `shared_sanctuary_test.gd` kiểm đúng animation, tỷ lệ avatar, tương tác NPC và va chạm dự đoán. `SanctuaryTest` qua bảy ca HTTP, gồm thử bước xuyên collider và đi vòng. `expedition_presentation_test.gd` vẫn qua 36 cặp ráp tile Ruins và khung boss trên map.

## Còn mở

Luồng ngoài hội quán Z0–Z4 được kiểm trong campaign local. Server chưa đồng bộ di chuyển xuyên các zone đó, nhiệm vụ prologue hay combat của một nhóm trong cùng instance. Các NPC ngoài hội quán dùng pose đứng tại điểm mốc. Z1c và các dải trống của Z2–Z4 còn thiếu chi tiết địa hình, không gian có chiều sâu và mật độ đạo cụ để chốt art toàn tuyến.

## Chạy lại

```powershell
Godot_v4.7.2-stable_win64_console.exe --headless --path game --script res://tests/canto_maps_test.gd
Godot_v4.7.2-stable_win64_console.exe --headless --path game --script res://tests/shared_sanctuary_test.gd
python scripts/ci/validate_canto_campaign.py build/packages/canto-mmo-review --output build/canto-mmo-campaign-final --seed 1 --render
python scripts/ci/validate_shared_sanctuary.py build/packages/canto-mmo-review --output build/canto-mmo-online-final --port 18087 --render
```
