# Canto I · Bản review mở rộng theo mặt cắt địa lý

> Xem [dungeon sinh theo seed V4](CANTO_I_DUNGEON_V4.md) để thử nhánh dungeon mới.

## Mặt cắt và đường chơi

Z0 nằm trên mỏm hứng sóng. Các đường Z1 đi qua công trình đá ven vách và dấu tích Ancient Ruins ở cao độ lớn hơn. Sau đó đường đồi xuống chân đồi và Sanctuary phía trong đất liền. Tidecaves nằm dưới dải đá ven biển. Khoang cuối Tidewarden và vệt Dust dâng là liên hệ thị giác với Z0 trong bản review theo hình chủ dự án cung cấp. Cửa hợp đồng ở Sanctuary vẫn điều phối chuyến đi. Tọa độ trên bản đồ gameplay không được dùng để suy ra tỷ lệ địa lý hoặc một lối xuyên vách có thể đi bộ.

Nhịp campaign local là Z0 → Z1a–c → Z2 → Z3 → Z4/Z5 → Root-Mother → Moonwatch Beast → Tide-Eye Matriarch → Tidewarden. T01–T15 dùng điều kiện trong pack, ba trận tutorial dùng fixed kits và prologue rules của Java authority. Đoạn kết và hook ở khoang Tidewarden, epilogue ở Sanctuary. Các dòng thoại dùng nội dung đã có trong pack. Đây là cách các hợp đồng được gộp để duyệt campaign. Số lượt hub và các beat phụ vẫn cần đối chiếu với playtime #115 trước khi ký duyệt sản xuất.

[Mặt cắt địa lý](../../../art/ref/environment/canto-i-review/world-section.png) · [Ảnh tám map trong Godot](../../../art/ref/environment/canto-i-review/gameplay-overview.jpg)

## Không gian và hình ảnh

Tám zone giữ grid 32 px và camera gameplay 640×360. Kích thước sau review tăng khoảng 78–125% diện tích so với layout trước. Dưới đây, mỗi cặp ghi số ô nền tiếp cận được và số bước cardinal đến cửa xa nhất từ điểm xuất phát. Đây là số đo hình học cho blockout. Kiểm tra Godot riêng kiểm lại với footprint prop, trigger và chân đáp.

| Zone | Tile sau nới | Chọn | Trục dẫn | Vòng quanh | Lý do giữ bố cục chọn |
| --- | ---: | ---: | ---: | ---: | --- |
| Z0 | 28×20 | 225 / 23 | 166 / 23 | 298 / 23 | Hõm thức tỉnh và mỏm biển có hai trục nhìn, đủ thời gian cho T02–T04. |
| Z1a | 32×24 | 361 / 26 | 253 / 28 | 395 / 26 | Sân lửa mở ra từ cổng lệch, khe nứt vẫn ở bên và cửa điện ở phía trên. |
| Z1b | 24×20 | 228 / 18 | 189 / 20 | 233 / 18 | Trục apse rõ, lối votive đọc được mà không buộc đi vòng hết Shrine. |
| Z1c | 42×16 | 287 / 43 | 236 / 41 | 362 / 41 | Vách sập chia nhịp hẹp và rộng, giữ đường ra có ánh lạnh. |
| Z2 | 56×24 | 588 / 59 | 373 / 63 | 583 / 63 | Lòng rãnh và thềm hai phía đọc như sườn đồi, giữ các mốc Dust trên tuyến kể chuyện. |
| Z3 | 28×20 | 280 / 32 | 149 / 32 | 269 / 32 | Quầy sáng có tiền sân cho tương tác và lối vào khu đất lát. |
| Z4 | 42×28 | 620 / 39 | 505 / 39 | 531 / 45 | Giếng, thềm chapel, chợ và cửa hợp đồng đủ khoảng trống và cùng một phố chính. |
| Z5 | 18×12 | 124 / 2 | 74 / 2 | 126 / 2 | Tiền sảnh và hốc lò chia không gian trong một nội thất ngắn. |

Ba bố cục mỗi zone có thể render bằng `capture_canto_maps.gd -- <output> --alternatives`. Thêm `--gameplay` để so cùng camera và actor. Phương án trục dẫn dùng đường chính vai thấp và lối cụt tới landmark. Phương án vòng quanh thêm lối bọc quanh một khối lớn. Bố cục chọn giữ cả thay đổi độ rộng và nhiều dạng không gian cho từng chức năng.

