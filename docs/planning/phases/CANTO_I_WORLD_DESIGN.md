# Canto I · Thiết kế lại thế giới và bản đồ

> Tài liệu vòng review đầu. Xem [bản mở rộng hiện tại](CANTO_I_WORLD_REVIEW.md) để biết kích thước, tiến trình và ngữ pháp mới.

## Địa lý và tiến trình

Tám Zone giữ theo D-37. Đường từ bờ biển lên Sanctuary đi qua ba dấu tích của cùng một công trình phòng thủ ven mỏm. Sân và điện thờ từng phục vụ người đi qua, hành lang sập từng là đường phục vụ. Đường đồi bám theo sườn đá. Thương nhân đặt điểm đổi bụi ngay nơi hàng hóa từ đường đồi vào khu dân cư. Sanctuary có hai lớp không gian, đường chung quanh giếng và hội quán làm điểm về.

| Tầng nhìn từ biển vào đất liền | Địa hình và chức năng |
| --- | --- |
| Mực nước | Mép bờ thụt lùi khi xuống triều, hang xói mòn và dấu mực nước. Lối thực địa của Tidecaves không phải lối nối giữa bốn boss. |
| Hốc đá sóng | Z0 thức tỉnh tới vách sau cảng cũ. Hướng biển và đường ra yên đá đọc được từ hai phía của mỏm. |
| Sườn lộ đá | Sân và điện của Z1, hành lang xuyên chân tường, đường đồi có các bậc địa hình và vệt nước chảy xuống. |
| Sườn có người ở | Chợ chân đồi rồi khu dân cư bám đường nước. Nhà nguyện và giếng là những mốc sinh hoạt, hội quán là điểm quay về. |
| Hai vùng hợp đồng | Ancient Ruins là mạng cấu trúc đá cổ và khai quật trên sườn. Tidecaves là khe xói mòn và thềm triều thấp. |

```mermaid
flowchart LR
  Z0 --> Z1a --> Z1b --> Z1c --> Z2
  Z2 -->|Ranh giới instance| Z3 --> Z4 <--> Z5
  Z4 -->|Hợp đồng| RU[Ancient Ruins]
  RU --> R1[Root-Mother] --> R2[Moonwatch Beast]
  R2 -->|Về Sanctuary| T[Hợp đồng Tidecaves]
  T --> T1[Tide-Eye Matriarch] --> T2[Tidewarden]
  T2 --> Ending[Hậu cảnh và Sanctuary]
```

Mũi tên từ boss này đến boss tiếp theo mô tả thứ tự câu chuyện. Bốn hợp đồng local hiện cho phép chọn độc lập. B28 là trận cuối Canto I, B29–B31 là phần kết. Liên hệ grotto nằm dưới Z0 trong D-48 đã được quyết định theo ủy quyền và đang chờ owner review #116. Mẫu hiện tại chia sẻ hình ảnh nước và tinh bụi ở hai đầu hành trình. Tọa độ tương đối, đường nối vật lý và việc dàn dựng hốc hình người chưa được cam kết. Không đưa lời giải các bí mật M-03, M-07 đến M-10 lên cảnh quan công khai.

Bản plan ghi hai expedition Ruins ở phần tóm tắt nhưng dùng số 1, 2 và 3 tại B17, B19 và B21. Production Spec chỉ khóa hai vùng, hai boss mỗi vùng và tổng thời lượng khoảng một giờ. Giữ nguyên các beat, chưa dùng các bố cục review để quyết định số hợp đồng cần qua trong bản phát hành.

## Thiết kế vùng authored

Mỗi dòng là một thẻ cho giai đoạn blockout. Các ID, kích thước theo tile 32 px, vùng tương tác và cửa thực thi là nguồn dữ liệu tại `content/cantos/canto_01/maps/z*.json`. Tọa độ không gian phụ là hình chữ nhật tham chiếu bên trong Zone. Lớp cao độ là bố cục thị giác và không có cơ chế leo mới. Camera lấy khung 640×360, pixel nguyên và giữ nhân vật đang hoạt động trong khung. Cửa đưa nhân vật vào một ô bên trong đầu đối diện.

