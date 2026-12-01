# P12.3c — Thử nạp và rút LD cho Chợ Sanctuary

Luồng thử nằm ở [#418](https://github.com/TronkIshere/Luna-Dust/issues/418). Người chơi có ví chuyển token thử vào tài khoản game, dùng LD mua hàng của người chơi không ví, rồi rút LD còn lại. Chợ vẫn ghi biên nhận và phí trong sổ game. Phần đốt nội bộ giữ nguyên cách ghi của P12.3a. Đợt thử chưa gửi lệnh đốt token trên Solana.

## Chuẩn bị môi trường thử

- Dùng cơ sở dữ liệu riêng, tài khoản quỹ mới và mint thử riêng với sáu chữ số thập phân, không có extension. Adapter hiện có chấp nhận validator cục bộ hoặc RPC devnet chính thức khi cấu hình devnet đã được duyệt. Cấu hình mặc định tắt cổng.
- Bật `LUNA_MARKET_ENABLED`, `LUNA_MARKET_BRIDGE_ENABLED` và `LUNA_MARKET_BRIDGE_ISOLATED`. Cấu hình `luna.chain.enabled=true`, `luna.chain.adapter=solana` và các thuộc tính Solana theo môi trường thử. Đặt `luna.chain.solana.decimals=6`. Giữ khóa tài khoản quỹ ngoài repo. Cổng vũ khí P9 và việc tự mint thưởng dungeon vào ví được tắt trong môi trường này.
- Thêm ID tài khoản được mời vào `market_dust_bridge_accounts`. Dùng riêng một tài khoản đối tác chưa liên kết ví. Cả hai cần mở mốc Thợ và hàng đăng bán phải đủ điều kiện của chợ.
- Đối chiếu ban đầu qua `GET /admin/market/v1/bridge/reserve`. Quỹ thử phải đủ cho tổng LD người chơi, quỹ phí và các khoản rút đang giữ. LD cấp ngoài luồng nạp cũng cần đối ứng trước khi chuyển tiếp. Khoản dư có thể gồm tiền quỹ cấp trước, khoản đốt trong sổ và token đã đến quỹ đang chờ ghi có.

## Chạy một lượt

Mở `/wallet/market.html` trên máy chủ thử nghiệm bằng HTTPS hoặc trên localhost. Đăng nhập tài khoản được mời, liên kết ví nếu cần, rồi chọn ví Wallet Standard hỗ trợ giao dịch legacy trên Solana devnet. Bấm **Ký và nạp LD** để nhận bản giao dịch từ máy chủ và ký trong ví. Máy chủ kiểm tra chữ ký và nội dung giao dịch trước khi gửi. Biên nhận có nút kiểm tra lại khi devnet đang xử lý. Khu **Rút LD** tạo yêu cầu trả về địa chỉ đã liên kết.

Nếu lần gửi bị gián đoạn, dùng nút thử lại giao dịch đã ký để gửi đúng các byte đã lưu trên tab. Biên nhận giữ chữ ký để kiểm tra lại trên Solana Explorer. Tuyến API dưới đây dùng cho kiểm thử và đối chiếu.

| Bước | Hành động | Kết quả |
|---|---|---|
| Nạp | Gửi `POST /sanctuary/market/v1/bridge/deposits` với `amount_minor=4000000` và `Idempotency-Key`. Lấy giao dịch từ `GET /deposits/{id}/transaction` dưới cùng API, ký và gửi `POST` cùng đường dẫn với `blockhash` và `transaction` đã ký. | Ví ký chuyển 4 LD thử tới tài khoản quỹ. Mỗi báo giá mang memo riêng và chỉ nhận một chữ ký. |
| Xác nhận | Gửi `POST /sanctuary/market/v1/bridge/deposits/{id}/confirm` với chữ ký và giữ nguyên khóa cho lần gửi lại cùng yêu cầu. | Sau khi giao dịch đạt `finalized`, tài khoản game tăng 4 LD đúng một lần. |
| Mua hàng | Tài khoản không ví bán 4 Thạch anh giá 2 LD. Tài khoản có ví mua cả lô trong Chợ Sanctuary. | Người mua còn 2 LD, kho nhận đủ khoáng. Người bán nhận 1,90 LD, quỹ phí và phần đốt nội bộ mỗi bên 0,05 LD. |
| Rút | Gửi `POST /sanctuary/market/v1/bridge/withdrawals` với `amount_minor=1000000` và khóa yêu cầu. Dùng `GET /sanctuary/market/v1/bridge` để xem trạng thái. | Game giữ 1 LD. Máy chủ lưu chữ ký giao dịch trước khi phát. Khi hoàn tất, ví nhận 1 LD thử và số dư game còn 1 LD. |
| Đối chiếu | Dùng báo cáo quỹ và biên nhận game, đối chiếu chữ ký nạp/rút ở devnet. | Quỹ còn 3 LD thử khi bắt đầu từ quỹ và sổ bằng 0. Nghĩa vụ còn 2,95 LD, chênh 0,05 LD là khoản đốt chỉ ghi trong sổ game. |

Hạn mức thử mỗi lần là 0,01–100 LD và một lệnh rút đang giữ mỗi tài khoản. Khi mất phản hồi nạp, gửi lại chữ ký của giao dịch đã ký. Tạo báo giá khác cho một lượt nạp mới. Khoản rút có kết quả chưa rõ tiếp tục giữ trong sổ. Giao dịch thất bại hoặc hết hạn đã được xác định sẽ hoàn lại sau khi tài khoản trở về Sanctuary.

Luồng xác nhận dựa trên instruction `TransferChecked` và đọc giao dịch đã hoàn tất. [Solana Transfer Tokens](https://solana.com/docs/tokens/basics/transfer-tokens) · [Solana getTransaction](https://solana.com/docs/rpc/http/gettransaction)

## Kết quả ngày 01/12/2026

`MarketDustDevnetTest` chạy máy chủ và PostgreSQL cô lập, dùng ví thử nghiệm riêng và [mint Token-2022 sáu chữ số thập phân trên devnet](https://explorer.solana.com/address/E2dtdnwXEJvxYyzWM3ZFSDM8HtX2D2E5Hx3Q5rTjQ7Q8?cluster=devnet). Ví mua bắt đầu với 6 LD thử. Bài kiểm tra liên kết ví qua challenge, ký bản giao dịch do máy chủ tạo, đưa giao dịch tới devnet, mua một lô và xác minh khoản rút. Lô Thạch anh được chuẩn bị trong cơ sở dữ liệu thử với đủ thời gian mở khóa.

| Bước | Kết quả ghi nhận | Biên nhận |
|---|---|---|
| Nạp 4 LD | Game ghi có đúng một lần sau khi devnet hoàn tất ở slot `528160229`. | [Giao dịch nạp](https://explorer.solana.com/tx/2dprsCSDHkAdsvnPYwgNJ9s5bJVPJ9XP8pfDLFvtk1Yr9HxwY8DjJTogKcmYzmuUtJgJqUwT884J7qffht9sJ9e4?cluster=devnet) |
| Mua 4 Thạch anh | Lô số 1 bán hết với giá 2 LD. Người bán có 0 ví liên kết và nhận 1,90 LD. Kho người mua nhận đủ 4 Thạch anh. | [Biên nhận game](P12_3C_DEVNET_RECEIPT.json) |
| Rút 1 LD | Game ghi `paid` sau khi devnet hoàn tất ở slot `528160245`. Ví còn 3 LD thử và số dư game của người mua còn 1 LD. | [Giao dịch rút](https://explorer.solana.com/tx/8WDt1Ro1n8ovekXCjqTeHeer7ZFtyytfZ8QFtJC2mef1jhMznqrBiAKLFFF191aAcX3ywfvZ4q3YArraGogfs3s?cluster=devnet) |
| Đối chiếu | Quỹ có 3 LD và nghĩa vụ còn 2,95 LD. Chênh 0,05 LD khớp khoản đốt được ghi trong sổ game. | [Báo cáo quỹ](P12_3C_DEVNET_RECEIPT.json) |

Cả hai giao dịch được đọc lại từ RPC chính thức với `commitment=finalized`, đúng mint và đúng số lượng. Phần mua bán được xác minh qua API và kho đồ trong game. Bài kiểm thử này ký bằng khóa ví riêng qua cùng API của trang.

### Kiểm tra với tiện ích Phantom trên Chrome

Trang Quầy Luna Dust liên kết ví qua Phantom, mở cửa sổ ký của tiện ích và nạp 0,25 LD thử trên Solana devnet. Giao dịch hoàn tất ở slot `528167564` với phí mạng 0,00008 SOL thử nghiệm. Quầy hiển thị **Đã cộng vào chợ**. Đối chiếu với PostgreSQL cho thấy đúng một khoản nạp và số dư thử tăng từ 0 lên 0,25 LD. P12.3 đã qua kiểm tra nghiệm thu ở nhánh PR.

Phantom thêm thiết lập giá và giới hạn tài nguyên tính toán trước các lệnh nạp. Quầy chỉ chấp nhận các lệnh phí này với cấu trúc và hạn mức cho phép. Khi gửi và khi ghi có, máy chủ kiểm tra chữ ký, ví gửi, mint, đích nhận, số LD và memo. Mint dùng riêng cho lượt thử, nên Phantom hiển thị tên token là **Unknown**.

Để chạy lại, dùng `MarketDustDevnetTest` trong module `service`. Đặt `LUNA_MARKET_LIVE_DEVNET=true`, hai đường dẫn khóa ví thử nghiệm ngoài repo trong `LUNA_MARKET_DEVNET_AUTHORITY` và `LUNA_MARKET_DEVNET_BUYER`, cùng địa chỉ mint trong `LUNA_MARKET_DEVNET_MINT`. Cả hai ví cần SOL devnet và ví mua cần ít nhất 4 LD thử. `LUNA_MARKET_DEVNET_RECEIPT` là đường dẫn xuất JSON tùy chọn.

`MarketDustBridgeApiTest` và `SolanaFailureTest` kiểm tra luồng với PostgreSQL và JSON-RPC cục bộ, bao gồm xác thực chủ sở hữu, giao dịch bị sửa, gửi lại, hoàn tiền và quỹ thiếu đối ứng.
