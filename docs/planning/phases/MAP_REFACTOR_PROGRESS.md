# Tiến độ master prompt Canto I V3.0

> Vòng kiểm tiếp theo có hội quán online và tuyến mặt đất an toàn. Xem [Rà map và hội quán MMO](CANTO_I_MMO_MAP_REVIEW.md).

Baseline của vòng V3 là nhánh review `codex/canto-i-world-design` tại `344ed1e`. Giữ Production Spec và quyết định owner làm nguồn chuẩn. Sơ đồ địa lý D-48 dùng để lập giả thuyết địa hình, đang chờ chốt trong issue #116.

| Mốc | Trạng thái | Bằng chứng hoặc điều kiện tiếp theo |
| --- | --- | --- |
| A · Diagnose | Hoàn thành | [Báo cáo gốc lỗi, source và baseline](MAP_ROOT_CAUSE_REPORT.md). |
| B · Foundation | Có chuẩn đo dùng trong mẫu | [Scale, grid, phép chiếu, render và Art Bible](WORLD_SCALE_STANDARD.md). Vẫn cần nghiệm thu chuẩn trong cả bốn cảnh. |
| C · Construction | Đã triển khai trong Golden Scenes | [Dựng địa hình, kiến trúc, compositing và nguồn ảnh](TERRAIN_CONSTRUCTION_SPEC.md). Chưa tạo kit đầy đủ theo từng vùng. |
| D · Golden Scenes | Chạy được, còn lỗi art | [Ảnh và lỗi từng cảnh](GOLDEN_SCENE_REVIEW.md). Chốt hình ảnh trước khi nhân rộng. |
| E · World và Level | Chưa triển khai V3 | Baseline có [world design](CANTO_I_WORLD_DESIGN.md) và [environment beats](CANTO_I_ENVIRONMENT_BEATS.md). Sau D cập nhật mặt cắt, chiều sâu, lộ trình, lựa chọn bố cục và danh sách map con theo từng zone. |
| F · Generator | Chưa refactor V3 | Baseline có `expedition_grammar_v3.json`, thay topo có seed tại thời điểm Embark. Đã chạy lại determinism, replay và socket. Cần bổ sung rule theo chunk, pacing/landmark, region variant và fallback sau D/E. |
| G · Boss | Chưa redesign V3 | Bốn chuyến săn đã chạy lại bằng pack hiện tại. Dùng hồ sơ môi trường và pattern combat mỗi boss để chấm lại sân sau E/F. |
| H · Polish | Chưa bắt đầu | Có regression trong lát cắt mẫu. Bộ production đầy đủ, ghi nhận hiệu năng và regression end-to-end sau các đợt thay art vẫn còn mở. |

Nội dung còn lại trong V3 nằm ở mốc E–H. Tiếp tục ở D với cảnh trước và sau đã lưu. Áp cùng camera, cùng actor và cùng trạng thái khi so. Hướng xử lý phân vùng và dungeon hiện có trong [world review](CANTO_I_WORLD_REVIEW.md).

## Thử bản mẫu

Mở PowerShell trong thư mục bản Windows, chạy `./luna-dust.exe -- --canto-campaign`. Dùng WASD hoặc phím mũi tên. Ở điểm thức tỉnh, đến kiếm và giáp rồi nhấn E, đến vũng nước nhấn E, sau đó đi xuống vùng nhìn ra biển. Khi cổng mở, đi hết đường lát đá bên phải để sang Z1a. Cửa hội quán ở phía đông Z4, cửa Expedition ở phía nam Z4 sau khi đặt tên guild.