| Zone / beat | Ba phương án cấu trúc và lựa chọn | Cấu trúc, chủ đích và hình ảnh cần có | Điều kiện kiểm tra và việc còn lại |
| --- | --- | --- | --- |
| Z0 · B01–04 · 20×14 | Bãi sóng thấp dễ thấy cửa nhưng ít cao độ; gờ dài dọc vực tạo áp lực quá sớm; **hõm thức tỉnh + mỏm nhìn biển + yên đá** giữ nhịp chậm và hai hướng nhìn, chi phí trung bình. | Đá phiến ướt lạnh, mặt biển phía dưới, chỗ trang bị ở lòng hõm. Vũng phản chiếu, mỏm thoáng và lối đông nổi lên từ đá sau. | Đến được vũng, điểm nhìn biển và cửa đông; witness B03 không có bóng. Mẫu dùng vật liệu vách/biển mới, còn thiếu dàn cảnh phản chiếu, trang bị và bụi động. |
| Z1a · B05–07 · 24×18 | Sân vuông trang trọng nhưng giống cũ; ngõ nối liên tiếp khuất đường địch; **lối vào lệch dẫn tới sân lửa lệch trục**, chi phí trung bình. | Vòm thấp mở ra khoảng thở. Đống lửa làm mốc, khe nứt nằm bên hông, bờ sân cụt giải thích dấu vết cột đổ. | Từ lối tây đến lửa, khe nứt và cửa bắc sau B07. Cần lửa tàn, art cổng vỡ và staging cuộc gặp. |
| Z1b · B08–09 · 16×14 | Điện tròn đọc dễ nhưng hướng đến hatch gượng; hai cánh đối xứng làm loãng altar; **nave hội tụ về apse và lối hông gãy**, chi phí thấp-trung bình. | Đá nghi lễ, bụi xương, bệ gãy; đọc được giường rễ với nguồn sinh trưởng. Giấy ở lối votive, hatch là cửa công trình phụ. | Từ cửa nam tới shard, giấy và hatch. Giữ né tiết lộ shard; cần staging Julian ngã và mảng rễ. |
| Z1c · B10–11 · 30×10 | Hành lang một trục dễ dàn trận nhưng cứng; cầu ngoài trời phá nhịp chèn ép; **đường gãy quanh trần sập**, chi phí thấp-trung bình. | Chỗ hẹp, hõm xác lính ở tường trong, lòng hành lang nới trước cuộc chạm, ánh lạnh từ cửa thoát. | Xác lính và giao chiến đến được theo cùng trục. Cần vết sập liên tục với lớp đất Z2. |
| Z2 · B12 · 40×16 | Đường sống núi thẳng ít tầng; mạng đường nhánh làm loãng tutorial; **đường chữ S đi qua rãnh nước**, chi phí trung bình. | Dốc ôm thung, bến xe lật, sinh vật/cây mọc lẫn nhau nằm ở điểm đường hẹp nhất. Một gờ khắc lời cầu và đơn giá để dừng quan sát. | Ba shard và lối đông đều đến được; props phải đi theo mép sườn, chưa có asset xác/sinh khối độc lập. |
| Z3 · B13 · 20×14 | Quầy đơn ở giữa đồng không có chức năng vận chuyển; cổng thành riêng khó biện minh; **sân trao đổi Dust trên thềm rẽ**, chi phí thấp. | Đường mòn chuyển thành nền giậm/nền lát, hàng tập trung dưới đèn quầy. Sân xe thấp là khoảng nghỉ sau tutorial. | Spawn shared và đường đến quầy còn đúng; authority handshake và giao dịch phải chứng minh trong bản online. |
| Z4 · B14, B16, B18, B23, B30 · 30×20 | Một đại quảng trường làm mờ đời sống; chia thành khu phố độc lập tốn thêm quyền và scene; **giếng chung, thềm nguyện, chợ và ngõ quanh sân hợp đồng**, chi phí trung bình. | Mái vá theo cụm, ván và đá tái dùng. Giếng/hẻm sống dẫn tới cửa hội quán; đèn cổng săn nhìn được từ sân, memorial yên hơn đường bán hàng. | Tất cả anchor dịch vụ và cửa đi được. Cần art mặt nhà, trạng thái memorial và review tên keeper. |
| Z5 · B15 · 12×8 | Một vuông trống làm hội quán thành menu; hai tầng cần cơ chế thêm; **tiền sảnh, sàn họp và hốc lò**, chi phí thấp. | Hình chữ nhật có lý do kiến trúc, chỗ vào lệch. Lò và bàn hỏng phân biệt chiều sâu và vùng tập trung. | `FLAG_FIRE_LIT` đổi frame lò; naming, sign và Chronicle phải kiểm trong luồng campaign. |

