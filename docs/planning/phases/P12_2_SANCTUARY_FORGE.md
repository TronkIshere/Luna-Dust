# P12.2 — Công thức lò rèn Hội Quán

Bản thiết kế đề xuất ngày 30/11/2026. Phí, sản lượng thành phẩm và hiệu ứng trang bị là giá trị để duyệt và thử cân bằng. Công thức dùng 20 khoáng vật trong [danh mục P12.1](P12_ITEMS_CRAFTING_AND_WEAPONS.md#p121--danh-mục-20-khoáng-vật-và-luật-chia-co-op). Tiến độ thiết kế được theo dõi ở [#409](https://github.com/TronkIshere/Luna-Dust/issues/409).

## Phạm vi và cách dùng lò

| Nhóm | Đợt 1 | Đợt 2 | Tổng |
|---|---:|---:|---:|
| Tinh luyện | 10 | 2 | 12 |
| Linh kiện | 5 | 3 | 8 |
| Vũ khí | 8 | 4 | 12 |
| Giáp và trang sức | 4 | 4 | 8 |
| Vật tư | 5 | 3 | 8 |
| **Tổng** | **32** | **16** | **48** |

Đợt 1 là mốc của milestone và dùng đủ 20 khoáng vật. Đợt 2 tăng lựa chọn sau khi đo mức tiêu thụ nguyên liệu ở đợt 1. Năm công thức vũ khí đầu cấp lại năm mẫu Common đang có của Canto I. Mỗi vũ khí hoặc món trang bị mới tạo một vật phẩm riêng. Lò rèn xử lý Common, Uncommon và Rare. Epic trở lên thuộc khám phá và phần thưởng.

1. Người chơi mở lò ở Hội Quán, chọn công thức rồi xem số lượng có trong kho, số còn thiếu, vị trí lấy khoáng và điều kiện mở. Thành phẩm hiển thị rõ phẩm chất, hiệu ứng và đánh đổi. Một mã trong cột nguyên liệu chỉ thành phẩm của công thức đó. Ví dụ L01 ×1 nghĩa là một phôi thép.
2. Người chơi chọn số mẻ. Mỗi mẻ trừ Vàng và nguyên liệu theo bảng, trả đúng loại và số lượng đã xem. Nguyên liệu trung gian dư vẫn ở kho. Tài khoản game đủ để vào lò và chế tạo.
3. Máy chủ kiểm tra công thức, điều kiện mở, sức chứa và số dư tại lúc xác nhận. Trừ đầu vào, ghi thành phẩm và ghi hóa đơn trong cùng giao dịch. Gửi lại cùng yêu cầu trả cùng hóa đơn. Vật phẩm có ID riêng và ghi người rèn, mã công thức, phiên bản công thức trong Chronicle.
4. Phí dùng **Vàng** vì thưởng Vàng trực tiếp theo đường tính thưởng Canto I hiện tại. Một lượt rút sớm sau ít nhất một trận thắng có 48 Vàng trước chi phí tiếp tế. Một lượt thuần khai khoáng có thể mang khoáng về mà hóa đơn thưởng Vàng vẫn bằng 0. [Kinh tế Canto I](../../ECONOMY_AND_ITEMS.md#gold-and-luna-dust-in-online-canto-i)

### Điều kiện mở

| Tên trong bảng | Điều kiện mở trên tài khoản |
|---|---|
| Cơ bản | Dùng được khi vào lò ở Hội Quán. |
| Thợ | Rút hợp lệ ít nhất một lần với khoáng trong kho. Rút qua trại nghỉ có thể mở mốc này. |
| Hài Cốt | Hạ Root-Mother, lấy vật chứng và hoàn tất rút Giếng Hài Cốt. |
| Trăng | Hạ Moonwatch Beast, lấy vật chứng và hoàn tất rút Moonwatch Temple. |
| Vỏ Triều | Hạ Tide-Eye Matriarch, lấy vật chứng và hoàn tất rút Riptide Caverns. |
| Neo Sâu | Hạ Tidewarden, lấy vật chứng và hoàn tất rút Tidewarden’s Grotto. |
| Lam | Hạ boss của một trong bốn dungeon, lấy vật chứng và hoàn tất rút ở Khó hoặc Địa ngục. |

Các mốc boss và Lam yêu cầu đã mở mốc Thợ. Tính các mốc theo kết quả chiến dịch đã lưu của từng tài khoản. Trong co-op, điều kiện mở xét theo kết quả rút của mỗi tài khoản. Công thức của đợt 2 xuất hiện khi nhóm công thức được phát hành và tài khoản đáp ứng mốc tương ứng.

## Tinh luyện

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Công dụng |
|---|---:|---|---|---|---:|---|
| L01 | 1 | Quặng sắt ×3 + Than đá ×1 | Phôi thép ×2 | Cơ bản | 4 | Nền cho lưỡi vũ khí, giáp tấm và hợp kim. |
| L02 | 1 | Quặng đồng ×3 + Than đá ×1 | Thỏi đồng ×2 | Cơ bản | 4 | Nền cho ngàm trượng, dụng cụ và trang sức. |
| L03 | 1 | Quặng đồng ×2 + Thiếc ×1 + Than đá ×1 | Phôi đồng thiếc ×2 | Thợ | 5 | Gia công miếng chêm, cán giáo và giáp vảy. |
| L04 | 1 | Quặng đồng ×2 + Kẽm ×1 + Than đá ×1 | Phôi đồng thau ×2 | Thợ | 5 | Làm khóa giáp, khớp và vành trang sức. |
| L05 | 1 | L01 ×1 + Niken ×1 + Than đá ×1 | Phôi thép niken ×2 | Thợ | 7 | Dùng cho lưỡi nhẹ và móc có độ đàn hồi. |
| L06 | 1 | L01 ×1 + Mangan ×1 + Than đá ×1 | Phôi thép mangan ×2 | Thợ | 7 | Tạo đầu búa và chốt chịu va đập. |
| L07 | 1 | Hàn the ×1 + Đá vôi ×1 | Trợ dung hàn ×2 | Thợ | 3 | Dùng ở mối ghép chịu lực và dẫn bạc. |
| L08 | 1 | Muối đá ×1 + Đá vôi ×1 | Muối tôi ×2 | Thợ | 3 | Tôi lưỡi mảnh và dùng trong vật tư hỗ trợ. |
| L09 | 1 | Bạc Vọng Trăng ×1 + Quặng đồng ×1 | Dây bạc vọng ×1 | Trăng | 8 | Tạo cạnh dẫn bạc và đường dẫn trên bùa. |
| L10 | 1 | Tinh Thạch Lam ×1 + Thạch anh ×1 | Phiến lam tinh luyện ×1 | Lam | 10 | Làm lõi dẫn cho trượng Rare và mặt dây. |
| L11 | 2 | Canxit Xương ×1 + Đá vôi ×1 | Chất đệm Canxit ×1 | Hài Cốt | 8 | Tạo nẹp gia cố và dụng cụ thu hồi. |
| L12 | 2 | Đá Vỏ Triều ×1 + Quặng đồng ×1 | Phiến Vỏ Triều ×1 | Vỏ Triều | 8 | Làm tấm mỏng chống ẩm cho khớp vũ khí. |

## Linh kiện

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Công dụng |
|---|---:|---|---|---|---:|---|
| K01 | 1 | L01 ×1 | Cụm lưỡi thép ×1 | Cơ bản | 3 | Lắp vào kiếm, song dao, cưa và giáo. |
| K02 | 1 | L02 ×1 | Ngàm dẫn đồng ×1 | Cơ bản | 3 | Lắp thấu kính và trượng. |
| K03 | 1 | L06 ×1 + Đá Neo Sâu ×1 | Đối trọng Neo Sâu ×1 | Neo Sâu | 8 | Dồn trọng lượng ra đầu búa. |
| K04 | 1 | L01 ×1 + Canxit Xương ×1 | Lót Canxit ×1 | Hài Cốt | 8 | Gia cố tay cầm cưa xương. |
| K05 | 1 | L10 ×1 + L02 ×1 | Lõi lam ×1 | Lam | 10 | Lắp trượng dẫn và mặt dây Rare. |
| K06 | 2 | L04 ×1 + L12 ×1 | Khớp giảm ẩm ×1 | Vỏ Triều | 7 | Giữ ổn định cơ cấu móc ở vùng nước. |
| K07 | 2 | L09 ×1 + L07 ×1 | Rãnh dẫn Bạc Vọng ×1 | Trăng | 8 | Dẫn lực từ ngàm đồng sang bùa. |
| K08 | 2 | Mica ×1 + Đá vôi ×1 | Phiến cách nhiệt ×1 | Thợ | 4 | Làm tấm che, lớp lót trượng và bấc đèn. |

## Vũ khí

V01–V05 dùng chỉ số và bộ kỹ năng của năm mẫu Common đang có. Theo thứ tự, chúng tạo các mẫu `canto1:knight_longsword`, `canto1:rogue_paired_knives`, `canto1:barber_bone_saw`, `canto1:dustreader_dust_lens` và `canto1:priestess_holy_rod`. Với vũ khí mới, cột cuối ghi vai trò và đánh đổi đề xuất. Chỉ số, hoạt ảnh, hạng đứng và tương thích kỹ năng chi tiết được duyệt ở phần thiết kế vũ khí.

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Vai trò và đánh đổi |
|---|---:|---|---|---|---:|---|
| V01 | 1 | K01 ×1 + L01 ×1 | Trường kiếm Knight ×1 · Common | Cơ bản | 12 | Mẫu tuyến trước cân bằng hiện có. |
| V02 | 1 | K01 ×2 | Song dao Rogue ×1 · Common | Cơ bản | 12 | Mẫu tận dụng cơ hội chí mạng từ đội hình của Rogue. |
| V03 | 1 | K01 ×1 + L02 ×1 | Cưa xương Barber Surgeon ×1 · Common | Cơ bản | 12 | Mẫu gây chảy máu kết hợp hỗ trợ sẵn có. |
| V04 | 1 | K02 ×1 + L02 ×1 | Thấu kính Dustreader ×1 · Common | Cơ bản | 12 | Mẫu dẫn phép sẵn có. |
| V05 | 1 | K02 ×1 + L02 ×1 | Trượng lễ Priestess ×1 · Common | Cơ bản | 12 | Mẫu hỗ trợ và hồi phục sẵn có. |
| V06 | 1 | K03 ×1 + L06 ×1 | Búa Neo Sâu (Knight) ×1 · Rare | Neo Sâu | 30 | Tăng cơ hội đẩy trên kỹ năng đẩy tương thích. Đánh đổi thứ tự ra tay và hệ số chí mạng. |
| V07 | 1 | L05 ×1 + L09 ×1 + L08 ×1 | Đoản kiếm Vọng Trăng (Rogue) ×1 · Rare | Trăng | 30 | Đánh chắc từ hàng giữa. Dồn sát thương chí mạng thấp hơn song dao. |
| V08 | 1 | K04 ×1 + K01 ×1 | Cưa Canxit (Barber Surgeon) ×1 · Rare | Hài Cốt | 30 | Tập trung áp lực chảy máu trên đòn tương thích. Sát thương đánh trực tiếp thấp hơn mẫu Common. |
| V09 | 2 | K01 ×1 + L03 ×1 + L08 ×1 | Giáo ngắn Đồng Thiếc (Knight) ×1 · Uncommon | Thợ | 20 | Tầm chạm mục tiêu xa hơn ở đòn đâm tương thích. Khả năng dồn lực vào đối thủ tuyến đầu thấp hơn búa. |
| V10 | 2 | K02 ×1 + L04 ×1 + K08 ×1 | Trượng Hộ Quang (Priestess) ×1 · Uncommon | Thợ | 18 | Chuyên bảo vệ trong những lượt đầu. Đánh đổi lượng hồi phục tức thì. |
| V11 | 2 | K06 ×1 + L05 ×1 + L07 ×1 | Móc Vỏ Triều (Barber Surgeon) ×1 · Rare | Vỏ Triều | 30 | Hỗ trợ kéo lệch đội hình trên đòn tương thích. Chảy máu yếu hơn cưa. |
| V12 | 2 | K05 ×1 + K08 ×1 + K02 ×1 | Trượng Lõi Lam (Dustreader) ×1 · Rare | Lam | 34 | Hỗ trợ kiểm soát trạng thái. Đánh đổi sát thương trực tiếp. |

## Giáp và trang sức

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Vai trò và đánh đổi |
|---|---:|---|---|---|---:|---|
| T01 | 1 | L01 ×1 + L04 ×1 | Giáp tấm Hội Quán ×1 · Uncommon | Thợ | 18 | Knight chịu đòn vật lý ổn định hơn, ra tay chậm hơn. |
| T02 | 1 | Ngọc hồng lựu ×1 + L02 ×1 | Nhẫn Hồng Lựu ×1 · Uncommon | Thợ | 14 | Trang sức cho tuyến trước, đổi một phần né tránh lấy kháng xô lệch. |
| T03 | 1 | Đá Vỏ Triều ×1 + L04 ×1 + L01 ×1 | Giáp Vỏ Triều ×1 · Rare | Vỏ Triều | 28 | Knight hoặc Barber Surgeon chống dịch chuyển tốt hơn. Chịu đòn vật lý thuần kém hơn giáp tấm. |
| T04 | 1 | K05 ×1 + L04 ×1 | Mặt Dây Lam ×1 · Rare | Lam | 26 | Giảm nguy cơ dính trạng thái ở đầu trận, đánh đổi tốc độ khởi đầu. |
| T05 | 2 | L03 ×1 + Mica ×1 + L08 ×1 | Giáp vảy đồng ×1 · Uncommon | Thợ | 18 | Giáp Rogue dễ đổi vị trí, chống đòn trực diện kém hơn đồ nặng. |
| T06 | 2 | K08 ×1 + L03 ×1 + L02 ×1 | Giáp phiến Mica ×1 · Uncommon | Thợ | 16 | Dustreader và Priestess có lựa chọn kháng trạng thái, với giảm sát thương vật lý thấp. |
| T07 | 2 | K07 ×1 + L02 ×1 | Bùa Vọng Trăng ×1 · Rare | Trăng | 24 | Trang sức ổn định đòn đầu ở ánh sáng thấp. Đánh đổi chí mạng sau lượt đầu. |
| T08 | 2 | L11 ×1 + L05 ×1 | Nẹp Rễ Xương ×1 · Rare | Hài Cốt | 24 | Trang sức chịu chảy máu tốt hơn. Giảm hiệu quả hồi phục nhận được. |

Cùng một hiệu ứng trang sức chỉ tính một lần trên một nhân vật. Tín hiệu đội hình và điều kiện ánh sáng phải hiện trước lúc xác nhận. Giá trị Rare ưu tiên vai trò chuyên biệt và giữ giới hạn hiệu ứng của boss.

## Vật tư

| Mã | Đợt | Nguyên liệu mỗi mẻ | Thành phẩm | Mở | Vàng | Công dụng đề xuất |
|---|---:|---|---|---|---:|---|
| D01 | 1 | Đá lửa ×1 + Than đá ×1 | Hộp mồi lửa ×2 | Cơ bản | 3 | Một hộp hồi 12 ánh sáng lúc thám hiểm. |
| D02 | 1 | L02 ×1 + L04 ×1 | Dụng cụ ×2 | Thợ | 5 | Cấp đúng vật tư Dụng cụ cho các tương tác chấp nhận nó. |
| D03 | 1 | L03 ×1 + L07 ×1 | Miếng chêm giáp ×2 | Thợ | 5 | Dùng khi chuẩn bị cho một nhân vật. Giảm tối đa 2 sát thương ở đòn vật lý đầu tiên trúng người đó trong chuyến đi. |
| D04 | 1 | Đá núi lửa ×1 + Muối đá ×1 | Đá mài núi lửa ×2 | Thợ | 5 | Dùng khi chuẩn bị. Đòn vật lý trúng đầu tiên của người dùng trong chuyến đi gây thêm 1 sát thương. |
| D05 | 1 | Mica ×1 + L08 ×1 | Bộ nẹp hành quân ×2 | Thợ | 5 | Một bộ hồi 3 HP cho người còn sống ngoài chiến đấu. Mỗi nhân vật dùng tối đa một lần mỗi chuyến. |
| D06 | 2 | L04 ×1 + L02 ×1 | Chìa đồng ×2 | Thợ | 6 | Cấp đúng vật tư Chìa khóa cho các tương tác chấp nhận nó. |
| D07 | 2 | K08 ×1 + Đá lửa ×1 | Bấc đèn Mica ×2 | Thợ | 6 | Một bấc hồi 20 ánh sáng lúc thám hiểm. |
| D08 | 2 | L11 ×1 + L04 ×1 | Kẹp gắp xương ×1 | Hài Cốt | 8 | Giảm 2 stress khi thực hiện một lần thu hồi trang bị hợp lệ, tới mức sàn 0. |

Các hiệu ứng chuẩn bị có một lần kích hoạt mỗi nhân vật và cùng loại chỉ có một hiệu lực. Mồi lửa và bấc áp dụng lên ánh sáng, giới hạn 100. Các trạm yêu cầu đúng Dầu đèn tiếp tục kiểm tra vật tư Dầu đèn. Miếng chêm giáp là vật tư chuẩn bị cho chuyến đi. Hệ sửa độ bền cần thiết kế riêng nếu sau này có hao mòn.

## Hai chuỗi rèn và chi phí chuyến đi

| Món | Quy trình | Khoáng thô thực trả | Vàng | Sản phẩm dư |
|---|---|---|---:|---|
| Trường kiếm Knight | L01 cho hai phôi thép. Dùng một phôi làm K01 và một phôi lắp V01. | Quặng sắt ×3 + Than đá ×1 | **19** | 0 |
| Búa Neo Sâu | L01 cho hai phôi thép. Một phôi đi vào L06 để tạo hai phôi mangan. Một phôi mangan đi vào K03 và phôi còn lại đi vào V06. | Quặng sắt ×3 + Than đá ×2 + Mangan ×1 + Đá Neo Sâu ×1 | **49** | Phôi thép ×1 |

Giếng Hài Cốt, Moonwatch Temple, Riptide Caverns và Tidewarden’s Grotto đều có sắt, đồng và than trước boss. Người đi solo rút hợp lệ sau khi lấy đủ một mạch sắt và một mạch than có đủ khoáng cho kiếm. Hai người cùng khai thác một mạch sắt 3–5 đơn vị nhận 1–3 mỗi người. Vì vậy một người có thể cần chuyến bổ sung hoặc mạch sắt khác. Ưu tiên đo số lượt thực tế có đủ nguyên liệu, theo dõi riêng solo và co-op.

Một người đi Khe Nứt Tidewarden có thể gom bốn loại khoáng của búa trên cùng tuyến nếu ghé P1, P3, P4 và vào V1 sau boss. Ở co-op, mạch Neo Sâu có thể chỉ cho 1 đơn vị mỗi lượt và phần lẻ luân phiên. V06 cần một đơn vị, nên vật chứng và Vàng có thể đủ trước khi mỗi tài khoản có phần Neo Sâu. Tinh Thạch Lam bắt đầu xuất hiện ở Khó và Địa ngục trên lối rút sau boss, phù hợp làm đường vào mốc Lam.

## Nghiệm thu thiết kế và cân bằng

- Kiểm đủ 48 mã, 32 mã đợt 1, cả 20 khoáng có đầu ra ngay ở đợt 1. Mỗi chuỗi nguyên liệu kết thúc ở khoáng thô, có đầu ra hữu ích và có thể thực hiện theo thứ tự mở công thức.
- Dùng kích thước mạch **20×15 px** đã duyệt khi đặt điểm kiểm thử trong dungeon. Sản lượng thử lấy theo P12.1 hiện tại. Sắt, đồng, than 3–5 đơn vị và 17 loại còn lại 1–3 đơn vị mỗi mạch. [Quyết định về kích thước mạch](https://github.com/TronkIshere/Luna-Dust/pull/408)
- Đo chi phí sau tiếp tế, số chuyến đến món Common đầu tiên, số dư trung gian và nhu cầu bổ sung theo dungeon. Mốc thử ban đầu là một chuyến đủ khoáng cho vũ khí Common ở solo và hai chuyến cho đa số tài khoản trong tổ đội khai thác cùng phòng. Chốt lại bằng dữ liệu chơi thật.
- Thử rèn khi thiếu đúng một khoáng, kho đầy, phí không đủ, hai lần xác nhận đồng thời và ngắt kết nối giữa lúc xác nhận. Đối chiếu số Vàng, tổng nguyên liệu và ID vật phẩm trước và sau.
- So sánh ít nhất một vũ khí Common và một Rare trong cùng vai trò đấu. Ghi số lượt, mục tiêu khống chế, sát thương và tác động của nhược điểm. Giao dịch, điều kiện chuyển lên ví và tỷ lệ thu hồi nguyên liệu sẽ được chốt theo các mốc kinh tế riêng.

## Câu hỏi cần chốt

1. Giữ mức **19 Vàng** cho chuỗi rèn một trường kiếm Common, hay giảm chi phí gia công mẻ đầu nếu người chơi thường phải ưu tiên mua vật tư?
2. Duyệt cách mở công thức Rare bằng một lượt diệt boss, lấy vật chứng và rút trọn vẹn, hay muốn một số công thức mở bằng bản vẽ tìm thấy tại chính dungeon đó?
3. Đoản kiếm Vọng Trăng cần Muối đá từ vùng triều. Có giữ công thức cần đi thêm vùng để tạo nhu cầu trao đổi nguyên liệu, hay muốn mọi vũ khí vùng có thể tự kiếm đủ trên tuyến của boss đó?
4. Xác nhận 32 công thức ở cột đợt 1. Các chỉ số định lượng của món Rare sẽ được so sánh theo cùng vai trò khi duyệt bộ vũ khí.
