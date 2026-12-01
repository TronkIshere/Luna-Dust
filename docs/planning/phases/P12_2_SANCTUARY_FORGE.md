# P12.2 — Công thức lò rèn Hội Quán

Bản thiết kế cập nhật ngày 30/11/2026 theo phương án chủ dự án gửi. Phí, sản lượng thành phẩm, độ bền, hiệu ứng trang bị và luật thị trường là giá trị để duyệt và thử cân bằng. Công thức dùng 20 khoáng vật trong [danh mục P12.1](P12_ITEMS_CRAFTING_AND_WEAPONS.md#p121--danh-mục-khoáng-vật-và-luật-chia-co-op) và một khoáng mới, **Nguyệt Lộ Thạch**, đã bổ sung vào P12.1. Tiến độ thiết kế được theo dõi ở [#409](https://github.com/TronkIshere/Luna-Dust/issues/409).

Lò rèn được thiết kế cho một thị trường khoáng giữa người chơi, thanh toán bằng Luna Dust. Người chơi cày khoáng, rèn đồ, đồ mòn dần rồi vỡ, nên nhu cầu khoáng không dừng lại sau khi đã rèn xong. Các món Rare cần khoáng của vùng khác, và thuốc tiêu hao theo lượng chơi, nên người chơi có lý do để mua bán với nhau. Danh sách thay đổi nằm ở [cuối tài liệu](#thay-đổi-so-với-bản-gốc).

**Giai đoạn hiện tại: Solana devnet.** Luna Dust trên devnet chưa có giá trị thật. Mục tiêu của giai đoạn này là đo kinh tế: cung cầu khoáng, chi phí bảo dưỡng, lượng đốt. Luật chống bot chạy ở chế độ ghi nhận, và các yêu cầu pháp lý, kênh phát hành nằm ở [Trước khi lên mainnet](#trước-khi-lên-mainnet).

## Bản tích hợp trong game

Chủ dự án đã duyệt danh mục vũ khí ngày 01/12/2026. Trong bản tích hợp, đi đến thợ rèn ở sân Sanctuary ngoài Hội Quán và bấm E để mở lò. Danh mục có 65 công thức, trong đó 52 công thức thuộc đợt 1. Vũ khí có 20 sprite, gồm 15 vũ khí đợt 1 và 5 vũ khí Rare ở chế độ xem trước cho đợt 2. Giao diện hiển thị tên vũ khí cùng hình thành phẩm và icon nguyên liệu. Vũ khí, giáp và trang sức chế tạo vào kho theo từng ID. Bộ vá và vật tư chế tạo xuất hiện trong túi chuẩn bị, với lựa chọn riêng cho từng tài khoản ở co-op. [PR triển khai #411](https://github.com/TronkIshere/Luna-Dust/pull/411)

Tab Bảo dưỡng hiển thị độ bền, lượt vá, lượt đại tu và chi phí. Người chơi có thể đổi trang bị, vá, đại tu và rã đồ vỡ. Trong dungeon, chọn bộ vá trong túi tại trại nghỉ để chọn món cần vá. Hao mòn dựa trên các hành động đã được máy chủ xác nhận. Tình trạng món đồ đi cùng ID qua kết quả rút và thu hồi.

Chọn Nguyệt Lộ Thạch trong túi để hít lúc thám hiểm. Trong trận, chọn quặng ở danh sách vật phẩm của nhân vật đang hành động để hồi 3 HP và giữ lượt. Mỗi lượt cho phép một lần, kể cả trong co-op. Thuốc lò rèn dùng một hành động và hồi theo lượt của người nhận. Vật tư đi theo túi tài khoản và giữ hoặc mất theo kết quả rút của túi đó.

Hội Quán online có thêm một suất tuyển Priestess miễn phí mỗi tuần trong game, bên cạnh bốn ứng viên thường. Bài thử máy chủ rèn Trượng lễ V05 từ 3 Quặng đồng, 1 Than đá và 19 Vàng qua L02 → K02 → V05. Priestess mang cùng cây trượng với độ bền 30/30 vào Giếng Hài Cốt ở cả solo và co-op. Bài thử trên tuyến mẫu cũng xác nhận đòn Rod Strike được xử lý trong trận co-op.

Chỉ số và hiệu ứng vũ khí mới đang dùng thông số thử. Cần đo ngân sách sức mạnh, chi phí bảo dưỡng, tỷ lệ tử trận và tỷ lệ hoàn tất từ các chuyến chơi thực tế. Chợ Luna Dust nằm ở mốc P12.3.

## Nguyên tắc kinh tế

Năm nguyên tắc này là cơ sở để duyệt mọi con số trong tài liệu. Khi một đề xuất cân bằng mâu thuẫn với nguyên tắc, sửa đề xuất.

1. **Game có lời khi người chơi giao dịch, không phải khi người chơi thua.** Game không tự bán khoáng, trang bị, công thức hay Luna Dust. Nguồn thu đến từ phí giao dịch trên chợ, phí chuyển Luna Dust lên ví, đồ trang trí và tiện ích không làm đổi kết quả trận.
2. **Tiền mua được thời gian, không mua được thứ chỉ có qua chơi.** Mọi thứ bán trên chợ đều tự cày ra được. Mốc mở khóa không bao giờ mua được. Món Rare có trần hiệu quả 125% so với Common. Người không nạp tiền vẫn tự bảo dưỡng được đồ Common bằng Vàng.
3. **Lượng tạo ra không vượt lượng bị dùng hết.** Luna Dust phát ra mỗi ngày gắn với lượng bị đốt. Cung khoáng giao dịch được trên toàn máy chủ giữ ở mức 0,9–1,1 lần cầu.
4. **Cầu ổn định nhất đến từ đồ tiêu hao.** Thuốc, vật tư và việc rèn lại đồ vỡ tạo nhu cầu theo lượng chơi.
5. **Công khai số liệu.** Tỷ lệ mạch, phí, lượng Luna Dust phát ra và bị đốt, nguồn gốc vật phẩm trong Chronicle đều xem được.

| Nguồn thu nên có | Không làm |
|---|---|
| Phí giao dịch trên chợ | Game bán khoáng, trang bị hoặc công thức Rare |
| Phí chuyển Luna Dust lên ví | Bán Luna Dust trực tiếp |
| Đồ trang trí, battle pass không tăng chỉ số | Bán lượt mở khóa mốc boss |
| Tiện ích không đổi kết quả, ví dụ thêm ô kho | Bán thuốc, bộ vá hoặc vật liệu mạnh hơn bản tự chế |

## Phạm vi

| Nhóm | Đợt 1 | Đợt 2 | Tổng |
|---|---:|---:|---:|
| Tinh luyện | 12 | 1 | 13 |
| Linh kiện | 6 | 2 | 8 |
| Sửa chữa | 6 | 0 | 6 |
| Vũ khí | 15 | 5 | 20 |
| Giáp và trang sức | 6 | 2 | 8 |
| Vật tư | 7 | 3 | 10 |
| **Tổng** | **52** | **13** | **65** |

Đợt 1 là mốc của milestone và dùng đủ 21 khoáng vật. Mỗi lớp nhân vật có vũ khí Common, Uncommon và Rare cùng ít nhất một món giáp ngay ở đợt 1. Đợt 2 thêm một vũ khí Rare cho mỗi mốc boss và mỗi lớp nhân vật, sau khi đo mức tiêu thụ nguyên liệu ở đợt 1.

Năm công thức vũ khí đầu cấp lại năm mẫu Common đang có của Canto I. Mỗi vũ khí hoặc món trang bị mới tạo một vật phẩm riêng. Lò rèn xử lý Common, Uncommon và Rare. Epic trở lên thuộc khám phá và phần thưởng.

## Cách dùng lò

1. Người chơi mở lò ở Hội Quán, chọn công thức rồi xem số lượng có trong kho, số còn thiếu, vị trí lấy khoáng, giá tham khảo trên chợ và điều kiện mở. Thành phẩm hiển thị rõ phẩm chất, hiệu ứng, đánh đổi, độ bền gốc, giới hạn đại tu, bộ vá dùng cho món đó và việc có giao dịch được không. Một mã trong cột nguyên liệu chỉ thành phẩm của công thức đó. Ví dụ L01 ×1 nghĩa là một phôi thép.
2. Người chơi chọn số mẻ, tối đa 10 mẻ mỗi lần xác nhận. Mỗi mẻ trừ Vàng và nguyên liệu theo bảng, trả đúng loại và số lượng đã xem. Nguyên liệu trung gian dư vẫn ở kho. Tài khoản game đủ để vào lò và chế tạo.
3. Tab **Bảo dưỡng** liệt kê mọi trang bị trong kho và trên nhân vật, kèm độ bền, số lần vá và đại tu còn lại, vật liệu đại tu và số chuyến chuẩn ước tính trước khi món sứt mẻ. Người chơi vá, đại tu hoặc rã đồ từ đây (xem [Hao mòn và sửa chữa](#hao-mòn-và-sửa-chữa)).
4. Phí lò dùng **Vàng** vì thưởng Vàng trực tiếp theo đường tính thưởng Canto I hiện tại. Một lượt rút sớm sau ít nhất một trận thắng có 48 Vàng trước chi phí tiếp tế. Một lượt thuần khai khoáng có thể mang khoáng về mà hóa đơn thưởng Vàng vẫn bằng 0. Chợ dùng **Luna Dust** (xem [Thị trường và Luna Dust](#thị-trường-và-luna-dust)). [Kinh tế Canto I](../../ECONOMY_AND_ITEMS.md#gold-and-luna-dust-in-online-canto-i)

### Điều kiện mở

| Tên trong bảng | Điều kiện mở trên tài khoản |
|---|---|
| Cơ bản | Dùng được khi mở lò ở sân Sanctuary. |
| Thợ | Rút hợp lệ ít nhất một lần với khoáng trong kho. Rút qua trại nghỉ có thể mở mốc này. |
| Hài Cốt | Hạ Root-Mother, lấy vật chứng và hoàn tất rút Giếng Hài Cốt. |
| Trăng | Hạ Moonwatch Beast, lấy vật chứng và hoàn tất rút Moonwatch Temple. |
| Vỏ Triều | Hạ Tide-Eye Matriarch, lấy vật chứng và hoàn tất rút Riptide Caverns. |
| Neo Sâu | Hạ Tidewarden, lấy vật chứng và hoàn tất rút Tidewarden’s Grotto. |
| Lam | Hạ boss của một trong bốn dungeon, lấy vật chứng và hoàn tất rút ở Khó hoặc Địa ngục. |

Các mốc boss và Lam yêu cầu đã mở mốc Thợ. Tính các mốc theo kết quả chiến dịch đã lưu của từng tài khoản. Trong co-op, điều kiện mở xét theo kết quả rút của mỗi tài khoản. Công thức của đợt 2 xuất hiện khi nhóm công thức được phát hành và tài khoản đáp ứng mốc tương ứng. Điều kiện mở của một công thức cũng là điều kiện để **đại tu** món đó. Mốc mở khóa không mua được và không chuyển được giữa các tài khoản.

## Thị trường và Luna Dust

### Tầng giao dịch của khoáng

| Tầng | Khoáng | Luật giao dịch |
|---|---|---|
| Tầng 1 | Quặng sắt, Quặng đồng, Than đá, Nguyệt Lộ Thạch | Khóa theo tài khoản. Không đăng bán. Quặng Nguyệt Lộ Thạch thô cũng khóa và bay hơi. |
| Tầng 2 | Thiếc, Kẽm, Niken, Mangan, Hàn the, Đá vôi, Muối đá, Thạch anh, Mica, Ngọc hồng lựu, Đá lửa, Đá núi lửa | Đăng bán khi tài khoản đã mở mốc Thợ. |
| Tầng 3 | Bạc Vọng Trăng, Tinh Thạch Lam, Canxit Xương, Đá Vỏ Triều, Đá Neo Sâu | Đăng bán khi tài khoản đã mở ít nhất một mốc boss. Đây là khoáng vùng dùng cho phụ thuộc chéo. |

- Sắt, đồng và than có ở mọi dungeon với sản lượng lớn, nên để khóa. Bot cày chúng không có gì để bán.
- Nguyên liệu trung gian (L01–L12, K01–K08) và trang bị khóa theo tài khoản ở bản này. Rèn đồ vẫn là việc của chính người chơi; chợ chỉ cung cấp nguyên liệu.
- Thành phẩm tiêu hao và Nguyệt Lộ tinh giao dịch được nếu chuỗi nguyên liệu của chúng có ít nhất một khoáng tầng 2 hoặc 3. Danh sách hiện tại: L13 Nguyệt Lộ tinh, S03 Bộ vá hợp kim, S04 Bộ tôi lưỡi niken, S05 Bộ chốt mangan, S06 Bột mài hồng lựu, D01 Hộp mồi lửa, D03 Miếng chêm giáp, D04 Đá mài núi lửa, D05 Bộ nẹp hành quân, D09 Thuốc Nguyệt Lộ, D10 Thuốc cầm máu, D06 Chìa đồng thau, D07 Bấc đèn Mica, D08 Kẹp gắp xương. Bộ vá S01 và S02 chỉ làm từ khoáng tầng 1 nên khóa.

### Luật chợ

| Luật | Mainnet | Devnet | Lý do |
|---|---|---|---|
| Phí giao dịch | 5% giá bán, người bán trả. 2,5% đốt, 2,5% là doanh thu | Bật như mainnet | Cần số đo lượng đốt. Tỷ lệ phí và tỷ lệ đốt chỉnh được từ máy chủ. |
| Tầng giao dịch của khoáng | Như bảng trên | Bật như mainnet | Đây là phần cấu trúc thị trường cần thử. |
| Khóa sau khi đào | Khoáng mới mang về khóa giao dịch 24 giờ thực | 1 giờ | Chặn việc cày rồi bán ngay hàng loạt. Devnet rút ngắn để người thử không phải chờ. |
| Phần giao dịch được mỗi ngày | Chuyến 1–3 trong ngày: 100%. Chuyến 4–6: 50%. Từ chuyến 7: 0% | Chế độ ghi nhận: không chặn, chỉ ghi lượng lẽ ra bị khóa | Phần vượt ngưỡng vẫn dùng được nhưng khóa theo tài khoản. Số liệu devnet cho biết ngưỡng 3/6 chạm bao nhiêu người chơi thật. |
| Giới hạn lệnh | 30 lệnh đăng bán đang mở mỗi tài khoản | Bật như mainnet | Giảm thao túng giá bằng nhiều lệnh nhỏ. |
| Điều kiện đăng bán và mua | Mốc Thợ, thêm một mốc boss với khoáng tầng 3 | Bật như mainnet | Tài khoản mới tạo không nhận được tài sản để rửa sang tài khoản khác. |
| Chuyển Luna Dust lên ví | Theo điều kiện của tài liệu kinh tế | Ví devnet, không giá trị | Chỉ để thử luồng kỹ thuật. |

Tiến độ, khoáng và Luna Dust trên devnet **không chuyển sang mainnet** và được thông báo rõ cho người thử. Nếu người chơi tin rằng tiến độ devnet sẽ được giữ hoặc đổi thưởng, bot sẽ đến ngay từ devnet và làm sai số liệu.

Luna Dust phát ra khi hoàn tất dungeon theo tài liệu kinh tế. P12.2 yêu cầu tài liệu đó có ba điều: tổng phát hành hằng ngày điều chỉnh theo lượng đốt, điều kiện chuyển lên ví được chốt trước khi mở chợ, và giao dịch Luna Dust giữa các tài khoản có lịch sử để kiểm tra gian lận.

### Bảng theo dõi kinh tế

Theo dõi hằng ngày và công khai bản tóm tắt cho người chơi:

- Luna Dust phát ra, Luna Dust bị đốt, và tỷ lệ giữa hai số.
- Lượng đào và lượng tiêu hao theo từng khoáng, tách phần giao dịch được với phần khóa.
- Giá trung vị và khối lượng giao dịch theo từng khoáng.
- Tỷ lệ cung giao dịch được so với cầu cho từng khoáng tầng 2 và 3. Mục tiêu 0,9–1,1. Đòn bẩy chỉnh là mật độ mạch trong dungeon, không phải giá lò.
- Tỷ lệ người chơi hít Nguyệt Lộ Thạch thô so với tinh luyện.

## Nguyệt Lộ Thạch

Tinh thể đọng sương trăng. Đập vỡ thì hơi bên trong thoát nhanh và chỉ hít được một phần. Tinh luyện thì giữ được toàn bộ. Có thể trình bày việc hít như muối ngửi: bóp vỡ rồi ngửi.

### Nguồn và đặc tính

- **Mạch:** 1–3 đơn vị, có ở cả bốn dungeon. Mạch **chỉ lộ ra khi ánh sáng dưới 50**, nên muốn đào phải chấp nhận đi trong tối.
- **Quặng thô khóa theo tài khoản và bay hơi:** quặng chưa tinh luyện mất sau 3 chuyến kể từ chuyến đào được nó. Đếm theo chuyến tài khoản hoàn tất, không theo giờ thực, để người chơi ít thời gian không bị thiệt. Kho hiển thị số chuyến còn lại của từng chồng quặng.
- **Nguyệt Lộ tinh (L13)** bền và giao dịch được. Tinh luyện cần mốc Thợ.
- Trong co-op, mạch Nguyệt Lộ chia theo luật chia co-op của P12.1.

### Hai cách dùng

Combat tính theo lượt, nên hiệu ứng “trong vài giây” được tính thành vài lượt. Nếu thám hiểm diễn ra theo thời gian thực, phần ngoài trận giữ nguyên tinh thần đó.

| | Hít quặng thô | Thuốc Nguyệt Lộ (D09) |
|---|---|---|
| Hiệu quả trong trận | 3 HP ngay lập tức, khoảng 30% | 10 HP: 4 ngay, rồi 3 ở đầu mỗi lượt trong 2 lượt kế của người nhận |
| Hiệu quả ngoài trận | 3 HP ngay | 10 HP ngay |
| Hành động | **Không tốn lượt.** Một lần mỗi lượt cho mỗi nhân vật | Tốn một hành động |
| Dùng ở đâu | Chỉ trong chuyến, lấy từ túi khoáng | Trong và ngoài trận. Phải chuẩn bị trước, chiếm ô vật tư |
| Giá phải trả | Mất một đơn vị khoáng lẽ ra tinh luyện được | Vàng và nguyên liệu phụ |

Hít thô có chỗ đứng riêng là không tốn lượt, dùng để cứu người ngay. Thuốc chế hiệu quả gấp ba nhưng tốn hành động và phải chuẩn bị trước. Mỗi lần hít trong lúc nguy cấp tiêu hủy một đơn vị khoáng tại chỗ. Thuốc mang theo bị mất cùng nhân vật tử trận nếu không thu hồi được.

D09 cần Muối đá của vùng triều, D10 cần Canxit Xương của Giếng Hài Cốt, nên thuốc tạo nhu cầu chéo giữa các vùng. Công thức nằm ở bảng [Tinh luyện](#tinh-luyện) và [Vật tư](#vật-tư).

## Hao mòn và sửa chữa

### Nguyên tắc

- Mọi vũ khí, giáp và trang sức có mẫu trong lò đều có độ bền, kể cả năm vũ khí Common khởi đầu.
- Hao mòn được sửa bằng **bộ vá** (S01–S05) theo họ vật liệu của món, và bằng **đại tu** tại lò. Đại tu Rare tiêu hao 2 đơn vị khoáng vùng của món.
- Món về 0 độ bền thì **sứt mẻ**: yếu đi rõ rệt nhưng chưa mất.
- Đồ Uncommon và Rare có **giới hạn đại tu**. Khi đã dùng hết lượt đại tu, món sứt mẻ lần tiếp theo sẽ **vỡ** và phải rèn lại. Đồ Common không vỡ, để người chơi mới không mất vũ khí khởi đầu. Tài khoản mới nhận sẵn 2 Bộ vá thép (S01) và 2 Bộ vá đồng (S02).
- Mỗi khoáng có ít nhất một đường tiêu hao định kỳ ở đợt 1. Bảng đối chiếu nằm ở [Nhu cầu định kỳ theo khoáng](#nhu-cầu-định-kỳ-theo-khoáng).

### Độ bền và nhịp sửa

| Loại | Phẩm chất | Độ bền gốc | Hao mòn mỗi chuyến chuẩn | Mỗi lần vá | Vá tối đa giữa hai lần đại tu | Chuyến chuẩn mỗi chu kỳ |
|---|---|---:|---:|---:|---:|---:|
| Vũ khí | Common | 30 | 12 | +15 | 3 | 6,2 |
| Vũ khí | Uncommon | 36 | 12 | +15 | 4 | 8 |
| Vũ khí | Rare | 42 | 12 | +15 | 5 | 9,8 |
| Giáp | Uncommon | 36 | 10 | +15 | 4 | 9,6 |
| Giáp | Rare | 42 | 10 | +15 | 5 | 11,7 |
| Trang sức | Uncommon | 10 | 1 | +4 | 3 | 22 |
| Trang sức | Rare | 12 | 1 | +4 | 3 | 24 |

Hao mòn tính theo sự kiện:

- **Vũ khí:** −2 mỗi trận mà người cầm dùng ít nhất một kỹ năng của vũ khí, kể cả kỹ năng hồi phục và hỗ trợ. Trận boss −4.
- **Giáp:** −2 mỗi trận mà người mặc trúng ít nhất một đòn vật lý. Trận boss −4.
- **Trang sức:** −1 mỗi chuyến kết thúc khi đang đeo, dù rút hay tử trận.
- **Chuyến chuẩn** để tính bảng: 5 trận, trong đó 1 trận boss. Vũ khí mất 12, giáp mất 10 (trúng đòn ở 3 trên 4 trận thường và ở trận boss), trang sức mất 1. Hai giả định này cần thay bằng số trận và tỷ lệ trúng đòn đo được ở Canto I.
- Ở Hội Quán, trang bị không hao mòn. Món được thu hồi hợp lệ từ nhân vật tử trận về kho với độ bền hiện tại trừ 25%, làm tròn lên, không thấp hơn 0.

### Sứt mẻ, vỡ và rã đồ

| Trạng thái | Khi nào | Hệ quả |
|---|---|---|
| Sứt mẻ: vũ khí | Độ bền bằng 0 | Sát thương −30%. Mất hiệu ứng Uncommon hoặc Rare. Kỹ năng vẫn dùng được. |
| Sứt mẻ: giáp | Độ bền bằng 0 | Mất cả lợi thế lẫn đánh đổi, như không mặc giáp. |
| Sứt mẻ: trang sức | Độ bền bằng 0 | Tắt toàn bộ hiệu ứng. |
| Vỡ | Món Uncommon hoặc Rare đã dùng hết lượt đại tu và sứt mẻ thêm lần nữa | Món thành phế phẩm, không trang bị được. Chronicle giữ ID và lịch sử. |
| Rã đồ | Người chơi rã phế phẩm tại lò, miễn phí | Trả 1 đơn vị khoáng hiếm nhất của công thức. Rare của mốc boss trả khoáng vùng của chính nó. |

Một món Rare sứt mẻ yếu hơn một món Common còn nguyên. Thanh độ bền chuyển vàng ở 30% và đỏ ở 0. Món còn 0 lượt đại tu có viền cảnh báo. Màn chuẩn bị chuyến đi hiển thị độ bền dự kiến sau một chuyến chuẩn và cảnh báo món có thể sứt mẻ hoặc vỡ giữa chuyến.

### Vá và đại tu

- **Vá:** dùng một bộ vá đúng họ cho một món, cộng độ bền theo bảng, không vượt độ bền gốc, và trừ một lượt vá còn lại. Vá được ở Hội Quán, không tốn Vàng ngoài giá bộ vá, và ở trại nghỉ trong chuyến, tối đa một lần cho mỗi món mỗi lần nghỉ. Bộ vá mang theo chiếm ô vật tư như các vật tư khác. Hết lượt vá thì món chỉ hồi được bằng đại tu.
- **Đại tu:** chỉ làm tại lò. Trừ vật liệu và Vàng đại tu, đưa độ bền về mức gốc, trả đủ lượt vá và trừ một lượt đại tu. Đại tu yêu cầu điều kiện mở của công thức món đó. Chronicle ghi người đại tu và số lần đại tu của vật phẩm.
- **Bột mài hồng lựu (S06)** không vá được món nào. Nó là phụ liệu đại tu cho lưỡi Uncommon và Rare.

| Họ | Bộ vá | Món dùng họ này |
|---|---|---|
| Thép | S01 Bộ vá thép | T01, V01, V02, V03, V08, V14 |
| Đồng | S02 Bộ vá đồng | T02, T07, V04, V05, V12, V16, V18 |
| Hợp kim | S03 Bộ vá hợp kim | T03, T04, T05, T06, V09, V10, V15, V20 |
| Lưỡi niken | S04 Bộ tôi lưỡi niken | T08, V07, V11, V13 |
| Va đập | S05 Bộ chốt mangan | V06, V17, V19 |

### Bảo dưỡng từng món

“Chuyến mỗi chu kỳ” là số chuyến chuẩn giữa hai lần đại tu khi người chơi vá đủ lượt. “Tuổi thọ” là số chuyến chuẩn từ lúc rèn tới lúc vỡ. “Vàng mỗi chuyến” gồm Vàng của bộ vá, Vàng đại tu, và Vàng rèn lại chia đều cho tuổi thọ. Giá Vàng của bộ vá đã gồm phí tinh luyện các nguyên liệu trung gian của nó.

| Mã | Món | Phẩm chất | Bộ vá | Độ bền gốc | Vá tối đa | Vật liệu đại tu | Vàng đại tu | Chuyến mỗi chu kỳ | Đại tu tối đa | Tuổi thọ (chuyến) | Rã trả | Vàng mỗi chuyến |
|---|---|---|---|---:|---:|---|---:|---:|---:|---:|---|---:|
| V01 | Trường kiếm Knight | Common | S01 (Thép) | 30 | 3 | S01 ×2 | 2 | 6,2 | Không giới hạn | — | — | 1,5 |
| V02 | Song dao Rogue | Common | S01 (Thép) | 30 | 3 | S01 ×2 | 2 | 6,2 | Không giới hạn | — | — | 1,5 |
| V03 | Cưa xương Barber Surgeon | Common | S01 (Thép) | 30 | 3 | S01 ×2 | 2 | 6,2 | Không giới hạn | — | — | 1,5 |
| V04 | Thấu kính Dustreader | Common | S02 (Đồng) | 30 | 3 | S02 ×2 | 2 | 6,2 | Không giới hạn | — | — | 1,5 |
| V05 | Trượng lễ Priestess | Common | S02 (Đồng) | 30 | 3 | S02 ×2 | 2 | 6,2 | Không giới hạn | — | — | 1,5 |
| V09 | Giáo ngắn Đồng Thiếc | Uncommon | S03 (Hợp kim) | 36 | 4 | S03 ×2 + S06 ×1 | 2 | 8 | 4 | 40 | Thiếc ×1 | 3,1 |
| V10 | Trượng Hộ Quang | Uncommon | S03 (Hợp kim) | 36 | 4 | S03 ×2 + Mica ×1 | 2 | 8 | 4 | 40 | Kẽm ×1 | 3,1 |
| V13 | Song dao thép niken | Uncommon | S04 (Lưỡi niken) | 36 | 4 | S04 ×2 + S06 ×1 | 2 | 8 | 4 | 40 | Niken ×1 | 3,1 |
| V14 | Dao mổ tôi muối | Uncommon | S01 (Thép) | 36 | 4 | S01 ×2 + S06 ×1 | 2 | 8 | 4 | 40 | Đá vôi ×1 | 2,1 |
| V15 | Thấu kính thạch anh | Uncommon | S03 (Hợp kim) | 36 | 4 | S03 ×2 + Thạch anh ×1 | 2 | 8 | 4 | 40 | Thạch anh ×1 | 3 |
| V06 | Búa Neo Sâu | Rare | S05 (Va đập) | 42 | 5 | S05 ×2 + Đá Neo Sâu ×2 | 3 | 9,8 | 3 | 39 | Đá Neo Sâu ×1 | 3,4 |
| V07 | Đoản kiếm Vọng Trăng | Rare | S04 (Lưỡi niken) | 42 | 5 | S04 ×2 + Bạc Vọng Trăng ×2 + S06 ×1 | 3 | 9,8 | 3 | 39 | Bạc Vọng Trăng ×1 | 3,4 |
| V08 | Cưa Canxit | Rare | S01 (Thép) | 42 | 5 | S01 ×2 + Canxit Xương ×2 + S06 ×1 | 3 | 9,8 | 3 | 39 | Canxit Xương ×1 | 2,6 |
| V12 | Trượng Lõi Lam | Rare | S02 (Đồng) | 42 | 5 | S02 ×2 + Tinh Thạch Lam ×2 | 3 | 9,8 | 3 | 39 | Tinh Thạch Lam ×1 | 3,1 |
| V16 | Trượng Vỏ Triều | Rare | S02 (Đồng) | 42 | 5 | S02 ×2 + Đá Vỏ Triều ×2 | 3 | 9,8 | 3 | 39 | Đá Vỏ Triều ×1 | 2,5 |
| T01 | Giáp tấm Hội Quán | Uncommon | S01 (Thép) | 36 | 4 | S01 ×2 + L07 ×1 | 2 | 9,6 | 4 | 48 | Kẽm ×1 | 1,8 |
| T05 | Giáp vảy đồng | Uncommon | S03 (Hợp kim) | 36 | 4 | S03 ×2 + Mica ×1 | 2 | 9,6 | 4 | 48 | Thiếc ×1 | 2,4 |
| T06 | Giáp phiến Mica | Uncommon | S03 (Hợp kim) | 36 | 4 | S03 ×2 + Mica ×1 | 2 | 9,6 | 4 | 48 | Thiếc ×1 | 2,5 |
| T03 | Giáp Vỏ Triều | Rare | S03 (Hợp kim) | 42 | 5 | S03 ×2 + Đá Vỏ Triều ×2 | 3 | 11,7 | 3 | 47 | Đá Vỏ Triều ×1 | 2,6 |
| T02 | Nhẫn Hồng Lựu | Uncommon | S02 (Đồng) | 10 | 3 | S02 ×1 + Ngọc hồng lựu ×1 | 2 | 22 | 4 | 110 | Ngọc hồng lựu ×1 | 0,5 |
| T04 | Mặt Dây Lam | Rare | S03 (Hợp kim) | 12 | 3 | S03 ×1 + Tinh Thạch Lam ×2 | 3 | 24 | 3 | 96 | Tinh Thạch Lam ×1 | 1,1 |
| V11 | Móc Vỏ Triều | Rare | S04 (Lưỡi niken) | 42 | 5 | S04 ×2 + Đá Vỏ Triều ×2 | 3 | 9,8 | 3 | 39 | Đá Vỏ Triều ×1 | 3,6 |
| V17 | Chùy Canxit | Rare | S05 (Va đập) | 42 | 5 | S05 ×2 + Canxit Xương ×2 | 3 | 9,8 | 3 | 39 | Canxit Xương ×1 | 3,6 |
| V18 | Thấu kính Vọng Trăng | Rare | S02 (Đồng) | 42 | 5 | S02 ×2 + Bạc Vọng Trăng ×2 + Thạch anh ×1 | 3 | 9,8 | 3 | 39 | Bạc Vọng Trăng ×1 | 2,8 |
| V19 | Phi trùy Neo Sâu | Rare | S05 (Va đập) | 42 | 5 | S05 ×2 + Đá Neo Sâu ×2 | 3 | 9,8 | 3 | 39 | Đá Neo Sâu ×1 | 3,5 |
| V20 | Trượng Lam Hộ Lễ | Rare | S03 (Hợp kim) | 42 | 5 | S03 ×2 + Tinh Thạch Lam ×2 | 3 | 9,8 | 3 | 39 | Tinh Thạch Lam ×1 | 3,9 |
| T07 | Bùa Vọng Trăng | Rare | S02 (Đồng) | 12 | 3 | S02 ×1 + Bạc Vọng Trăng ×2 | 3 | 24 | 3 | 96 | Bạc Vọng Trăng ×1 | 0,8 |
| T08 | Nẹp Rễ Xương | Rare | S04 (Lưỡi niken) | 12 | 3 | S04 ×1 + Canxit Xương ×2 | 3 | 24 | 3 | 96 | Canxit Xương ×1 | 0,9 |

Trong co-op, độ bền tính trên vật phẩm của từng tài khoản. Bộ vá giao dịch được thì mua bán trên chợ như vật tư; bộ vá khóa chỉ dùng cho đồ của chính tài khoản.

## Tinh luyện

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Công dụng |
|---|---:|---|---|---|---:|---|
| L01 | 1 | Quặng sắt ×3 + Than đá ×1 | Phôi thép ×2 | Cơ bản | 4 | Nền cho lưỡi vũ khí, giáp tấm, bộ vá thép. |
| L02 | 1 | Quặng đồng ×3 + Than đá ×1 | Thỏi đồng ×2 | Cơ bản | 4 | Nền cho ngàm trượng, thấu kính, trang sức, bộ vá đồng. |
| L03 | 1 | Quặng đồng ×2 + Thiếc ×1 + Than đá ×1 | Phôi đồng thiếc ×2 | Thợ | 5 | Cán giáo, giáp vảy, miếng chêm, bộ vá hợp kim. |
| L04 | 1 | Quặng đồng ×2 + Kẽm ×1 + Than đá ×1 | Phôi đồng thau ×2 | Thợ | 5 | Khóa giáp, khớp, vành trang sức, chìa, bộ vá hợp kim. |
| L05 | 1 | L01 ×1 + Niken ×1 + Than đá ×1 | Phôi thép niken ×2 | Thợ | 7 | Lưỡi nhẹ, móc đàn hồi, bộ tôi lưỡi niken. |
| L06 | 1 | L01 ×1 + Mangan ×1 + Than đá ×1 | Phôi thép mangan ×2 | Thợ | 7 | Đầu búa, chốt chịu va đập, bộ chốt mangan. |
| L07 | 1 | Hàn the ×1 + Đá vôi ×1 | Trợ dung hàn ×2 | Thợ | 3 | Mối ghép chịu lực, rãnh dẫn bạc, mọi bộ vá có mối hàn. |
| L08 | 1 | Muối đá ×1 + Đá vôi ×1 | Muối tôi ×2 | Thợ | 3 | Tôi lưỡi mảnh, bộ tôi lưỡi, bộ nẹp hành quân. |
| L09 | 1 | Bạc Vọng Trăng ×1 + Quặng đồng ×1 | Dây bạc vọng ×1 | Trăng | 8 | Cạnh dẫn bạc, rãnh dẫn trên bùa, vật liệu đại tu đồ Trăng. |
| L10 | 1 | Tinh Thạch Lam ×1 + Thạch anh ×1 | Phiến lam tinh luyện ×1 | Lam | 10 | Lõi dẫn trượng Rare và mặt dây, vật liệu đại tu đồ Lam. |
| L11 | 2 | Canxit Xương ×1 + Đá vôi ×1 | Chất đệm Canxit ×1 | Hài Cốt | 8 | Nẹp gia cố, chùy Canxit, dụng cụ thu hồi. |
| L13 | 1 | Nguyệt Lộ Thạch ×2 + Thạch anh ×1 | Nguyệt Lộ tinh ×1 | Thợ | 3 | Giữ hơi sương trăng không bay hơi. Bền và giao dịch được. Nền cho thuốc. |
| L12 | 1 | Đá Vỏ Triều ×1 + Quặng đồng ×1 | Phiến Vỏ Triều ×1 | Vỏ Triều | 8 | Tấm mỏng chống ẩm cho trượng và khớp vũ khí. |

## Linh kiện

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Công dụng |
|---|---:|---|---|---|---:|---|
| K01 | 1 | L01 ×1 | Cụm lưỡi thép ×1 | Cơ bản | 3 | Lắp vào kiếm, song dao, cưa, dao mổ, giáo. |
| K02 | 1 | L02 ×1 | Ngàm dẫn đồng ×1 | Cơ bản | 3 | Lắp thấu kính và trượng. |
| K03 | 1 | L06 ×1 + Đá Neo Sâu ×1 | Đối trọng Neo Sâu ×1 | Neo Sâu | 8 | Dồn trọng lượng ra đầu búa và phi trùy. |
| K04 | 1 | L01 ×1 + Canxit Xương ×1 | Lót Canxit ×1 | Hài Cốt | 8 | Gia cố tay cầm cưa xương và chùy. |
| K05 | 1 | L10 ×1 + L02 ×1 | Lõi lam ×1 | Lam | 10 | Lắp trượng dẫn và mặt dây Rare. |
| K06 | 2 | L04 ×1 + L12 ×1 | Khớp giảm ẩm ×1 | Vỏ Triều | 7 | Giữ ổn định cơ cấu móc ở vùng nước. |
| K07 | 2 | L09 ×1 + L07 ×1 | Rãnh dẫn Bạc Vọng ×1 | Trăng | 8 | Dẫn lực từ ngàm đồng sang bùa và thấu kính. |
| K08 | 1 | Mica ×1 + Đá vôi ×1 | Phiến cách nhiệt ×1 | Thợ | 4 | Tấm che, lớp lót trượng, giáp phiến, bấc đèn. |

## Sửa chữa

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Công dụng |
|---|---:|---|---|---|---:|---|
| S01 | 1 | L01 ×1 + Than đá ×1 | Bộ vá thép ×2 | Cơ bản | 1 | Vá đồ họ Thép. |
| S02 | 1 | L02 ×1 + Than đá ×1 | Bộ vá đồng ×2 | Cơ bản | 1 | Vá đồ họ Đồng. |
| S03 | 1 | L03 ×1 + L04 ×1 + L07 ×1 | Bộ vá hợp kim ×3 | Thợ | 2 | Vá đồ họ Hợp kim. |
| S04 | 1 | L05 ×1 + L08 ×1 | Bộ tôi lưỡi niken ×3 | Thợ | 2 | Vá đồ họ Lưỡi niken. |
| S05 | 1 | L06 ×1 + L07 ×1 | Bộ chốt mangan ×3 | Thợ | 2 | Vá đồ họ Va đập. |
| S06 | 1 | Ngọc hồng lựu ×1 + Đá núi lửa ×1 | Bột mài hồng lựu ×3 | Thợ | 1 | Phụ liệu đại tu cho lưỡi Uncommon và Rare. |

Bộ vá Common (S01, S02) mở ở mốc Cơ bản để người chơi mới giữ được vũ khí khởi đầu mà không cần mở mốc Thợ hay mua gì trên chợ.

## Vũ khí

V01–V05 dùng chỉ số và bộ kỹ năng của năm mẫu Common đang có. Theo thứ tự, chúng tạo các mẫu `canto1:knight_longsword`, `canto1:rogue_paired_knives`, `canto1:barber_bone_saw`, `canto1:dustreader_dust_lens` và `canto1:priestess_holy_rod`. V04 và V05 dùng chung nguyên liệu như ở bản gốc. Mỗi vũ khí Rare của mốc boss cần một khoáng boss của vùng khác (xem [Phụ thuộc chéo giữa các vùng](#phụ-thuộc-chéo-giữa-các-vùng)). Với vũ khí mới, cột cuối ghi vai trò và đánh đổi đề xuất. Chỉ số, hoạt ảnh, hàng đứng và tương thích kỹ năng chi tiết được duyệt ở phần thiết kế vũ khí, trong khung [ngân sách sức mạnh](#ngân-sách-sức-mạnh).

| Mã | Đợt | Lớp | Phẩm chất | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Vai trò và đánh đổi |
|---|---:|---|---|---|---|---|---:|---|
| V01 | 1 | Knight | Common | K01 ×1 + L01 ×1 | Trường kiếm Knight | Cơ bản | 12 | Mẫu tuyến trước cân bằng hiện có (`canto1:knight_longsword`). |
| V02 | 1 | Rogue | Common | K01 ×2 | Song dao Rogue | Cơ bản | 12 | Mẫu chí mạng hiện có (`canto1:rogue_paired_knives`). |
| V03 | 1 | Barber Surgeon | Common | K01 ×1 + L02 ×1 | Cưa xương Barber Surgeon | Cơ bản | 12 | Mẫu chảy máu và hỗ trợ hiện có (`canto1:barber_bone_saw`). |
| V04 | 1 | Dustreader | Common | K02 ×1 + L02 ×1 | Thấu kính Dustreader | Cơ bản | 12 | Mẫu dẫn phép hiện có (`canto1:dustreader_dust_lens`). |
| V05 | 1 | Priestess | Common | K02 ×1 + L02 ×1 | Trượng lễ Priestess | Cơ bản | 12 | Mẫu hỗ trợ và hồi phục hiện có (`canto1:priestess_holy_rod`). |
| V09 | 1 | Knight | Uncommon | K01 ×1 + L03 ×1 + L08 ×1 | Giáo ngắn Đồng Thiếc | Thợ | 20 | Tầm chạm mục tiêu xa hơn ở đòn đâm tương thích. Dồn lực vào tuyến đầu đối thủ thấp hơn búa. |
| V10 | 1 | Priestess | Uncommon | K02 ×1 + L04 ×1 + K08 ×1 | Trượng Hộ Quang | Thợ | 18 | Chuyên bảo vệ trong những lượt đầu. Đánh đổi lượng hồi phục tức thì. |
| V13 | 1 | Rogue | Uncommon | L05 ×2 + L08 ×1 | Song dao thép niken | Thợ | 20 | Tỷ lệ chí mạng cao hơn trên đòn tương thích. Sát thương cơ bản thấp hơn song dao Common. |
| V14 | 1 | Barber Surgeon | Uncommon | K01 ×1 + L08 ×1 + L07 ×1 | Dao mổ tôi muối | Thợ | 18 | Chảy máu kéo dài thêm một lượt trên đòn tương thích. Hồi phục từ kỹ năng hỗ trợ thấp hơn cưa. |
| V15 | 1 | Dustreader | Uncommon | K02 ×1 + Thạch anh ×2 + L04 ×1 | Thấu kính thạch anh | Thợ | 18 | Độ chính xác phép cao hơn. Ra tay chậm hơn mẫu Common. |
| V06 | 1 | Knight | Rare | K03 ×1 + L06 ×1 + Canxit Xương ×1 | Búa Neo Sâu | Neo Sâu | 30 | Tăng cơ hội đẩy trên kỹ năng đẩy tương thích. Đánh đổi thứ tự ra tay và hệ số chí mạng. |
| V07 | 1 | Rogue | Rare | L05 ×1 + L09 ×1 + L08 ×1 + Đá Vỏ Triều ×1 | Đoản kiếm Vọng Trăng | Trăng | 30 | Đánh chắc từ hàng giữa. Dồn sát thương chí mạng thấp hơn song dao. |
| V08 | 1 | Barber Surgeon | Rare | K04 ×1 + K01 ×1 + Bạc Vọng Trăng ×1 | Cưa Canxit | Hài Cốt | 30 | Tập trung áp lực chảy máu trên đòn tương thích. Sát thương đánh trực tiếp thấp hơn mẫu Common. |
| V12 | 1 | Dustreader | Rare | K05 ×1 + K08 ×1 + K02 ×1 | Trượng Lõi Lam | Lam | 34 | Hỗ trợ kiểm soát trạng thái. Đánh đổi sát thương trực tiếp. |
| V16 | 1 | Priestess | Rare | K02 ×1 + L12 ×1 + L07 ×1 + Đá Neo Sâu ×1 | Trượng Vỏ Triều | Vỏ Triều | 30 | Chống dịch chuyển cho đồng đội trên kỹ năng hỗ trợ tương thích. Hồi phục tức thì thấp hơn mẫu Common. |
| V11 | 2 | Barber Surgeon | Rare | K06 ×1 + L05 ×1 + L07 ×1 + Đá Neo Sâu ×1 | Móc Vỏ Triều | Vỏ Triều | 30 | Hỗ trợ kéo lệch đội hình trên đòn tương thích. Chảy máu yếu hơn cưa. |
| V17 | 2 | Knight | Rare | L06 ×1 + K04 ×1 + L11 ×1 + Bạc Vọng Trăng ×1 | Chùy Canxit | Hài Cốt | 30 | Bảo vệ đồng đội đứng sau tốt hơn trên kỹ năng tương thích. Đánh đổi sát thương chí mạng. |
| V18 | 2 | Dustreader | Rare | K07 ×1 + Thạch anh ×2 + K02 ×1 + Đá Vỏ Triều ×1 | Thấu kính Vọng Trăng | Trăng | 32 | Ổn định đòn phép đầu khi ánh sáng thấp. Yếu hơn mẫu Common khi ánh sáng cao. |
| V19 | 2 | Rogue | Rare | K03 ×1 + L05 ×1 + L08 ×1 + Canxit Xương ×1 | Phi trùy Neo Sâu | Neo Sâu | 30 | Kéo lệch đội hình đối thủ từ hàng giữa trên đòn tương thích. Sát thương chí mạng thấp hơn song dao. |
| V20 | 2 | Priestess | Rare | K05 ×1 + K08 ×1 + L03 ×1 | Trượng Lam Hộ Lễ | Lam | 34 | Giảm stress nhỏ kèm hồi phục trên kỹ năng tương thích. Đánh đổi thứ tự ra tay. |

## Giáp và trang sức

| Mã | Đợt | Lớp | Phẩm chất | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Vai trò và đánh đổi |
|---|---:|---|---|---|---|---|---:|---|
| T01 | 1 | Knight | Uncommon | L01 ×1 + L04 ×1 | Giáp tấm Hội Quán | Thợ | 18 | Chịu đòn vật lý ổn định hơn, ra tay chậm hơn. |
| T05 | 1 | Rogue, Barber Surgeon | Uncommon | L03 ×1 + Mica ×1 + L08 ×1 | Giáp vảy đồng | Thợ | 18 | Giáp nhẹ dễ đổi vị trí, chống đòn trực diện kém hơn đồ nặng. |
| T06 | 1 | Dustreader, Priestess | Uncommon | K08 ×1 + L03 ×1 + L02 ×1 | Giáp phiến Mica | Thợ | 16 | Kháng trạng thái, giảm sát thương vật lý thấp. |
| T03 | 1 | Knight, Barber Surgeon | Rare | Đá Vỏ Triều ×1 + L04 ×1 + L01 ×1 + Đá Neo Sâu ×1 | Giáp Vỏ Triều | Vỏ Triều | 28 | Chống dịch chuyển tốt hơn. Chịu đòn vật lý thuần kém hơn giáp tấm. |
| T02 | 1 | Tuyến trước | Uncommon | Ngọc hồng lựu ×1 + L02 ×1 | Nhẫn Hồng Lựu | Thợ | 14 | Trang sức tuyến trước, đổi một phần né tránh lấy kháng xô lệch. |
| T04 | 1 | Mọi lớp | Rare | K05 ×1 + L04 ×1 | Mặt Dây Lam | Lam | 26 | Giảm nguy cơ dính trạng thái ở đầu trận, đánh đổi tốc độ khởi đầu. |
| T07 | 2 | Mọi lớp | Rare | K07 ×1 + L02 ×1 + Đá Vỏ Triều ×1 | Bùa Vọng Trăng | Trăng | 24 | Ổn định đòn đầu ở ánh sáng thấp. Đánh đổi chí mạng sau lượt đầu. |
| T08 | 2 | Mọi lớp | Rare | L11 ×1 + L05 ×1 + Bạc Vọng Trăng ×1 | Nẹp Rễ Xương | Hài Cốt | 24 | Chịu chảy máu tốt hơn. Giảm hiệu quả hồi phục nhận được. |

Cùng một hiệu ứng trang sức chỉ tính một lần trên một nhân vật. Tín hiệu đội hình và điều kiện ánh sáng phải hiện trước lúc xác nhận. Giá trị Rare ưu tiên vai trò chuyên biệt và giữ giới hạn hiệu ứng của boss.

## Vật tư

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Công dụng |
|---|---:|---|---|---|---:|---|
| D01 | 1 | Đá lửa ×1 + Than đá ×1 | Hộp mồi lửa ×2 | Cơ bản | 3 | Một hộp hồi 12 ánh sáng lúc thám hiểm. |
| D02 | 1 | L01 ×1 + L02 ×1 | Dụng cụ ×2 | Thợ | 5 | Cấp đúng vật tư Dụng cụ cho các tương tác chấp nhận nó. |
| D03 | 1 | L03 ×1 + L07 ×1 | Miếng chêm giáp ×2 | Thợ | 5 | Dùng khi chuẩn bị cho một nhân vật. Giảm tối đa 2 sát thương ở đòn vật lý đầu tiên trúng người đó trong chuyến đi. |
| D04 | 1 | Đá núi lửa ×1 + Muối đá ×1 | Đá mài núi lửa ×2 | Thợ | 5 | Dùng khi chuẩn bị. Đòn vật lý trúng đầu tiên của người dùng trong chuyến đi gây thêm 1 sát thương. |
| D05 | 1 | Mica ×1 + L08 ×1 | Bộ nẹp hành quân ×2 | Thợ | 5 | Một bộ hồi 3 HP cho người còn sống ngoài chiến đấu. Mỗi nhân vật dùng tối đa một lần mỗi chuyến. |
| D09 | 1 | L13 ×1 + Muối đá ×1 | Thuốc Nguyệt Lộ ×2 | Thợ | 2 | Tốn một hành động. Hồi 10 HP: 4 ngay, rồi 3 ở đầu mỗi lượt trong 2 lượt kế của người nhận. |
| D10 | 1 | L13 ×1 + Canxit Xương ×1 | Thuốc cầm máu ×2 | Hài Cốt | 4 | Tốn một hành động. Giải chảy máu và hồi 4 HP chia đều trong 2 lượt kế của người nhận. |
| D06 | 2 | L04 ×1 + L07 ×1 | Chìa đồng thau ×2 | Thợ | 6 | Cấp đúng vật tư Chìa khóa cho các tương tác chấp nhận nó. |
| D07 | 2 | K08 ×1 + Đá lửa ×1 | Bấc đèn Mica ×2 | Thợ | 6 | Một bấc hồi 20 ánh sáng lúc thám hiểm. |
| D08 | 2 | L11 ×1 + L04 ×1 | Kẹp gắp xương ×1 | Hài Cốt | 8 | Giảm 2 stress khi thực hiện một lần thu hồi trang bị hợp lệ, tới mức sàn 0. |

Các hiệu ứng chuẩn bị có một lần kích hoạt mỗi nhân vật và cùng loại chỉ có một hiệu lực. Mồi lửa và bấc áp dụng lên ánh sáng, giới hạn 100. Các trạm yêu cầu đúng Dầu đèn tiếp tục kiểm tra vật tư Dầu đèn. Miếng chêm giáp là vật tư chuẩn bị cho chuyến đi, không phải bộ vá. Mỗi nhân vật dùng tối đa một thuốc (D09 hoặc D10) mỗi lượt.

## Phủ lớp nhân vật

| Lớp | Vũ khí Common | Vũ khí Uncommon | Vũ khí Rare đợt 1 | Vũ khí Rare đợt 2 | Giáp đợt 1 | Giáp đợt 2 |
|---|---|---|---|---|---|---|
| Knight | V01 | V09 | V06 | V17 | T01, T03 | — |
| Rogue | V02 | V13 | V07 | V19 | T05 | — |
| Barber Surgeon | V03 | V14 | V08 | V11 | T05, T03 | — |
| Dustreader | V04 | V15 | V12 | V18 | T06 | — |
| Priestess | V05 | V10 | V16 | V20 | T06 | — |

Nhẫn Hồng Lựu (T02) dành cho tuyến trước và không có trong bảng. Mặt Dây Lam (T04), Bùa Vọng Trăng (T07) và Nẹp Rễ Xương (T08) dùng cho mọi lớp. Ở đợt 1, mỗi lớp có đủ ba phẩm chất vũ khí và ít nhất một món giáp. Đợt 2 cho mỗi lớp lựa chọn Rare thứ hai.

## Ngân sách sức mạnh

Đây là khung để duyệt chỉ số trong phần thiết kế vũ khí. Hiệu quả vai trò đo bằng kịch bản đấu chuẩn của cùng lớp, so với mẫu Common là 100%.

| Phẩm chất | Lợi thế | Nhược điểm | Hiệu quả vai trò mục tiêu |
|---|---|---|---|
| Common | Mẫu gốc. | Mẫu gốc. | 100% |
| Uncommon | Một lợi thế, +10–15% trên chỉ số vai trò. | Một nhược điểm, −5–10%. | 105–110% |
| Rare | Một hiệu ứng chuyên biệt có điều kiện. | Một nhược điểm rõ, −10–15%. | ≤ 125% khi đạt điều kiện, ≤ 105% khi không đạt |

Nếu đo được một món Rare vượt 125% trong điều kiện của nó, giảm hiệu ứng trước khi tăng giá. Giá Vàng và khoáng không dùng để bù cho món mạnh quá mức. Trần này cũng giữ cho người mua nguyên liệu trên chợ chỉ đi nhanh hơn chứ không mạnh hơn người tự cày.

## Chi phí chuỗi rèn

Bảng tính chi phí rèn một món từ kho trống: tinh luyện theo mẻ nguyên, trung gian dư giữ lại trong kho. “Số lượt 48 Vàng” so tổng Vàng với một lượt rút sớm tối thiểu. “Mạch trung bình” quy khoáng thô về số mạch, với sản lượng trung bình 4 cho sắt, đồng, than và 2 cho 18 loại còn lại.

| Mã | Món | Phẩm chất | Khoáng thô thực trả | Vàng | Số lượt 48 Vàng | Mạch trung bình | Trung gian dư |
|---|---|---|---|---:|---:|---:|---|
| V01 | Trường kiếm Knight | Common | Quặng sắt ×3 + Than đá ×1 | **19** | 0,4 | 1 | 0 |
| V02 | Song dao Rogue | Common | Quặng sắt ×3 + Than đá ×1 | **22** | 0,46 | 1 | 0 |
| V03 | Cưa xương Barber Surgeon | Common | Quặng sắt ×3 + Quặng đồng ×3 + Than đá ×2 | **23** | 0,48 | 2 | Phôi thép ×1, Thỏi đồng ×1 |
| V04 | Thấu kính Dustreader | Common | Quặng đồng ×3 + Than đá ×1 | **19** | 0,4 | 1 | 0 |
| V05 | Trượng lễ Priestess | Common | Quặng đồng ×3 + Than đá ×1 | **19** | 0,4 | 1 | 0 |
| V09 | Giáo ngắn Đồng Thiếc | Uncommon | Quặng sắt ×3 + Quặng đồng ×2 + Than đá ×2 + Thiếc ×1 + Đá vôi ×1 + Muối đá ×1 | **35** | 0,73 | 3,25 | Phôi thép ×1, Phôi đồng thiếc ×1, Muối tôi ×1 |
| V10 | Trượng Hộ Quang | Uncommon | Quặng đồng ×5 + Than đá ×2 + Kẽm ×1 + Đá vôi ×1 + Mica ×1 | **34** | 0,71 | 3,25 | Thỏi đồng ×1, Phôi đồng thau ×1 |
| V13 | Song dao thép niken | Uncommon | Quặng sắt ×3 + Than đá ×2 + Niken ×1 + Đá vôi ×1 + Muối đá ×1 | **34** | 0,71 | 2,75 | Phôi thép ×1, Muối tôi ×1 |
| V14 | Dao mổ tôi muối | Uncommon | Quặng sắt ×3 + Than đá ×1 + Hàn the ×1 + Đá vôi ×2 + Muối đá ×1 | **31** | 0,65 | 3 | Phôi thép ×1, Muối tôi ×1, Trợ dung hàn ×1 |
| V15 | Thấu kính thạch anh | Uncommon | Quặng đồng ×5 + Than đá ×2 + Kẽm ×1 + Thạch anh ×2 | **30** | 0,62 | 3,25 | Thỏi đồng ×1, Phôi đồng thau ×1 |
| V06 | Búa Neo Sâu | Rare | Quặng sắt ×3 + Than đá ×2 + Mangan ×1 + Canxit Xương ×1 + Đá Neo Sâu ×1 | **49** | 1,02 | 2,75 | Phôi thép ×1 |
| V07 | Đoản kiếm Vọng Trăng | Rare | Quặng sắt ×3 + Quặng đồng ×1 + Than đá ×2 + Niken ×1 + Đá vôi ×1 + Muối đá ×1 + Bạc Vọng Trăng ×1 + Đá Vỏ Triều ×1 | **52** | 1,08 | 4 | Phôi thép niken ×1, Phôi thép ×1, Muối tôi ×1 |
| V08 | Cưa Canxit | Rare | Quặng sắt ×3 + Than đá ×1 + Bạc Vọng Trăng ×1 + Canxit Xương ×1 | **45** | 0,94 | 2 | 0 |
| V12 | Trượng Lõi Lam | Rare | Quặng đồng ×3 + Than đá ×1 + Đá vôi ×1 + Thạch anh ×1 + Mica ×1 + Tinh Thạch Lam ×1 | **65** | 1,35 | 3 | 0 |
| V16 | Trượng Vỏ Triều | Rare | Quặng đồng ×4 + Than đá ×1 + Hàn the ×1 + Đá vôi ×1 + Đá Vỏ Triều ×1 + Đá Neo Sâu ×1 | **48** | 1 | 3,25 | Thỏi đồng ×1, Trợ dung hàn ×1 |
| T01 | Giáp tấm Hội Quán | Uncommon | Quặng sắt ×3 + Quặng đồng ×2 + Than đá ×2 + Kẽm ×1 | **27** | 0,56 | 2,25 | Phôi thép ×1, Phôi đồng thau ×1 |
| T05 | Giáp vảy đồng | Uncommon | Quặng đồng ×2 + Than đá ×1 + Thiếc ×1 + Đá vôi ×1 + Muối đá ×1 + Mica ×1 | **26** | 0,54 | 2,75 | Phôi đồng thiếc ×1, Muối tôi ×1 |
| T06 | Giáp phiến Mica | Uncommon | Quặng đồng ×5 + Than đá ×2 + Thiếc ×1 + Đá vôi ×1 + Mica ×1 | **29** | 0,6 | 3,25 | Phôi đồng thiếc ×1, Thỏi đồng ×1 |
| T03 | Giáp Vỏ Triều | Rare | Quặng sắt ×3 + Quặng đồng ×2 + Than đá ×2 + Kẽm ×1 + Đá Vỏ Triều ×1 + Đá Neo Sâu ×1 | **37** | 0,77 | 3,25 | Phôi đồng thau ×1, Phôi thép ×1 |
| T02 | Nhẫn Hồng Lựu | Uncommon | Quặng đồng ×3 + Than đá ×1 + Ngọc hồng lựu ×1 | **18** | 0,38 | 1,5 | Thỏi đồng ×1 |
| T04 | Mặt Dây Lam | Rare | Quặng đồng ×5 + Than đá ×2 + Kẽm ×1 + Thạch anh ×1 + Tinh Thạch Lam ×1 | **55** | 1,15 | 3,25 | Thỏi đồng ×1, Phôi đồng thau ×1 |
| V11 | Móc Vỏ Triều | Rare | Quặng sắt ×3 + Quặng đồng ×3 + Than đá ×3 + Kẽm ×1 + Niken ×1 + Hàn the ×1 + Đá vôi ×1 + Đá Vỏ Triều ×1 + Đá Neo Sâu ×1 | **64** | 1,33 | 5,25 | Phôi đồng thau ×1, Phôi thép niken ×1, Phôi thép ×1, Trợ dung hàn ×1 |
| V17 | Chùy Canxit | Rare | Quặng sắt ×3 + Than đá ×2 + Mangan ×1 + Đá vôi ×1 + Bạc Vọng Trăng ×1 + Canxit Xương ×2 | **57** | 1,19 | 3,75 | Phôi thép mangan ×1 |
| V18 | Thấu kính Vọng Trăng | Rare | Quặng đồng ×4 + Than đá ×1 + Hàn the ×1 + Đá vôi ×1 + Thạch anh ×2 + Bạc Vọng Trăng ×1 + Đá Vỏ Triều ×1 | **58** | 1,21 | 4,25 | Trợ dung hàn ×1, Thỏi đồng ×1 |
| V19 | Phi trùy Neo Sâu | Rare | Quặng sắt ×3 + Than đá ×3 + Niken ×1 + Mangan ×1 + Đá vôi ×1 + Muối đá ×1 + Canxit Xương ×1 + Đá Neo Sâu ×1 | **59** | 1,23 | 4,5 | Phôi thép mangan ×1, Phôi thép niken ×1, Muối tôi ×1 |
| V20 | Trượng Lam Hộ Lễ | Rare | Quặng đồng ×5 + Than đá ×2 + Thiếc ×1 + Đá vôi ×1 + Thạch anh ×1 + Mica ×1 + Tinh Thạch Lam ×1 | **67** | 1,4 | 4,25 | Thỏi đồng ×1, Phôi đồng thiếc ×1 |
| T07 | Bùa Vọng Trăng | Rare | Quặng đồng ×4 + Than đá ×1 + Hàn the ×1 + Đá vôi ×1 + Bạc Vọng Trăng ×1 + Đá Vỏ Triều ×1 | **47** | 0,98 | 3,25 | Trợ dung hàn ×1, Thỏi đồng ×1 |
| T08 | Nẹp Rễ Xương | Rare | Quặng sắt ×3 + Than đá ×2 + Niken ×1 + Đá vôi ×1 + Bạc Vọng Trăng ×1 + Canxit Xương ×1 | **43** | 0,9 | 3,25 | Phôi thép niken ×1, Phôi thép ×1 |

Khoảng Vàng theo phẩm chất: vũ khí Common 19–23, vũ khí Uncommon 30–35, vũ khí Rare 45–67, giáp Uncommon 26–29. Rào cản chính của Rare là boss, vật chứng và khoáng vùng, kể cả khoáng phải mua của vùng khác, chứ không phải Vàng.

## Nhu cầu định kỳ

### Giá trị khấu hao của bộ vá

| Mã | Bộ | Khoáng thô mỗi bộ | Vàng mỗi bộ |
|---|---|---|---:|
| S01 | Bộ vá thép | Quặng sắt ×0,75 + Than đá ×0,75 | 1,5 |
| S02 | Bộ vá đồng | Quặng đồng ×0,75 + Than đá ×0,75 | 1,5 |
| S03 | Bộ vá hợp kim | Quặng đồng ×0,67 + Than đá ×0,33 + Thiếc ×0,17 + Kẽm ×0,17 + Hàn the ×0,17 + Đá vôi ×0,17 | 2,83 |
| S04 | Bộ tôi lưỡi niken | Quặng sắt ×0,25 + Than đá ×0,25 + Niken ×0,17 + Đá vôi ×0,17 + Muối đá ×0,17 | 2,67 |
| S05 | Bộ chốt mangan | Quặng sắt ×0,25 + Than đá ×0,25 + Mangan ×0,17 + Hàn the ×0,17 + Đá vôi ×0,17 | 2,67 |
| S06 | Bột mài hồng lựu | Ngọc hồng lựu ×0,33 + Đá núi lửa ×0,33 | 0,33 |

### Đội tham chiếu

Ba đội bốn người để ước lượng chi phí mỗi chuyến chuẩn. Trang bị lặp lại nghĩa là hai nhân vật dùng cùng món. Đội Rare đợt 1 gồm Knight, Rogue, Dustreader và Priestess. Bảo dưỡng gồm vá, đại tu và khấu hao rèn lại đồ vỡ. Thuốc tính theo số thuốc dự kiến dùng mỗi chuyến.

| Đội tham chiếu | Trang bị | Thuốc mỗi chuyến | Vàng bảo dưỡng | Vàng thuốc | Tổng Vàng | Bảo dưỡng so với 48 Vàng | Mạch trung bình |
|---|---|---|---:|---:|---:|---:|---:|
| Đội Common khởi đầu | V01, V02, V03, V05 | — | 6,1 | 0 | **6,1** | 13% | 1,2 |
| Đội Thợ | V09, T01, T02, V13, T05, V14, T05, V10, T06 | Thuốc Nguyệt Lộ ×2 | 21 | 5 | **26** | 44% | 5,5 |
| Đội Rare đợt 1 | V06, T03, V07, T05, V12, T06, T04, V16, T06 | Thuốc Nguyệt Lộ ×2, Thuốc cầm máu ×1 | 23,6 | 8,5 | **32,1** | 49% | 6,7 |

Đội Common khởi đầu tốn khoảng 6 Vàng mỗi chuyến, đủ nhẹ cho người chơi mới. Đội Thợ và đội Rare tốn khoảng 21 và 24 Vàng cho bảo dưỡng, vượt 40% của một lượt rút tối thiểu. Để bảo dưỡng không vượt 40% thu nhập, một chuyến đầy đủ cần mang về ít nhất khoảng **59 Vàng**. Nếu dữ liệu Canto I thấp hơn, giảm phí Vàng của bộ vá, tinh luyện và đại tu trước.

### Nhu cầu định kỳ theo khoáng

| Khoáng | Tầng | Tiêu hao định kỳ qua (vá, đại tu, vật tư) | Đội Common khởi đầu mỗi chuyến | Đội Thợ mỗi chuyến | Đội Rare đợt 1 mỗi chuyến |
|---|---:|---|---:|---:|---:|
| Quặng sắt | 1 | D02, T01, V01, V02, V03, V06, V07, V08, V13, V14; đợt 2 thêm T08, V11, V17, V19 | 1,8 | 1,36 | 0,45 |
| Quặng đồng | 1 | D02, D03, T02, T03, T04, T05, T06, V04, V05, V09, V10, V12, V15, V16; đợt 2 thêm D06, D08, T07, V18, V20 | 0,6 | 2,6 | 3,18 |
| Than đá | 1 | D01, D02, D03, T01, T02, T03, T04, T05, T06, V01, V02, V03, V04, V05, V06, V07, V08, V09, V10, V12, V13, V14, V15, V16; đợt 2 thêm D06, D08, T07, T08, V11, V17, V18, V19, V20 | 2,4 | 2,65 | 2,5 |
| Thiếc | 2 | D03, T03, T04, T05, T06, V09, V10, V15; đợt 2 thêm V20 | 0 | 0,52 | 0,41 |
| Kẽm | 2 | T03, T04, T05, T06, V09, V10, V15; đợt 2 thêm D06, D08, V20 | 0 | 0,54 | 0,46 |
| Niken | 2 | V07, V13; đợt 2 thêm T08, V11 | 0 | 0,12 | 0,13 |
| Mangan | 2 | V06; đợt 2 thêm V17, V19 | 0 | 0 | 0,15 |
| Hàn the | 2 | D03, T01, T03, T04, T05, T06, V06, V09, V10, V15; đợt 2 thêm D06, V17, V19, V20 | 0 | 0,63 | 0,57 |
| Đá vôi | 2 | D03, D05, T01, T03, T04, T05, T06, V06, V07, V09, V10, V13, V15; đợt 2 thêm D06, D07, D08, T08, V11, V17, V19, V20 | 0 | 0,83 | 0,78 |
| Muối đá | 2 | D04, D05, D09, V07, V13; đợt 2 thêm T08, V11 | 0 | 1,18 | 1,14 |
| Thạch anh | 2 | D09, D10, V15; đợt 2 thêm V18 | 0 | 1 | 1,54 |
| Mica | 2 | D05, T05, T06, V10; đợt 2 thêm D07 | 0 | 0,53 | 0,4 |
| Ngọc hồng lựu | 2 | T02, V07, V08, V09, V13, V14 | 0 | 0,17 | 0,03 |
| Đá lửa | 2 | D01; đợt 2 thêm D07 | 0 | 0 | 0 |
| Đá núi lửa | 2 | D04, V07, V08, V09, V13, V14 | 0 | 0,12 | 0,03 |
| Bạc Vọng Trăng | 3 | V07; đợt 2 thêm T07, V18 | 0 | 0 | 0,21 |
| Tinh Thạch Lam | 3 | T04, V12; đợt 2 thêm V20 | 0 | 0 | 0,29 |
| Canxit Xương | 3 | D10, V08; đợt 2 thêm D08, T08, V17 | 0 | 0 | 0,53 |
| Đá Vỏ Triều | 3 | T03, V16; đợt 2 thêm V11 | 0 | 0 | 0,4 |
| Đá Neo Sâu | 3 | V06; đợt 2 thêm V19 | 0 | 0 | 0,25 |
| Nguyệt Lộ Thạch | 1 | D09, D10 | 0 | 2 | 3 |

Đội Rare đợt 1 tiêu khoảng 1,7 đơn vị khoáng boss mỗi chuyến, cộng cả năm loại. Một đội dùng thuốc thường xuyên tiêu khoảng 2–3 Nguyệt Lộ Thạch mỗi chuyến, tức một tới một mạch rưỡi trung bình. Đây là chưa tính lượng hít thô trong trận.

### Cung và cầu khoáng boss

| Khoáng boss | Vùng | Nhu cầu đội Rare đợt 1 mỗi chuyến | Số chuyến một mạch trung bình (2 đơn vị) nuôi được |
|---|---|---:|---:|
| Bạc Vọng Trăng | Moonwatch Temple | 0,21 | 9,8 |
| Tinh Thạch Lam | dungeon đã hạ boss ở Khó hoặc Địa ngục | 0,29 | 6,9 |
| Canxit Xương | Giếng Hài Cốt | 0,53 | 3,8 |
| Đá Vỏ Triều | Riptide Caverns | 0,4 | 5 |
| Đá Neo Sâu | Tidewarden’s Grotto | 0,25 | 7,9 |

Một người cày một vùng sẽ dư khoáng của vùng đó và thiếu khoáng của vùng khác, nên có lý do để bán phần dư và mua phần thiếu. Ở cấp máy chủ, nếu mỗi chuyến đều gặp một mạch khoáng boss thì cung vượt cầu, vì cả người chưa dùng đồ Rare cũng đào và bán. Giá trị ban đầu đề xuất: mạch khoáng boss xuất hiện ở khoảng **50–70% số chuyến** của vùng đó, rồi chỉnh theo tỷ lệ cung/cầu trên bảng theo dõi.

## Nguồn khoáng theo vùng

| Khoáng | Tầng | Nguồn đã ghi | Sản lượng mỗi mạch |
|---|---:|---|---:|
| Quặng sắt | 1 | Cả bốn dungeon, trước boss. | 3–5 |
| Quặng đồng | 1 | Cả bốn dungeon, trước boss. | 3–5 |
| Than đá | 1 | Cả bốn dungeon, trước boss. | 3–5 |
| Thiếc | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Kẽm | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Niken | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Mangan | 2 | Giếng Hài Cốt P3 và Tidewarden’s Grotto P4. | 1–3 |
| Hàn the | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Đá vôi | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Muối đá | 2 | Vùng triều. Không có trên tuyến Moonwatch Temple. | 1–3 |
| Thạch anh | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Mica | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Ngọc hồng lựu | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Đá lửa | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Đá núi lửa | 2 | Xem điểm đặt trong danh mục P12.1. | 1–3 |
| Bạc Vọng Trăng | 3 | Moonwatch Temple V1, sau Moonwatch Beast. | 1–3 |
| Tinh Thạch Lam | 3 | Khó và Địa ngục, trên lối rút sau boss. | 1–3 |
| Canxit Xương | 3 | Giếng Hài Cốt B2, sau Root-Mother. | 1–3 |
| Đá Vỏ Triều | 3 | Riptide Caverns V1, sau Tide-Eye Matriarch. | 1–3 |
| Đá Neo Sâu | 3 | Tidewarden’s Grotto. Mạch ở co-op có thể chỉ cho 1 đơn vị mỗi lượt. | 1–3 |
| Nguyệt Lộ Thạch | 1 | Cả bốn dungeon. Mạch chỉ lộ ra khi ánh sáng dưới 50. | 1–3 |

### Phụ thuộc chéo giữa các vùng

Mỗi món Rare của một mốc boss cần đúng một khoáng boss của vùng kế tiếp theo vòng: Hài Cốt cần Bạc Vọng Trăng, Trăng cần Đá Vỏ Triều, Vỏ Triều cần Đá Neo Sâu, Neo Sâu cần Canxit Xương. Món Rare của mốc Lam không có phụ thuộc này vì mốc Lam đã đòi Khó hoặc Địa ngục. Khoáng vùng khác chỉ dùng khi rèn; đại tu chỉ dùng khoáng vùng của chính món, để người chơi tự bảo dưỡng được đồ Rare của mình. Cột cuối liệt kê khoáng tầng 2 mà P12.2 chưa xác nhận nguồn; đối chiếu với bảng phân bố mạch của P12.1 trước khi duyệt.

| Mã | Món | Đợt | Tuyến boss | Khoáng vùng mình | Khoáng vùng khác (chủ ý) | Khoáng tầng 2 cần đối chiếu nguồn |
|---|---|---:|---|---|---|---|
| V06 | Búa Neo Sâu | 1 | Tidewarden’s Grotto | Đá Neo Sâu | Canxit Xương | Hàn the, Đá vôi |
| V07 | Đoản kiếm Vọng Trăng | 1 | Moonwatch Temple | Bạc Vọng Trăng | Đá Vỏ Triều | Niken, Đá vôi, Muối đá (vùng triều), Ngọc hồng lựu, Đá núi lửa |
| V08 | Cưa Canxit | 1 | Giếng Hài Cốt | Canxit Xương | Bạc Vọng Trăng | Ngọc hồng lựu, Đá núi lửa |
| V12 | Trượng Lõi Lam | 1 | dungeon đã hạ boss ở Khó hoặc Địa ngục | Tinh Thạch Lam | — (mốc Lam đã đòi Khó hoặc Địa ngục) | Đá vôi, Thạch anh, Mica |
| V16 | Trượng Vỏ Triều | 1 | Riptide Caverns | Đá Vỏ Triều | Đá Neo Sâu | Hàn the, Đá vôi |
| T03 | Giáp Vỏ Triều | 1 | Riptide Caverns | Đá Vỏ Triều | Đá Neo Sâu | Thiếc, Kẽm, Hàn the, Đá vôi |
| T04 | Mặt Dây Lam | 1 | dungeon đã hạ boss ở Khó hoặc Địa ngục | Tinh Thạch Lam | — (mốc Lam đã đòi Khó hoặc Địa ngục) | Thiếc, Kẽm, Hàn the, Đá vôi, Thạch anh |
| V11 | Móc Vỏ Triều | 2 | Riptide Caverns | Đá Vỏ Triều | Đá Neo Sâu | Kẽm, Niken, Hàn the, Đá vôi, Muối đá |
| V17 | Chùy Canxit | 2 | Giếng Hài Cốt | Canxit Xương | Bạc Vọng Trăng | Mangan, Hàn the, Đá vôi |
| V18 | Thấu kính Vọng Trăng | 2 | Moonwatch Temple | Bạc Vọng Trăng | Đá Vỏ Triều | Hàn the, Đá vôi, Thạch anh |
| V19 | Phi trùy Neo Sâu | 2 | Tidewarden’s Grotto | Đá Neo Sâu | Canxit Xương | Niken, Hàn the, Đá vôi, Muối đá |
| V20 | Trượng Lam Hộ Lễ | 2 | dungeon đã hạ boss ở Khó hoặc Địa ngục | Tinh Thạch Lam | — (mốc Lam đã đòi Khó hoặc Địa ngục) | Thiếc, Kẽm, Hàn the, Đá vôi, Thạch anh, Mica |
| T07 | Bùa Vọng Trăng | 2 | Moonwatch Temple | Bạc Vọng Trăng | Đá Vỏ Triều | Hàn the, Đá vôi |
| T08 | Nẹp Rễ Xương | 2 | Giếng Hài Cốt | Canxit Xương | Bạc Vọng Trăng | Niken, Đá vôi, Muối đá |

Giếng Hài Cốt, Moonwatch Temple, Riptide Caverns và Tidewarden’s Grotto đều có sắt, đồng và than trước boss. Người đi solo rút hợp lệ sau khi lấy đủ một mạch sắt và một mạch than có đủ khoáng cho kiếm. Hai người cùng khai thác một mạch sắt 3–5 đơn vị nhận 1–3 mỗi người, nên một người có thể cần chuyến bổ sung hoặc mạch sắt khác.

Búa Neo Sâu cần Quặng sắt ×3 + Than đá ×2 + Mangan ×1 + Canxit Xương ×1 + Đá Neo Sâu ×1. Một người đi Tidewarden’s Grotto gom được mọi thứ trừ Canxit Xương nếu ghé P1, P3, P4 và vào V1 sau boss; Canxit Xương mua trên chợ hoặc lấy ở Giếng Hài Cốt. Ở co-op, mạch Neo Sâu có thể chỉ cho 1 đơn vị mỗi lượt và phần lẻ luân phiên. Tinh Thạch Lam bắt đầu xuất hiện ở Khó và Địa ngục trên lối rút sau boss, phù hợp làm đường vào mốc Lam.

## Máy chủ và dữ liệu

- Máy chủ kiểm tra công thức, điều kiện mở, sức chứa và số dư tại lúc xác nhận. Trừ đầu vào, ghi thành phẩm và ghi hóa đơn trong cùng giao dịch. Gửi lại cùng yêu cầu trả cùng hóa đơn.
- Vá, đại tu và rã đồ là giao dịch riêng, theo cùng luật: kiểm độ bền, lượt vá và lượt đại tu còn lại, điều kiện mở tại lúc xác nhận; trừ vật liệu, ghi trạng thái mới và hóa đơn trong một giao dịch. Vá và hít Nguyệt Lộ Thạch trong chuyến ghi vào nhật ký chuyến và đối chiếu khi rút.
- Hao mòn trong trận do máy chủ tính từ nhật ký trận, không lấy từ máy khách.
- Mỗi đơn vị khoáng giao dịch được mang dấu chuyến đào và thời điểm hết khóa theo môi trường (devnet 1 giờ, mainnet 24 giờ). Devnet ghi nhận phần vượt ngưỡng. Mainnet khóa phần đó theo tài khoản ngay lúc rút. Quặng Nguyệt Lộ Thạch thô mang số chuyến còn lại trước khi bay hơi.
- Lệnh chợ, khớp lệnh, phí và phần đốt ghi vào sổ giao dịch. Khớp lệnh và chuyển vật phẩm là một giao dịch nguyên tử.
- Vật phẩm có ID riêng và ghi người rèn, mã công thức, phiên bản công thức, số lần đại tu, người đại tu và trạng thái vỡ trong Chronicle. Vật tư, bộ vá và khoáng xếp chồng, không có ID riêng.
- Sức chứa đề xuất: bộ vá và vật tư 20 mỗi ô, trung gian 50 mỗi ô. Khoáng thô theo P12.1.
- Khi cân bằng lại: chỉ số và độ bền gốc theo mẫu hiện hành. Độ bền hiện tại co giãn theo tỷ lệ với độ bền gốc mới. Đổi công thức không hoàn nguyên liệu cho đồ đã rèn.

## Tử trận và hoàn thành theo độ khó

Áp dụng cho cả bốn dungeon, ở solo và co-op. Đây là các mức rủi ro mục tiêu trên đội tham chiếu của từng độ khó. Trận đấu, đường đi, tiếp tế và quyết định rút lui tạo ra kết quả của từng chuyến.

| Độ khó | Chuyến có ít nhất một nhân vật tử trận, mục tiêu tối đa | Hoàn thành trọn vẹn |
|---|---:|---|
| Easy | 15% | Dễ nhất. Có bản đồ sẵn, tuyến cố định và có thể dọn đường về. |
| Medium | 40% | Khó hơn. Tuyến đổi mỗi lần vào, đội phải vẽ đường rồi giữ đủ tiếp tế tới boss. |
| Hard | 65% | Hiếm hơn. Đội phải dành đủ tài nguyên cho boss và quái tái xuất trên đường rút. |
| Hell | 80% | Hiếm nhất. Đội phải giữ lực lượng qua boss và tìm lại đường rút khi lối đổi giữa chuyến. |

Mẫu số của mỗi tỷ lệ là số chuyến đã kết thúc ở độ khó tương ứng. Tỷ lệ tử trận đếm số chuyến có ít nhất một nhân vật chết vĩnh viễn. Co-op gộp kết quả của hai tài khoản theo mã chuyến và mỗi chuyến chỉ tính một lần. Hoàn thành trọn vẹn nghĩa là hạ boss, lấy vật chứng và rút qua lối hoàn tất. Rút sớm qua trại nghỉ vẫn có thể giữ khoáng và mở mốc Thợ. Một đội vẫn có thể hoàn thành trọn vẹn khi có người sống sót mang vật chứng ra sau khi mất đồng đội, nên hai tỷ lệ đo hai việc riêng. Mốc boss xét kết quả rút của từng tài khoản.

Đo riêng theo dungeon, độ khó và solo/co-op. Mỗi phép thử ghi trình độ đội, độ bền và vật tư lúc vào, rồi báo số chuyến có tử trận, số chuyến hoàn thành, rút sớm và thất bại. Dùng điều kiện tham chiếu công bố cùng kết quả. Dùng dữ liệu thật để chốt tỷ lệ hoàn thành, với thứ tự Easy > Medium > Hard > Hell trong cùng nhóm đo. Điều chỉnh nhịp chạm trán, áp lực trận boss và đường rút sau từng đợt thử. Quest Board và màn chuẩn bị ghi rõ tỷ lệ tử trận là mục tiêu thiết kế.

## Nghiệm thu thiết kế và cân bằng

- Kiểm đủ 65 mã, 52 mã đợt 1, cả 21 khoáng có đầu ra ngay ở đợt 1. Mỗi chuỗi nguyên liệu kết thúc ở khoáng thô, có đầu ra hữu ích trong cùng đợt và có thể thực hiện theo thứ tự mở công thức. Không có hai công thức trùng nguyên liệu, trừ V04 và V05.
- Mỗi khoáng có ít nhất một đường tiêu hao định kỳ ở đợt 1. Mọi món Common vá và đại tu được bằng vật liệu mốc Cơ bản. Mỗi món Rare của mốc boss cần đúng một khoáng boss của vùng kế tiếp.
- Dùng kích thước mạch **20×15 px** đã duyệt khi đặt điểm kiểm thử trong dungeon. Sản lượng thử lấy theo P12.1 hiện tại: sắt, đồng, than 3–5 đơn vị và 18 loại còn lại 1–3 đơn vị mỗi mạch. [Quyết định về kích thước mạch](https://github.com/TronkIshere/Luna-Dust/pull/408)
- Kiểm tra 15%, 40%, 65% và 80% theo định nghĩa tỷ lệ tử trận, đồng thời báo tỷ lệ hoàn thành trọn vẹn theo độ khó trong cùng nhóm đo.
- Đo số trận mỗi chuyến, tỷ lệ trúng đòn vật lý, tỷ lệ dùng kỹ năng theo lớp và Vàng thực của một chuyến đầy đủ. Thay giả định chuyến chuẩn bằng số đo, rồi kiểm lại bảng bảo dưỡng.
- Đo chi phí sau tiếp tế và bảo dưỡng, số chuyến đến món Common đầu tiên, số dư trung gian và nhu cầu bổ sung theo dungeon. Mốc thử ban đầu là một chuyến đủ khoáng cho vũ khí Common ở solo và hai chuyến cho đa số tài khoản trong tổ đội khai thác cùng phòng.
- Thử rèn, vá, đại tu và rã khi thiếu đúng một khoáng, kho đầy, phí không đủ, hết lượt vá, hết lượt đại tu, chưa có điều kiện mở, hai lần xác nhận đồng thời và ngắt kết nối giữa lúc xác nhận. Đối chiếu số Vàng, tổng nguyên liệu, độ bền và ID vật phẩm trước và sau.
- Thử món về 0 độ bền giữa trận, món vỡ giữa chuyến, món sứt mẻ được thu hồi từ nhân vật tử trận, quặng Nguyệt Lộ bay hơi đúng chuyến thứ ba, và hít Nguyệt Lộ rồi ngắt kết nối trước khi rút.
- Thử chợ: đăng bán khoáng còn khóa theo môi trường, đối chiếu chế độ ghi nhận ngưỡng ngày trên devnet, tài khoản chưa đủ mốc, hai người mua cùng một lệnh, và đối chiếu phí, phần đốt, số dư Luna Dust trước và sau.
- So sánh ít nhất một vũ khí Common, một Uncommon và một Rare trong cùng vai trò đấu, ở trạng thái nguyên vẹn và sứt mẻ. Ghi số lượt, mục tiêu khống chế, sát thương và tác động của nhược điểm theo [ngân sách sức mạnh](#ngân-sách-sức-mạnh).
- Trên devnet, theo dõi bảng kinh tế ít nhất hai tuần. Trước khi lên mainnet, xác nhận Luna Dust đốt được một phần đáng kể so với lượng phát ra, tỷ lệ cung/cầu khoáng boss nằm trong 0,9–1,1, và số liệu chế độ ghi nhận cho thấy ngưỡng 3/6 chuyến hiếm khi chạm người chơi thật.

## Quyết định đã chốt

| Chủ đề | Quyết định |
|---|---|
| Quy mô đợt 1 | Giữ đủ 52 công thức, gồm 10 vũ khí mới. Đội art xác nhận làm kịp. |
| Trang bị | Khóa theo tài khoản, không phải NFT. Chỉ khoáng, Nguyệt Lộ tinh và vật tư tiêu hao giao dịch được. Xét lại sau một mùa khi có dữ liệu giá. |
| Hao mòn đồ khởi đầu | Áp dụng cho cả năm vũ khí Common khởi đầu. Đồ Common không vỡ. Tài khoản mới nhận 2 S01 và 2 S02. |
| Khi thu nhập Vàng thấp | Giảm phí Vàng (tinh luyện, bộ vá, đại tu) trước. Không tăng độ bền mỗi lần vá, vì việc đó làm giảm nhu cầu khoáng tầng 2 trên chợ. |
| Nhịp chơi | Không giới hạn số chuyến mỗi ngày. Độ khó của dungeon là thứ giới hạn tự nhiên. Giả định làm việc: người chơi thường đi 2–4 chuyến mỗi ngày; devnet đo số thật. |
| Giới hạn đại tu | Giữ 4 lần cho Uncommon và 3 lần cho Rare. Với 2–4 chuyến mỗi ngày, món Rare sống khoảng 39 chuyến chuẩn, tức 10–20 ngày, gần mục tiêu 2–3 tuần. |
| Phí và ngưỡng chợ | Giữ 5% phí, 50% đốt, ngưỡng 3/6 chuyến. Mọi tỷ lệ chỉnh được từ máy chủ. |
| Giáp sứt mẻ | Mất cả lợi thế lẫn đánh đổi. |
| Mở công thức Rare | Giữ cách hạ boss, lấy vật chứng và rút trọn vẹn. Nếu thêm bản vẽ, bản vẽ khóa theo tài khoản. |

## Câu hỏi còn mở

1. Thu nhập Vàng thực của một chuyến có đạt khoảng 59 Vàng không? Dungeon khó nên nhiều chuyến sẽ kết thúc bằng rút sớm, khi thu nhập gần mức tối thiểu 48 Vàng. Khi đó bảo dưỡng của đội Thợ và đội Rare chiếm khoảng 44–49% thu nhập. Lấy phân bố thu nhập theo chuyến từ devnet; nếu phần lớn chuyến dưới 59 Vàng, giảm phí Vàng của bộ vá và tinh luyện.

## Trước khi lên mainnet

Các mục này chưa chặn devnet nhưng phải xong trước khi Luna Dust đổi được ra SOL thật.

- **Kênh phát hành PC:** Steam không nhận game dựng trên blockchain có phát hành hoặc cho trao đổi tiền mã hóa hay NFT. Epic Games Store nhận nếu tuân theo yêu cầu blockchain của Epic, trong đó cấm cơ chế giống cờ bạc. Tính kênh phát hành là Epic cộng launcher riêng.
- **Không có cơ chế ngẫu nhiên trả bằng Luna Dust**, ví dụ hộp quà mua bằng Luna Dust. Mọi phần ngẫu nhiên chỉ đến từ việc chơi.
- **Pháp lý:** ý kiến luật sư về quy định game, tài sản số và cờ bạc ở nước đặt studio và các thị trường có người chơi, cùng xếp hạng độ tuổi ESRB hoặc IARC.
- **An toàn ví:** client PC không giữ khóa ví. Chuyển lên ví đi qua trang chính thức.
- **Bật đủ luật chống bot:** khóa 24 giờ, ngưỡng giao dịch mỗi ngày, điều kiện chuyển lên ví.
- **Đặt lại kinh tế:** mainnet bắt đầu từ đầu, không mang tiến độ devnet sang.

## Thay đổi so với bản gốc

So với bản đề xuất đầu tiên ngày 30/11/2026 (48 công thức):

- Thêm hệ hao mòn, sứt mẻ, vá, đại tu, giới hạn đại tu, vỡ và rã đồ, cùng nhóm Sửa chữa S01–S06. Cả 21 khoáng có đường tiêu hao định kỳ ngay ở đợt 1.
- Thêm khoáng thứ 21, Nguyệt Lộ Thạch, cùng L13 Nguyệt Lộ tinh, D09 Thuốc Nguyệt Lộ và D10 Thuốc cầm máu.
- Thêm nguyên tắc kinh tế, tầng giao dịch của khoáng, luật chợ, phí và phần đốt Luna Dust, bảng theo dõi kinh tế.
- Mỗi món Rare của mốc boss cần một khoáng boss của vùng kế tiếp. Đại tu Rare dùng 2 đơn vị khoáng vùng của món.
- Đưa V09, V10, V12, T05, T06, K08 và L12 lên đợt 1 để mỗi lớp có đủ vũ khí Common, Uncommon, Rare và có giáp ở đợt 1.
- Thêm vũ khí V13–V16 ở đợt 1 và V17–V20 ở đợt 2.
- D02 Dụng cụ đổi sang L01 + L02 và D06 Chìa đồng thau đổi sang L04 + L07. Bản gốc hai công thức này dùng cùng nguyên liệu.
- Thêm bảng chi phí chuỗi cho mọi trang bị, bảng bảo dưỡng, nhu cầu định kỳ theo khoáng, cung cầu khoáng boss, phủ lớp nhân vật, ngân sách sức mạnh và phụ thuộc chéo giữa các vùng.
- Chốt quy mô đợt 1 (52 công thức) và nhịp chơi không giới hạn số chuyến.
- Thêm cấu hình devnet cho luật chợ, danh sách việc trước khi lên mainnet, và bảng quyết định đã chốt.
- Giáp sứt mẻ mất cả lợi thế lẫn đánh đổi. Tài khoản mới nhận 2 S01 và 2 S02.
- Thống nhất tên “Khe Nứt Tidewarden” thành “Tidewarden’s Grotto”.
- Tổng số công thức từ 48 lên 65: đợt 1 từ 32 lên 52, đợt 2 từ 16 xuống 13.
