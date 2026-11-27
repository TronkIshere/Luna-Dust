# Art nguồn Canto I · Golden Scenes V3.0

`material-source.png` và `architecture-source.png` là hai sheet ImageGen riêng, mỗi sheet 1536×1024 với sáu ô 512×512. Material sheet gồm đá phiến, mặt vách, nước sâu, bờ ẩm, đá lát nhỏ và ván. Architecture sheet gồm nhà vá, nhà nguyện, lò, bàn, ghế và quầy. Sheet kiến trúc dùng chroma key magenta để tách alpha. Dùng một phần hiệu ứng teal từ lò cũ cho trạng thái có lửa.

Chạy từ repo với Python và Pillow:

```powershell
$ref = 'art/ref/environment/canto-v3'
$out = 'game/assets/art/environment/canto_v3'
python "$ref/prepare_materials.py" "$ref/material-source.png" $out
python "$ref/prepare_props.py" "$ref/architecture-source.png" game/assets/art/environment/canto_modules/props/fireplace_lit.png $out
```

[Manifest nguồn, số màu và hash](generation.json) · [Bốn cặp ảnh so sánh](before-after.png) · [Bảng tỷ lệ ở 1×](scale.png)