Tám map mở đầu dùng atlas vật liệu và sprite riêng cho đạo cụ, đồ nhặt và kiến trúc. Các node đạo cụ được đặt từ dữ liệu map; vị trí vũng nước đồng nhất với điểm tương tác. Bộ này có 41 PNG, gồm nền, mặt vách, biển, cổng, nhà, đạo cụ và đồ nhặt. Một số đạo cụ nhỏ dùng lại sprite sẵn có. Vệt Dust đi lên ở Z0 và trong grotto. Lò giữ hai trạng thái và biển đổi theo tiến trình đặt tên. Sân boss giữ art hiện hành cùng hiệu ứng lớp môi trường theo tell. [Ảnh Godot sau khi tách asset](../../../art/ref/environment/canto-i-review/modular-opening.jpg) · [Nguồn 41 PNG](../../../art/ref/environment/canto-modules-generation.json).

## Dungeon dịch chuyển

- Ancient Ruins và Tidecaves có ba topology dữ liệu mỗi biome, cộng biến thể phản chiếu Bắc/Nam. Vị trí nhánh thay đổi giữa expedition. Tile/room template được chọn từ luồng RNG riêng, và luồng chọn patrol giữ nguyên.
- Landmark và camp ở phía trước boss. Hazard và tài nguyên có vị trí theo vai trò của nhánh đã thiết kế. Có hậu cảnh mang chất liệu riêng cho hang triều và phế tích. Cửa cardinal phải khớp hai chiều, vùng sau boss phải qua boss, và phải qua objective để đến extraction.
- Entry, boss, objective, extraction và patrol giữ ID ổn định. Session hiện tại giữ seed và bố cục. Replay v3 lưu cả `layout_version` và `layout_hash`. Replayer hiểu v1, v2, trace v2 cũ thiếu version và v3. Dungeon luôn có chuyển động nhìn thấy ở các điểm Dust được đặt, còn lưới va chạm giữ ổn định để không cắt lối nhóm hoặc recovery.
- Replay của authority local là bằng chứng tái tạo. Hợp đồng lấy đồ từ xác trong 60 phút và đồng bộ trận Canto I giữa hai client vẫn là phần tiếp theo của hệ thống hosted. Bài kiểm hai client xác nhận di chuyển, tạo nhóm và cùng Embark tại Sanctuary staging. Hai client hiện nhận hai session expedition.

## Kết quả kiểm tra

- Godot 4.7.2 kiểm tám map, 24 blockout, chân đáp và cửa hai chiều, tutorial, camera, hình động boss và thay đổi lớp sân.
- Package Windows chạy T01–T15, ba trận prologue và cả bốn expedition tới full extraction, gồm đoạn kết Tidewarden.
- Java chạy 256 ca layout theo seed và replay trace v1/v2/v3. Sáu ca P3 có replay từ package.
- Hai client Godot cùng hiện diện, nhận lời mời, tạo nhóm và Embark thành công qua dịch vụ staging với PostgreSQL. Bài này chạy theo chế độ co-op hiện hành và không kiểm gameplay Canto I cùng phòng.

## Chơi và kiểm tra

Bản Windows export chính với Java đóng gói hỗ trợ `luna-dust.exe -- --canto-campaign`. Cờ này bật v3 cho runtime local. Dùng WASD hoặc mũi tên. Ở Z0, đi tới dấu E trên kiếm và giáp, sau đó tới dấu E ở vũng nước. Đi ra mỏm nhìn biển để mở cổng vòm phía đông. E cũng dùng để qua lời thoại khi nút tiếp tục hiện nhãn E. Kiểm thử lối ra Z0 phát input di chuyển theo đường thực với footprint đang dùng. Cổng săn sau khi đặt tên guild sẽ lần lượt mở bốn hợp đồng. F6 trên `game/tests/previews/canto_world_review.tscn` dùng để xem map khi không chạy Java.

Kiểm thử chạy `scripts/ci/validate_canto_campaign.py <package> --output <build-output> --render` để xác nhận T01–T15, ba tutorial, bốn hợp đồng kết thúc bằng full extraction và epilogue. Trace kiểm đủ version và fingerprint. Để xem chuyển pha, chạy thêm `validate_canto_bosses.py` với `--world-review --render`.

Phạm vi review còn giản lược giao diện nhật ký/pack prologue, lời thoại chọn nhánh và quest kinh tế thành dàn dựng local. Chưa có đo playtime của người chơi mới. Không bật layout v3 cho production online trong nhánh review.
