# Canto I · V3.0 · Audit và nguyên nhân

Baseline `344ed1e` trên nhánh review, Godot 4.7.2 Compatibility. Tám khung gameplay 640×360 và tám overview lấy từ `game/tests/capture_canto_maps.gd`. Native map test PASS. Baseline có thể tái lập tại commit này. Bản đồ chơi thứ tự T01–T15, ba trận tutorial và bốn expedition từng qua kiểm thử đóng gói ở vòng trước. Các kết quả đó xác nhận đường chơi, không xác nhận chất lượng art.

## Nguồn và ranh giới

Xem [Production Spec](../../CANTO_I_PRODUCTION_SPEC.md), [Planning Page](../../canon/CANTO_I_PLAN.md), [Lore và errata](../../canon/LORE_BIBLE_CANTO_I.md), [decisions](../../OPEN_QUESTIONS_AND_DECISIONS.md), [Art Bible](../../ART_BIBLE.md), [Art Pipeline](../../ART_PIPELINE.md), [GDD](../../GAME_DESIGN_DOCUMENT.md), [Vision](../../GAME_VISION.md), [World and Cantos](../../WORLD_AND_CANTOS.md) và [Live Operations](../../LIVE_OPERATIONS.md). Thứ tự áp dụng là Production Spec và quyết định chủ dự án, errata, thân Lore Bible, rồi các tài liệu thiết kế hỗ trợ.

- D-37–D-42 khóa phạm vi, vai trò Awakened, recovery, Blight, class và locale. D-43–D-47 khóa grid/phép chiếu, art identity, quy trình review, combat và portrait. D-48 ghi vị trí grotto dưới Z0 như quyết định được giao làm bản thử. [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) vẫn mở và chưa có comment duyệt.
- D-43 ghi 32×48 cell và 4 hướng. Handoff P6.5 giữ bộ Knight/Awakened 64×64, 8 hướng được duyệt ở vòng sprite. Đơn vị H lấy chiều cao hình hiển thị thực tế để dùng đúng minh chứng hiện hành. Expedition có grid kỹ thuật 16 px trong `ExplorationRoom`; 32 px vẫn là grid đo art ngoài map. Ánh sáng đạo cụ neutral-lit theo D-53. Hướng sáng cảnh do runtime làm.
- Bản địa lý do chủ dự án đưa giúp bố cục review. Vị trí khoang và bí mật dưới vách vẫn theo quy trình canon. Bố cục lớn hơn của vòng trước là dữ liệu review; V3 không lấy diện tích làm chỉ tiêu chất lượng.

## Bằng chứng và phương án khắc phục

