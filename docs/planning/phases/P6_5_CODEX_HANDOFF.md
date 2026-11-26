# Prompt bàn giao Luna Dust Phase 6.5

Sao chép khối bên dưới vào chat Codex mới. Prompt dùng đường dẫn tương đối trong Git nên có thể chạy từ thư mục checkout trên máy khác.

Nhánh `origin/codex/p65-ruins-review` chứa prompt này và bộ ảnh review. Sau khi clone repo hoặc cập nhật remote, có thể mở nhánh trong worktree riêng bằng `git fetch origin` và `git worktree add --detach ../Luna-Dust-P65-review origin/codex/p65-ruins-review`.

```text
Tiếp tục Phase 6.5 của repo TronkIshere/Luna-Dust. Đây là một chat mới. Hãy dùng Git, tài liệu và asset trong repo để xác định tiến độ, không giả định có lịch sử chat, thư mục máy cũ hay dữ liệu trong art/build.

1. Kiểm tra git status, fetch origin và xác minh HEAD, origin/master cũng như nhánh review nếu có. Giữ thay đổi local của người dùng. Đọc docs/planning/phases/P6_5_REFACTOR_ASSETS.md, docs/ART_BIBLE.md (§3, §10, §13), docs/canon/CANTO_I_PLAN.md, docs/art/specs/{skills,enemies,items}.md và issues #326–#332. Dùng docs/planning/phases/P6_5_CODEX_HANDOFF.md và art/ref/environment/ruins-review/README.md để đối chiếu trạng thái duyệt với file hiện có. Truy cập GitHub khi cần xác minh tình trạng issue.

2. Mẫu đã duyệt trên master:
   - dcd5d96: Knight và Người Tỉnh Dậy. Mẫu, ảnh so tỉ lệ và palette chung 16 màu ở art/ref/characters/. Asset runtime ở game/assets/art/characters/d54/. Giữ tỉ lệ đã duyệt, chân đăng ký (32,58) cho map và (128,244) cho combat. Walk 8 hướng, 4 frame/hướng, cell 64×64. Combat 256×256, Knight 6 skill, Người Tỉnh Dậy 4 skill prologue. CharacterArt và CombatFeedback đã nối ID skill. Knight hoạt động trong roster hiện tại. Hãy kiểm tra server trước khi khẳng định prologue của Người Tỉnh Dậy đã chơi được.
   - e67325c: Ruins Hall v3 đã duyệt và nối Expedition. Lớp hình ở game/assets/art/environment/ruins_hall/, scene ở game/scenes/ruins_hall_map.tscn và game/scenes/ruins_hall_combat.tscn. Map nguồn 576×352, hiển thị trong phòng 288×176, cửa đông–tây; tổ hợp cửa khác dùng layout ghép ô để giữ lối đi đúng. Combat 640×272 có far_wall, mid_props, floor_strip, foreground_frame. Hai bộ sprite đã duyệt hiển thị 1,2× trong Hall quanh điểm đặt chân. Sao và hai dải mây nằm sau mái vỡ, đom đóm trước vòm. Giữ các lớp, size, palette, vị trí chân và kiểm thử hiện có; xem art/ref/environment/ruins-hall-generation.json để lấy prompt gốc.

3. Hướng vẽ đã chốt: gothic comic pixel dark fantasy trung cổ, mảng đổ tối cứng, viền mực gần đen, cạnh vát góc, nét khắc pixel thưa, đá xám ô liu lạnh, slate teal trầm, ít bão hòa. Tách tiền cảnh/trung cảnh/hậu cảnh bằng vật liệu và độ tương phản. Không đổi chủng tộc, bộ trang bị, tay cầm vũ khí hay màu nhận diện đã duyệt. Knight có mũ kín, mắt và hàm nằm trong bóng; Người Tỉnh Dậy giữ mắt chìm dưới tóc, chỉ một giáp vai phải và lọ Luna Dust rỗng ở hông trái. Đèn/rim, đổ bóng và tint cảnh ở runtime theo D-53; ánh sáng môi trường trung tính trong atlas. Điểm sáng chuyển động dành cho nơi hợp lý, tránh rải sao/đom đóm trong hầm kín. UI lọ Luna Dust nghiêng đã được owner chốt về hướng thiết kế: bụi vẫn rơi thẳng đứng, tích ở đầu thấp theo tiến độ thật; giữ trạng thái đứng và chế độ giảm chuyển động.

4. Bước tiếp theo: kiểm tra bản review Ruins trên origin/codex/p65-ruins-review, hoàn thiện các cảnh cần sửa rồi mới tích hợp sau khi owner duyệt. Phân biệt các cảnh đã duyệt, draft và phần chưa làm. Mở art/ref/environment/ruins-review/project.godot để xem 5 cặp map–combat và bộ tile: Collapsed Corridor, Shrine, Root-Mother's Ossuary Well, Moonwatch Temple, Prologue Ruin ven biển. Hall là mẫu thiết kế đã có gameplay trên master. Bản review có tile atlas Ruins 20 ô, cần kiểm tra seam, prop/overlay và bố trí tile cho phòng sinh theo seed. Dùng room/encounter ID đã tồn tại, kiểm tra collision/lối ra và camera trong Godot, giữ nguyên contract/rank layout. Không tự thay luật server hoặc gắn art boss vào ID suy đoán.

5. Sau Ruins, lấy danh mục từ Art Bible §13 và #330 để triển khai Cliff, Tidecaves, Sanctuary, các prop/trạng thái hư hỏng, light masks/fog, sân còn lại, title/loading art. Theo dõi #326 Art Bible v2 + inventory, #327 material ramps, #328 ánh sáng, #329 dàn nhân vật/portrait/NPC/quái còn lại, #331 UI/icon/VFX và #332 nghiệm thu. Phase 6.5 chỉ đóng khi placeholder về 0 và có capture theo kích thước gameplay, test và review.

6. Dùng ImageGen hoặc generate2dmap/generate2dsprite khi khả dụng. Nếu skill không có trên máy mới, xem công cụ hiện có và báo thiếu thay vì giả định phiên cũ. Chỉ dùng PixelLab khi kết nối có sẵn và chủ repo cho phép quota; không ghi token vào repo hay prompt. Lưu provenance và bản xem thử trong repo hoặc nhánh review để máy khác đọc được; thu gọn asset thử nghiệm. Chạy Godot 4, test từng scene, chạy python scripts/ci/validate_art.py và kiểm tra git diff. Chỉ đưa nhóm đã duyệt lên master khi được yêu cầu; giữ bản đang duyệt ở nhánh riêng.

Hãy tiếp tục từ việc còn thiếu có thể làm ngay, đối chiếu tình trạng với repo rồi báo công việc cụ thể đã thực hiện, file/commit, test và điều gì còn đợi duyệt.
```
