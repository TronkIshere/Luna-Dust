# Ancient Ruins · bộ mẫu đã duyệt

Ruins Hall v3 đã được duyệt và có gameplay trên `master` từ commit `e67325c`. Năm cặp dưới đây cũng đã được duyệt. Runtime dùng asset trong `game/assets/art/environment/ruins/` qua `RuinsArt`.

| Cảnh | Map | Sân combat |
|---|---|---|
| Hành lang sập | [Map](assets/collapsed-corridor/map/composite.png) | [Combat](assets/collapsed-corridor/combat/composite.png) |
| Điện thờ đổ | [Map](assets/ruins-shrine/map/composite.png) | [Combat](assets/ruins-shrine/combat/composite.png) |
| Giếng Hài cốt của Root-Mother | [Map](assets/ossuary-well/map/composite.png) | [Combat](assets/ossuary-well/combat/composite.png) |
| Đền Quan Nguyệt | [Map](assets/moonwatch-temple/map/composite.png) | [Combat](assets/moonwatch-temple/combat/composite.png) |
| Phế tích prologue ven biển | [Map](assets/prologue-ruin/map/composite.png) | [Combat](assets/prologue-ruin/combat/composite.png) |

Mở `project.godot` trong thư mục này và nhấn **F5**. Chọn cảnh, rồi chọn sân combat, map khám phá hoặc bộ tile 32×32. Bỏ chọn **Tiền cảnh** để xem riêng các lớp phía sau. Hai sprite đã duyệt được hiển thị 1,2× quanh điểm đặt chân trong sân combat.

Các bản combat dùng canvas 640×272 với lớp tường xa, kiến trúc giữa, sàn và khung đá dùng chung từ Hall. Map có ba lớp với collider và vị trí cửa do gameplay điều khiển. Bản tranh dùng cho bố cục cửa tương ứng. Bố cục khác giữ cửa của server và dùng atlas 20 ô theo thứ tự Art Bible. Sáu tile nền dùng chung biên ở cả hai hướng để trộn biến thể mặt sàn. Các tuyến live dành riêng cho boss Đền Quan Nguyệt, Root-Mother và prologue vẫn phụ thuộc vào nội dung Canto I ở server.

Ảnh nguồn ImageGen và prompt nằm ở `source/`. Bản xem chủ yếu dùng để chốt hình, nhịp bố cục và độ nổi của nhân vật. Xem [prompt bàn giao Phase 6.5](../../../../docs/planning/phases/P6_5_CODEX_HANDOFF.md) để tiếp tục trên máy khác.
