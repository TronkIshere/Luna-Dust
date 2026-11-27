# Canto I · Báo cáo refactor và kiểm thử

> Tài liệu vòng review đầu. Xem [bản mở rộng hiện tại](CANTO_I_WORLD_REVIEW.md) để biết kích thước, tiến trình và ngữ pháp mới.

Nhánh review local `codex/canto-i-world-design`, tách từ `master` ở `1e99f6c`. Godot 4.7.2, Windows, renderer Compatibility, Java 25. Ảnh thiết kế được kiểm tra ở pixel gốc 640×360 và ghép một contact sheet để đọc silhouette. Xem [đặc tả](CANTO_I_WORLD_DESIGN.md) và [dàn dựng B01–B31](CANTO_I_ENVIRONMENT_BEATS.md).

| Kiểm tra | Kết quả |
| --- | --- |
| `validate_packs.py` và `validate_narrative.py` | Hai pack hợp lệ, 359 narrative ID và 610 chuỗi, 0 lỗi. |
| `validate_local.java_step()` | Pass. Bốn layout × chín seed đại diện gồm extrema, tái lập và phân domain RNG. P3/rules/settlement/combat fixtures cùng pass. |
| `validate_local.godot_step()` | Suite nền, wire, sprite, khám phá, UI và xuất Windows/Linux pass. Chạy lại hai test map/room sau các thay đổi cuối. |
| `canto_maps_test.gd` | Tám map, 34 tiểu khu, anchor và lối ra đi được; cửa hai chiều có chân đáp bên trong. T01–T15 theo thứ tự. Scene review kiểm T01–T04, E tại kiếm/vũng, mốc nhìn biển và chuyển sang Z1a. |
| `exploration_room_test.gd` | Ba template Tidecaves × bốn socket đi được. Tiếp tục kiểm collision Ruins Hall, di chuyển 8 hướng và camera pixel. |
| `package_local.py` | Package Windows khởi chạy bằng runtime đóng gói, readiness và lỗi thiếu runtime đều đúng. |
| `validate_canto_bosses.py --world-review --render` | 4/4 tuyến layout v2 qua cảnh top-down, đúng sân combat, 1,25× map, 2× combat và đủ bốn frame phase. |
| `validate_canto_bosses.py` mặc định | 4/4 tuyến v1 vẫn pass. |
| `validate_expedition.py` | 6/6 ca P3 và replay trùng digest. Năm full extraction, một desperate retreat. |

## Thử lại

Chạy ở root của nhánh review. `GODOT` trỏ tới console binary nếu Godot chưa ở PATH và Java bin ở PATH nếu chạy test authority.

```powershell
Godot_v4.7.2-stable_win64_console.exe --headless --path game --script res://tests/canto_maps_test.gd
Godot_v4.7.2-stable_win64_console.exe --headless --path game --script res://tests/exploration_room_test.gd
Godot_v4.7.2-stable_win64_console.exe --path game res://tests/previews/canto_world_review.tscn
python scripts/ci/validate_canto_bosses.py build/packages/canto-world-review --output build/canto-review-recheck --world-review --render
```

Các lệnh capture nhận thư mục có sẵn sau `--`. Dùng `--gameplay` thêm sau đường dẫn để chụp khung 640×360 có Người Tỉnh Dậy, hoặc bỏ flag để có toàn map kèm vùng trigger. Archive local dùng `art/build/canto-world/before`, `art/build/canto-world/after` và `build/canto-world-bosses/<boss>/`.

## Bàn giao và điều kiện phát hành

- Dữ liệu Zone ở `content/cantos/canto_01/maps/`. Texture Z0 và provenance nằm ở `game/assets/art/environment/coastal_outcrop/` và `art/ref/environment/z0-shoreline-generation.json`. `CantoMap` dùng lưới sẵn có cho va chạm và hợp đồng cửa.
- Authority review ở `CantoExpeditionGrammar.java` và `expedition_grammar.json`, được bật opt-in. `ExplorationRoom` và `RuinsArt` chiếu template hang thành geometry và stage. Những set piece boss giữ palette/pivot/presentation đã duyệt.
- Chất lượng hình đã kiểm ở độ phân giải gameplay. Z0 giảm lặp nền, mặt nước tách khỏi vách và ảnh wake/overlook cho đọc đường tốt hơn. Một số vùng tối của Tidecaves cần xem lại ở chế độ pitch và trên màn hình khác. Z1–Z5 vẫn dùng nhiều bề mặt kit tạm. Một số UI combat cũ bị chật khi nhiều unit và intent cùng xuất hiện; không coi đó là kết quả polish UI.
- Production còn thiếu art/landmark độc lập cho bảy zone sau Z0, vệt Dust/triều theo trạng thái, staging boss aftermath, dàn dựng/cấp phần thưởng chính thức cho B01–B31, progression nối các hợp đồng, migration version và xác minh recovery/co-op/online. Chưa đo playtime bằng người chơi mới. Chủ dự án giữ phê duyệt D-48, art và scope theo #116.
- Forge Doctor cho thấy tool host image sẵn sàng. Môi trường Windows có thêm alias Python, thiếu resvg-py và không có API key media; dùng Python 3.12 thật và host image. Bản triển khai dùng pipeline Godot native hiện có, kiểm trực tiếp contract nội bộ thay vì xuất một map bundle Forge khác.
