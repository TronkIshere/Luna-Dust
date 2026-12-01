# Font licences (#287 P6-LOC-01)

Only fonts under OFL, CC0 or CC-BY may ship (P6 plan §11). The fonts below are used under the SIL Open Font License 1.1. Ark Pixel and Unifont are subsets made by `tools/fonts/subset_fonts.py` for the Latin, Vietnamese and UI glyphs. Be Vietnam Pro ships as the original Regular face.

| File | Font | Version | Source | Licence | Use |
|---|---|---|---|---|---|
| `ark_pixel_12.ttf` | Ark Pixel Font, 12 px proportional, latin | 2026.11.10 | https://github.com/TakWolf/ark-pixel-font | SIL OFL 1.1 ([OFL-ark-pixel.txt](OFL-ark-pixel.txt)) | Pixel-art titles and in-world signs |
| `unifont_16.otf` | GNU Unifont | 18.0.01 | https://ftp.gnu.org/gnu/unifont/unifont-18.0.01/ | Dual: SIL OFL 1.1 or GPL 2+ with the font embedding exception. Used under **SIL OFL 1.1** ([OFL-unifont.txt](OFL-unifont.txt)). | Headings 16 px; fallback for glyphs Ark lacks (✦) |
| `be_vietnam_pro_regular.ttf` | Be Vietnam Pro Regular | Google Fonts blob `dfa34c09` | [Google Fonts distribution](https://github.com/google/fonts/tree/main/ofl/bevietnampro) | SIL OFL 1.1 ([OFL-BeVietnamPro.txt](OFL-BeVietnamPro.txt)) | UI and dialogue body, 13 px or 16 px |

Ark Pixel Font's 16 px size was retired in 2026 and its last 16 px build had no Vietnamese, so headings use Unifont, as Ark's README recommends.

Under the OFL, the fonts are bundled with the game and may not be sold on their own. The subsets are Modified Versions and keep the original font names. The OFL lets a Modified Version keep a name only when no Reserved Font Name is declared; neither font declares one.
