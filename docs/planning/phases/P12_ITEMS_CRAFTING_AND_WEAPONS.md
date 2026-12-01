# P12 — Item, crafting và vũ khí

P12 bắt đầu từ khoáng vật lấy trong dungeon và mang về kho Hội Quán. Người chơi tham gia bằng tài khoản game, với cùng quy tắc khai thác và chia đồ.

[Milestone P12](https://github.com/TronkIshere/Luna-Dust/milestone/14) · [Danh mục #405](https://github.com/TronkIshere/Luna-Dust/issues/405) · [Khai thác #406](https://github.com/TronkIshere/Luna-Dust/issues/406)

## P12.1 — Danh mục khoáng vật và luật chia co-op

Thiết kế đã chốt cho P12.1. Các điểm khai thác dưới đây là vị trí để triển khai. Mỗi điểm bám theo ID phòng qua các biến thể và được đặt lên ô đi được của bố cục hiện hành.

### Nguồn và công dụng ở lò rèn

**Giếng** là Giếng Hài Cốt, **Đền** là Moonwatch Temple, **Hang** là Hang Triều Xoáy và **Khe** là Tidewarden’s Grotto. Cột “Điểm kiếm” chỉ các phòng đủ điều kiện đặt mạch hoặc kho chứa. Ví dụ, Giếng P1 là Phòng Tượng Rỗng, Đền P3 là Ban Công Không Mái, Hang P3 là Hốc Thu Gom Vỏ và Khe P4 là Hòm Người Giữ Neo.

| # | Khoáng vật | Điểm kiếm | Đầu ra ở lò rèn |
|---:|---|---|---|
| 1 | Quặng sắt | Giếng P1, Đền P1, Hang P2, Khe P3 | Phôi thép cho kiếm một tay Knight và thân cưa xương Barber Surgeon. |
| 2 | Quặng đồng | Giếng P4, Đền P1, Hang P1, Khe P1 | Thỏi đồng, ngàm trượng dẫn Dustreader và phôi đồng thiếc. |
| 3 | Thiếc | Giếng P2, Đền P2, Hang P2 | Phôi đồng thiếc cho cán giáo ngắn và vòng nối lư đồng. |
| 4 | Than đá | Giếng P3, Đền P1, Hang P1, Khe P1 | Nhiên liệu lò cho phôi thép và mẻ sửa chữa trang bị. |
| 5 | Đá vôi | Giếng P6, Hang P3, Khe P4 | Trợ dung cơ bản để tinh luyện phôi thép và hợp kim đồng. |
| 6 | Kẽm | Đền P2, Hang P1 | Phôi đồng thau cho khóa giáp và chụp cán chống ẩm. |
| 7 | Niken | Đền P4, Khe P3 | Phôi thép niken cho thân cưa xương và khung búa chiến. |
| 8 | Mangan | Giếng P3, Khe P4 | Phôi thép mangan cho đầu búa chiến chịu va đập và chốt giáp. |
| 9 | Hàn the | Đền P2, Hang P2 | Chất trợ dung cho mẻ hàn lưỡi dao và ngàm linh kiện hiếm. |
| 10 | Muối đá | Hang P2, Khe P2 | Muối tôi dùng trong công thức lưỡi đoản kiếm và đầu dao ném. |
| 11 | Thạch anh | Giếng P4, Đền P3 | Lõi dẫn cho trượng Dustreader và mặt trang sức dò dấu. |
| 12 | Đá núi lửa | Giếng P5, Khe P4 | Mảnh lưỡi sắc cho song dao Rogue và dao mổ Barber Surgeon. |
| 13 | Đá lửa | Giếng P1, Hang P3 | Cụm đánh lửa cho bộ đèn và vật tư khởi hành. |
| 14 | Mica | Đền P3, Khe P1 | Tấm che đèn và lớp cách ly cho linh kiện lư đồng. |
| 15 | Ngọc hồng lựu | Giếng P6, Đền P5 | Mặt trang sức tuyến trước và đối trọng chuôi kiếm. Đền P5 nằm sau boss. |
| 16 | Canxit Xương | Giếng B2, Khoang Vật Chứng sau Root-Mother | Linh kiện đệm cho cưa xương và đầu búa. |
| 17 | Bạc Vọng Trăng | Đền V1, Điện Bức Khắc Ngước Trời sau Moonwatch Beast | Dây dẫn bạc cho trượng Dustreader và đai chuôi song dao Rogue. |
| 18 | Đá Vỏ Triều | Hang V1, Bệ Vỏ Nứt sau Tide-Eye Matriarch | Tấm bọc giáp chống ẩm và ốp cán móc phẫu thuật. |
| 19 | Đá Neo Sâu | Khe V1, Bệ Niêm Phong sau Tidewarden | Đối trọng cho búa chiến và ngàm giữ giáo ngắn. |
| 20 | Tinh Thạch Lam | Giếng X1, Đền R1, Hang R1 và Khe R1, trên đường rút sau boss ở Khó và Địa ngục | Lõi lam cho trượng dẫn và mặt trang sức bậc Rare. |
| 21 | Nguyệt Lộ Thạch | Giếng P4, Đền P3, Hang P3, Khe P4 khi ánh sáng dưới 50 | Hít trực tiếp trong chuyến hoặc tinh luyện thành Nguyệt Lộ tinh cho thuốc. |

- Nguyệt Lộ Thạch có 1–3 đơn vị mỗi mạch và chia theo luật co-op bên dưới. Phần quặng thô mang về khóa theo tài khoản và bay hơi sau ba chuyến kết thúc tiếp theo. Xem [thiết kế Nguyệt Lộ Thạch](P12_2_SANCTUARY_FORGE.md#nguyệt-lộ-thạch).
- Sắt, đồng và than có nguồn trước boss ở cả bốn tuyến. Mỗi lượt bảo đảm có một điểm cho mỗi loại trong nhóm ba này trước boss. Bản vẽ trang bị khởi đầu dùng nhóm vật liệu nền, nên đội có thể chọn dungeon phù hợp.
- Bốn khoáng vật vùng có một điểm cố định theo ID phòng sau boss ở mọi độ khó. Tinh Thạch Lam có một điểm tại đoạn rút cuối ở Khó và Địa ngục. Hoàn tất vật chứng theo luật dungeon hiện tại để đi tới điểm cuối này.
- Mỗi điểm có một lượng cố định cho cả lượt, khóa theo ID chiến dịch và ID điểm. Đổi lối, sinh lại hình học phòng, rớt mạng và quái tiếp viện giữ nguyên lượng còn lại. Kết quả công thức trong bảng là đầu ra thiết kế. Định lượng mạch, tỉ lệ xuất hiện của các mạch phụ và số đơn vị cho từng công thức sẽ được cân ở P12.2.

### Chia khoáng vật trong chuyến co-op

1. **Chia theo tài khoản.** Khi khai thác thành công lần đầu, máy chủ chốt phần của hai tài khoản còn trong chiến dịch và cùng phòng. Chia đôi theo từng loại khoáng vật. Phần lẻ luân phiên cho cùng cặp tài khoản và cùng khoáng vật, lưu qua các chiến dịch và giữ thứ tự khi đổi trưởng nhóm. Lần đầu máy chủ chọn người nhận theo cặp và loại khoáng vật. Người bấm khai thác và trạng thái ví không ảnh hưởng kết quả.
2. **Nhặt đến sức chứa.** Một chồng trong túi có tối đa **10 đơn vị cùng loại**, dùng chung giới hạn **16 ô túi** với trang bị và vật tư. Hệ thống lấp chồng đang có trước. Kho Hội Quán sau khi gửi về xếp tối đa **99 đơn vị cùng loại mỗi chồng**. Phần chưa nhặt vì túi đầy nằm lại tại điểm và giữ tên người nhận. Người đó có thể quay lại nhặt sau khi giải phóng ô. Nếu lần đầu cả hai phần đã chia đều không nhặt được đơn vị nào, điểm giữ nguyên và lượt nhận phần lẻ chưa đổi.
3. **Ghi nhận kết quả một lần.** Hai người cùng bấm, gửi lại yêu cầu hoặc ngắt kết nối giữa thao tác vẫn nhận cùng kết quả đã ghi. Người mất kết nối còn được máy chủ giữ trong phòng vẫn có phần. Nếu một tài khoản đã rời chiến dịch, khoáng vật ở các điểm chưa khai thác thuộc về tài khoản còn lại. Phần đã chia ở điểm cũ tiếp tục gắn với người nhận ban đầu.
4. **Giữ đồ theo kết quả của từng tài khoản.** Khoáng đã nằm trong túi được gửi về Hội Quán khi hoàn tất hoặc rút sớm qua lối hợp lệ. Bỏ chạy khẩn cấp hoặc cả nhóm nhân vật của tài khoản bị hạ làm mất khoáng nhặt trong lượt của tài khoản đó. Phần để lại tại điểm hết hiệu lực khi người nhận kết thúc lượt. [Quy tắc giữ đồ khi rút](../../ECONOMY_AND_ITEMS.md#35-item-loss-and-burning-rules-d-06-confirmed-at-g1-revised-by-d-39-on-2026-11-26)

Ví dụ một mạch có **5 Quặng sắt**. Nếu đến lượt An nhận phần lẻ, An có **3** và Bình có **2**. Túi An chỉ còn chỗ cho 1 thì An nhặt 1, 2 đơn vị vẫn dành cho An ở mạch và Bình nhặt 2. Ở mạch Quặng sắt lẻ tiếp theo của cùng cặp, Bình nhận phần lẻ.

**Tiêu chí nghiệm thu khi triển khai.** Kiểm tra cả 21 loại có nguồn hợp lệ và đầu ra ở lò rèn. Kiểm tra lối tới và lối ra khỏi điểm khai thác trong cả bốn độ khó. Hai người bấm đồng thời chỉ nhận một lượng chung. Thử lần lượt số chẵn, số lẻ, túi đầy một hoặc hai bên, đổi trưởng nhóm, kết nối lại, đổi bố cục Địa ngục và một người rút sớm. Đối chiếu tổng số đã nhặt, số còn ở điểm và số chưa nhặt đã hết hiệu lực với lượng ban đầu. Kho Hội Quán chỉ nhận đúng phần đã đem ra hợp lệ.

### Đối chiếu phòng nguồn

Danh mục có 21 khoáng vật và 50 cặp khoáng vật–phòng, ứng với 26 phòng trong dữ liệu P11. Giếng Hài Cốt và Moonwatch Temple có 13 cặp mỗi nơi. Hang Triều Xoáy và Tidewarden’s Grotto có 12 cặp mỗi nơi. Mỗi mã phòng trong bảng có mặt trong dữ liệu bản đồ và bản dịch tiếng Việt ở bản P11 `6c8bb24`. [Dữ liệu bản đồ P11](https://github.com/TronkIshere/Luna-Dust/tree/6c8bb246eaf0450f823ecedd8e83ffbea1f358c6/game/assets/maps)

Khi tích hợp, #406 sẽ kiểm tra vị trí đặt mạch thực tế và đường về qua mọi độ khó. Định lượng mạch và chi phí công thức được cân trong quá trình làm lò rèn.

## P12.2 — Lò rèn và công thức

[Bản thiết kế lò rèn Hội Quán](P12_2_SANCTUARY_FORGE.md) ghi 65 công thức dùng 21 khoáng vật, gồm 52 ở đợt 1 và 13 ở đợt 2. Thiết kế bổ sung bảo dưỡng, chợ devnet và mục tiêu cân bằng cho từng độ khó.
