# P12.3 — Chợ khoáng vật và vật tư Sanctuary

Bản thiết kế devnet ngày 01/12/2026, theo dõi ở [#412](https://github.com/TronkIshere/Luna-Dust/issues/412). Quyền bán vật liệu và mức phí lấy từ [thiết kế P12.2](https://github.com/TronkIshere/Luna-Dust/pull/410).

## Một chợ cho mọi tài khoản

Quầy chợ nằm ở sân Sanctuary, gần khu rèn. Người chơi đăng nhập bằng tài khoản game, mở mốc Thợ bằng cách mang khoáng về qua lối rút hợp lệ, rồi dùng số dư **Luna Dust** của tài khoản để giao dịch. Người có ví và người chưa từng dùng Solana thấy cùng một danh sách hàng và dùng cùng mức phí, điều kiện mở và cách nhận hàng. Phí chế tạo tại lò tính bằng **Vàng**.

Người chơi kiếm Luna Dust qua phần thưởng chiến dịch hiện có hoặc bằng cách bán hàng đã mang về. Ví dụ, An chưa có ví, đã mở mốc Thợ và còn 2 LD trong tài khoản. An mua một lô 4 Thạch anh giá 2 LD. Kho tăng 4 Thạch anh và số dư giảm 2 LD. Bình nhận 1,90 LD vào tài khoản, kể cả khi Bình đã thoát game hoặc chưa có ví. Biên nhận ghi 0,05 LD vào phần đốt và 0,05 LD vào quỹ phí. An có thể cầm Thạch anh đến lò ngay. Đây là ví dụ về luồng và phí, giá do người bán đặt.

Nguồn LD hiện tại là 2 LD khi trúng xác suất 1/1.000 trên một lượt hạ boss và rút trọn vẹn đủ điều kiện, trung bình 0,002 LD mỗi lượt đủ điều kiện. Chợ ban đầu có thể thiếu người mua nếu chỉ dựa vào nguồn này. Để kiểm tra giao dịch, cấp số dư bắt đầu một lần từ ngân sách **môi trường thử riêng**, có bút toán và trần cho cả nhóm thử. Đo lượng LD có được từ gameplay riêng với số dư thử. Các số liệu sau thử nghiệm sẽ giúp chốt ngân sách phát hành gắn với lượng đốt. [Kinh tế Canto I hiện tại](../../ECONOMY_AND_ITEMS.md#gold-and-luna-dust-in-online-canto-i)

## Mua, bán và theo dõi

| Màn hình | Người chơi thấy và thực hiện |
|---|---|
| **Mua** | Lọc Khoáng vật và Vật tư, tìm theo tên, sắp theo giá mỗi đơn vị. Mỗi lô hiện icon, số lượng, giá cả lô và thời gian còn lại. Bấm mua để xem số dư sau khi trả và xác nhận. Nếu lô đã hết, làm mới danh sách và giữ số dư. |
| **Đăng bán** | Chọn mặt hàng từ kho, xem lượng khả dụng và lý do phần còn lại bị khóa. Nhập số lượng và giá cả lô. Xem trước phí, phần đốt và số LD thực nhận. Hàng được giữ cho lệnh ngay khi xác nhận. |
| **Lệnh của tôi** | Xem lượng đang giữ, hạn lệnh, số lệnh đang mở và nút hủy. Hủy hoặc hết hạn trả chính xác phần hàng đã giữ với nguồn gốc cũ. |
| **Lịch sử** | Xem số lượng, giá, phí, thời gian và mã biên nhận. Khi người bán mở lại game, lịch sử và số dư phản ánh các lô đã bán trong lúc vắng mặt. |

Bản đầu khớp **trọn lô, giá cố định, hạn 24 giờ thực** tính từ lúc đăng. Chủ dự án đã duyệt ba quy tắc này ngày 01/12/2026. Người bán có thể chia hàng thành lô nhỏ, kể cả lô một đơn vị. Giới hạn **30 lệnh mở mỗi tài khoản** theo P12.2. Đổi giá bằng cách hủy và đăng lại để người mua luôn xác nhận một mức giá cụ thể. [Triển khai P12.3a #414](https://github.com/TronkIshere/Luna-Dust/issues/414)

## Hàng được đưa lên chợ

| Nhóm | Mặt hàng | Điều kiện |
|---|---|---|
| Khoáng tầng 1 | Quặng sắt, Quặng đồng, Than đá, Nguyệt Lộ Thạch thô | Gắn tài khoản. Nguyệt Lộ Thạch thô tiếp tục hết hạn theo luật P12.2. |
| Khoáng tầng 2 | Thiếc, Kẽm, Niken, Mangan, Hàn the, Đá vôi, Muối đá, Thạch anh, Mica, Ngọc hồng lựu, Đá lửa, Đá núi lửa | Cả người bán và người mua đã mở mốc Thợ. Lượng đăng phải thuộc lô hợp lệ đã qua thời gian khóa. |
| Khoáng tầng 3 | Bạc Vọng Trăng, Tinh Thạch Lam, Canxit Xương, Đá Vỏ Triều, Đá Neo Sâu | Cả hai đã mở mốc Thợ và có ít nhất một mốc boss. Điều kiện rèn cụ thể vẫn xét theo tài khoản dùng lò. |
| Vật tư được phép | Nguyệt Lộ tinh (L13), S03–S06, D01, D03–D10 | Cả hai đã mở mốc Thợ. Máy chủ kiểm nguồn nguyên liệu trước khi khớp. Điều kiện dùng của từng vật tư vẫn xét khi chuẩn bị hoặc sử dụng trong chuyến. |
| Trang bị và vật tư còn lại | Vũ khí, giáp, trang sức, trung gian L01–L12 và K01–K08, bộ vá S01–S02, vật tư D02 | Gắn tài khoản tại chợ này. |

Danh sách vật tư bán gồm Nguyệt Lộ tinh, Bộ vá hợp kim, Bộ tôi lưỡi niken, Bộ chốt mangan, Bột mài hồng lựu, Hộp mồi lửa, Miếng chêm giáp, Đá mài núi lửa, Bộ nẹp hành quân, Chìa đồng thau, Bấc đèn Mica, Kẹp gắp xương, Thuốc Nguyệt Lộ và Thuốc cầm máu. Công thức thuộc đợt mở sau chỉ cho tạo hàng khi đã phát hành.

**Nguồn gốc.** Lô nhận từ chiến dịch gắn với biên nhận rút của chính tài khoản và phần chia co-op đã chốt. Từ lúc về kho, lô khoáng mới chờ giao dịch **1 giờ trên devnet**, còn cấu hình mainnet dự kiến **24 giờ**. Trong khi chờ, người chơi vẫn dùng được khoáng để chế tạo. Vật tư đem bán kế thừa mốc khóa muộn nhất của đầu vào tầng 2/3. Đề xuất chỉ cho bán thành phẩm khi mọi đầu vào tầng 2/3 đi từ lô có quyền giao dịch, xét xuyên qua các bước tinh luyện. Vật liệu tầng 1 vẫn có thể góp vào công thức tiêu hao được cho phép.

**Ngưỡng theo ngày.** Lấy ngày UTC của biên nhận rút hợp lệ phía máy chủ. Đếm theo tài khoản từ chuyến 1 đến 3 áp 100% lượng khoáng đủ tầng, chuyến 4 đến 6 áp 50%, làm tròn xuống theo từng loại trong chuyến, từ chuyến 7 áp 0%. Phần vượt ngưỡng thuộc kho dùng cá nhân. Devnet chỉ ghi lượng lẽ ra bị khóa. Mua lại hoặc chuyển qua chế tạo giữ dấu vết lô và mốc khóa ban đầu.

### Bản tích hợp P12.3b

Mỗi phần thưởng co-op liên kết với mạch, biên nhận rút và số lượng của đúng người nhận. Một mẻ rèn ghi các lô đầu vào cùng số lượng sử dụng. Lệnh chợ giữ các phần của lô gốc. Mua, bán lại hoặc hủy sử dụng cùng mã lô. Nút **Nguồn** trong chợ mở chuỗi nguyên liệu và các lệnh đã khớp. Hàng tồn trước khi ghi nguồn gốc vẫn dùng được trong game và được giữ làm kho cá nhân khi chưa có hồ sơ từng lô. [Triển khai P12.3b #416](https://github.com/TronkIshere/Luna-Dust/issues/416)

Môi trường thử mặc định dùng `LUNA_MARKET_MINERAL_LOCK_SECONDS=3600` và `LUNA_MARKET_ENFORCE_DAILY_LIMIT=false`. Cấu hình thử chế độ cưỡng chế dùng 86400 giây và bật ngưỡng. Cấu hình áp dụng cho lô mới và dấu vết của lô theo hàng khi chuyển chủ. Lệnh đóng mua đúng hạn. Hàng hết hạn của người đang đi dungeon được trả khi họ về, sau khi chốt kho vật tư của chuyến.

Báo cáo quản trị `GET /admin/market/v1/daily?day=YYYY-MM-DD` tách lượng khoáng, lượng lẽ ra bị khóa theo ngưỡng, lượng khóa thật và lượng mua bán. Báo cáo dùng ngày UTC và quyền quản trị của máy chủ.

## Giá, phí và quyền sở hữu

- Phí người bán **5%** của giá cả lô. Một nửa vào quỹ phí và một nửa chuyển vào tài khoản đốt bất khả chi trong sổ Luna Dust. Giá và phí được lưu ở lúc đăng để người bán biết chính xác số thực nhận. Bên mua xác nhận số LD phải trả.
- Đề xuất giá nhập theo bước **0,01 LD** và sổ số nguyên dùng **1.000.000 đơn vị nhỏ = 1 LD**. Với bước giá này, 2,5% luôn ra số nguyên đơn vị nhỏ. Lô giá 0,01 LD trừ đúng 0,00025 LD vào mỗi phần và người bán nhận 0,00950 LD. Hiển thị đủ chữ số cần thiết trong báo giá và biên nhận.
- Việc đổi đơn vị cần rà mọi luồng LD hiện có, bao gồm thưởng chiến dịch, giao dịch cũ, số dư, phát lại nhật ký và quy đổi devnet. Chuyển số dư có đối chiếu trước/sau, chạy lại an toàn, bảo toàn giá trị từng tài khoản. Đây là quyết định kỹ thuật đề xuất để có thể thử giá nhỏ với nguồn LD hiện tại.
- Khi đăng, đặt giữ đúng số lượng theo lô và giảm lượng khả dụng cho lò rèn và chuẩn bị chuyến. Khi mua, máy chủ khóa lệnh và số dư, kiểm lại người mua, quyền sở hữu, hạn lệnh, mốc mở và sức chứa nếu có. Chuyển hàng, ghi bút toán, chốt lệnh và phát biên nhận trong cùng một giao dịch dữ liệu.
- Hai người cùng mua hoặc một người mua đúng lúc chủ lô hủy chỉ có một kết quả hợp lệ. Yêu cầu gửi lại với cùng mã trả cùng biên nhận. Mất kết nối giữa chừng có thể tra lịch sử sau khi đăng nhập lại. Máy chủ chặn tự mua và ghi dấu các cặp mua bán lặp bất thường để xem lại.
- Mỗi lô mang mã nguồn, loại hàng, lượng, chủ sở hữu, quyền giao dịch, thời gian mở và liên kết đến biên nhận gốc. Người chơi thấy nguồn tóm tắt như vùng khai thác hoặc thành phẩm lò rèn. Nhật ký kiểm toán giữ đầy đủ lượng và thông tin đối chiếu.

## Solana devnet tùy chọn

Toàn bộ luồng đi chợ, thanh toán và nhận hàng có thể chạy bằng tài khoản game. Ví devnet dành cho nhóm muốn thử cổng chuyển Luna Dust trên trang chính thức. Ví giúp người chơi xác nhận quyền sở hữu địa chỉ, ký chuyển token thử và xem giao dịch đã xác nhận trên trình khám phá chuỗi. Sổ game quản lý số dư, kho và quyền mua bán. Giao dịch khoáng trong game có biên nhận game.

Đề xuất thử theo hai bước. Đầu tiên chạy chợ trên sổ nội bộ cho cả hai loại tài khoản. Sau khi đối chiếu sổ sạch, mở thử cổng nạp/rút cho một môi trường devnet biệt lập có quỹ token thử đối ứng. Nạp xác nhận địa chỉ gửi, mint, số lượng, mạng và giao dịch hoàn tất rồi ghi có đúng một lần. Rút giữ số dư trước, chỉ tất toán khi giao dịch chuyển đã được xác nhận. Tình trạng chưa rõ tiếp tục đối chiếu theo chữ ký. Trả lại phần giữ sau khi xác định giao dịch chuyển chắc chắn thất bại.

Cổng thử cần khớp số đơn vị game với số lẻ mint, đủ quỹ đối ứng cho toàn bộ số dư đủ điều kiện rút và các khoản đang chuyển, và khóa nạp/rút khi đối chiếu lệch. Ghi riêng phần đốt trong sổ và giao dịch đốt token devnet có xác nhận. Có thể dùng mô hình xác minh ví và xử lý giao dịch đã thử ở P9. Cổng LD cho chợ vật liệu là phần thiết kế mới. Dữ liệu và số dư devnet chỉ dùng ở devnet. [Bằng chứng luồng P9](evidence/P9_WEAPON_MARKET.md)

## Các mốc triển khai và câu hỏi cần chốt

| Mốc | Kết quả nghiệm thu | Câu hỏi thiết kế |
|---|---|---|
| **12.3a — Chợ trong game** | Hai tài khoản chưa liên kết ví mua bán khoáng và vật tư bằng LD. Đối chiếu hàng, số dư, phí và biên nhận sau mua, hủy, hết hạn, tranh mua và gửi lại yêu cầu. | Đã chốt mua trọn lô, giá cố định và lệnh 24 giờ. Theo dõi kích cỡ lô người chơi chọn trong đợt đo. |
| **12.3b — Nguồn hàng và số liệu** | Đối chiếu khóa thời gian, ngưỡng 3/6, quyền giao dịch từ lô co-op và chuỗi rèn. Thử kho có cả lô được bán và lô gắn tài khoản. Đo ít nhất hai tuần số liệu devnet. | Ngân sách số dư thử bao nhiêu là đủ? Có cần điều chỉnh phần thưởng chiến dịch sau khi đo mức thiếu LD và tỷ lệ khớp không? |
| **12.3c — Cổng devnet tùy chọn** | Một người có ví thử nạp, mua hàng từ người không ví, bán và rút thử. Gửi lại giao dịch cũ và giả lập sự cố kết nối để kiểm không ghi có hai lần. Đối chiếu sổ với quỹ dự trữ. | Điều kiện nạp/rút, phí và hạn mức nào được phép trong nhóm thử? Phần đốt nào sẽ đối chiếu trên chuỗi? |

Theo dõi theo từng loại hàng và từng tuần. Ghi giá trung vị, lượng khớp, thời gian chờ bán, số lượt hết hàng, lượng khoáng vào kho và lượng tiêu hao cho công thức. Tách chỉ số LD kiếm được trong dungeon, LD cấp thử, khoản thu phí và khoản đốt. Dùng mục tiêu cung/cầu P12.2 **0,9–1,1** để xem dữ liệu trước khi cân lại nguồn khoáng. Chốt mẫu số cầu và cách đo lượt muốn mua lúc hết hàng trước khi dùng tỷ lệ này để chỉnh sản lượng.