Mỗi subzone có ID ổn định dạng `canto1:<zone>_<subzone>` và parent là map chứa nó. `waking_hollow` là không gian chính, `tide_ledge` là góc nhìn không thưởng, `votive_apron` là dấu tích cột đổ, `dust_runoff` dùng đúng shard sẵn có và `living_alley` tạo khoảng thở quanh giếng. Không thêm quest, cửa tải scene hoặc nghĩa vụ ghé. Không gian ngoài biên, vùng nhìn thấy, vệ đường đi được và phòng expedition có vai trò khác nhau.

## Ngữ pháp Expedition

`content/cantos/canto_01/expedition_grammar.json` v2 mô tả chunk ID, ô tọa độ, vai trò, archetype và từng cạnh hợp lệ. Các socket đi theo hướng cardinal, có cặp ngược, không trùng footprint. Ruins giữ một hành lang chính và các nhánh ngắn. Tidecaves có hai đường qua lối ẩm gặp nhau trước boss, thêm ngách cụt ra bờ nước. Review dùng 9 và 10 chunk. Đường chính qua boss rồi objective và extraction. Đuôi nhánh không thành đường vượt khóa. Dữ liệu bố cục giới hạn phần biến thể hiện tại ở phản chiếu Bắc/Nam theo seed. Chuỗi RNG của patrol giữ domain riêng và không lấy dữ liệu từ renderer.

| Region / archetype | Tổ chức và tác dụng | Tình trạng |
| --- | --- | --- |
| Ruins · ngưỡng → cloister → fall line | Nền đá đục, trục trụ đều bị ngắt bởi sập; cho người chơi làm quen nguy cơ trong đường dễ đọc. | Nối bằng v2; tái dùng Ruins Hall, corridor và material fallback. |
| Ruins · crypt/inscription | Hốc nền thấp và tường khắc; nhóm dấu tích vào cạnh công trình. Patrol chỉ ở hốc được chỉ định. | Nhánh geometry; trại, hazard và readable đặt riêng còn cần nối vào campaign. |
| Tidecaves · tunnel → pool → grotto | Khe hẹp uốn qua lạch nước, thềm vòng quanh vũng, vòm khoang tách thành hốc và thềm. Ký hiệu triều dành cho cạnh gần nước, công cụ khai thác ở nơi có thềm đứng. | Ba blockout tile riêng, v2. Tái dùng ba sân combat Phase 6.5. Tide gauge vẫn do combat; dấu triều trên map chưa nối runtime. |
| Both · objective / extraction | Một nhịp lắng sau boss, dấu hiệu chỗ tập trung và lối rút lui. | Giữ vai trò, hành vi và ID cũ. |

Boss vẫn dùng `room-1` và socket tây/đông. `room-0`, `room-2`, `room-3`, `room-4` vẫn là entry, objective, extraction, patrol. IDs đó là bất biến giữa hai phản chiếu v2; cùng ID giữa v1/v2 **không** đồng nghĩa cùng tọa độ. Bản chơi hiện tại mặc định dùng v1. V2 cần bật `-Dlunadust.review.cantoWorld=true` khi chạy JVM review. Ưu tiên tích hợp recovery bằng cặp `generationVersion + seed` ghim khi Embark và giữ bộ sinh v1 cho hợp đồng cũ. Không chuyển recovery hoặc hosted storage trong thay đổi này. Cần chạy CC tiêu chuẩn với hai client, reconnect và same-seed/corpse khi phát hành.

