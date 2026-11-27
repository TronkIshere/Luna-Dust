# Chuẩn môi trường Canto I · V3.0

## Thước đo và phép chiếu

**H = 38,25 world px** tại camera 1×, đo bằng alpha bounding box frame `walk_S[0]` của hai sprite được duyệt. Knight source 32×51 px có scale 0,75; Awakened 23×50 px đặt theo cùng H. Combat D-46 và boss scale tính riêng.

| Cấu kiện | Tỉ lệ / số world px tham chiếu | Cách đo |
| --- | --- | --- |
| Cửa dân dụng | 1,2–1,5H / 46–57 | Miệng cửa từ ngưỡng tới xà, không tính mái |
| Cổng đá | 1,4–2H / 54–76 | Mở được, đo lòng vòm |
| Tầng nhà | 1,6–2,2H / 61–84 | Từ chân tường tới xà tầng |
| Bàn / ghế | 0,4–0,55H / 15–21; 0,25–0,4H / 10–15 | Thấy mặt và chân, tính độ cao hình chiếu |
| Thùng / giếng | 0,3–0,5H / 11–19; 0,8–1,15H / 31–44 | Bề ngang thân; giếng đo miệng ngoài |
| Sỏi lát / ván | 0,15–0,4H / 6–15; 0,1–0,25H / 4–10 | Chiều ngang viên và chiều dày hàng ván |
| Tường, cột | Đo tới chân mái hoặc xà; cột dân dụng theo tầng | Lòng đi cần đủ capsule; footprint riêng |
| Bậc, đá, cây và vách | Bậc 3–5 px mỗi riser; đá thấp 6–15 px; vách theo tầng cao độ | Gộp dấu đất, mép, mặt đứng và chân; đá lớn cần lý do địa chất |
| Lối đi | Ô 32 px, cửa phải có vùng đến ở phía trong | Kiểm footprint quanh chân khi cua |

640×360 native và integer scaling theo D-43. Map unit 1 px ở 1×. Tiles 32 world px; lưới 16 px Expedition plan là collision/socket granularity. Dùng nearest, texture lossless, không mipmap cho thế giới. Giữ tọa độ chân làm điểm tham chiếu, hiển thị camera ở pixel nguyên. Module overlay dùng PNG rời hoặc atlas có padding; add tile atlas một lần, tọa độ vật liệu ghim theo lưới world. Art density tier D-52 giữ theo tài liệu; ảnh đối chiếu phải cùng camera.

Close three-quarter top-down. Các đường thẳng ngang/đứng của công trình giữ song song. Thấy mặt đứng ở phía nam và chút cạnh ở phía đông/tây; mặt trên ghế và bàn đọc bằng hình chữ nhật rút chiều sâu. Mái che cấu trúc chịu lực. Bậc lộ mặt đứng hướng xuống camera. Điểm tiếp đất tại cạnh dưới hình, actor sau vật thể có footprint được che bởi phần cao, giữ lối đi đằng trước. Awakened không có bóng.

## Art bible môi trường

D-53 giữ neutral-lit cho asset nền, renderer xử lý ánh sáng. Slate ô liu, xương tro, gỗ xám, nước teal. Không dùng màu mới ngoài palette chính thức. Trên cạnh nước, khô → ẩm → thấp → sâu cần đọc bằng hình khối và thay đổi vật liệu có giới hạn. Sử dụng khối lớn trước, mốc thứ hai và chi tiết thưa ở điểm có lý do.

| Family | Hình và chức năng | Vật liệu, suy tàn và điểm nhấn |
| --- | --- | --- |
| Bờ đá / đường đồi | Tầng lớp đất đá, đường bộ bám sườn | Khô–ướt–sóng; đất mòn ở đường chính, đá lộ ở khúc gãy |
| Ancient / giáo hội | Tường dày, cổng và gian có lối sử dụng | Áp lực vòm, apse tróc, khối sập theo tải |
| Moonwatch / Empire | Vòm thiên văn có trục nhìn, công trình khai thác có giằng | Dụng cụ quan sát và đục đá; đá trau chuốt đối chiếu sắt gân |
| Tidecaves / Dust | Lòng xói, thềm thấp và khe hẹp | Vệt triều, vỏ, rễ nhận nguồn, Dust ít màu và có hướng |
| Sanctuary / Guild | Mái vá, ngõ nhỏ, mặt phố có sân/quầy; hall có xà, hốc lò | Gỗ ghép và đá dùng lại; nhóm công năng, lò và bảng làm mốc |
| Boss | Giữ stage nhìn ngang, landmark đọc theo arena logic | Giếng xương/rễ; oculus/xích; vệt triều/sluice; mảnh vỏ/tim shard |

Asset family record giữ source/hash, kích thước ảnh, scale, chân, footprint, luật đặt và material profile. Metadata tối thiểu đủ để đo khi render, không bắt buộc lớp mới cho mọi loại props. Kiểm alpha/palette và render cùng actor tại 1× trước khi dùng hàng loạt.
