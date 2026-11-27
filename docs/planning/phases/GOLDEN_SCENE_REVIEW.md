# Nghiệm thu bốn cảnh mẫu · Canto I V3.0

> Vòng kiểm tiếp theo có hội quán online và tuyến mặt đất an toàn. Xem [Rà map và hội quán MMO](CANTO_I_MMO_MAP_REVIEW.md).

**Trạng thái Milestone D · Chưa qua cổng hình ảnh.** Đã render, xem trực tiếp, so sánh với baseline `344ed1e`, sửa rồi render lại. Kết quả gameplay và kiểm ảnh ghi riêng để không nhầm tính hợp lệ của dữ liệu với chất lượng hình ảnh.

[Bốn cặp trước và sau tại 640×360](../../../art/ref/environment/canto-v3/before-after.png) · [Bảng tỷ lệ 1×](../../../art/ref/environment/canto-v3/scale.png) · [Hồ Tidecaves trong chuyến săn, seed 1](../../../art/ref/environment/canto-v3/tidecaves-gameplay.png)

| Cảnh | Đã thay và kiểm tra | Vấn đề còn thấy khi xem ở 1× |
| --- | --- | --- |
| A · Z0 | Có dải đá khô–mặt vách–bờ ẩm–biển. Giữ kiếm, giáp, vũng, Dust và cổng. Sửa contour sau khi kiểm chân chạm mép vách. | Các mảng đá lặp lộ ở mặt bằng từ điểm thức tỉnh. Đoạn vách bên trái chưa cho cảm giác độ cao rõ, còn thiếu một nhịp tiền cảnh để dẫn mắt dọc bờ. |
| B · Z4 | Cửa và mái nhà scale cạnh actor, cụm đường lát đi tây–đông, móng rời, nhà nguyện, quầy, bàn và ghế. Lối tây, lối sang hall và lối Expedition đều qua test. | Góc tiếp cận từ Z3 nhìn thấy nhà, nhưng khoảng hở lớn giữa cụm nhà và sân dịch vụ vẫn đọc như nền đá. Cần mái/tường tiếp đoạn, vật sinh hoạt và NPC nhìn rõ trong cùng một khung chơi. Julian trên bảng vẫn dùng art legacy. |
| C · Z5 | Ván nhỏ hơn, lò gắn vào dải tường, trạng thái nguội và bật lửa đã render trong campaign. Đã kiểm lối hồi về Z4 và tương tác lò. | Chưa có nhịp cột/xà, bóng tiếp xúc và occlusion đủ rõ để đọc sàn là một hội quán có kết cấu. Điểm lửa hiện còn rất nhỏ ở đúng camera. |
| D · Tidecaves Pool | Hồ liền bờ, lớp nước sâu và đá ẩm tách rõ. Kiểm cả bốn socket, cặp hướng, lần cập nhật cùng phòng và chặn bước vào nước. | Nhìn ra hồ hang và khác Sanctuary, nhưng thiếu landmark cùng câu chuyện tại chỗ. Cặp trước và sau dùng cùng projection fixture. Đã gặp phòng này ở seed 1 trong chuyến Tide-Eye Matriarch và phát hiện panel hành trang che một phần hồ. Đưa hồ vào khung bên trái panel để giữ rõ cửa và lối quanh hồ. |

## Chấm 15 tiêu chí ở camera 1×

Điểm dưới đây dùng để ưu tiên sửa. So với mục tiêu tham khảo trung bình 8/10, cả bốn cảnh vẫn chưa đạt. Cột cuối chỉ ra bằng chứng chấm từ cặp ảnh trên, màn chơi và log kiểm thử.