## Bốn thẻ boss

| Boss | Approach / mốc | Trên sân và sau trận | Ràng buộc |
| --- | --- | --- | --- |
| Root-Mother · B19–20 | Giếng xương đón lối qua phiến hẹp, nguồn rễ trùm miệng giếng theo một hướng. | Root bed dễ đọc giữa rễ quấn xác; lá rễ khô có thể phát tín hiệu dầu, lớp Blight tăng khi feed. Sau trận, mở tầm nhìn đáy giếng. | Giữ asset và phase đã duyệt. Tín hiệu môi trường mới và aftermath chưa triển khai. |
| Moonwatch Beast · B21–22 | Lối nhìn lên instrument và moon-dial trước khi thấy thú. | Oculus và xích chung một trục; shutter sáng/tối, nhìn thấy khắc đá sau trận. | Giữ arena có sẵn; không để tối che rank/readable. D-48 review cho các thêm canon. |
| Tide-Eye Matriarch · B24–26 | Dấu triều xếp tầng dẫn tới bờ hồ, đá chắn nước là mốc đứng. | Mức nước đặt dưới lớp hoạt động của nhân vật. Sluice và tide gauge nằm trong hệ thống kỹ năng hiện có. | Giữ 1,25× map / 2× combat. Cần render hai trạng thái nước gắn authority. |
| Tidewarden · B27–31 | Hốc vòm đá, vệt quặng, sắt khai thác và vỏ trôi thay cho dấu hiệu cung điện. | Tâm khung là tim shard; phản chiếu cảm xúc qua tim và vùng nước gần, khoảng trống phía sau dành cho B29. | Không khóa vị trí so với Z0. Cần xác nhận review và nối state aftermath/Chronicle. |

## Ngôn ngữ nghệ thuật và kiểm soát sản xuất

- Khung gameplay 640×360, pixel nguyên, camera ba phần tư. Màu từ `art/palette.json`, tối gần đen, dải lạnh chiếu hướng trên trái. Theo D-43 tối đa 24 màu/cảnh và tối đa 16 màu/world sprite; ánh sáng runtime theo D-53. Tỉ lệ, animation và stage đã duyệt ở P6.5 giữ nguyên.
- Coastal ưu tiên phiến đá hướng ngang, mép vỡ và nước rộng. Ruins cổ dùng khối tường dày và nhịp trụ gãy. Moonwatch có vòm quan trắc và dụng cụ hướng lên. Dấu Empire là khai thác và ghép lại vật liệu. Hang triều dùng vệt cặn ngang, rãnh nước, ký hiệu cảnh báo. Sanctuary dùng mảng công trình vá và gỗ tu sửa, Guild Hall dùng một trục lò rõ.
- Mỗi cảnh có một mốc chính đọc được cùng nhân vật ở cỡ 1×, mảng dẫn mắt có tỷ lệ lớn và chi tiết dồn gần nguồn gốc của nó. Đá, nền lát, gỗ, nước, rễ và Dust có biên vật liệu rõ. Tiền cảnh occlusion gắn với chân vật lớn; lớp nền để yên quanh hướng di chuyển. Không đổ bóng cho Người Tỉnh Dậy.
- Ưu tiên bộ module cạnh thẳng, góc trong/ngoài, vách gãy và bậc có chân đặt cố định. Mốc riêng gồm gờ thức tỉnh, giếng, oculus, quầy Dust, lò và biển guild, sluice, tim shard. Đặt props thành cụm tại mép sập, thềm làm việc, đường nước, hoặc nơi người dân sinh hoạt. Giữ các cửa và đường nhìn trống.
- Asset tin cậy khi có nguồn, kiểm tra palette, kích thước, alpha, nearest, pivot/footprint, seam và camera cùng actor. Art mới của Z0 là `host_image` với hai vật liệu ChatGPT Image (không gọi PixelLab). Bề mặt và biển được crop 640×448, quantize theo palette rồi mask bằng hàng lưới, có mảng vách 6/11/16 px. PNG kết quả có 10 màu. Props và ba sân Tidecaves dùng asset sẵn có từ master và nhánh `codex/p65-remaining-art`.
- Trạng thái review: ảnh Godot đủ tám zone chứng minh hình dáng và đường nhìn ở blockout. Các hình của Sanctuary và Z2 vẫn lộ tile lặp/biên lưới; Z0 còn cần mốc trang bị và phản chiếu. Chưa qua gate Art Direction hoặc accessibility trên nhiều thiết bị.

