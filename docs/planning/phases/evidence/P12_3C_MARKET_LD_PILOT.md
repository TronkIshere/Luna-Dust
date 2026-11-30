# P12.3c — Thử nạp và rút LD cho Chợ Sanctuary

Luồng thử nằm ở [#418](https://github.com/TronkIshere/Luna-Dust/issues/418). Người chơi có ví chuyển token thử vào tài khoản game, dùng LD mua hàng của người chơi không ví, rồi rút LD còn lại. Chợ vẫn ghi biên nhận và phí trong sổ game. Phần đốt nội bộ giữ nguyên cách ghi của P12.3a. Đợt thử chưa gửi lệnh đốt token trên Solana.

## Chuẩn bị môi trường thử

- Dùng cơ sở dữ liệu riêng, tài khoản quỹ mới và mint thử riêng với sáu chữ số thập phân, không có extension. Adapter hiện có chấp nhận validator cục bộ hoặc RPC devnet chính thức khi cấu hình devnet đã được duyệt. Cấu hình mặc định tắt cổng.
- Bật `LUNA_MARKET_ENABLED`, `LUNA_MARKET_BRIDGE_ENABLED` và `LUNA_MARKET_BRIDGE_ISOLATED`. Cấu hình `luna.chain.enabled=true`, `luna.chain.adapter=solana` và các thuộc tính Solana theo môi trường thử. Đặt `luna.chain.solana.decimals=6`. Giữ khóa tài khoản quỹ ngoài repo. Cổng vũ khí P9 và việc tự mint thưởng dungeon vào ví được tắt trong môi trường này.
- Thêm ID tài khoản được mời vào `market_dust_bridge_accounts`. Người được mời liên kết ví qua luồng hiện có. Dùng riêng một tài khoản đối tác chưa liên kết ví. Cả hai cần mở mốc Thợ và hàng đăng bán phải đủ điều kiện của chợ.
- Đối chiếu ban đầu qua `GET /admin/market/v1/bridge/reserve`. Quỹ thử phải đủ cho tổng LD người chơi, quỹ phí và các khoản rút đang giữ. LD cấp ngoài luồng nạp cũng cần đối ứng trước khi chuyển tiếp. Khoản dư có thể gồm tiền quỹ cấp trước, khoản đốt trong sổ và token đã đến quỹ đang chờ ghi có.

## Chạy một lượt

| Bước | Hành động | Kết quả |
|---|---|---|
| Nạp | Gửi `POST /sanctuary/market/v1/bridge/deposits` với `amount_minor=4000000` và `Idempotency-Key`. Ký một giao dịch legacy với đúng các instruction trong báo giá và lưu chữ ký. | Ví ký chuyển 4 LD thử tới tài khoản quỹ. Mỗi báo giá mang memo riêng. |
| Xác nhận | Gửi `POST /sanctuary/market/v1/bridge/deposits/{id}/confirm` với chữ ký và giữ nguyên khóa cho lần gửi lại cùng yêu cầu. | Sau khi giao dịch đạt `finalized`, tài khoản game tăng 4 LD đúng một lần. |
| Mua hàng | Tài khoản không ví bán 4 Thạch anh giá 2 LD. Tài khoản có ví mua cả lô trong Chợ Sanctuary. | Người mua còn 2 LD, kho nhận đủ khoáng. Người bán nhận 1,90 LD, quỹ phí và phần đốt nội bộ mỗi bên 0,05 LD. |
| Rút | Gửi `POST /sanctuary/market/v1/bridge/withdrawals` với `amount_minor=1000000` và khóa yêu cầu. Dùng `GET /sanctuary/market/v1/bridge` để xem trạng thái. | Game giữ 1 LD. Máy chủ lưu chữ ký giao dịch trước khi phát. Khi hoàn tất, ví nhận 1 LD thử và số dư game còn 1 LD. |
| Đối chiếu | Dùng báo cáo quỹ và biên nhận game, đối chiếu chữ ký nạp/rút ở devnet. | Quỹ còn 3 LD thử khi bắt đầu từ quỹ và sổ bằng 0. Nghĩa vụ còn 2,95 LD, chênh 0,05 LD là khoản đốt chỉ ghi trong sổ game. |

Hạn mức thử mỗi lần là 0,01–100 LD và một lệnh rút đang giữ mỗi tài khoản. Khi mất phản hồi nạp, gửi lại chữ ký của giao dịch đã ký. Tạo báo giá khác cho một lượt nạp mới. Khoản rút có kết quả chưa rõ tiếp tục giữ trong sổ. Giao dịch thất bại hoặc hết hạn đã được xác định sẽ hoàn lại sau khi tài khoản trở về Sanctuary.

Luồng xác nhận dựa trên instruction `TransferChecked` và đọc giao dịch đã hoàn tất. [Solana Transfer Tokens](https://solana.com/docs/tokens/basics/transfer-tokens) · [Solana getTransaction](https://solana.com/docs/rpc/http/gettransaction)

## Bằng chứng hiện có

`MarketDustBridgeApiTest` chạy máy chủ và PostgreSQL thật với Solana mô phỏng. Bài kiểm tra đi trọn chuỗi nạp, mua của người không ví, rút và đối chiếu sau khi mất phản hồi hoặc lệnh thất bại. `SolanaFailureTest` kiểm chứng adapter với JSON-RPC cục bộ. Chữ ký devnet thật và trang ký nạp bằng ví trình duyệt đang chờ môi trường thử đủ điều kiện.
