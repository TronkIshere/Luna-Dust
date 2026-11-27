# Dựng địa hình, kiến trúc và lớp cảnh · Canto I V3.0

## Dựng cảnh thử

Mỗi vùng dùng lưới gameplay của pack để kiểm collision, trigger và liên kết cửa. Ba bản thử authored thêm `terrain_profile` vào Z0, Z4 và Z5. `base` trỏ tới vật liệu phủ nền. `surfaces` xếp các polygon có tên theo thứ tự vẽ. `walk_surface` đánh dấu mặt sàn dưới các điểm đặt chân, còn `barrier` đánh dấu mặt vách phải tránh tâm lối đi. Tọa độ contour, UV và điểm đặt chân tính bằng world px. Dùng PNG riêng từ `game/assets/art/environment/canto_v3`. Khi profile thiếu texture hoặc polygon lỗi, map quay về TileMapLayer. Khi đổi sang layout study khác, bỏ profile để hình theo đúng hình học thử.

- Z0 xếp nước sâu, dải đá ngấm nước, chân vách, mặt đứng, đỉnh bờ rồi đến bậc sau. Vùng đá mòn trên lối sang phế tích và gần vũng nước dùng biến thể của cùng vật liệu, làm mềm dải 8–13 px theo mép phía trong polygon.
- Z4 lát đá quy mô 6–15 px ở tuyến đi ngang, ngõ bên nhà nguyện, sân giếng, chợ và lối xuống cửa Expedition. Vật liệu ghim UV vào tọa độ world nên mép ô gameplay xuyên qua một đoạn mặt lát không tạo ron riêng. Đặt nhà, nhà nguyện, quầy và bàn bằng sprite riêng. Nhóm móng sau nhà ở có mặt đá riêng dưới chân tường.
- Z5 dùng ván gỗ, chân tường xây, đá ngưỡng và sàn trước lò riêng. Lùi tường bắc vào hàng ô chặn và đặt lò tiếp vào mặt tường. Giữ lối tây và trigger lò cũ. Giữ hai trạng thái lò trước và sau `FLAG_FIRE_LIT`.
- Tidecaves Pool nhận cửa từ phòng do authority trả về. Dải theo hàng hợp các ô nước chung cạnh thành hồ, vát góc 5 px, thêm bờ ẩm 4 px và để lớp vách vẽ trên mép hồ. Ghim UV của mỗi vật liệu vào world. Socket ngoài tường lấy từ cửa trong phòng và hướng, collision giữ nguyên trên lưới 16 px. Chuyển sang template khác giải phóng lớp mẫu. Cùng phòng và cùng cửa dùng lại node terrain.

## Kiến trúc và compositing

Top-down chéo nhẹ, trục nhà nằm ngang theo màn hình. Ưu tiên phần mái, tường đứng, mặt chân và bậc tiếp nền cùng một hướng chiếu. Với sprite kiến trúc có chân ở đáy PNG, đặt origin tại ô chân công trình và offset ảnh lên trên. Bàn dùng 52×21 px, ghế dùng 50×14 px. Art thay thế dùng footprint legacy để giữ đường chơi. Với cấu kiện mới phải kiểm silhouette ở camera 1× và thử đi quanh chân trước khi thay footprint. Lò là ngoại lệ chủ ý có dịch collider một ô về bắc để tiếp tường. Tên prop và cờ sử dụng giữ theo pack.

Thứ tự là nền lặp, mặt đứng và bờ, vật đặt có chân, actor và chỉ dẫn. Map có profile bật Y-sort cho actor và vật đặt ở z=0, giữ dấu tương tác z=3. Không gắn bóng cast của Awakened. Bóng tiếp xúc, đèn theo trạng thái và foreground che khuất cần bước riêng trước khi qua cổng art. Không gộp nhà, đạo cụ trực tác và nền vào chung ảnh map.

## Tái tạo asset

Hai sheet nguồn, hash, kích thước, số màu và hai lệnh đóng gói được lưu cùng nhau. Các PNG đều dùng hard alpha, màu lấy từ palette dự án với tối đa 16 màu mỗi ảnh. Đã đối chiếu từng ảnh xuất với lần dựng lại và cả hai cặp biên của 11 material tile. Kiểm biên bằng dữ liệu ảnh giúp bắt đường ráp hỏng, còn sự lặp hoa văn lớn phải xem ở camera thật. [Nguồn và hướng dẫn](../../../art/ref/environment/canto-v3/README.md)