| Quan sát và vị trí | Bằng chứng kỹ thuật | Nguyên nhân thiết kế | Mức | Cách sửa và kiểm |
| --- | --- | --- | --- | --- |
| Ở mép biển Z0 thấy bậc vuông 32 px và khối vách rời | `CantoMap._paint` chọn source theo từng ký hiệu; `_place_props` đặt cliff face theo ô decor rời; hình `play_z0_cliff_outcrop.png` | Đang mô tả nơi đi được và vật liệu bằng lưới nhưng thiếu mô hình sườn vách, chân vách, bãi triều | Cao | Cấu hình mỏm đá duy nhất, rút mép/miệng cổng từ cùng hệ tọa độ với lưới, dựng mặt vách và biên nước nối theo đường bao. Kiểm ảnh camera, collision cạnh biển và hai cửa. |
| Vũng và cổng giống đồ đặt lên nền | `CantoMap._place_props` dùng tâm texture và kích thước sprite cũ cho footprint; `decor` có offset hình nhưng chưa mô tả chân móng | Các ảnh sinh riêng thiếu bộ joint/pivot và dải ẩm hoặc nền móng | Cao | Đặt chân và lớp nền riêng. Vũng nằm trong hốc đá ẩm; cổng đặt trong thân vách có lối mở. |
| Sỏi/lát Z4 và ván gỗ Z5 phóng đại | `_paint` dùng x/y modulo trên texture nguồn; không có kích thước viên đá hay chiều rộng ván. `CharacterArt.map_extent` đo H=38,25 px | Tỉ lệ từng vật liệu chưa được ràng buộc theo người | Cao | Chốt kích thước viên/ván theo H, xem asset cạnh Knight/Awakened và hai khung camera. |
| Z4 mở đầu giống sân trống, Z5 giống thảm gỗ | `z4_poor_quarter.json` có mặt tiền dưới/mép viewport camera đầu; `z5_guild_hall.json` dùng cùng wall source với cliff. | Thiếu dãy nhà tạo hướng đi, chân tường chịu lực và không gian sinh hoạt | Cao | Dãy façade có móng, ngõ, giếng; interior có chân tường, xà, điểm che theo chân. |
| Sprite riêng có projection/mật độ không đồng đều | Gói 41 PNG tạo qua các sheet khác nhau. `canto-modules-generation.json` ghi kích thước và nguồn, thiếu feet yaw/footprint mới cho vật liệu. | Family chưa dùng chung hình đối chiếu scale | Cao | Bảng H=38,25 và metadata theo family. Chỉ chốt vật liệu sau nền, props và camera thực có cùng tỷ lệ. |
| Chuyến mới có bố cục khác nhau nhưng kết nối thị giác nhận ra seam | `CantoExpeditionGrammar` chọn layout, reflect và template bằng stream riêng. Client `ExplorationRoom._projected_layout` vẫn ghép cửa lên từng room cục bộ | Có grammar đồ thị nhưng chưa có socket vật liệu/cao độ chung | Cao cho giai đoạn sau | Giữ layout v1–v3 và format replay. Kiểm Golden D rồi mới thêm quy tắc joint; phiên bản mới cần replay checks. |
| Import nhìn sắc nhưng chưa đủ để kết luận scale ổn | `project.godot` 640×360, integer stretch. PNG modules lossless, không mipmap. Campaign camera round, avatar dùng nearest; native sprite có bounding box dọc 50–51 px | Lệch scale là ở asset nguồn và vị trí chân, không có bằng chứng do lọc texture | Vừa | Đo at 1×, dùng gốc tọa độ nguyên cho hiển thị; giữ movement liên tục cho collision. |
| Replay local và production online ở mức khác nhau | `ExpeditionSessions` lưu seed, version, hash và tái tạo replay. `HostedAuthority` và staging pair đang dùng contract hiện hành và hai session expedition. | Scope hiện hành chưa có trận Canto I đồng bộ đầy đủ | Cao khi phát hành | Giữ P3/v1 mặc định. Phải kiểm routing/ownership và hợp đồng D-39 qua phiên bản trước khi bật online. |

## Kiểm kê và quyết định

- **Keep.** Knight, Awakened, bốn boss, sprite frames, palette và lore anchors. Giữ scene thử, các mã zone và các layout/replay phiên bản cũ. Asset shell cổng, gỗ, cột, giếng và lò có thể tiếp tục làm mẫu với chân tiếp đất mới.
- **Correct.** Lát đường, ván, vật liệu đá khô/ẩm và nước theo H. Giữ đạo cụ độc lập; thêm metadata kích thước sử dụng, chân và điều kiện đặt.
- **Rebuild.** Vách và dải nước nông của Z0, nền móng/nhịp chân tường Z4/Z5, dải nối chunk ở Golden D. Ground contact và layering cần có trước khi đẩy mật độ.
- **Replace.** Các placeholder hình hộp và ván quá cỡ trong khung mẫu. Phần khác sẽ được phân loại lại cùng từng scene.
- **Deprecated for V3 authoring.** Tranh ghép toàn zone của vòng trước là tài liệu so sánh, runtime authored đã chuyển sang tile và sprites từ `344ed1e`. Không xóa tài nguyên khi chưa rà references.

Baseline chưa có số hiệu năng đại diện hoặc lượt chơi người mới #115. Mỗi cảnh ở vòng V3 cần đánh giá tại camera thực, theo 15 tiêu chí Phase 14 và các lỗi loại ngay.