## Root cause và handoff

- `content/cantos/canto_01/maps/z*.json` định nghĩa kích thước và trigger nhưng phần nền cũ gần như lấp kín khung. `CantoMap._paint` luân phiên bốn ô nền theo tọa độ; tác động lặp của atlas lên ảnh baseline thấy rõ. Khắc phục bằng hành lang/mảng địa hình authored theo Zone, ghi các tiểu khu vào dữ liệu và tách lớp biển/vách ở Z0.
- `CantoExpeditions.legacyLayout` chứa cùng một layout năm ô cho cả bốn boss. `ExplorationRoom._projected_layout` thay các ô cửa theo server. `RuinsArt.map_id` chỉ dùng tranh khi bộ socket trùng. Bản v2 dùng ngữ pháp theo vùng và ba template hang riêng; giữ kiểm tra đối chiếu để art không lấp cửa thật.
- `CantoMap` và `PrologueTriggers` có dữ liệu từ trước. Scene chính vẫn khởi tạo tại boot → Sanctuary local; sự kiện T01–T15 được test như logic dữ liệu. Scene review chạy điều kiện T01–T04, nhặt hình kiếm/giáp và mở cửa Z0 sau khi xem vũng và ra mỏm đá. Từ Z1a đến Z5, các cửa hai chiều dùng để duyệt bố cục. Nó không phát thưởng, không gọi chiến đấu tutorial và không chạy chính sách solo/shared hoặc save.
- `ExpeditionSessions` vẫn sở hữu seed, encounter, tiến trình và wire projection. Bản review không đổi schema client, modifier, AI, boss skill, camera combat, số rank hoặc logic loot. D-39, hoàn chỉnh online #114, hướng B01→B31 và playtime #115 phải kiểm ở build campaign. D-48 và phê duyệt hình ảnh vẫn theo #116.
- Mở `game/project.godot`, chọn `tests/previews/canto_world_review.tscn`, nhấn F6 và dùng WASD/phím mũi tên. Ở Z0, nhấn E tại kiếm và vũng nước rồi tới mỏm nhìn biển để mở cửa đông; đường hợp đồng vẫn chạy bằng local authority. File render nằm trong `art/build/canto-world/`. Các lệnh và trạng thái test xem [báo cáo kiểm thử](CANTO_I_WORLD_QA.md); dàn dựng từng beat xem [bảng B01–B31](CANTO_I_ENVIRONMENT_BEATS.md).

Nguồn ưu tiên [Production Spec](../../CANTO_I_PRODUCTION_SPEC.md), [Decisions](../../OPEN_QUESTIONS_AND_DECISIONS.md), [Lore Bible và errata](../../canon/LORE_BIBLE_CANTO_I.md), [Canto I Plan](../../canon/CANTO_I_PLAN.md), [GDD](../../GAME_DESIGN_DOCUMENT.md), [World and Cantos](../../WORLD_AND_CANTOS.md), [Live Operations](../../LIVE_OPERATIONS.md), [P6.5 handoff](P6_5_CODEX_HANDOFF.md) và [owner review #116](https://github.com/TronkIshere/Luna-Dust/issues/116).
