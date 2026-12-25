# Luna Dust · #519 · Tần suất đi dungeon

## Mở và chạy lại

- Mở index.html trong trình duyệt. Có thể thay số chuyến, thời lượng, số người, luật mở đợt và tải CSV từng khoảng yên. HTML tự chứa mã và cấu hình lúc đóng gói.
- Dùng Node.js 24, chạy `node simulate.js --full` tại thư mục giải nén. Lệnh ghi lại summary.csv, duration.csv, boundary.csv và bốn bảng sensitivity. Chạy không có --full sẽ bỏ phần độ nhạy. Cấu hình CLI dùng trial.json cạnh mã hoặc tệp của máy chủ khi chạy trong kho. Lựa chọn mới nằm trong opening. Không sửa cấu hình nhúng trong HTML khi sửa tệp JSON.
- Trong ZIP, thư mục java có mã WorldCycles, WorldDirector và WorldCyclesTest từ máy chủ, các bản nâng cấp V42/V43, cấu hình, Maven Wrapper và bảng phụ tối thiểu để chạy riêng. Bật Docker, dùng JDK 25 và chạy `./mvnw.cmd test` trong thư mục java trên Windows, hoặc `sh mvnw test` trên Linux. Lần đầu cần tải phụ thuộc và ảnh postgres:18.7. Chỉ chạy trên cơ sở dữ liệu kiểm thử tạm. Bộ này kiểm tra 11 trường hợp của Director. Không chứa trò chơi hay 45 bài kiểm tra tích hợp khác. Cấu hình trong java/src/main/resources/director riêng với trial.json cạnh mô phỏng.
- measure.sql là hai truy vấn tổng hợp chỉ đọc cho máy chủ có dữ liệu thật trong 28 ngày lịch đã khép lại. Tính số lượt xuất phát trên mỗi tài khoản có đi dungeon trong ngày, sau đó tách thời gian tham gia theo dungeon, solo/co-op và kết quả. Thời gian này gồm thời gian chờ và mất kết nối. Đếm theo người tham gia. Không coi chuyến dở là hoàn thành.

## Thời lượng và tần suất

P11 nhắm 60–75 phút trên tuyến chính. #403 không lưu thời gian từng lượt người thật. Phiên bản EXPLORE_AND_FIGHT bỏ các trạm chờ bắt buộc cũ. Không dùng ngân sách trạm 62–66 phút làm số liệu gameplay hiện tại. Dự kiến người có chơi dungeon đi 1–2 chuyến/ngày, thử thêm 3 và 5. Bình thường mô phỏng 60, 90, 120 phút với xác suất bằng nhau. duration.csv thay riêng thời lượng ở 1 chuyến/ngày. Đây là giả định, không phải đo người thật.

## Luật 519.1 đã duyệt