| Tiêu chí | A | B | C | D | Bằng chứng |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| Bản sắc vùng | 7 | 5 | 6 | 7 | Bờ biển và hồ hiện rõ. Góc vào Z4 chỉ hiện một mặt tiền. |
| Bố cục | 6 | 4 | 5 | 7 | Z4 trống giữa các cụm. Đường quanh hồ phân nhánh rõ hơn. |
| Địa hình | 7 | 6 | 7 | 7 | Z0 nối từ bờ ẩm tới biển, nhưng bậc cao độ còn mỏng. |
| Kiến trúc | 6 | 5 | 5 | 6 | Có chân móng và tường hội quán, còn thiếu kết cấu đứng có chiều sâu. |
| Tỷ lệ | 8 | 8 | 8 | 8 | Bảng 1× đặt đồ gỗ, cửa và mốc đo cạnh hai nhân vật. |
| Pixel | 8 | 8 | 8 | 8 | 19 PNG đúng hard alpha và palette. Godot nearest ở 640×360. |
| Phép chiếu | 7 | 7 | 7 | 7 | Thấy mặt đứng của props, nhưng mép vách và tường vẫn nhìn hơi phẳng. |
| Vật liệu | 7 | 7 | 7 | 7 | Đá ẩm, đá lát, gỗ và nước đọc khác nhau. Họa tiết đá lặp dễ thấy ở A. |
| Ghép lớp | 6 | 5 | 6 | 7 | Có Y-sort và bờ nước, còn thiếu bóng tiếp xúc và tiền cảnh tự nhiên. |
| Phân cấp thị giác | 6 | 5 | 6 | 5 | Có lò hoặc biển làm mốc nhưng hồ thiếu điểm dẫn mắt ngoài vùng nước tối. |
| Ánh sáng | 5 | 5 | 5 | 7 | Lửa ở C còn nhỏ. Đèn nhân vật và fog theo band thấy rõ ở D. |
| Kể chuyện bằng cảnh | 6 | 4 | 6 | 4 | Kiếm và giáp ở A, lò ở C. Z4 và D cần thêm dấu vết sinh hoạt hoặc khai thác. |
| Đa dạng khám phá | 6 | 6 | 5 | 7 | Có tuyến qua hồ và hai ngách. Các mẫu chỉ bao phủ một phần route. |
| Đọc đường chơi | 8 | 7 | 8 | 8 | Dấu chỉ đường ở Z0, ngưỡng Z5, footprint và socket qua kiểm tra. |
| Tích hợp | 8 | 8 | 8 | 8 | Campaign local qua T01–T15 và cả bốn boss. Fixture D kiểm đổi cửa và viewport. |
| Trung bình | 6,7 | 6,0 | 6,5 | 6,9 | Trạng thái vẫn theo lỗi loại trực tiếp và review hình. |

## Gameplay và regression

- Godot 4.7.2 `canto_maps_test.gd` kiểm tám zone, 24 bố cục gồm cả bản đang chọn, lối quay về, anchor, footprint tại tâm ô và đường Z0 → Z1a. `expedition_presentation_test.gd` kiểm hình chiếu cửa, lối bước vào và 36 cặp ráp tile Ruins theo hai trục.
- Bản Windows chạy `validate_canto_campaign.py --render` qua T01–T15, ba trận tutorial, bốn chuyến săn boss có full extraction và epilogue. Kiểm tra này chạy authority Java local trong bản đóng gói.
- `CantoExpeditionGrammarTest` xác nhận cùng seed và version tái sinh cùng route ở 256 ca grammar v3, cùng replay v1/v2/v3. Đây là kiểm lại grammar đang có cho nhánh review.
- Bộ pack có 2 pack hợp lệ, narrative Canto I có 359 ID và 610 chuỗi, không báo lỗi.

## Điều kiện mở rộng

Xem silhouette, thước đo, seam, lối chơi, thứ tự che khuất và phân cấp vật liệu trên bốn đoạn thật ở camera 1×. Đóng các lỗi còn thấy trong bảng rồi render lại đúng điểm so sánh. Chưa chuyển sang áp kit cho tất cả authored maps hay chỉnh generator và sân boss trên cơ sở mẫu này.