Đã chốt thiết kế và cấu hình mô phỏng trong [hồ sơ #519](../../../docs/planning/execution/P12_4_519_WORLD_DIRECTOR.md). Có thể kiểm tra lại số liệu sau. Việc duyệt 519.1 không bật lịch máy chủ hay phát thưởng 519.3.

1. S = max(1, tổng lượt người xuất phát trong vùng của 7 ngày lịch trước / 7 / 4). Một đội hai người đi ba lần tạo sáu lượt và hai người riêng biệt trong ngày. Cùng mạch và cùng hợp đồng chỉ đóng góp một lần cho cả đội. S điều chỉnh cường độ, không tăng hạn mức Dust. Chốt S khi mở đợt cho săn và cứu hộ. Đào dùng số liệu ngày hiện tại.
2. Số người cho luật mở là trung bình người đi dungeon mỗi ngày toàn thế giới trong bảy ngày đã khép, mỗi tài khoản tính một lần mỗi ngày. Chọn múi giờ Asia/Ho_Chi_Minh cho bản thử. Dưới 8, giữ tối đa Trỗi dậy, vẫn đánh boss thường, không tự ghi thất bại. Từ 8 đến dưới 30, mở khi có lượt vào đúng vùng trong 90 phút vừa qua. Từ 30, chỉ mở trong 10:00–18:00, bao gồm hai đầu mốc. Giờ này không kết thúc một đợt đang chạy. Máy chủ mới cần đủ lịch sử hoạt động để vượt ngưỡng. Mô phỏng dùng dân số cố định, mỗi ngày tất cả đều xuất phát.
3. Chỉ một đợt toàn thế giới, nghỉ 16 giờ sau khi đóng. Ưu tiên vùng đủ điều kiện đã vượt 80 liên tục lâu nhất. Rơi dưới 80 thì mất lượt. Mô phỏng xoay vòng khi bằng nhau, máy chủ ưu tiên vùng lâu nhất chưa được mở, sau đó tới mã vùng. Đợt kéo dài tối thiểu 3 giờ, tối đa 20 giờ khi vùng có dưới 5 người/ngày, 12 giờ nếu đông hơn.
4. Đội vào trước vẫn góp công nếu máy chủ quyết toán thành công giấy săn đúng vùng, đúng chu kỳ trong khoảng [lúc mở, hạn chót). Giữ nguyên điều kiện xuất phát và tiền gốc. Chỉ cứu hộ và đào không thể tự dập đợt. Trở về quá hạn vẫn có thể nhận tiền hợp đồng gốc. Ghi nhận theo lúc quyết toán hiện có, chưa chứng minh thời điểm hạ boss. Đề nghị trước khi trả thêm 25 vàng phải xác nhận hạ boss trong đợt để tránh giữ chiến lợi phẩm chờ nộp. Tối đa một lần mỗi tài khoản mỗi chu kỳ, kể cả khi offline. Chưa kích hoạt thưởng #519.3.
5. Tính từng bước 30 phút theo thứ tự thời gian. Máy chủ chặn ở deadline cả khi bộ chạy đến muộn. Mỗi lần chạy bù tối đa 48 bước, khóa toàn cục trước khóa vùng. Nếu chạy muộn thì lần sau tiếp tục từ mốc đã lưu. Mặc định lịch luna.director.cron tắt. Lần bật đầu chỉ xử lý bước 30 phút vừa khép, không tái hiện các đợt trước khi bật.
6. Mỗi giờ ngoài đợt tăng 0,69 × (1 − áp lực/140). Sau thắng đặt 5 và tăng ở 12% tốc độ trong 42 giờ. Sau thua đặt 40 và tăng ở 220% tốc độ trong 96 giờ hoặc tới đợt kế. Trong đợt tự giảm 18 điểm trải đều cửa sổ. Dập khi có săn thắng, đủ 3 giờ và điểm ≤55. Săn sớm giảm theo 4/S, cứu hộ 3/S, săn trong đợt 19/√S, nhân áp lực/80. Hệ số giảm dần cho từng lần săn là 1/(1+0,32 × số lần săn gần đây trong 2 giờ). Mỗi mạch tăng 0,48 × (1 − áp lực/100)/S, tối đa 4 mạch có tác động mỗi chuyến. Luật 2 Dust mỗi mạch và ngân sách 10/30/60/110 không thay đổi.

## Kiểm tra lại với luật tờ săn thật (2026-12-25)

Bản đã duyệt cho mọi chuyến một giấy săn. Máy chủ chỉ có một tờ xoay vòng sáu giờ và một tờ Bùng phát, mỗi tờ trả mỗi người một lần. `papers` trong simulate.js chọn luật: `all` là bản đã duyệt và vẫn là mặc định, `board` chỉ tính chuyến có tờ, `credit` giống `board` nhưng mọi lần hạ boss và rút trọn vẹn được quyết toán trong đợt đều góp công, tiền không đổi. study.js ghi papers.csv. Bảng dưới là phần trăm số đợt ở Giếng được dập, 200 lần lặp.

| Người | Chuyến/ngày | all | board | credit |
|---:|---:|---:|---:|---:|
| 8 | 1 | 44,4 | 16,1 | 40,8 |
| 10 | 1 | 56,0 | 23,1 | 50,7 |
| 10 | 2 | 81,5 | 57,5 | 78,2 |
| 20 | 1 | 74,5 | 46,3 | 71,8 |
| 30 | 1 | 68,0 | 50,4 | 52,1 |
| 30 | 2 | 73,9 | 60,2 | 68,2 |
| 100 | 1 | 90,5 | 86,3 | 89,2 |

Dưới 30 người, đợt mở trong 90 phút sau khi có đội vào vùng. Đội đó xuất phát trước khi có tờ Bùng phát nên không góp công theo `board`. Chỉ tính thêm các chuyến xuất phát trong đợt của người đã nhận thưởng gần như không đổi kết quả khi mỗi người đi một chuyến. `credit` thay yêu cầu giấy săn ở điều 4 và là luật máy chủ dùng từ 2026-12-25. Mô phỏng vẫn giả định đội luôn nhận tờ có sẵn và không tính việc thử lại tờ xoay vòng sau khi thua cần tờ phát lại.

## Đọc CSV

Mỗi lần lặp có 21 ngày làm nóng, 90 ngày đo, 42 ngày theo dõi. Cùng hạt giống cho các biến thể trong một nhóm. Trong summary.csv mỗi dòng dùng 200 lần lặp. well, temple, cave, grotto là số đợt bắt đầu ở từng vùng. closed, cleared và clear_pct đo số đợt ở Giếng bắt đầu trong kỳ và phần được dập. any_region_pct là phần trăm thời gian của cả thế giới có ít nhất một vùng Bùng phát. Tỷ số lấy trung bình khoảng yên sau thắng chia trung bình sau thua, tính theo các đợt kết thúc trong kỳ ở Giếng, kể cả thời gian chờ. Ô trống là không đủ cả hai nhóm. Mỗi chuyến cơ bản là hai người, chọn đều giữa bốn vùng, lặp lại cùng vùng. Giả định 60% số chuyến thành công và mọi đội đều có giấy, 20% lượt trước đợt là cứu hộ. Mô phỏng gộp mạch vào lúc xuất phát, máy chủ chỉ ghi khi đào xong. Mô hình chưa đo hành vi thật hoặc đoàn 7–8 người.

- players, departures giữ cách đặt lịch của bản gửi để đối chiếu, cho phép trùng giờ. Tái chạy mã người dùng khớp 51 dòng CSV. Hai nhóm đối chứng của script mới khớp 24 dòng tương ứng tại 10/30/100 người.
- proposed đặt riêng khung 2 giờ cho từng lượt của một đội, nếu trùng thì tìm khung khác có thể xếp trọn trong ngày. Việc dời lịch có thể đổi phân bố giờ cao điểm. no_hours, no_presence, no_inside tắt riêng khung giờ, điều kiện có người vừa đến và quyền góp công của đội đang đi.
- 10 người, một chuyến, có điều kiện vừa đến thì Bùng phát chiếm 29,89% thời gian thay vì 45,36% khi bỏ điều kiện này. Nếu bỏ quyền góp công của đội vào trước, tỷ lệ dập tụt từ 56,05% còn 27,03% số đợt. Với 30 người, giới hạn giờ nâng tỷ lệ dập từ 64,78% lên 68,01%.
- Mỗi sensitivity-N.csv đổi từng hệ số trong 24 hệ số áp lực ±20%, 16 lần lặp mỗi cấu hình. Không thay đổi ngưỡng dân số và giờ mở trong nhóm này. 10/30/100 người và 1 chuyến vẫn đạt 144/144. Với cả 4 tần suất ở ba nhóm đó, 541/576 đủ dữ liệu và đạt 2×, 35 cấu hình không có đủ hai kết quả. Nhóm 8 người thử riêng có một biến thể 1,92× khi vào ở 64. boundary.csv kiểm lại cùng biến thể với 200 lần lặp đạt 2,18×. Giữ cả hai kết quả để kiểm tra lại sau khi có thêm dữ liệu.
- 100 người, 5 chuyến còn Bùng phát 13,37% thời gian nhưng dập được 1.834/1.839 đợt. Chỉ có năm khoảng sau thua, tỷ số chưa đáng tin cậy. Nên kiểm tra phản ứng khi tỷ lệ nhận giấy săn thấp hơn và khi số lần đi phân bố không đều trước khi đổi ngưỡng 55.
