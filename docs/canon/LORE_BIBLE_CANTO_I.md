<!-- Imported from the owner's Lore_Bible_Canto1.docx (2026-11-25) by #101 P6-DEC-32. Everything below the first "# " heading is the owner's text, unchanged. Check: python scripts/canon/docx_to_md.py --check <Lore_Bible_Canto1.docx> docs/canon/LORE_BIBLE_CANTO_I.md -->

> **Canon Bible for Canto I** (D-32, decided by the Project Owner on 2026-11-26).
> - **Status:** the owner's Lore Bible, imported verbatim from `Lore_Bible_Canto1.docx` (2026-11-25, Vietnamese).
> - **Canon tiers:** [WORLD_AND_CANTOS §3.1](../WORLD_AND_CANTOS.md#31-canon-tiers). Everything here is **core canon** or **Canto I canon**.
>   - Only the owner canonises.
>   - Names and details the text marks *(gợi ý)* or *(đề xuất)* stay proposals until the owner confirms them. NAR-01 drafts them, and the owner reviews them in the batch at #116.
>   - Who canonises live-event outcomes is still OQ-39.
> - **Precedence:** where this text and [CANTO_I_PRODUCTION_SPEC.md](../CANTO_I_PRODUCTION_SPEC.md) or a D-row differ, the errata below and the spec win.
> - **Changes:** a change to the canon is a new erratum here, never a silent edit of the owner's text.

## Errata (owner rulings of 2026-11-26)

Each erratum names the ruling, the places in the Lore Bible it changes, and what holds now.

| # | Ruling | Lore Bible passages changed | What holds now |
|---|--------|-----------------------------|----------------|
| E-1 | D-41, spec §1 | Q48 and Q62 (the unnamed knight and priestess met in the ruins), XIII-F (their kits), XIII-H "one or two signature accessories" (first knight, priestess) | The knight is **Julian**, a mercenary knight. The priestess is **Alice**. Both are story NPCs with fixed guest kits, and neither can be recruited. Recruited Knights and Priestesses are other people of those classes. |
| E-2 | D-38 | Q48, Q54, XVI §1 and §2 (the player's death, items dropped on the spot, rising infection, memory loss, waking at an anchor point), XVIII §10 | The **Awakened** is an observer and the guild master. They fight only in the prologue, where they cannot truly die (XVIII §10). After the prologue they lead the party on the map but take no combat rank, so the XVI §2 costs of death do not apply in Canto I. The XIII-F protagonist kit is the prologue kit. |
| E-3 | D-38 | Q57, Q64, XVI §2 last bullet, XVI §5 | Town and guild NPCs cannot be attacked and do not die. They can vanish, leave or change only through canon events. **Recruited adventurers are not these NPCs: they die permanently (C-1).** |
| E-4 | D-39 | XVI §2 "items fall on the spot, others can pick them up first", XIII-C and XIII-E death rows (the corpse and gear stay on the floor) | A dead adventurer's equipped gear lies on its corpse. **In co-op**, the partner may loot it outside combat. **Solo, or when nobody loots it**, the corpse keeps it for **60 real-time minutes** after the expedition ends (server clock), recoverable through a same-map, same-seed recovery contract. After that it is burned. This applies to every ending, including a wipe. No stranger can loot it. |
| E-5 | D-40 | XIII-B "Dust infection" sprite levels 1–3, XIII-A deep-infection colour, XIII-H infection levels, XIII-J infection signs, XVI §2 infection rising per death, XIII-F *Tẩy bụi* | In Canto I, dust infection is the **Blight** status (GDD §6.3). Dust-Root applies it, and the Priestess's *Cleanse Dust* (*Tẩy bụi*) removes it. Multi-level infection sprites and long-term corruption stay Moonmark [B], deferred. |
| E-6 | D-41 | XIII-F (four skills per character), XIII-D bottom bar ("four skills, a move slot and a pass slot") | Five classes: Knight, Rogue, Barber-Surgeon, Dustreader, Priestess. Each has 6–7 rank-restricted skills, and a character equips 4. The decision bar shows 4 skills + Move + Pass + Item (spec §4.2). |
| E-7 | D-42 | XVIII guild naming (Vietnamese letters allowed), all player-facing text | English is the default language and Vietnamese the second, switchable in Settings. All text comes from string tables. The title **"Luna Dust" is never translated**. The guild-name filter covers EN and VI word lists. |
| E-8 | D-43 | XIII-G: native 480×270; combat sprites about 120–144 px; bosses up to 200 px; 56 px between ranks; 64×64 and 48×48 portraits; 24×24 skill slots; an 8/16 px font. XIII-H §2 and its size table (120–144 px). | World grid **640×360**, integer scaled. Combat sprites **144–160 px**, bosses take 2 ranks up to **208 px**, **72 px** between ranks. Text in a **12 px** body font with full Vietnamese (16 px headings, 24 px titles). Skill icons are 32×32 (spec §5.2); status icons stay 12×12. Portrait sizes follow D-47. A 2× detail tier applies to the logo, key art, illustrations and portraits. |
| E-9 | D-44 | Q12 culture line, Q100 (exploration and combat "following" other games), XIII-A source column "Đo" (colours measured from reference images), XIII-B and XIII-C headings, XIII-G last row, XIII-I prompt templates ("like …"), XIII-J reference table and notes, XIII-J room-layout heading | Other games are **inspiration only**. Art prompts and specs never name another game: they describe the quality, such as "close three-quarter top-down" or "side-view layered stage". The XIII-A colours are kept as the **Luna Dust palette**, and their "measured" provenance no longer applies. The turn, target, HP, stress and decision-bar signifiers are original (spec §4.2). |
| E-10 | D-45 | XIII-H (rendering character assets with AI generation), XIII-J (raising the generation success rate) | Claude produces the final art and animation with the pxl pixel DSL, scripted post-processing and the asset validator. The owner keeps creative sign-off. The XIII-J consistency rules become the validator and the #292 style slice. |
| E-11 | D-46 | XIII-C and XIII-D (battle layout), XIII-I combat backdrops | Combat cuts to a side-view layered stage (640×272 over an 88 px decision bar) built from the room's own kit. There are 11 backdrops, each in 4 light tones by overlay. |
| E-12 | D-47 | XIII-B dialogue portrait with 3 expressions (normal, annoyed, afraid), XIII-D portrait on the left of the bottom bar | Expression portraits are a separate asset class, shown at the left of the decision bar. Four state expressions: *steady*, *strained*, *afraid*, *dying*. Dialogue adds *surprised* and *doubtful* for the Awakened, Julian, Alice and the merchant. The merchant has 3 dialogue expressions. |
| E-13 | D-37 | Q11–Q12 region list and table (many regions), XIII "reuse by set" list | Canto I has the prologue (Z0–Z5), the Sanctuary (the poor quarter and the guild hall) and two regions: **Ancient Ruins** (*Di tích cổ đại*) and **Tidecaves** (*Hang ven biển, Hang Ngư Nhân*). The other regions belong to later Cantos. |

# Lore Bible – Trả lời đầy đủ (Canto 1)

Nov 25, 2026 · @Trọng

Gồm đáp án bạn đã viết (sắp lại cho gọn) và phần tôi bổ sung; tên riêng ghi "(gợi ý)" là đề xuất để bạn duyệt. Phần asset nằm ở Phần XIII và các phụ lục XIII-A đến XIII-F.

## Phần I: Tầm nhìn và bản sắc (câu 1–6)

**Câu 1. Thể loại thế giới** (đề xuất, suy ra từ các đáp án khác)

Dark Fantasy trên nền fantasy trung cổ, mang sắc thái hậu thảm họa: một vương quốc bình thường bị phá vỡ bởi sự kiện mặt trăng nổ.

**Câu 2. Không khí chủ đạo** (đề xuất)

U ám, nguy hiểm, kết hợp phiêu lưu, khám phá, bí ẩn. Chính trị và tranh giành quyền lực là lớp nền phía sau.

**Câu 3. Cảm giác muốn đem lại**

Tự do khám phá; cảm giác nhỏ bé trước một thế giới rộng lớn; mong muốn thay đổi lịch sử; cảm giác thuộc về một cộng đồng; cảm giác cô đơn giữa xã hội kiểu Franz Kafka.

**Câu 4. Chủ đề tư tưởng trung tâm**

Sự thù ghét ý chí tự do của con người. Nó gây ra nhiều thảm họa trong thế giới, dẫn đến việc nhiều cựu thần rời bỏ thế giới. Chủ đề phụ (được nhắc ở câu 18): không có lựa chọn nào hoàn toàn đúng.

**Câu 5. Thông điệp / câu hỏi triết học xuyên suốt**

- Sự thù ghét ý chí tự do.
- Khát vọng được sống, tồn tại.
- Bản thân cô đơn, nhỏ bé trong xã hội dù xã hội vẫn đông đúc.
- Sự hờ hững với cuộc sống.
- Thứ gì quyết định bản thân đang tồn tại: có phải vì "Tôi suy nghĩ nên tôi tồn tại"?
- Sự lệ thuộc, và cách từ chối nó.

**Câu 6. Mức độ thực tế**

Có một hệ thống chính trị nhất định như thế giới fantasy, vẫn u tối; có phép thuật, pháp sư, hiệp sĩ, rồng và sinh vật đột biến.

## Phần II: Bối cảnh thế giới (câu 7–15)

**Câu 7. Quy mô**

Một vương quốc/lục địa với nhiều khu vực: rừng, hầm mỏ, dịnh thự cũ, di tích bỏ hoang, hang động cạnh biển, khu vực cấm, bể máu, cột nước dẫn thẳng lên trời.

**Câu 8. Thế giới hình thành như thế nào**

Kết quả của một thảm họa. Một vương quốc bình thường cố vươn mình đến tận trời xanh, chạm đến ý chí của thần thánh. Các cựu thần trừng phạt, khiến mặt trăng vỡ ra và còn một nửa. Mặt trăng ở đây không phải tiểu hành tinh mà được làm từ một loại tinh thể phát sáng. Sau đó thủy triều và địa chất thay đổi, các mảnh tinh thể rải rác khắp nơi, đổi cả kinh tế, chính trị, giả kim, học thuật, đồng thời sinh ra hệ sinh thái mới và quái đột biến.

**Câu 9. Lịch sử bắt đầu từ khi nào**: thời kỳ trung cổ, khi mặt trăng phát nổ.

**Câu 10. Thế giới đang ở thời kỳ nào**: hậu sự kiện mặt trăng nổ tung.

**Câu 11. Số khu vực địa lý lớn**: một thung lũng rộng lớn, chia thành nhiều vùng.

**Câu 12. Sự khác nhau giữa các khu vực**

- Khí hậu: nóng ẩm hoặc lạnh tùy khu.
- Địa hình: khu di tích dễ đi (đường đá, hành lang cổ); hang động bên biển khó đi và rẽ nhiều nhánh.
- Tài nguyên: dựa vào quái và thùng đồ loot. Lâu đài cổ cho giáp và cuộn phép thánh để lắp vào một trong 4 slot đồ; khu biển cho vỏ sò và mảnh óc ma pháp.
- Sinh vật: thần thoại, đột biến bởi Luna Dust, và loài mới từ hệ sinh thái quanh những mảnh Luna Dust lớn.
- Văn hóa: giống Darkest Dungeon, Delicious in Dungeon: nhà vua, quý tộc, mạo hiểm giả nghèo, mạo hiểm giả giỏi, quý tộc trả tiền để mạo hiểm giả đi khám phá giùm.
- Kiến trúc: theo Berserk và kiến trúc Victoria; rừng cây phát sáng về đêm; hang động ven biển với đôi mắt phát sáng và vết cào của ngư nhân.
- Nguy hiểm: đến từ mọi nơi trên, kể cả đồng đội bỏ mặc và ôm đồ chạy; bị người chơi khác truy nã vì bỏ mặc, cướp bóc.

**Câu 13. Địa điểm đặc biệt**

| Địa điểm | Mô tả ngắn |
|---|---|
| Cột Thiên Thủy | Cột nước khổng lồ không bao giờ đổ, dấu vết rõ nhất của sự kiện mặt trăng vỡ; gần như không ai trở về; đích đến cuối, gắn với câu hỏi "ai đã thù ghét ý chí tự do?"; Luna Dust lơ lửng, trọng lực và thời gian méo mó |
| Chiến trường Hạ Thiên | Nơi cựu thần giáng hình phạt; mảnh trăng rơi dày nhất, hố va chạm, xương cốt cả đạo quân, bóng ma lặp lại khoảnh khắc cuối. Loot: vũ khí cổ, di vật có ký ức. Nguy hiểm: ảo ảnh khiến người chơi tin mình là lính trong trận đó |
| Vùng Cấm | Nồng độ Luna Dust cao nhất, mảnh lớn tự tạo hệ sinh thái riêng; quái mới không giống sinh vật thần thoại nào; nơi người chơi bị truy nã có thể trốn vào |
| Bể Huyết | Hồ máu rộng từ thủy triều đảo loạn và xác sinh vật đột biến hòa với Luna Dust; mặt hồ phản chiếu mặt trăng vỡ rõ nhất; nơi giáo phái hoặc sinh vật cổ tụ họp |
| Thành phố nổi (gợi ý: Aeloria) | Nâng lên bằng mảnh Luna Dust khổng lồ, quý tộc giàu sống tách biệt; biểu tượng của việc con người vẫn "vươn lên trời"; quý tộc thuê mạo hiểm giả; nơi cảm giác cô đơn kiểu Kafka rõ nhất (gồng máy hành chính lạnh lùng, thủ tục vô nghĩa) |
| Thủ đô Đế chế | Gothic Berserk kết hợp Victoria: tháp chuông, ống khói, cầu đá, nhà thờ đổ nát; trung tâm chính trị, trụ sở Hội Mạo hiểm giả; hub chính: nhận nhiệm vụ, mua bán Luna Dust, đăng và gỡ lệnh truy nã |
| Quán trọ / khu ổ chuột | Nơi mạo hiểm giả nghèo tụ tập, tìm đồng đội, chia sẻ tin tức; đáp ứng cảm giác thuộc về cộng đồng; cũng dễ phản bội và thù hận |
| Di tích cổ đại | Hành lang đá và đường cổ còn nguyên, dễ đi, khắc văn tự thời tiền sự kiện. Loot: cuộn phép thánh, tư liệu lịch sử (mỗi mảnh giúp ghép lại sự thật) |
| Dịnh thự cũ | Gia tộc quý tộc sụp đổ sau sự kiện; nhiều tầng hầm, phòng bí mật, tranh chân dung dõi theo người chơi. Loot: giáp, trang bị, cuộn phép cho 4 slot |
| Hầm mỏ Luna Dust | Trụ cột kinh tế; công nhân nghèo làm việc khắc nghiệt; quái đột biến sinh ra khi đào quá sâu; thể hiện sự bóc lột của quý tộc |
| Rừng Dạ Quang | Cây phát sáng về đêm do hấp thụ bụi Luna Dust; đẹp nhưng nhiều bẫy (thực vật săn mồi, sinh vật ngụy trang thành ánh sáng) |
| Hang động ven biển (Hang Ngư Nhân) | Mạng hang nhiều nhánh, dễ lạc, thủy triều thất thường; mắt phát sáng và vết cào ngư nhân. Loot: vỏ sò, ốc ma pháp |
| Hầm ngục sâu (kiểu Delicious in Dungeon) | Hệ sinh thái tự vận hành: quái ăn nhau, thực vật mọc từ xác; săn quái làm đồ ăn hồi sức; càng xuống sâu càng mạnh; đồng đội dễ phản bội nhất vì tài nguyên khan hiếm |

**Câu 14. Quy luật đặc biệt**

- Luna Dust là nguồn gốc của phép thuật, giả kim, hệ sinh thái mới và quái đột biến; tiếp xúc lâu làm cơ thể và tinh thần đổi dần theo nồng độ từng vùng; phần mặt trăng còn lại vẫn ảnh hưởng thủy triều, quái và thời gian.
- Phép thuật không tiêu hao tuổi thọ nhưng cần Luna Dust hoặc vật dẫn; dùng quá mức hoặc tà thuật để lại "dấu vết"; phản ứng xã hội (sợ, chán ghét) là giới hạn lớn, mục đích tốt hay xấu cũng không xóa được định kiến.
- Người chết không trở lại trong điều kiện bình thường; chỉ khi có sự kiện đặc biệt, mỗi khu vực mới có vài mạo hiểm giả hồi sinh, mang dấu vết lạ (ký ức thiếu sót, ánh sáng trong mắt, bị e dè hoặc săn đuổi).
- Cựu thần đã biến mất từ lâu và không can thiệp; tân thần là người trở thành thần qua cách chưa rõ, tạo sự kiện kỳ lạ, vừa được thờ vừa bị nghi kỵ; cầu nguyện không đảm bảo kết quả.
- Một số vùng có thời gian trôi nhanh, chậm hoặc rối loạn (Vùng Cấm, chân Cột Thiên Thủy): già nhanh, mất cảm giác ngày đêm, quên ký ức, đổi tính cách, hoang tưởng.
- Quái xuất hiện theo chu kỳ (đêm trăng khuyết, triều cường, mảnh Luna Dust lớn "thức tỉnh"); người chơi học nhận biết để chuẩn bị hoặc né.
- Không có luật nào ràng buộc đồng đội: phản bội, bỏ mặc, cướp đồ đều có thể; kẻ phản bội bị truy nã lan khắp các khu định cư; mạo hiểm giả nghèo chịu rủi ro nhiều hơn người giỏi hoặc người được quý tộc bảo trợ.

**Câu 15. Những bí ẩn lớn nhất**

| Bí ẩn | Người dân tin | Manh mối | Sự thật ngầm |
|---|---|---|---|
| Mặt trăng thật sự là gì? | Thiên thể tinh thể bị thần phạt | Luna Dust phản ứng với cảm xúc, đổi màu khi người cầm dao động, chạm lâu nghe "tiếng nói" người lạ | Là ý chí tự do kết tinh, mảnh nào cũng mang một phần "tâm trí" |
| Vì sao cựu thần trừng phạt rồi biến mất? | Thần giận vì sự kiêu ngạo | Bản khắc cổ nói họ "sợ"; di tích cựu thần như nơi chạy trốn hoặc bị giam | Cựu thần không thể tồn tại khi ý chí tự do được giải phóng; có thể bị nửa mặt trăng giữ hoặc tán rã (gợi ý) |
| Vì sao một số người hồi sinh? | Ân huệ tân thần hoặc lời nguyền | Đều tiếp xúc Luna Dust nhiều, ý chí mạnh hoặc chấp niệm lớn, ký ức khuyết | Luna Dust trong người giữ ý chí lại; cái chết bị từ chối chứ không bị đảo ngược |
| Tân thần là ai, thành thần thế nào? | Người được chọn, hoặc kẻ tham vọng nuốt Luna Dust | Sự kiện họ tạo thường vô nghĩa hoặc mâu thuẫn, như không còn hiểu chính mình | Người hấp thụ đủ ý chí tự do để vượt giới hạn con người; cái giá là mất dần bản thân |
| Cột Thiên Thủy và Vùng Cấm có gì bên trong? | Hiện tượng thủy triều, hoặc nơi ở quái vật cổ | Thời gian rối loạn, bóng ma lặp lại khoảnh khắc cuối, mọi dòng chảy hướng về nửa mặt trăng còn lại | Điểm nối giữa mặt đất và nửa mặt trăng, nơi niêm phong yếu nhất |

## Phần III: Lịch sử và các biến cố (câu 16–23)

**Câu 16. Những sự kiện lớn đã định hình thế giới**

| Sự kiện | Tóm tắt |
|---|---|
| Sự biến mất của nền văn minh cổ | Rất lâu trước khi mặt trăng vỡ, một nền văn minh xây hành lang đá, di tích, hầm ngục rồi biến mất dần (chiến tranh, dịch bệnh hay tự rời đi không ai biết). Họ là người đầu tiên chạm vào ý tưởng vươn lên trời; nhiều người tin con người trung cổ chỉ đang lặp lại sai lầm đó. |
| Cuộc vươn lên trời và mặt trăng vỡ | Một vương quốc dồn tài nguyên, tri thức và tham vọng để xây công trình chạm trời; cựu thần giáng hình phạt, mặt trăng nổ còn một nửa. Mốc mở đầu lịch sử hiện tại, chia thời gian thành "trước" và "sau". |
| Chiến trường Hạ Thiên | Ngay sau đó, đạo quân lớn chống lại hình phạt hoặc tranh nhau mảnh trăng đầu tiên, chết tại chỗ, để lại xương cốt, vũ khí, bóng ma lặp lại khoảnh khắc cuối. Không ai chắc đó là chiến tranh hay tàn sát. |
| Sự biến mất của cựu thần | Cựu thần dần ngừng can thiệp rồi biến mất, không lời giải thích. Dân chia hai phe: thần thất vọng bỏ rơi, hay thần sợ hãi mà rời đi. Con người phải tự quyết định số phận. |
| Cơn sốt Luna Dust và đại dịch Bụi Trăng | Mọi thế lực lao vào khai thác; căn bệnh lạ làm mất ký ức, đổi tính cách, biến một số người thành quái; nhiều làng biến mất, nhưng cũng tạo hệ sinh thái mới; chưa bao giờ hết hẳn ở Vùng Cấm. |
| Sự sụp đổ của đế chế | Đế chế giàu lên nhờ Luna Dust rồi rạn nứt: quý tộc tranh mỏ, vua mất kiểm soát, vùng xa tự cai trị. Mục ruỗng từ từ: thủ đô và vua còn, quyền thật chia cho gia tộc, giáo hội, hội mạo hiểm giả. |
| Thành phố nổi và sự tách biệt quý tộc | Một số gia tộc dùng mảnh Luna Dust khổng lồ nâng cả thành phố lên cao để tránh dịch; với dân bên dưới đó là bằng chứng con người chưa học được gì. |
| Cuộc phản loạn của người khai thác | Công nhân và mạo hiểm giả nghèo nổi dậy nhiều nơi, không thắng nhưng buộc quý tộc thương lượng, dẫn đến lệnh truy nã và hệ thống hội mạo hiểm giả. |
| Sự xuất hiện của tân thần | Vài người bình thường bất ngờ trở thành thần, tạo sự kiện kỳ lạ (ngôi làng biến mất, sông chảy ngược); giáo hội coi là dị đoan, quý tộc muốn kiểm soát, dân vừa sợ vừa thờ. |
| Hiện tại: thời kỳ sau sự kiện | Đế chế mục ruỗng, cựu thần vắng bóng, tân thần khó đoán, dịch chưa dứt, Luna Dust ai cũng cần mà không ai hiểu hết. Người chơi là một mạo hiểm giả nhỏ giữa lịch sử quá lớn, không phải người cứu thế. |

**Câu 17. Các thời đại**

- Thời Cổ Văn (huyền sử): từ khi nền văn minh cổ xây hành lang, di tích, hầm ngục đến khi họ biến mất; gần như không còn sử sách, chỉ chữ khắc và truyền thuyết.
- Thời Vươn Trời (trung cổ): các vương quốc mộc lên trên tàn tích, thời của hiệp sĩ, pháp sư, vua và tham vọng; kết thúc đúng đêm mặt trăng vỡ.
- Thời Đêm Vỡ: từ lúc mặt trăng nổ đến khi cựu thần biến mất hẳn; thời hỗn loạn nhất, con người nhận ra bị bỏ lại một mình.
- Thời Bụi Trăng (thời đế chế): từ khi biết Luna Dust dùng làm phép thuật và giả kim, đế chế giàu nhanh, thành phố nổi dựng lên, dịch lan; kết thúc khi người khai thác nổi dậy.
- Thời Phân Mảnh (hiện tại): quyền lực chia nhỏ giữa quý tộc, giáo hội, hội mạo hiểm giả; hầm ngục và vùng cấm thành nơi kiếm sống; tân thần xuất hiện; chưa kết thúc.

**Câu 18. Nguyên nhân trực tiếp dẫn tới tình trạng hiện tại**

Đêm Mặt Trăng Vỡ, khi các cựu thần trừng phạt con người vì đã vươn tới tận trời. Gần như mọi thứ hiện nay bắt nguồn từ đây. Để có "ngòi nổ" cụ thể, gợi ý thêm một sự kiện ngay trước đó: lễ hoàn thành công trình lớn nhất (tháp hoặc cầu thang lên trời) do vua, học giả và giáo sĩ chủ trì; khoảnh khắc đỉnh tháp chạm bầu trời, hoặc có người thực sự chạm được mặt trăng, là lúc hình phạt giáng xuống. Phân biệt: mặt trăng vỡ là nguyên nhân trực tiếp, còn đế chế mục ruỗng, bất bình đẳng và mạo hiểm giả nghèo liều mạng là kết quả của cơn sốt Luna Dust: mặt trăng vỡ tạo ra thế giới này, lòng tham và sự chia rẽ của con người khiến nó thành như hôm nay. Điều này khớp với chủ đề không có lựa chọn nào hoàn toàn đúng.

**Câu 19. Nhân vật lịch sử quan trọng nhất**

Gần như không ai còn sống; người chơi biết họ qua tin đồn, bia khắc và cổ vật.

| Nhân vật | Tóm tắt và di vật |
|---|---|
| Hiệp sĩ của những vì sao | Hiệp sĩ thời Vươn Trời, luôn nhìn lên trời, nói nghe tiếng gọi từ mặt trăng; dẫn quân ở Hạ Thiên. Di vật: mảnh giáp phát sáng, yếu gần Luna Dust, mạnh gần chiến trường cũ |
| Lãnh chúa của những đêm không ngủ | Canh biên giới nhiều năm, ám ảnh và hoang tưởng, có thể bị thời gian rối loạn biến thành thứ không còn là người. Di vật: đèn lồng, chuông cảnh báo, áo choàng không bao giờ tối (giúp không buồn ngủ nhưng mất cảm giác thời gian) |
| Những Chúa Bình Minh | Nhóm hiệp sĩ thề mang lại bình minh, cứu người, dựng làng; được coi như thần nhỏ; tan rã không rõ lý do. Di vật theo bộ (huy hiệu, kiếm, lá cờ), chỉ đủ sức khi tập hợp |
| Vị vua đầu tiên | Lập vương quốc trên tàn tích nền văn minh cổ, đặt viên đá đầu của công trình gây thảm họa. Di vật: vương miện, quý tộc và giáo hội đều muốn |
| Người sáng lập giáo hội | Giáo sĩ đầu tiên tin thần thật sự tồn tại; sau sự kiện rảo giảng nhân loại phạm tội kiêu ngạo. Di vật: sách thánh nhiều phiên bản mâu thuẫn |
| Kiến trúc sư công trình chạm trời | Thiết kế tháp/cầu thang lên trời, có thể là người đầu tiên chạm mặt trăng; sau thảm họa bị xử tử hoặc trốn vào Vùng Cấm. Di vật: bản vẽ (nguy hiểm nhất) |
| Nhà giả kim đầu tiên của Luna Dust | Phát hiện phép thuật/thuốc từ tinh thể, khơi mào cơn sốt khai thác, gây đại dịch khi thí nghiệm mất kiểm soát. Di vật: phòng thí nghiệm, sổ ghi chép rải rác |
| Kẻ phản bội | Bị nhớ là người bán đứng đồng đội, có thể là một Chúa Bình Minh; mỗi vùng kể một lý do khác (tiền, sợ, tin là đúng) |
| Người đầu tiên trở thành tân thần | Gần như không còn dấu vết con người; sự kiện lạ đầu tiên bắt đầu từ nơi ông ta xuất hiện. Cổ vật rất ít, cảm giác như vật đang nhìn lại người cầm |

**Câu 20. Sự kiện bị bóp méo hoặc cố tình che giấu**

| Sự kiện | Phiên bản chính thức | Thực tế (gợi ý) |
|---|---|---|
| Lý do mặt trăng vỡ | Con người kiêu ngạo nên bị phạt (lợi cho giáo hội và hoàng gia) | Bản khắc cổ cho thấy cựu thần "sợ"; bản khắc hay bị giáo hội thu giữ, người nhắc tới bị gọi là dị giáo |
| Chiến trường Hạ Thiên | Trận chiến anh hùng chống thần | Bóng ma cho thấy nhiều lính bị tàn sát, chạy trốn hoặc tranh mảnh trăng; hoàng gia phủ huy chương và bia tưởng niệm |
| Nguồn gốc đại dịch Bụi Trăng | Hậu quả tự nhiên của mặt trăng vỡ | Bùng mạnh khi quý tộc và nhà giả kim đẩy nhanh khai thác bất chấp cảnh báo; vùng bị bỏ mặc để bảo vệ mỏ; sổ sách bị đốt hoặc giấu ở thành phố nổi |
| Số phận kiến trúc sư | Mỗi phe kể một kiểu: bị xử tử, bị thần giết, trốn vào Vùng Cấm | Hoàng gia muốn ông là tội đồ duy nhất; giáo hội muốn ông là bằng chứng tội kiêu ngạo; có thể ông chỉ làm theo lệnh vua rồi bị bỏ rơi |
| Sự tan rã của Chúa Bình Minh | "Kẻ phản bội" | Có tư liệu gợi ý quý tộc tài trợ việc bán đứng, vì nhóm quá được lòng dân |
| Cuộc phản loạn khai thác | Nổi loạn bị dập nhanh | Kéo dài, quý tộc tổn thất nặng; hội mạo hiểm giả quảng bá như ân huệ nhưng mục đích thật là kiểm soát |
| Tân thần đầu tiên | (bị xóa) | Giáo hội xóa tên và lịch sử vì không giải thích được; mọi bản kể đều thiếu một đoạn |

Không có nguồn đáng tin tuyệt đối; người chơi phải đối chiếu các phiên bản. Điều này phù hợp cảm giác cô đơn kiểu Kafka: cả hệ thống nói dối mà không ai chịu trách nhiệm.

**Câu 21. Sự kiện không thể đảo ngược**

- Mặt trăng đã vỡ: dù gom lại mảnh, mặt trăng nguyên vẹn sẽ không bao giờ trở lại; thủy triều, địa chất, hệ sinh thái đổi vĩnh viễn.
- Sự ra đi của cựu thần: không lời cầu nguyện hay nghi lễ nào gọi họ trở lại; thế giới đã học cách sống thiếu họ.
- Luna Dust đã hòa vào mọi thứ (đất, nước, cơ thể); loại bỏ nó sẽ sụp đổ kinh tế, phép thuật và hệ sinh thái cùng lúc.
- Cái chết thông thường: người hồi sinh chỉ là ngoại lệ, không ai biết cách dùng cho người khác.
- Sự xuất hiện của tân thần: khi đã chứng minh người có thể thành thần, ý tưởng đó sẽ còn mãi.
- Lòng tin giữa các tầng lớp: sau dịch bị bỏ mặc, phản loạn và phản bội, khoảng cách không thể hàn gắn đơn giản.
- Những vùng bị thời gian biến dạng (Vùng Cấm, chân Cột Thiên Thủy): người ở đó không trở lại như trước.

## Phần III (tiếp): câu 22, 23

**Câu 22. Những gì người chơi có thể thay đổi hoặc viết tiếp**

Nguyên tắc "gợn sóng trên mặt hồ": mỗi hành động tạo ra một gợn, rồi mặt hồ lắng lại. Chỉ khi nhiều gợn cùng lúc, hình phản chiếu của mặt trăng vỡ mới đổi.

- Thay đổi được: quyền kiểm soát một hầm mỏ, một khu định cư hay một tuyến đường; quan hệ của bang hội với từng phe; giá và dòng chảy Luna Dust ở địa phương; lệnh truy nã và danh tiếng; tiến độ ghép lại sự thật từ di vật và bản khắc.
- Viết tiếp được: cách một sự kiện được ghi lại (phe nào giữ bằng chứng, phe nào bị lộ), tên và số phận của các bang hội trong Biên niên sử.
- Không đổi được: toàn bộ danh sách ở câu 21 (mặt trăng đã vỡ, cựu thần đã đi, Luna Dust hòa vào mọi thứ, cái chết thông thường, tân thần đã xuất hiện, niềm tin giữa các tầng lớp, vùng bị thời gian biến dạng).

**Câu 23. Lịch sử có được ghi chép khách quan không?**

Chọn: "Mỗi phe có cách viết lịch sử riêng" và "Không ai biết sự thật hoàn chỉnh". Khớp với câu 20: hoàng gia, giáo hội, quý tộc và cả mạo hiểm giả đều có lý do để kể sai, nên người chơi luôn phải đối chiếu nhiều phiên bản.

## Phần IV: Chủng tộc và nền văn minh (câu 24–30)

**Câu 24, 25, 27, 29. Chủng tộc, nguồn gốc, đặc điểm và tình trạng**

| Chủng tộc | Nguồn gốc | Tuổi thọ, khả năng, văn hóa | Tình trạng |
|---|---|---|---|
| Con người | Bản địa, không nguồn gốc đặc biệt; chủng tộc duy nhất dám vươn tới trời nên vừa là kẻ gây họa vừa là hy vọng cuối cùng | Khoảng 60–70 năm; thể chất không nổi bật nhưng thích nghi nhanh, học phép và giả kim dễ nhất; văn hóa chia rõ theo tầng lớp | Không bị đe dọa tuyệt chủng, nhưng văn minh suy tàn; nếu có tộc nào tự hủy diệt mình thì đó vẫn là con người |
| Elf (Cổ Duệ) | Hậu duệ trực tiếp của nền văn minh cổ; thừa hưởng ký ức hoặc huyết mạch mà chính họ cũng không hiểu hết | Sống vài trăm năm; mảnh, giác quan nhạy với Luna Dust; dễ bị ký ức quá khứ đè nặng; văn hóa trầm lặng, trọng tri thức và ghi nhớ | Suy giảm chậm: ít người, sinh ít, sống cô lập; mỗi người già mất đi là mất một phần ký ức cổ |
| Dwarf (Địa Tộc) | Thợ đầu tiên chủi xuống lòng đất tránh dịch sau thảm họa, qua nhiều đời sống gần Luna Dust mà thành tộc riêng | Sống lâu hơn người chút ít; chịu bụi, khí độc, bóng tối; khó dùng phép nhưng giỏi chế tạo, rèn đúc; dòng nhiễm bụi tính khí thất thường; văn hóa xoay quanh lời hứa, danh dự thợ, tình đồng đội | Vẫn mạnh nhưng các thị tộc nhiễm bụi nặng đang mất bản sắc, một số dòng đã mất hẳn |
| Ngư nhân | Hai thuyết: dân ven biển bị thủy triều và Luna Dust biến đổi sau sự kiện, hoặc vốn đã tồn tại dưới nước từ thời cổ; chưa xác nhận | Tuổi thọ ngắn hơn Elf, dài hơn người; móng vuốt, da trơn, mắt phát sáng, cảm nhận thủy triều như giác quan, yếu đi trên cạn khô; văn hóa truyền miệng, thờ triều và hang động | Đang bị thu hẹp lãnh thổ (khai thác ven biển, triều bất thường, xung đột); một số bộ lạc đã bị xóa sổ; có thể trở nên hung hãn hơn |
| Long tộc | Nguồn gốc cổ nhất, từ trước thời trung cổ; có người tin do cựu thần tạo ra hoặc thân cận cựu thần | Sống hàng nghìn năm; khổng lồ hoặc dáng gần người có vảy; hiếm sinh nở; văn hóa cô độc, quan sát | Ở ngưỡng cửa tuyệt chủng; bị săn lấy vảy và tinh thể, hoặc bị tìm để hỏi về cựu thần |
| Nhiễm Trăng | Người bình thường tiếp xúc Luna Dust qua nhiều đời, con cái mang đặc điểm mới; chủng tộc duy nhất sinh ra từ chính thảm họa | Tuổi thọ không ổn định; tinh thể mọc trên da, ánh sáng trong mắt, cảm nhận dòng Luna Dust như giác quan thứ sáu; văn hóa hình thành từ cô đơn và đoàn kết cộng đồng nhỏ | Số lượng tăng nhưng văn hóa bị đe dọa vì bị xa lánh, truy đuổi, coi như tài nguyên hoặc bị đồng hóa |
| Tộc Quan Nguyệt (đã tuyệt chủng) | Từng canh giữ hoặc nghiên cứu mặt trăng thời cổ; có thể biết sự thật nên bị cựu thần xóa bỏ hoặc tự tan biến | Chỉ còn qua di tích (đền thờ, dụng cụ quan sát, bản khắc); được cho là sống lâu, giác quan hướng lên trời | Đã mất; là lời cảnh báo: các tộc còn sống đang trải qua phiên bản chậm hơn của cùng số phận |

Nhìn chung không tộc nào suy tàn vì chiến tranh đơn thuần; họ suy tàn vì thế giới thay đổi quá nhanh sau sự kiện mặt trăng vỡ.

**Câu 26. Quan hệ giữa các chủng tộc**

- Lịch sử chiến tranh: con người với Ngư nhân quanh biển và hang động (vì vỏ sò, óc ma pháp); con người với Địa Tộc về quyền kiểm soát mỏ, nay phần lớn chuyển thành quan hệ thuê mướn.
- Phân biệt chủng tộc: Nhiễm Trăng bị xa lánh nhất (sợ lây dịch, hóa quái), tầng thấp nhất nhiều nơi; Elf bị coi kiêu ngạo, ám ảnh quá khứ; Ngư nhân bị coi dã man.
- Liên minh chính trị: quý tộc liên minh Địa Tộc vì Luna Dust; hội mạo hiểm giả thuê người nhiều tộc; một số Elf hợp tác giáo hội bảo vệ tri thức cổ, đầy nghi kỵ.
- Chung sống hòa bình ở quy mô nhỏ: quán trọ và hội mạo hiểm giả, nhưng ánh mắt dè chừng khi ai đó dùng phép hoặc có dấu hiệu nhiễm bụi (nối với chủ đề cô đơn giữa đám đông).
- Long tộc không tham gia chính trị, chỉ xuất hiện khi có biến cố lớn, không ai chắc họ đứng về phía nào.
- Mỗi lần một tộc biến mất, thế giới mất đi một góc nhìn về sự thật.
- Thù hận không phải gốc rễ: phần lớn xung đột đến từ Luna Dust và nỗi sợ thay đổi, khớp chủ đề thù ghét ý chí tự do: mỗi tộc đều sợ thứ không còn giống mình.

**Câu 28. Các nền văn minh nổi bật**

| Nền văn minh | Chính quyền | Công nghệ | Tôn giáo | Quân sự | Kinh tế |
|---|---|---|---|---|---|
| Đế chế Con người | Quân chủ danh nghĩa; quyền thật ở gia tộc quý tộc, giáo hội, hội mạo hiểm giả | Giả kim và cơ khí chạy bằng Luna Dust kiểu Victoria pha phép thuật (đèn tinh thể, đồng hồ cổ, cần cẩu nâng đá) | Giáo hội dạy tội kiêu ngạo, dè chừng tân thần | Hiệp sĩ và quân đoàn truyền thống, thêm lính đánh thuê và mạo hiểm giả | Khai thác, buôn bán Luna Dust, thuê mạo hiểm giả; của cải tập trung vào số ít |
| Thành phố nổi | Hội đồng các gia tộc, kín đáo, nhiều thủ tục | Tiên tiến nhất, mảnh Luna Dust lớn giữ cả thành phố lơ lửng | Pha trộn, thờ chính con người và thành tựu | Vệ binh tinh nhuệ, ít tham chiến ngoài | Sống nhờ thuế và lao động bên dưới |
| Vương quốc Địa Tộc | Các thị tộc thợ thủ công, đứng đầu là trưởng lão, quyết theo hội đồng | Rèn đúc, khai thác, vật liệu pha Luna Dust tốt nhất | Tôn kính tổ tiên và đá | Phòng thủ vững, ít tấn công | Xuất kim loại, trang bị, Luna Dust tinh chế |
| Cộng đồng Cổ Duệ | Hội thông thái, theo truyền thống và ký ức | Phép tinh vi, giải mã văn tự cổ và cơ chế di tích | Thờ ký ức và văn minh đã mất | Nhỏ, trịnh sát và phép thuật | Trao đổi tri thức, vật phẩm cổ, sách vở |
| Bộ lạc Ngư nhân | Nhóm theo dòng triều, đứng đầu là người cảm triều rõ nhất | Ít khí cụ, khéo với vỏ sò, xương, đá biển | Thờ thủy triều và thứ sâu thẳm trong biển | Phục kích trong hang, chiến đấu tập thể | Trao đổi vỏ sò, óc ma pháp, đồ trôi dạt |
| Nền văn minh cổ (đã mất) | Không còn, chỉ còn di tích | Có thể đạt mức hiểu biết về mặt trăng mà ngày nay không ai làm được | — | — | — |

Kiến trúc của từng nền văn minh xem ở câu 102.

**Câu 30. Chủng tộc hoặc nền văn minh bị thế giới hiểu lầm**

| Đối tượng | Điều thế giới tin | Thực tế (lộ dần) |
|---|---|---|
| Ngư nhân | Quái vật dã man | Có văn hóa, luật triều và ngôn ngữ riêng; xung đột chủ yếu do con người khai thác ven biển |
| Nhiễm Trăng | Mang bệnh dịch, sẽ hóa quái | Không lây; nhiều người cảm nhận Luna Dust tốt hơn mọi tộc khác |
| Elf (Cổ Duệ) | Kiêu ngạo, ám ảnh quá khứ | Giữ ký ức cổ nên sợ lặp lại sai lầm, không phải khinh người |
| Long tộc | Kẻ thờ ơ, biết hết về cựu thần | Còn rất ít, chính họ cũng không chắc cựu thần đã đi đâu |
| Địa Tộc nhiễm bụi | Điên loạn, không đáng tin | Phần lớn vẫn giữ lời hứa; tính khí thất thường là triệu chứng, không phải bản chất |
| Tân thần | Được chọn, hoặc kẻ tham vọng | Là người đang mất dần bản thân (xem bí ẩn 4, câu 15) |

## Phần V: Thần thoại, phép thuật và sức mạnh (câu 31–38)

**Câu 31. Thế giới có thần linh không?**

Chọn: "Thần linh đã biến mất" cho cựu thần, và thêm một lớp mới: tân thần là những con người đang trở thành thần. Không có vị thần nào đáp lời cầu nguyện đều đặn.

**Câu 32. Quyền lực và giới hạn của thần linh**

|  | Cựu thần | Tân thần |
|---|---|---|
| Quyền lực | Giáng hình phạt ở tầm thiên thể (làm vỡ mặt trăng, đảo loạn thủy triều) | Gây sự kiện kỳ lạ cục bộ: một ngôi làng biến mất, một con sông chảy ngược |
| Giới hạn | Không thể tồn tại khi ý chí tự do được giải phóng; vì thế họ sợ chứ không chỉ giận | Không kiểm soát được sức mạnh; sự kiện thường vô nghĩa, mâu thuẫn; mất dần bản thân |
| Tình trạng | Biến mất, không can thiệp | Đang xuất hiện, vừa được thờ vừa bị nghi kỵ |

**Câu 33. Phép thuật tồn tại dưới hình thức nào?**

Chọn: "Một nguồn sức mạnh bí ẩn khác" — Luna Dust, tinh thể của ý chí tự do. Phép thuật không phải năng lượng tự nhiên hay ân huệ thần linh; nó là thứ con người rút ra từ một mảnh ý chí. Ma thuật cổ đại (văn tự của Cổ Duệ) và nghiên cứu giả kim chỉ là hai cách khai thác cùng một nguồn.

**Câu 34. Ai có thể sử dụng phép thuật?**

Bất kỳ ai có Luna Dust hoặc vật dẫn từ nó và học được cách dùng; không cần huyết thống. Khác biệt giữa các tộc:

- Con người: học nhanh nhất.
- Elf: cảm nhận tinh thể từ xa, dùng phép tinh vi.
- Nhiễm Trăng: cảm nhận dòng Luna Dust như giác quan thứ sáu.
- Địa Tộc: khó dùng phép nhưng giỏi chuyển hóa vật liệu.
- Ngư nhân: gắn với thủy triều hơn là với tinh thể.

**Câu 35. Cái giá của phép thuật**

Không trừ tuổi thọ (câu 14). Cái giá nằm ở bốn lớp:

- Tài nguyên: phải có Luna Dust, mỗi lần dùng là một lần tiêu hao.
- Dấu vết: ánh sáng lạ, mùi, khí tức mà người xung quanh cảm nhận được.
- Xã hội: đồng đội sợ hãi hay chán ghét, dù mục đích tốt hay xấu.
- Cơ thể và tâm trí: dùng quá mức hoặc tiếp xúc lâu làm nhiễm bụi dần, nghe thấy "tiếng nói" của người lạ.

**Câu 36. Các hệ thống sức mạnh**

| Hệ thống | Nguồn | Ai dùng | Rủi ro chính |
|---|---|---|---|
| Thuật Bụi Trăng | Luna Dust trực tiếp | Pháp sư mọi tộc | Dấu vết, bị cô lập |
| Giả kim | Luna Dust tinh chế | Nhà giả kim, Địa Tộc | Nhiễm bụi, thí nghiệm mất kiểm soát |
| Cơ khí tinh thể | Luna Dust trong máy móc | Đế chế, Aeloria | Lệ thuộc nguồn cung |
| Cổ thuật | Văn tự cổ + ký ức | Cổ Duệ | Ký ức quá khứ đè nặng |
| Thuật Triều | Thủy triều | Ngư nhân | Yếu đi khi xa biển |
| Chiến kỹ hiệp sĩ | Luyện tập, ý chí | Hiệp sĩ, lính đánh thuê | Không có sức bảo vệ trước Luna Dust |
| Thần thuật (lời nguyện) | Niềm tin | Giáo sĩ, tín đồ | Không đảm bảo kết quả |
| Biến dị | Nhiễm bụi qua nhiều đời | Nhiễm Trăng, quái | Không chọn được, bị xa lánh |

**Câu 37. Sức mạnh bị cấm hoặc nguy hiểm**

- Nuốt Luna Dust để vượt giới hạn con người (con đường tân thần).
- Nhồi bụi vào người sống hoặc tạo sinh vật nhân tạo từ bụi.
- Lắng nghe và trò chuyện sâu với "tiếng nói" trong mảnh trăng.
- Thí nghiệm hồi sinh người chết.
- Xây công trình chạm trời lần nữa, hoặc triệu gọi cựu thần.

Giáo hội cấm cả nhóm này dưới tội "kiêu ngạo"; điều thú vị là quý tộc cấm công khai nhưng lén tài trợ bí mật.

**Câu 38. Sức mạnh ảnh hưởng đến chính trị, quân sự, xã hội**

- Chính trị: ai kiểm soát mỏ Luna Dust kiểm soát quyền lực; phép thuật là tài sản bị độc quyền bằng giấy phép.
- Quân sự: pháp sư hiếm và dễ bị nghi kỵ, nên quân đội vẫn dựa vào hiệp sĩ và cơ khí; mạo hiểm giả được thuê cho những việc quân đội không muốn đứng tên.
- Xã hội: người dùng phép bị cô lập dù được cần đến; đây là nguồn trực tiếp của cảm giác cô đơn giữa đám đông.

## Phần VI: Phe phái và xung đột (câu 39–47)

**Câu 39–41, 43–45. Danh sách thế lực, mục tiêu, niềm tin, đứng đầu, quyền lực, mạnh/yếu**

Mười thế lực lớn. Tên người đứng đầu để dành cho các canto sau; ở đây chỉ ghi chức danh.

| Thế lực | Mục tiêu cuối | Niềm tin | Đứng đầu (quyền lực) | Mạnh / yếu |
|---|---|---|---|---|
| Hoàng gia | Giữ ngôi và hình ảnh đế chế | Trật tự quan trọng hơn sự thật | Nhà vua (có danh, gần như không có thực quyền) | Mạnh: chính thống, thủ đô. Yếu: không kiểm soát được các gia tộc |
| Gia tộc quý tộc và Hội đồng Aeloria | Kiểm soát mỏ Luna Dust, tách khỏi mặt đất | Thành tựu của mình đáng được tôn thờ | Hội đồng các gia tộc (kiểm soát lẫn nhau, chậm, nhiều thủ tục) | Mạnh: tiền, công nghệ. Yếu: mất gốc, phụ thuộc lao động bên dưới |
| Giáo hội Tội Kiêu Ngạo (gợi ý) | Giữ quyền giải thích thảm họa | Nhân loại đã phạm tội, cần sám hối | Giáo hoàng hoặc Hội đồng giáo sĩ (bị quý tộc tài trợ chi phối) | Mạnh: niềm tin, sách vở, nhà thờ. Yếu: kinh thánh tự mâu thuẫn, bản khắc cổ đe dọa nền tảng |
| Hội Mạo hiểm giả | Duy trì hệ thống thuê và giữ quyền kiểm soát | Danh tiếng và hợp đồng là luật | Chủ tịch Hội (chịu áp lực quý tộc và giáo hội) | Mạnh: mạng lưới, tin tức. Yếu: nội bộ phân rã giữa người giỏi và mạo hiểm giả nghèo |
| Thị tộc Địa Tộc | Bán Luna Dust với giá tốt, giữ bản sắc | Lời hứa và tay nghề là danh dự | Hội đồng các trưởng lão | Mạnh: chế tạo, phòng thủ. Yếu: nhiễm bụi, ít tấn công |
| Hội Thông thái Cổ Duệ | Bảo tồn tri thức, ngăn lặp lại sai lầm | Ký ức cần được giữ | Hội đồng thông thái theo truyền thống | Mạnh: hiểu di tích. Yếu: ít người, ngại thay đổi |
| Bộ lạc Ngư nhân | Giữ biển và hang động | Thủy triều là thần | Người cảm nhận triều rõ nhất trong mỗi nhóm | Mạnh: phục kích trong hang. Yếu: lãnh thổ thu hẹp, không liên kết với nhau |
| Giáo phái Bể Huyết (gợi ý) | Đỡ mặt trăng vỡ phản chiếu rõ hơn; chạm vào tiếng nói trong tinh thể | Hiến tế mở cửa cho ý chí chảy vào người | Người canh hồ (không rõ danh tính) | Mạnh: bí ẩn, hiểu bể máu. Yếu: bị mọi phe truy lùng |
| Tân thần và tín đồ | Mỗi tân thần một mục tiêu riêng (thường tự mâu thuẫn) | Ý chí tự do là thứ đáng thờ | Không có chung một người đứng đầu | Mạnh: sức mạnh cục bộ lớn. Yếu: khó đoán, mất bản thân |
| Huynh đệ Hầm Mỏ (gợi ý) | Chấm dứt bóc lột, lấy lại mỏ | Người đào mỏ xứng đáng chia lợi | Nhóm trưởng phân tán, không có thuật lệ chung | Mạnh: số đông, am hiểu hầm. Yếu: nghèo, thiếu tổ chức |

Tộc Long và các nhóm Nhiễm Trăng nhỏ không phải thế lực, xuất hiện như nhân tố khi có biến cố.

**Câu 42. Quan hệ giữa các phe**

- Quý tộc – Địa Tộc: liên minh vì Luna Dust, nghi kỵ lẫn nhau.
- Quý tộc – Giáo hội – Hoàng gia: hòa bình mong manh, cạnh tranh quyền.
- Quý tộc – Hội Mạo hiểm giả: cạnh tranh kinh tế ẩn dưới quan hệ thuê mướn.
- Giáo hội – Cổ Duệ: thỏa thuận bí mật về tri thức cổ, nghi kỵ hai chiều.
- Con người – Ngư nhân: đối đầu, thỉnh thoảng chiến tranh ven biển.
- Giáo hội – Tân thần: đối đầu, coi là dị giáo.
- Quý tộc – Huynh đệ Hầm Mỏ: đối đầu, thỉnh thoảng chiến sự nhỏ.
- Giáo phái Bể Huyết: bị tất cả truy lùng công khai, một số quý tộc thỏa thuận bí mật.

**Câu 46. Phe nào giấu mục tiêu thật sự**

- Hoàng gia: muốn chôn bản khắc cổ và che lỗi quyết định xây công trình chạm trời.
- Quý tộc Aeloria: tài trợ bí mật cho việc thí nghiệm bị cấm (câu 37), muốn có tân thần của riêng mình.
- Giáo hội: bề ngoài chống tân thần, thực ra muốn biết làm sao con người trở thành thần để kiểm soát.
- Hội Mạo hiểm giả: được lập để kiểm soát người từng nổi dậy, không phải để giúp người nghèo.
- Các tân thần: không phải ai cũng biết mình đang làm gì.

**Câu 47. Xung đột có thể thành chiến dịch lớn**

- Tranh giành mỏ: quý tộc và Hầm Mỏ (báo cáo "khai thác quá sâu" và đào ra quái).
- Khủng hoảng tân thần: giáo hội, quý tộc và dân chúng tranh nhau định nghĩa một sự kiện lạ (ngôi làng biến mất).
- Chiến tranh ven biển: con người và Ngư nhân quanh vỏ sò và óc ma pháp.
- Đảo chính: Aeloria hoặc một gia tộc lật đổ nhà vua danh nghĩa.
- Cuộc truy tìm di vật: mảnh giáp, vương miện, bản vẽ kiến trúc sư (mọi phe đều cần).
- Khủng hoảng Vùng Cấm: Luna Dust lan rộng, giáo phái Bể Huyết hành động.
- Xung đột trong chính bang hội người chơi: phản bội, truy nã, tranh chia phần.

## Phần VII: Nhân vật chính và nhân vật lịch sử (câu 48–55)

**Câu 48. Game có nhân vật chính cố định không?**

- Người điều khiển đóng vai người quan sát, không hản là nhân vật chính theo kiểu anh hùng.
- Nhân vật tỉnh lại trên một mõm đá hướng ra biển, với cái đầu đau. Là chủ một bang hội, đồng thời là một cựu hiệp sĩ.
- Vừa tỉnh lại, chạy vào tàn tích để gặp hai nhân vật đầu tiên: một hiệp sĩ và một nữ tư tế.
- Nhân vật ta điều khiển chỉ là người thuật lại, chứng kiến tất cả sự lớn mạnh hay lụi tàn dần của bang hội.

**Câu 49. Xuất thân**

Một hiệp sĩ dòng đền từng làm việc cho một vị lãnh chúa (hiện chưa rõ thông tin), chỉ biết người này có tấm áo choàng như dệt từ những vì sao, mang lại cho người nhìn chăm chú cảm giác siêu thực.

**Câu 50. Mục tiêu**

Không phải anh hùng nghĩa hiệp hay gương mẫu. Hiện hắn chỉ là một thương nhân cố giàu lên bằng mớ bụi mặt trăng.

**Câu 51. Bí mật hoặc quá khứ đặc biệt**

Có, nhưng ở Canto 1 chưa tiết lộ nhiều.

**Câu 52. Vai trò của người chơi**

Một người bình thường; một kẻ quản lý ban hội; cựu hiệp sĩ của một phe phái chưa rõ; người không thể thay đổi lịch sử.

**Câu 53. Người chơi tự quyết định nguồn gốc và danh tính?** Không.

**Câu 54. Nhân vật chính có thể thất bại, bị đánh bại hoặc thay đổi quan điểm?** Không.

**Câu 55. Nhân vật trung tâm của cốt truyện dài hạn**

Những người trong ngôi làng, người hướng dẫn, người đưa tin, tất cả ai xuất hiện đóng vai trò then chốt; họ sẽ được phát triển lâu dài ở các canto sau.

## Phần VIII: NPC và hệ thống nhân vật (câu 56, 62–65)

**Câu 56. Vai trò của NPC**

Chọn: cung cấp nhiệm vụ; buôn bán và sản xuất; có cuộc sống riêng (gia đình, nghề, mục tiêu — câu 61); có câu chuyện riêng do kịch bản canto viết sẵn (chạy độc lập với người chơi, nhưng NPC không tự quyết); có thể trở thành nhân vật lịch sử. "Tham gia chiến tranh" và "quản lý thành phố" chỉ ở cấp phe phái, không phải từng NPC tự quyết.

**Câu 57. NPC có được chết vĩnh viễn không?** NPC không thể chết; cái chết chỉ có thể xảy ra khi trạng thái thế giới cho phép.

**Câu 58. NPC ghi nhớ người chơi?** Không.

**Câu 59. NPC thay đổi thái độ, lòng trung thành, quan điểm?** Không.

**Câu 60. NPC tự quyết định khi người chơi không xuất hiện?** Không.

**Câu 61. NPC có gia đình, quan hệ, nghề nghiệp, mục tiêu riêng?** Có.

**Câu 62. NPC quan trọng**

- Hai người đầu tiên người chơi gặp trong tàn tích: một hiệp sĩ và một nữ tư tế.
- Dân trong ngôi làng mở đầu, người hướng dẫn, người đưa tin (câu 55).
- Thương nhân Luna Dust, chủ quán trọ.
- Đại diện quý tộc thuê mạo hiểm giả.
- Thủ lĩnh nhóm Hầm Mỏ.
- Nhà giả kim và học giả Cổ Duệ.
- Người dân bình thường có ảnh hưởng lớn (ví dụ: người thợ giữ chìa khóa một hầm bí mật).

Nhà vua và những người đứng đầu phe chỉ xuất hiện khi canto đủ xa.

**Câu 63. NPC có thể trở thành nhân vật lịch sử không?**

Có, nhưng do kịch bản của canto quyết định, không phải do NPC tự thăng tiến. Mỗi canto chọn một ít NPC để ghi vào Biên niên sử, sau đó các phe kể về họ theo nhiều cách (câu 20).

**Câu 64. NPC có thể biến mất vì sự kiện lịch sử không?**

Có. Vì NPC không chết (câu 57), "biến mất" là một trong ba hình thức: mất tích (ngôi làng của họ biến mất do tân thần), bị Nhiễm Bụi biến đổi thành Nhiễm Trăng hoặc quái, hoặc rời đi. Đây là cách vừa giữ được ràng buộc "NPC không chết", vừa tạo sức nặng cho sự kiện.

**Câu 65. Mức độ tự chủ của NPC**

Chọn: "Chủ yếu theo kịch bản", đúng với câu 58–60. Sự sống của thế giới được đảm bảo ở cấp phe phái và khu vực (danh tiếng bang hội, giá Luna Dust, lệnh truy nã, cục diện mỏ), không ở cấp từng NPC tự nhớ và tự quyết.

## Phần IX: Cốt truyện chính và nhánh (câu 66–73)

**Câu 66. Cốt truyện trung tâm**

Chọn: "Một câu chuyện trung tâm nhưng nhiều tuyến nhánh", chia theo canto. Tuyến chính là việc người kể chuyện chứng kiến bang hội lớn mạnh hay lụi tàn trên nền bí ẩn mặt trăng; tuyến nhánh là từng phe, từng khu vực, từng NPC.

**Câu 67. Biến cố khởi đầu**

Nhân vật tỉnh lại trên một mõm đá hướng ra biển, đầu đau, không nhớ vì sao mình ở đó. Gần đó là một tàn tích, và hắn chạy vào gặp một hiệp sĩ cùng một nữ tư tế. Biến cố nhỏ, không phải trận chiến lớn.

**Câu 68. Giới thiệu thế giới qua cách nào?**

Chọn: "Một nhiệm vụ nhỏ" và "Một bí ẩn cần khám phá". Người chơi đọc thế giới qua những vọng các mảnh nhỏ (bản khắc, đồ vật, lời kể của dân làng) trước khi thấy bức tranh lớn.

**Câu 69. Bí ẩn hé lộ theo giai đoạn**

| Canto | Bí ẩn được hé lộ | Mức độ |
|---|---|---|
| 1 | Luna Dust phản ứng với cảm xúc; người chơi tỉnh lại ở đâu và vì sao | Hiểu một lát cắt nhỏ |
| 2 | Cựu thần "sợ" chứ không chỉ giận (bản khắc cổ) | Nghi ngờ phiên bản chính thức |
| 3 | Người hồi sinh và cách Luna Dust giữ ý chí | Hiểu cái chết bị từ chối |
| 4 | Tân thần là ai và cái giá phải trả | Thấy hệ quả của ý chí tự do |
| 5 | Bản chất mặt trăng và Cột Thiên Thủy | Sự thật ngầm, chỉ gợi đến khi người chơi đã đủ mảnh ghép |

Người chơi không bao giờ nhận được lời giải tuyệt đối; mỗi canto chỉ đổi lại một phiên bản tin cậy hơn.

**Câu 70. Các tuyến truyện có liên kết không?**

Có, qua ba sợi dây: bí ẩn chung (mảnh trăng), các phe cùng có mặt ở nhiều nơi, và các di vật xuyên suốt (mảnh giáp phát sáng, hồ sơ kiến trúc sư, sổ ghi chép nhà giả kim).

**Câu 71. Nhiệm vụ phụ có ảnh hưởng đến cốt truyện lớn không?**

Có, theo nguyên tắc gợn sóng: mỗi nhiệm vụ phụ cho ra một "mảnh bằng chứng" hoặc một thay đổi quan hệ phe. Một mảnh đơn lẻ không đổi được gì; nhiều mảnh cùng hướng mới mở khóa thêm phiên bản sự thật hoặc phần thưởng của canto.

**Câu 72. Các kết thúc dự kiến**

Nhân vật chính không thất bại hay đổi quan điểm (câu 54), nên các kết thúc là về số phận của bang hội và thế giới:

- Niêm phong: khôi phục trật tự cựu thần, đánh đổi ý chí tự do.
- Giải phóng: ý chí tự do tràn ra hoàn toàn, tân thần nhiều lên, thế giới bước vào thời kỳ mới đầy rủi ro.
- Chung sống: không niêm phong cũng không giải phóng, thế giới tự tìm cân bằng mỏng manh.
- Lụi tàn: bang hội tan rã trong tầm nhìn của người kể chuyện; thế giới tiếp tục mà không cần họ.

Không có kết thúc "đúng", khớp với chủ đề không có lựa chọn nào hoàn toàn đúng.

**Câu 73. Cốt truyện qua nhiều season?**

Có. Mỗi canto là một season, có bí ẩn riêng, vùng mới và một nhóm NPC được phát triển sâu hơn (câu 55).

## Phần X: Người chơi và quyền viết lịch sử (câu 74–84)

Mọi thay đổi của người chơi diễn ra ở cấp khu vực, phe phái và bang hội. NPC làm theo kịch bản (câu 58–60, 65), nên "số phận NPC" chỉ thay đổi khi canto quyết định.

**Câu 74. Người chơi có thể thay đổi gì?**

Chọn: "Tất cả yếu tố trong giới hạn thiết kế", cụ thể:

| Yếu tố | Mức độ |
|---|---|
| Quyền kiểm soát lãnh thổ | Cục bộ (mỏ, trạm, khu định cư), không đổi bản đồ thế giới |
| Quan hệ giữa các phe | Độ thiện cảm của từng phe với bang hội, không đổi liên minh lớn |
| Kinh tế | Giá Luna Dust địa phương, tuyến thương mại |
| Chính quyền | Chính quyền khu định cư nhỏ, không phải triều đình |
| Số phận NPC | Theo kịch bản canto (mất tích, nhiễm bụi, rời đi) |
| Các tuyến truyện | Chọn tuyến nhánh nào được mở rộng |
| Sự kiện lịch sử | Chỉ cách ghi chép, không đổi sự thật nền (câu 21) |

**Câu 75. Sự kiện do cộng đồng quyết định hoàn toàn**

- Ai giữ mỏ, trạm, khu định cư nhỏ.
- Lệnh truy nã và danh tiếng cá nhân.
- Giá Luna Dust địa phương và tuyến thương mại.
- Bang hội nào được nhắc tên trong sử của phe nào.
- Tên gọi dân gian cho các địa điểm mới khám phá.

**Câu 76. Sự kiện bắt buộc do đội ngũ phát triển kiểm soát**

- Mọi thứ trong danh sách bất khả đảo ngược (câu 21).
- Sự thật ngầm của các bí ẩn lớn (câu 15).
- Thời điểm và địa điểm xuất hiện của tân thần.
- Chu kỳ quái vật và thời gian biến dạng.
- Cột Thiên Thủy, Vùng Cấm và kết thúc của mỗi canto.
- Những NPC trung tâm của canto.

**Câu 77. Người chơi có thể tạo tổ chức mới không?**

Có. Bang hội là hình thức cơ bản; bang hội có thể kết hợp thành hội đoàn. Không tạo được giáo phái hay thế lực có thần quyền.

**Câu 78. Guild có thể thành thế lực chính trị không?**

Có, theo bậc: bang hội, hội đoàn, rồi thế lực được các phe khác công nhận. Thế lực người chơi không thay thế được mười thế lực ở câu 39, nhưng có thể làm chúng cạnh tranh, hợp tác hoặc bị đánh mất uy tín.

**Câu 79. Xây thành phố, công trình, tuyến thương mại**

Có giới hạn: doanh trại, trạm trung chuyển, cầu, kho và tuyến thương mại. Không xây thành phố độc lập ở Canto 1, và không được xây công trình chạm trời (câu 37).

**Câu 80. Người chơi có thể trở thành nhân vật lịch sử không?**

Có, nhưng không được ghi thẳng: mỗi phe viết về họ theo một cách, có phe gọi là anh hùng, có phe gọi là kẻ phản bội. Điều này nhất quán với câu 20.

**Câu 81. Nếu một thành phố bị chiếm đóng**

| Yếu tố | Thay đổi |
|---|---|
| Kiến trúc | Cờ và biểu tượng đổi ngay; vết cháy, biển cấm xuất hiện dần; công trình lớn không đổi |
| NPC | Một số NPC bỏ đi hoặc bị thay bằng NPC của phe chiếm; NPC gốc không chết |
| Luật pháp | Giấy phép dùng phép, thuế, giờ giới nghiêm theo phe mới |
| Nhiệm vụ | Nhiệm vụ của phe cũ đóng, nhiệm vụ mới từ phe chiếm |
| Kinh tế | Giá Luna Dust, phí và nguồn cung thay đổi |
| Ngoại giao | Phe mất thành bị đánh giá lại, các phe khác phản ứng |

**Câu 82. Nếu người chơi không can thiệp vào sự kiện lớn**

Sự kiện chạy theo "dòng chảy mặc định" (câu 121), thường nghiêng về phía các phe có quyền lực (quý tộc, giáo hội), và được ghi vào Biên niên sử theo phiên bản của họ. Không can thiệp cũng là một hành động có hậu quả.

**Câu 83. Hậu quả lưu vĩnh viễn trong World Chronicle**

- Thay đổi chủ quyền của mỏ, khu định cư và tuyến thương mại lớn.
- Phe nào bị đánh mất uy tín hoặc lộ bí mật.
- NPC bị mất tích, nhiễm bụi hoặc rời đi.
- Tân thần mới xuất hiện và sự kiện họ gây ra.
- Bang hội nào trở thành hội đoàn hoặc thế lực.
- Mỗi phiên bản lịch sử của từng phe, kèm phiên bản nào được nhiều người tin.

**Câu 84. Sự kiện người chơi chỉ chứng kiến, không ngăn được**

- Lần đầu mỗi vùng xuất hiện tân thần.
- Chu kỳ quái và đêm khuyết đầu tiên của mỗi canto.
- Bóng ma chiến trường Hạ Thiên lặp lại khoảnh khắc cuối.
- Sự biến mất của một ngôi làng.
- Quá trình một Long tộc cuối cùng rời đi hoặc chết.

## Phần XI: Sinh vật, quái vật và mối đe dọa (câu 85–91)

**Câu 85. Sinh vật tồn tại**

| Loại | Ví dụ / nơi xuất hiện |
|---|---|
| Động vật thông thường | Ngựa, chó, chim; đã thích nghi với bụi, vài loài đổi màu mắt |
| Quái vật đột biến | Sinh ra từ đào quá sâu ở hầm mỏ và hầm ngục sâu |
| Sinh vật ma thuật | Thực vật săn mồi và sinh vật ngụy trang thành ánh sáng (Rừng Dạ Quang); sinh vật hệ sinh thái mới ở Vùng Cấm |
| Sinh vật cổ đại | Long tộc, thú thần thoại còn sót ở di tích và vùng hoang |
| Sinh vật nhân tạo | Người máy tinh thể của đế chế, sản phẩm thí nghiệm giả kim thất bại |
| Thực thể siêu nhiên | Bóng ma lặp lại khoảnh khắc cuối ở chiến trường Hạ Thiên, "ánh sáng" ở Cột Thiên Thủy |

**Câu 86. Nguồn gốc quái vật**

- Đột biến do tiếp xúc Luna Dust lâu ngày.
- Hệ sinh thái mới quanh các mảnh Luna Dust lớn.
- Tàn dư thần thoại còn lại từ thời cổ và thời Vươn Trời.
- Sản phẩm của bệnh dịch Bụi Trăng và thí nghiệm giả kim.

**Câu 87. Hành vi và lãnh thổ**

Có. Mỗi khu vực có chuỗi thức ăn riêng (hầm ngục sâu: quái ăn nhau, thực vật mọc từ xác). Một số quái xuất hiện theo chu kỳ gắn với đêm khuyết, triều cường hoặc khi mảnh Luna Dust lớn thức tỉnh (câu 14). Người chơi học chu kỳ để chuẩn bị hoặc né tránh.

**Câu 88. Quái gắn với lịch sử và truyền thuyết (gợi ý)**

- Kẻ Lặp Lại: lính ở Hạ Thiên mãi lặp lại khoảnh khắc cuối, tấn công người chơi khi người chơi bị ảo ảnh đánh lừa.
- Người Giữ Đèn: biến thể của những người canh không ngủ, trông như đèn lồng sống (gợi nhớ Lãnh chúa của những đêm không ngủ).
- Quái Mắt Triều: sinh vật hang biển có đôi mắt phát sáng, hiện khi triều cường.
- Thú Quan Nguyệt: kẻ còn sót bị nhốt trong đền thờ của Tộc Quan Nguyệt.
- Rễ Bụi: cây mọc từ xác trong hầm ngục sâu, dính liền nhiều xác.

**Câu 89. Mối đe dọa lớn nhất**

Bốn lớp chồng nhau, không có kẻ ác duy nhất:

- Luna Dust lan rộng và nhiễm bụi, kéo theo quái và quên lãng ký ức.
- Nửa mặt trăng còn lại và điểm nối ở Cột Thiên Thủy: niêm phong yếu dần.
- Lòng tham của chính con người: có thể lặp lại sai lầm vươn trời.
- Tân thần mất kiểm soát.

**Câu 90. Mối đe dọa có ý thức và mục tiêu riêng không?**

Một phần. Mỗi mảnh Luna Dust mang một phần tâm trí (câu 15), nên không có "kẻ ác" thống nhất mà là vô số ý chí vỡ vụn, mỗi mảnh muốn một thứ khác nhau. Nửa mặt trăng còn lại có thể là nơi giữ cựu thần; ý thức và mục tiêu của nó là sự thật ngầm.

**Câu 91. Thế lực lợi dụng mối đe dọa**

- Quý tộc Aeloria: dùng sự hiếm Luna Dust để độc quyền, tài trợ thí nghiệm bị cấm.
- Giáo hội: dùng nỗi sợ để giữ quyền dạy dỗ.
- Hoàng gia: dùng mối đe dọa để biện hộ cho trật tự.
- Giáo phái Bể Huyết: muốn mở cửa cho ý chí trong tinh thể.
- Một số tân thần và tín đồ: coi đây là cơ hội.

## Phần XII: Văn hóa, xã hội và đời sống (câu 92–99)

**Câu 92. Khác biệt văn hóa giữa các nền văn minh**

| Nền văn minh | Giá trị cốt lõi | Biểu hiện đời thường |
|---|---|---|
| Đế chế | Trật tự, danh phận | Giấy tờ, chức vụ, nhà thờ lớn; quý tộc xa hoa, dân nghèo đì đợi |
| Aeloria | Tự hãnh diên thành tựu của mình | Thủ tục rườm rà, không ai chịu trách nhiệm (kiểu Kafka) |
| Địa Tộc | Lời hứa, danh dự thợ thủ công | Ăn chung, ký lời thề bằng đá khắc |
| Cổ Duệ | Ghi nhớ | Mỗi người già qua đời được khắc tên lên đá |
| Ngư nhân | Triều, hang động | Truyền miệng, ít khái niệm sở hữu |
| Nhiễm Trăng | Đoàn kết của người bị xã hội xô đẩy | Cộng đồng nhỏ ở ven rìa |

**Câu 93. Tôn giáo và tín ngưỡng**

- Giáo hội Tội Kiêu Ngạo: thờ cựu thần như những vị đã trừng phạt, răn tội vươn trời.
- Tôn kính tổ tiên và đá (Địa Tộc).
- Thờ ký ức và văn minh đã mất (Cổ Duệ).
- Thờ thủy triều (Ngư nhân).
- Thờ tân thần: phổ biến ở dân thường, bị giáo hội coi là dị giáo.
- Thờ chính mình và thành tựu (Aeloria).
- Giáo phái Bể Huyết (bị cấm).

**Câu 94. Cuộc sống của người dân bình thường**

Sinh sống quanh mỏ, nhà trọ, ruộng đất nhiễm bụi nhẹ. Họ sống với nỗi sợ lâu dài (quái, dịch), không trông chờ gì từ thần hay vua, và thường đứng ngoài cuộc chơi chính trị. Nhiều người trẻ muốn trở thành mạo hiểm giả vì không còn đường nào khác.

**Câu 95. Lễ hội, phong tục, nghi thức (gợi ý)**

- Đêm Khuyết: người dân tắt đèn tinh thể và im lặng, nhớ đêm mặt trăng vỡ.
- Lễ Triều Cường: ngư dân và thương nhân ven biển dựng biển báo, người chết trong năm được đọc tên.
- Ngày Tưởng Niệm Hạ Thiên: sử sách gọi là "chiến thắng", dân gian im lặng.
- Lễ Khai Mỏ: nghi thức của Hầm Mỏ trước khi đào tầng mới.
- Nghi thức đón người hồi sinh: mỗi nơi một kiểu, có nơi mừng, có nơi xua đuổi.

**Câu 96. Tiền tệ và thương mại**

Tiền kim loại do đế chế đúc cho giao dịch thường. Luna Dust đóng vai trò đồng tiền dự trữ: chia theo độ tinh khiết và có giá khác nhau ở mỗi vùng. Hội Mạo hiểm giả phát giấy nhận nợ và hợp đồng thuê; Aeloria dùng thẻ quyền riêng. Thương mại chính là bụi, kim loại Địa Tộc, vỏ sò và óc ma pháp, sách và tư liệu cổ.

**Câu 97. Ngành nghề**

Thợ mỏ, thợ rèn, nhà giả kim, thương nhân bụi, giáo sĩ, ngư dân, lính đánh thuê, mạo hiểm giả, người dẫn đường, thợ săn quái, thợ sửa cơ khí tinh thể, người chép sử, người buôn di vật.

**Câu 98. Người dân nhìn nhận chiến tranh, phép thuật, người chơi, các phe**

- Chiến tranh: mệt mỏi, coi là chuyện của người trên.
- Phép thuật: cần nhưng sợ; người dùng phép bị ngó nghêng dù được thuê.
- Người chơi (mạo hiểm giả): vừa cần vừa coi thường, nhất là khi họ có dấu hiệu nhiễm bụi.
- Quý tộc: xa lánh, không tin. Giáo hội: tin và sợ. Tân thần: vừa thờ vừa sợ.

**Câu 99. Phân chia giai cấp và bất bình đẳng**

Có, rất rõ: quý tộc trên cao (thành phố nổi), giáo sĩ và quan chức, thương nhân, mạo hiểm giả giỏi, mạo hiểm giả nghèo, thợ mỏ, và ở đáy là Nhiễm Trăng. Số phận gần như được phân sẵn theo tầng lớp: mạo hiểm giả nghèo chịu rủi ro nhiều nhất (câu 14), và đây là gốc rễ của sự phản bội giữa đồng đội.

## Phần XIII: Định hướng nghệ thuật và asset (câu 100–108, phụ lục XIII-A đến XIII-F)

**Câu 100. Phong cách hình ảnh tổng thể**

Pixel art dark fantasy, bão hòa thấp, bóng đậm, toàn game dùng một bảng màu chung (phụ lục XIII-A) và thông số pixel chung (phụ lục XIII-G). Tham chiếu: Berserk (Gothic, đổ nát), kiến trúc Victoria, Delicious in Dungeon (hệ sinh thái hầm ngục), cùng hai nguồn dưới đây, tất cả được thể hiện bằng pixel art. Hai chế độ hiển thị có mức chi tiết khác nhau.

- Khám phá và thị trấn: theo Fear & Hunger. Sprite pixel nhỏ, tỉ lệ khoảng 3 đầu, họa tiết vải vài pixel, viền tối, màu xám ô liều bẩn, ít khung hình (3 khung mỗi hướng).
- Chiến đấu theo lượt: theo bố cục Darkest Dungeon nhưng làm bằng pixel art. Nhân vật lớn hơn nhiều so với sprite khám phá, nhiều tone và chi tiết giáp hơn, nhiều khung hình hơn; nền hầm ngục Gothic nhiều lớp có một mảng sáng xanh lục lạnh ở sau. Đội hình bốn người bên trái, bốn quái bên phải, thanh máu đỏ dưới chân mỗi đơn vị.

**Câu 101. Góc nhìn và thiết kế môi trường**

- Khám phá và thị trấn: nhìn từ trên xuống theo lưới ô, bốn hướng di chuyển như bảng sprite tham chiếu. Cảnh rộng, nhân vật nhỏ để gợi cảm giác nhỏ bé.
- Chiến đấu: màn hình chuyển sang cảnh ngang 2D, tiền cảnh, trung cảnh và hậu cảnh tách lớp để có độ sâu.
- Ánh sáng chủ yếu đến từ Luna Dust (xanh trắng lạnh, đổi màu theo cảm xúc), phần còn lại tối.
- Aeloria luôn hiện ra trên bầu trời khi nhìn từ dưới lên (xa, sạch, lạnh) ở nền trời, lớp parallax và cắt cảnh; khi người chơi thật sự lên tới nơi thì dùng camera khám phá từ trên xuống như mọi nơi khác (xem Phần XVI, mục 6); khu ổ chuột và quán trọ nhìn ngang tầm mắt (ấm, chật, đồng đội).
- Hầm ngục sâu dần tối, nhiều lớp tiền cảnh để tạo cảm giác bị dõi theo.

**Câu 102. Ngôn ngữ kiến trúc mỗi nền văn minh**

Có, đúng với câu 28.

| Nền văn minh | Ngôn ngữ kiến trúc |
|---|---|
| Đế chế | Gothic kết hợp Victoria: tháp chuông, ống khói, cầu đá, nhà thờ đổ nát, đèn tinh thể |
| Aeloria | Tinh xảo, sạch, cầu nối giữa các tháp, vườn treo, lạnh và xa cách |
| Địa Tộc | Hành lang đá khổng lồ, cột chống, lò rèn sáng rực |
| Cổ Duệ | Tháp mảnh dưới tán cây phát sáng, hành lang đá cổ phủ rêu |
| Ngư nhân | Hang uốn lượn, vết cào trên đá, đèn từ sinh vật phát sáng |
| Văn minh cổ | Hành lang đá, chữ khắc, cơ chế chưa ai hiểu |
| Nhiễm Trăng | Chắp vá từ vật liệu bỏ đi, gắn tinh thể nhỏ, dựng ở ven rìa |

**Câu 104. Biểu tượng, màu sắc, cờ hiệu (gợi ý)**

| Phe | Biểu tượng | Màu |
|---|---|---|
| Hoàng gia | Vương miện nứt | Đỏ thẫm, vàng xỉn |
| Aeloria | Chòm sao, tháp vượt mây | Trắng, bạc lạnh |
| Giáo hội | Mặt trăng vỡ đôi | Đen, trắng ngà |
| Hội Mạo hiểm giả | Kiếm gãy trên cuộn giấy | Nâu, đồng |
| Địa Tộc | Búa và đe | Xám sắt, cam lò rèn |
| Cổ Duệ | Lá và văn tự cổ | Xanh rêu, vàng nhạt |
| Ngư nhân | Ba vết cào | Xanh thẫm, phát sáng |
| Giáo phái Bể Huyết | Mắt trên mặt hồ | Đỏ máu, bạc |
| Tân thần | Mỗi vị một dấu, thường lệch hoặc không đối xứng | Không cố định |
| Huynh đệ Hầm Mỏ | Cuốc bị uốn cong | Nâu bùn, xám |

**Câu 105. Một sự kiện lịch sử thay đổi hình ảnh khu vực đến mức nào?**

Ba mức, để asset không phải vẽ lại toàn bộ:

- Nhẹ: cờ, biển hiệu, đồ trang trí, ánh đèn; đảo ngược được.
- Vừa: bố cục khu vực (rào chắn, công trình thêm), vết cháy, một số đường đóng; đảo ngược cần nhiều hành động.
- Nặng: địa hình đổi (sụp, nhiễm bụi lan, ngôi làng biến mất); không đảo ngược, chỉ được tái thiết theo hướng khác.

**Câu 106. Mùa, thời tiết và thời gian trong ngày**

Có, theo bốn lớp:

- Ngày đêm: cây Rừng Dạ Quang và Luna Dust chỉ phát sáng về đêm.
- Chu kỳ mặt trăng: đêm khuyết đổi sắc ánh sáng và bảng quái.
- Thủy triều: hang ven biển đổi lối đi theo triều lên xuống.
- Vùng thời gian rối loạn: ánh sáng và bóng đổi bất thường. Khí hậu nóng ẩm hay lạnh đổi theo vùng (câu 12).

**Câu 108. Địa điểm cần asset độc quyền**

- Độc quyền: Cột Thiên Thủy, chiến trường Hạ Thiên, Vùng Cấm, Bể Huyết, Aeloria, thủ đô đế chế.
- Tái sử dụng theo bộ (nhiều biến thể): di tích cổ, dịnh thự cũ, hầm mỏ, Rừng Dạ Quang, hang ven biển, hầm ngục sâu, quán trọ.

**Câu 103. Trang phục phản ánh địa vị, văn hóa, phe phái**

| Nhóm | Trang phục | Dấu hiệu địa vị |
|---|---|---|
| Quý tộc Aeloria | Vải sạch, cổ cao, trắng bạc, ít họa tiết | Tinh thể nhỏ gắn làm trang sức, không có vết bẩn |
| Quý tộc mặt đất, quan chức đế chế | Áo dài Victoria nhiều lớp, đỏ thẫm, vàng xỉn | Huy hiệu gia tộc, chìa khóa, đồng hồ |
| Giáo sĩ | Áo thụng đen và trắng ngà, trùm đầu | Mặt trăng vỡ đôi thêu hoặc đính ngực |
| Mạo hiểm giả giỏi hoặc được bảo trợ | Giáp rèn đủ bộ, áo choàng dày | Huy hiệu Hội Mạo hiểm giả (kiếm gãy trên cuộn giấy) |
| Mạo hiểm giả nghèo | Giáp chắp vá, da, vải bạc màu | Thiếu một mảnh giáp, vá bằng vải |
| Thợ mỏ, Huynh đệ Hầm Mỏ | Tạp dề da, mũ đèn, bụi đá bám người | Cuốc bị uốn cong |
| Địa Tộc | Tạp dề da và kim loại, đá khắc lên giáp | Màu cam lò rèn trên xám sắt |
| Cổ Duệ | Áo dài mảnh, vải mỏng, khắc văn tự cổ lên viền | Lá và chữ cổ |
| Ngư nhân | Ít vải, vỏ sò và xương làm giáp và đồ trang sức | Ba vết cào, đồ trang sức óc |
| Nhiễm Trăng | Che kín người, vải chắp vá; tinh thể trên da lộ ra hoặc bị giấu | Mức lộ tinh thể = mức nhiễm |
| Giáo phái Bể Huyết | Áo đỏ sẫm trùm đầu, vết nhuộm máu | Mắt vẽ trên mặt hồ |

**Câu 107. NPC có nhiều trạng thái ngoại hình không?**

Có, nhưng đổi theo trạng thái thế giới và canto, không theo quan hệ với người chơi (NPC không ghi nhớ người chơi, câu 58). Mỗi NPC quan trọng có tối đa bảy trạng thái.

| Trạng thái | Thay đổi hình ảnh | Kích hoạt |
|---|---|---|
| Mặc định | Trang phục gốc | Canto mở đầu |
| Thay đổi theo biến cố | Phụ kiện của phe đang nắm khu vực, áo bẩn hơn sau dịch hoặc chiến tranh | Sự kiện khu vực |
| Bị thương, kiệt sức | Băng bó, vết máu, dáng còm | Sự kiện, chiến dịch |
| Nhiễm bụi mức 1–3 | Tinh thể mọc dần, mắt phát sáng, da nhạt màu | Thời gian ở vùng bụi dày |
| Phe chiếm đóng | Đổi cờ, áo, huy hiệu | Thành phố đổi chủ |
| Mất tích | Bóng mờ, đồ để lại tại chỗ | Tân thần, bệnh dịch |
| Hồi sinh | Mắt phát sáng, không có bóng, ánh nhìn trống | Sự kiện hồi sinh của vùng |

**Câu 108 (phần nhân vật). Nhân vật cần asset độc quyền**

- Độc quyền (vẽ tay riêng, đủ bộ khung hình khám phá và chiến đấu): nhân vật chính (cựu hiệp sĩ, chủ bang hội), hiệp sĩ và nữ tư tế đầu tiên, các NPC then chốt của Canto 1, Hiệp sĩ của những vì sao, Lãnh chúa của những đêm không ngủ, các Chúa Bình Minh, kiến trúc sư, từng tân thần, mỗi Long tộc.
- Tái sử dụng theo khuôn: dân làng, lính, quý tộc, thương nhân, ngư nhân thường, thợ mỏ, quái cơ bản; khác nhau bằng đổi màu, phụ kiện và tóc.

### Phụ lục XIII-A: Bảng màu thống nhất

Cột "Nguồn": "Đo" = lấy từ máy đo pixel trên ảnh tham chiếu Darkest Dungeon / Fear & Hunger, "Mở rộng" = màu tôi đề xuất cho đặc thù Luna Dust, cần bạn duyệt.

**1. Màu nền và bóng (chiếm khoảng 70% khung hình)**

| Tên | Mã | Dùng cho | Nguồn |
|---|---|---|---|
| Hố Đen | #060707 | Ngoài vùng sáng, viền màn hình | Đo |
| Bóng Tối | #121212 | Mảng tối chính của nền, bóng đổ | Đo |
| Đá Than | #1E1E1E | Tường, sàn tối, vùng chuyển bóng | Đo |
| Đá Than Xanh | #232624 | Tường đá ở hậu cảnh | Đo |
| Đá Xám | #363636 | Khối đá, cột, đường viền tối trung tính | Đo |
| Đá Sáng | #424242 | Mặt sáng của đá, giáp tối | Đo |
| Khung Giao Diện | #34352F | Viền bảng UI, khung kỹ năng | Đo |

**2. Màu trung tính ấm (vải, giáp, da)**

| Tên | Mã | Dùng cho | Nguồn |
|---|---|---|---|
| Ô Liều Tối | #4E4E42 | Vải tối, giáp cũ (sprite khám phá) | Đo |
| Ô Liều Giữa | #5A5A4E | Vải trung bình | Đo |
| Ô Liều Sáng | #727266 | Phần sáng của vải và giáp | Đo |
| Ô Liều Xám | #7E7E72 | Highlight sáng nhất của sprite khám phá | Đo |
| Da Thuộc | #584838 | Dây đeo, giáp da, gỗ | Đo |
| Da Thuộc Sáng | #685848 | Mặt sáng của da, vải bẩn | Đo |
| Tro Xương Tối | #96968A | Xương, vải trắng cũ trong bóng | Đo |
| Tro Xương | #AEAEA2 | Xương, vải trắng | Đo |
| Tro Xương Sáng | #C6C6BA | Highlight xương, băng gạc, rìa đèn | Đo |
| Trắng Ngà | #D2D2C6 | Điểm sáng nhất, chỉ dùng cho tiêu điểm | Đo |

**3. Màu ánh sáng hầm ngục (nền chiến đấu)**

| Tên | Mã | Dùng cho | Nguồn |
|---|---|---|---|
| Sương Xanh Tối | #182828 | Không khí, đáy hầm ngục | Đo |
| Sương Xanh | #284848 | Gradient nền phía sau | Đo |
| Ánh Xanh Lục Lạnh | #385858 | Mảng sáng phía sau lưng, khe cửa, nhận biết không gian | Đo |

**4. Màu máu và sát thương**

| Tên | Mã | Dùng cho | Nguồn |
|---|---|---|---|
| Máu Khô | #380808 | Nền thanh máu trống, vết máu cũ | Đo |
| Máu Sẫm | #580808 | Thanh máu, vết máu | Đo |
| Máu | #780808 | Thanh máu đầy, hiển thị mục tiêu quái | Đo |
| Máu Tươi | #880808 | Nháy khi trúng đòn, sát thương nổi | Đo |
| Máu Sáng | #881818 | Chí mạng, vết máu mới | Đo |

**5. Màu đặc thù Luna Dust (màu nhấn, chỉ dùng cho phép thuật, tinh thể và viền chọn)**

| Trạng thái | Mã | Ý nghĩa | Nguồn |
|---|---|---|---|
| Bình tĩnh | #8FC7C4 | Luna Dust mặc định, phép an toàn | Mở rộng (từ #385858) |
| Lo âu | #C9B26A | Người cầm dao động | Mở rộng |
| Giận dữ | #B5483A | Cảm xúc bạo lực, khác với máu ở chỗ sáng và ánh kim | Mở rộng |
| Sợ hãi | #6F7FB8 | Nghe thấy "tiếng nói" lạ | Mở rộng |
| Nhiễm sâu | #9A6FB5 | Nhiễm bụi mức cao, dấu vết tà thuật | Mở rộng |
| Chọn mục tiêu | #B8862B | Viền chọn nhân vật phát chủ động (vàng đồng) | Mở rộng |

**6. Màu phe phái (khớp câu 104)**

| Phe | Màu chính | Màu phụ |
|---|---|---|
| Hoàng gia | #580808 | #8C7A4A |
| Aeloria | #C6C6BA | #8FA3A8 |
| Giáo hội | #121212 | #D2D2C6 |
| Hội Mạo hiểm giả | #584838 | #8A5A2B |
| Địa Tộc | #424242 | #B5651D |
| Cổ Duệ | #3E4A32 | #B9B07A |
| Ngư nhân | #182828 | #3FA9A0 |
| Giáo phái Bể Huyết | #780808 | #AEAEA2 |
| Huynh đệ Hầm Mỏ | #4E4E42 | #34352F |
| Tân thần | không cố định, mỗi vị một màu | luôn lệch tone so với bảng này |

**7. Quy tắc dùng màu**

- Tỷ lệ khung hình: 70% nền và bóng (mục 1), 20% trung tính ấm (mục 2), 10% nhấn (máu, Luna Dust, vàng chọn).
- Độ bão hòa thấp cho mọi thứ ngoài máu và Luna Dust; không dùng trắng thuần #FFFFFF và đen thuần #000000 trong asset.
- Màu sáng nhất (#D2D2C6) chỉ đặt ở tiêu điểm: mắt phát sáng, lưỡi vũ khí, viền chọn.
- Những màu phe phái dùng cho huy hiệu, cờ, một mảng áo; không nhuộm cả nhân vật.
- Sprite khám phá dùng cùng bảng nhưng chỉ ở mục 1–2, thêm một màu tóc hoặc phụ kiện cho mỗi nhân vật.

### Phụ lục XIII-B: Asset chế độ khám phá và thị trấn (phong cách Fear & Hunger)

Mô tả theo ảnh tham chiếu: bảng sprite nhân vật "trước/sau" gồm 4 hàng (nhìn xuống, nhìn trái, nhìn phải, nhìn lên) × 3 cột (bước trái, đứng, bước phải), pixel art, họa tiết vải rõ, màu xám ô liều, tóc tối ánh tím, viền tối mỏng.

| Asset | Nội dung | Số khung (đề xuất) |
|---|---|---|
| Sprite cơ bản | 4 hướng × 3 khung (đứng, bước trái, bước phải) | 12 |
| Chạy | 4 hướng × 3 khung, thân nghiêng | 12 |
| Tương tác | Nhặt đồ, mở rương, đẩy cửa, chạm vào mảnh Luna Dust | 4 × 3 |
| Dùng phép ngoài chiến đấu | Tay sáng lên theo màu Luna Dust, có "dấu vết" (câu 14) | 3 |
| Bị thương | Đi khập khiễng, 4 hướng × 3 khung | 12 |
| Ngã / ngất | Nằm sấp, nằm ngửa | 2 |
| Ngồi quán trọ, đứng chờ | Ngồi bàn, dựa tường, đứng trò chuyện | 3 |
| Nhiễm bụi | Bộ sprite cơ bản thêm mức 1, 2, 3 (tinh thể lên da, mắt phát sáng) | 12 × 3 |
| Chân dung hội thoại | Chân dung nửa người, 3 biểu cảm (thường, bực, sợ) | 3 |

Môi trường: tile sheet theo khu (rừng, hầm, dịnh thự, di tích, hang biển), mỗi khu có bộ đèn phát sáng Luna Dust và bộ biến thể ngày đêm (câu 106). Chi tiết ít hơn chiến đấu, dùng mục 1–2 của bảng màu.

### Phụ lục XIII-C: Asset chế độ chiến đấu theo lượt (phong cách Darkest Dungeon)

Mô tả theo ảnh tham chiếu: nền hầm ngục gồm vòm đá Gothic, cột, cửa gỗ bên trái, tàn tích chòm phía sau; nhân vật đứng thẳng hướng về phải, viền pixel tối, giáp và vải có khối rõ bằng nhiều tone; quái đứng đối diện và quay về trái.

**Danh mục khung hình cho một nhân vật người chơi (số khung đề xuất)**

| Nhóm | Asset | Số khung |
|---|---|---|
| Đứng đội hình | Idle lặp (thở nhẹ, vũ khí rủ xuống) | 6 |
| Đứng đội hình | Idle khi đến lượt (tư thế sẵn sàng, viền vàng đồng dưới chân) | 6 |
| Kỹ năng 1–4 | Mỗi kỹ năng gồm: chuẩn bị (3), thực hiện (3), thu về (2) | 4 × 8 = 32 |
| Di chuyển trong đội hình | Đổi chỗ (bước tới / lùi) | 6 |
| Bỏ lượt | Gục đầu, thở dốc | 4 |
| Dùng vật phẩm | Rút, uống hoặc ném | 6 |
| Bị trúng đòn | Nhẹ (4), nặng (6) | 10 |
| Né | Né sang bên | 4 |
| Đỡ | Giơ khiên hoặc vũ khí chắn | 4 |
| Trạng thái bất thường | Chảy máu, độc, nhiễm bụi, choáng, sợ hãi: mỗi loại một idle riêng (mỗi cái 6, nhóm 3 trạng thái chính) | 18 |
| Được hồi, được tăng sức | Phản ứng khi nhận hỗ trợ | 4 |
| Hấp hối | Idle gần chết: quỳ gối, thở nặng (cận kề cái chết) | 6 |
| Chết | Gục xuống, để lại xác/đồ trên sàn (cái chết có sức nặng, câu 14) | 8 |
| Tổng |  | khoảng 114 |

**Danh mục khung hình cho một loại quái**

| Asset | Số khung |
|---|---|
| Idle lặp | 6 |
| Mỗi chiêu (2–3 chiêu): chuẩn bị, thực hiện, thu về | 8 mỗi chiêu |
| Bị trúng đòn nhẹ, nặng | 4 + 6 |
| Bị nhắm mục tiêu (nhân vật người chơi chọn) | 2 |
| Chết: xác, hóa bụi, hoặc rật rụng tùy loài | 8 |
| Chiêu đặc biệt (boss, theo chu kỳ mặt trăng) | 12 |

Quy tắc chung: mỗi đợt khung hình chạy trên bảng màu XIII-A; đường viền tối dày hơn sprite khám phá; bóng đổ gắt theo ánh Luna Dust ở phía sau.

### Phụ lục XIII-D: Đội hình và giao diện chiến đấu

- Bốn ô cho mỗi bên, xếp từ mép cảnh vào trung tâm: hạng 1 (tiền tuyến) đứng gần quái nhất, hạng 4 (hậu vệ) đứng xa nhất. Phần lớn kỹ năng chỉ dùng được ở một số hạng và nhắm được một số hạng.
- Quái xếp đối diện, cùng cách đánh số. Quái lớn có thể chiếm hai ô.
- Nhân vật người chơi quay mặt sang phải, quái quay sang trái. Không lật gương nếu nhân vật có vật phẩm không đối xứng, vẽ riêng hai phiên bản.
- Tỉ lệ tham chiếu từ ảnh: nhân vật cao khoảng 55% chiều cao vùng cảnh, chân đứng trên đường sàn nằm khoảng 75% chiều cao vùng cảnh.
- Dưới chân mỗi đơn vị: thanh máu đỏ (#380808 nền, #780808 đầy), và ô hiển thị trạng thái nhỏ.
- Nhân vật đến lượt: viền vàng đồng #B8862B dưới chân. Quái bị nhắm: ba đến bốn dấu ngoặc đỏ (#780808) dưới chân.
- Bảng dưới cùng: trái là chân dung, tên, lớp nhân vật và năm ô kỹ năng (bốn chiêu, một ô di chuyển, một ô bỏ lượt); dãy chỉ số máu và bốn slot trang bị (câu 12); bên phải là bản đồ hầm ngục dạng các nút nối bởi hành lang.
- Khung giao diện dùng #34352F, nền #121212, chữ trắng ngà #D2D2C6.

### Phụ lục XIII-E: Hiệu ứng khi trúng đòn và tung chiêu

| Hiệu ứng | Mô tả | Màu |
|---|---|---|
| Trúng đòn thường | Nháy nền 2 khung, lắc nhẹ, vết máu phun ngắn | #880808 |
| Chí mạng | Đứng hình 2 khung, zoom nhẹ, vết máu lớn, số sát thương phóng to | #881818 + #D2D2C6 |
| Số sát thương nổi | Chữ trắng ngà bay lên và mờ dần | #D2D2C6 |
| Chảy máu (hiệu ứng) | Giọt máu rớt theo lượt | #580808 |
| Độc | Khói xanh ô liều quanh nhân vật | #3E4A32 |
| Nhiễm bụi | Tinh thể nhỏ nổi quanh người, màu theo trạng thái Luna Dust | mục 5 bảng màu |
| Phép Luna Dust | Vòng sáng phát từ tay, hạt bụi bay | #8FC7C4 (mặc định) |
| Đỡ thành công | Tia lửa nhỏ tại điểm va | #B8862B |
| Né | Ảnh mờ để lại 2 khung | dithering lưới caro, không dùng alpha |
| Đẩy lùi, kéo tiến | Nhân vật trượt trên sàn kèm vệt bụi | #363636 |
| Hấp hối | Khung hình viền đỏ nhấp nháy chậm | #580808 |
| Chết | Xác nằm lại trên sàn, đồ vật rơi; không có hiệu ứng hồi sinh trong trận | #121212 |

### Phụ lục XIII-F: Kỹ năng cụ thể cho từng nhân vật (gợi ý)

Mỗi nhân vật có bốn kỹ năng với animation riêng. Tên kỹ năng dưới đây là đề xuất để bạn sửa; bảng dùng làm mẫu cho các nhân vật sau.

| Nhân vật | Kỹ năng | Loại animation | Hiệu ứng màu |
|---|---|---|---|
| Cựu hiệp sĩ, chủ bang hội (nhân vật chính) | Chém đứng | Cận chiến, chém xuống | vệt sáng #C6C6BA |
|  | Xung kích tiến | Lách tới, đâm | tia lửa #B8862B |
|  | Thế phòng thủ | Giơ khiên, đứng vững | vòng vàng đồng |
|  | Ra lệnh | Giơ tay hiệu lệnh cho đồng đội | ánh mờ #8FC7C4 |
| Hiệp sĩ (NPC đầu tiên) | Đâm xuyên | Tiến tới, đâm thẳng | vệt sáng #C6C6BA |
|  | Đập khiên | Va khiên vào địch | bụi đá #363636 |
|  | Che chắn | Chắn đòn thay đồng đội | vòng vàng đồng |
|  | Tiếng gọi | Gào lên, tăng sức cả đội | ánh #8FC7C4 |
| Nữ tư tế (NPC đầu tiên) | Chữa lành | Đặt tay lên vết thương, hồi máu | ánh #8FC7C4 |
|  | Lời nguyện | Chắp tay, không đảm bảo kết quả (câu 14) | ánh vàng #C9B26A |
|  | Xâu cần thánh | Đánh bằng cần cầm tay | vệt #D2D2C6 |
|  | Tẩy bụi | Rải bột lên đồng đội để giảm nhiễm | hạt #8FC7C4 |

### Phụ lục XIII-G: Thông số pixel art (đề xuất)

| Hạng mục | Thông số |
|---|---|
| Độ phân giải gốc | 480×270, phóng to nguyên 2×, 3×, 4× (1920×1080 = 4×); không phóng lẻ, không xoay góc lẻ |
| Tile môi trường | 32×32 px |
| Sprite khám phá | Khung 32×48 px, chân đặt ở đáy khung; 4 hướng × 3 khung như bảng tham chiếu |
| Sprite chiến đấu nhân vật | Cao khoảng 120–144 px, rộng 64–96 px |
| Quái nhỏ, vừa | Chiếm 1 ô, cao 96–144 px |
| Quái lớn, boss | Chiếm 2 ô, cao tới 200 px |
| Khoảng cách các ô đội hình | Khoảng 56 px giữa tâm hai ô liền nhau |
| Chân dung hội thoại | 64×64 px; chân dung giao diện chiến đấu 48×48 px |
| Ô kỹ năng và biểu tượng trạng thái | 24×24 px; icon trạng thái dưới thanh máu 12×12 px |
| Phông chữ | Bitmap pixel, 8 px cho số sát thương và nhãn, 16 px cho tiêu đề |
| Viền (outline) | 1 px, dùng #060707, không dùng đen thuần; sprite chiến đấu có viền chọn lọc (viền đổi màu theo mảng sáng) |
| Giới hạn màu | Mỗi sprite tối đa 16 màu từ bảng XIII-A, mỗi vật liệu dùng dải 3–4 tone |
| Dithering | Chỉ dùng cho sương, ánh sáng và nền; không dùng trên nhân vật |
| Hiệu ứng nháy khi trúng đòn | Đổi palette (palette swap) sang #880808 trong 2 khung, không dùng lớp phủ mờ |
| Hiệu ứng phép, máu, khói | Sprite sheet 2–8 khung, không blur, không làm mịn mép |
| Định dạng file | PNG indexed, mỗi animation một hàng, ô đều nhau, pivot tại chân nhân vật |
| Tham chiếu tỉ lệ từ ảnh Darkest Dungeon | Nhân vật cao khoảng 55% chiều cao vùng cảnh, chân nằm khoảng 75% chiều cao vùng cảnh |

### Phụ lục XIII-H: Đặc tả asset nhân vật khi render bằng AI

Các mục dưới đây là tiêu chí đúng/sai để nghiệm thu từng khung hình. Thông số pixel lấy từ XIII-G, màu lấy từ XIII-A.

**1. Chuyển động ngoài map (sprite nhỏ, khung 32×48 px)**

Mỗi chuyển động đủ 4 hướng (xuống, trái, phải, lên). Chỉ được lật gương trái/phải khi nhân vật đối xứng; nếu có vật đeo lệch một bên thì vẽ riêng.

| Chuyển động | Số khung | Mô tả từng khung |
|---|---|---|
| Đứng yên | 1 (thêm 2 khung thở nếu cần) | Hai chân song song, hai tay buông; khung thở: vai nhún lên 1 px |
| Đi bộ | 3, chạy theo chu kỳ A–B–C–B | A: bước chân trái ra trước, tay phải vung ra trước; B: đứng thẳng, đầu cao nhất; C: chân phải ra trước, tay trái vung ra trước. Đầu nhấp nhấp 1 px, áo choàng và vật đeo lệch 1 px ngược chiều bước |
| Chạy | 3 | Thân ngả về trước 1–2 px, bước dài hơn, hai tay co, áo choàng bay ra sau |
| Đi khập khiễng (bị thương) | 3 | Một vai thấp hơn 1 px, chân kéo lê, tay chống hoặc ôm vết thương |
| Tương tác (nhặt đồ, mở rương, đẩy cửa) | 3 | Nhìn về đối tượng, vươn tay hoặc cúi xuống, thu tay về |
| Chạm mảnh Luna Dust / dùng phép ngoài chiến đấu | 3 | Giơ tay, vài pixel sáng màu Luna Dust trên bàn tay, thu lại |
| Lội nước (hang ven biển, Bể Huyết) | 3 | Thân dưới bị cắt ngang ở đầu gối, có vệt sóng nhỏ quanh chân |
| Ngồi (quán trọ) | 3 | Ngồi, dựa lưng, cúi đầu nhẹ |
| Ngã / ngất | 2 | Nằm sấp, nằm ngửa |
| Tỉnh dậy (cảnh mở đầu trên mõm đá) | 3 | Nằm, chống ngồi dậy, đứng lảo đảo |

Số điểm bắt buộc phải đúng ở mỗi khung: chân đặt tại cùng một dòng đáy, đầu không trôi khung, không đổi màu trang phục giữa các khung.

**2. Chuyển động trong trận theo lượt (sprite lớn, cao khoảng 120–144 px)**

Nhân vật người chơi quay mặt sang phải, quái quay sang trái. Mỗi chuyển động giữ pivot ở chân.

| Chuyển động | Số khung | Mô tả |
|---|---|---|
| Vào trận | 6 | Bước vào ô của mình, rút vũ khí, vào tư thế chờ |
| Idle | 6 | Thở: thân nhún lên xuống 1–2 px, vũ khí rủ nhẹ, tóc và áo choàng lay; khung 1 và 4 là đỉnh biên |
| Idle đến lượt | 6 | Gồng người, vũ khí nâng lên, gối gập nhẹ, viền vàng đồng sáng dưới chân |
| Kỹ năng cận chiến | 8 (3+3+2) | Chuẩn bị: hạ trọng tâm, kéo vũ khí ra sau, giữ 1 khung. Thực hiện: lao tới 16–24 px, vệt đòn, khung chạm và dừng 2 khung. Thu về: lùi về ô cũ |
| Kỹ năng phép | 8 (3+3+2) | Chuẩn bị: giơ tay hoặc vật dẫn, Luna Dust sáng dần. Thực hiện: phóng ánh sáng, hiệu ứng bay tới mục tiêu. Thu về: hạ tay, vai sụp nhẹ vì mệt |
| Kỹ năng hỗ trợ (hồi, tăng sức) | 8 | Hướng về đồng đội, đưa tay hoặc vũ khí, ánh sáng lên người được nhắm |
| Kỹ năng phòng thủ | 8 | Giơ khiên hoặc chắn vũ khí, giữ vững, hạ xuống |
| Di chuyển trong đội hình | 6 | Bước tới hoặc lùi khoảng 56 px (một ô) |
| Bỏ lượt | 4 | Gục đầu, thở dốc |
| Dùng vật phẩm | 6 | Rút vật phẩm, uống hoặc ném, thu tay |
| Trúng đòn nhẹ | 4 | Đầu giật ra sau 2 px, ngả người, phục hồi. Khung 1 đổi palette #880808 |
| Trúng đòn nặng | 6 | Bật lùi 4–6 px, gập người, vũ khí chào, gồng người lại |
| Né | 4 | Nghiêng người hoặc bước lùi, ảnh để lại dạng dithering |
| Đỡ | 4 | Giơ khiên hoặc vũ khí chắn, tia lửa nhỏ |
| Trạng thái bất thường (chảy máu, độc, nhiễm bụi, choáng, sợ) | 6 mỗi loại | Tư thế idle riêng: cúi gập, run, tinh thể nổi quanh người, đầu xoay loạn |
| Hấp hối | 6 | Quỳ một gối, ôm vết thương, thở nặng |
| Chết | 8 | 4 khung gục xuống, 4 khung nằm lại, đồ vật rơi xuống sàn |
| Thắng trận | 6 | Thu vũ khí, thở ra, quay về hướng đi tiếp |

**3. Sự thay đổi phong cách từ nhỏ gọn sang chi tiết**

| Tiêu chí | Ngoài map (nhỏ gọn) | Trong trận (chi tiết) |
|---|---|---|
| Kích thước | Khung 32×48 px | Cao khoảng 120–144 px |
| Tỉ lệ cơ thể | Khoảng 3 đầu, đầu to, chân tay ngắn | Khoảng 6–7 đầu, cân đối, tư thế gồng |
| Khuôn mặt | Mắt 1–2 pixel, không có miệng | Mắt, mày, miệng, sẹo và biểu cảm rõ |
| Số tone | 3 tone mỗi vật liệu | 4–5 tone mỗi vật liệu |
| Viền | 1 px tối mỏng, quanh toàn thân | 1 px tối + viền chọn lọc theo mảng sáng |
| Chi tiết trang phục | Gợi bằng 2–3 pixel (họa tiết vải, đường may) | Khóa, dây đeo, đường khâu, vết trầy, chữ khắc trên giáp và vũ khí |
| Bóng | Bóng tròn nhỏ dưới chân | Bóng gắt theo ánh Luna Dust ở phía sau, cạnh sáng xanh lục lạnh trên vai |
| Hướng nhìn | 4 hướng | Một hướng (người chơi quay phải, quái quay trái) |
| Số khung mỗi chuyển động | 3 | 4–8 |
| Nền | Lưới tile 32×32 | Cảnh ngang nhiều lớp, lớp sau có sương và mảng sáng |

Sprite ngoài map được xem là bản rút gọn của sprite trong trận: cùng mã màu, cùng phụ kiện, cùng hình bóng; chỉ bớt chi tiết và đổi tỉ lệ.

**4. Quy tắc giữ nhận dạng nhân vật giữa hai chế độ**

Mỗi nhân vật có một "thẻ nhận dạng" bắt buộc xuất hiện ở cả hai bản:

- Hình bóng đặc trưng (mũ, áo choàng, khối vai, vũ khí).
- Ba màu nhận dạng, lấy từ bảng XIII-A.
- Một đến hai phụ kiện đặc trưng. Ví dụ (đề xuất, chưa chốt): hiệp sĩ đầu tiên có giáp và mũ sắt cố định; nữ tư tế có áo thụng trắng ngà và dấu mặt trăng vỡ đôi; cựu hiệp sĩ chủ bang hội có giáp dòng đền.
- Không được đổi ba điểm trên giữa các khung, giữa hai chế độ và giữa các trạng thái. Trạng thái nhiễm bụi chỉ thêm tinh thể và ánh sáng mắt chứ không đổi bộ đồ.

**5. Quy trình render bằng AI và kiểm tra**

AI thường không giữ được lưới pixel và bảng màu, nên phải xử lý sau khi sinh ảnh.

- Chốt một ảnh gốc cho mỗi nhân vật (bản chi tiết, đứng thẳng) kèm thẻ nhận dạng. Mọi khung sau này chèn ảnh gốc làm tham chiếu.
- Sinh bản trong trận trước, rồi rút gọn thành sprite ngoài map (mục 3).
- Sinh từng chuyển động theo bảng ở mục 1 và 2, mỗi khung một mô tả, cùng ảnh tham chiếu.
- Hậu kỳ: thu nhỏ bằng nội suy gần nhất (nearest neighbor), ép về bảng màu XIII-A (tối đa 16 màu), cho vào lưới, đặt pivot tại chân. Chỉnh tay những pixel lạc.
- Kiểm tra từng khung theo danh sách dưới đây.

Mẫu câu lệnh:

```
Pixel art dark fantasy character, [tên nhân vật], [mô tả trang phục từ thẻ nhận dạng], [chuyển động và số khung], facing [hướng], side view for battle / top-down 4 directions for overworld, limited palette: #121212 #363636 #5A5A4E #AEAEA2 #580808 #8FC7C4, 1px dark outline #060707, flat colors, no anti-aliasing, no blur, no gradient, transparent background, consistent with the reference image
```

Danh sách kiểm tra (đạt cả mới dùng):

- Cùng một nhân vật ở mọi khung: hình bóng, ba màu nhận dạng, phụ kiện.
- Đúng kích thước khung, chân cùng một dòng đáy, pivot đúng.
- Chỉ dùng màu trong bảng XIII-A, không có pixel bán trong suốt hay viền làm mịn.
- Không đổi số ngón tay, số chân, vị trí vũ khí giữa các khung.
- Chuyển động đọc được khi phát lặp; không giật khung, không nhảy vị trí.
- Bản trong trận và bản ngoài map nhìn cạnh nhau vẫn nhận ra cùng một người.

### Phụ lục XIII-I: Assets môi trường, dinh thự và phòng sinh ngẫu nhiên

Tên phòng, vật dụng và bố cục dưới đây là đề xuất dựa trên lore đã viết, chưa chốt. Mã màu ghi "Đo" lấy từ ảnh tham chiếu (XIII-A); "Mở rộng" là màu thêm vào để cảnh vật đủ dùng, vẫn nằm trong cùng tông tối, bẩn, ít bão hòa.

**1. Nguyên tắc: ít mảnh ghép, nhiều cách ghép**

- Mọi môi trường được ghép từ bộ mảnh dùng chung: tile 32×32, vật dụng (prop), vết bẩn (decal), nguồn sáng. Không vẽ riêng cả một căn phòng.
- Mỗi phòng gồm 4 lớp: nền (sàn, tường), vật cố định (cửa, cột, lò sưởi), vật rải ngẫu nhiên (bàn ghế, hòm, xác), lớp ánh sáng và bụi phủ lên trên.
- Cảm giác mới đến từ năm đòn bẩy, không phải vẽ thêm: (a) đổi bố cục, (b) đổi mức hư hại, (c) đổi nguồn sáng và tông, (d) thêm vết tích kể chuyện, (e) đổi mật độ đồ đạc.
- Quy tắc nhận ra: người chơi phải đoán được loại phòng chỉ nhìn 2–3 vật đặc trưng, dù bố cục khác nhau mỗi lần.

**2. Bảng màu cảnh vật**

| Vật liệu | Tone 1 (tối) | Tone 2 | Tone 3 | Tone 4 (sáng) | Nguồn |
|---|---|---|---|---|---|
| Đá tường, sàn đá | #121212 | #363636 | #5A5A4E | #AEAEA2 | Đo (XIII-A) |
| Gỗ cũ (bàn, ghế, tủ) | #1E1712 | #2E2219 | #4A3626 | #6B5238 | Mở rộng |
| Vải, thảm, rèm | #2A0808 | #580808 | #880808 | #A3463A | Đo (#580808, #880808) và mở rộng |
| Kim loại gỉ, song sắt | #1A1512 | #3A2A20 | #6B3A22 | #8C5A38 | Mở rộng |
| Rêu, ẩm mốc | #1C2420 | #2E3A30 | #4F5A3A | #6E7A50 | Mở rộng |
| Vàng đồng, đồ trang trí hoàng gia | #3A2E18 | #6B5A30 | #8C7A4A | #B8862B | Đo (#8C7A4A, #B8862B) |
| Nến, đuốc | #6B3A22 | #A5612A | #D9A441 | #F0D58A | Mở rộng |
| Luna Dust trong môi trường | #2E4A48 | #5E8F8C | #8FC7C4 | #C6E6E2 | Đo (#8FC7C4) và mở rộng |
| Xương, bụi trắng, giấy cũ | #3E3A32 | #6E6A5C | #AEAEA2 | #C9C4B0 | Đo (#AEAEA2) và mở rộng |

Quy tắc dùng màu:

- Tổng mỗi cảnh tối đa 24 màu, lấy từ bảng trên; mỗi vật chỉ dùng tối đa 4 tone của một vật liệu.
- Chỉ vật tương tác được và nguồn sáng mới được dùng màu bão hòa (nến #D9A441, Luna Dust #8FC7C4, máu #880808). Phần còn lại giữ xám nâu để nhân vật nổi lên.
- Vật tương tác được có viền sáng #B8862B khi người chơi đến gần.
- Viền ngoài vật dụng: 1 px #060707, giống nhân vật.
- Dithering chỉ dùng cho nền xa, sương, bóng đổ; không dùng cho vật dụng.

**3. Dinh thự: bộ vật dụng cố định**

Kích thước tính theo ô 32×32.

| Vật dụng | Kích thước | Màu chính | Biến thể | Ghi chú |
|---|---|---|---|---|
| Bàn ăn dài | 4×2 | Gỗ cũ | Nguyên vẹn, thiếu chân, phủ vải rách, dọn dở | Đĩa, ly, nến tạo kể chuyện bữa tiệc dang dở |
| Ghế | 1×1 | Gỗ cũ, vải đỏ | Đứng, ngã, bị kéo lệch, gãy tay | Sinh theo cụm quanh bàn, luôn lệch hướng |
| Giường | 2×3 | Gỗ cũ, vải #580808 | Gọn, xáo trộn, có vết máu, trống | Phòng ngủ đoán được ngay |
| Tủ sách | 2×3 | Gỗ cũ, giấy cũ | Đầy, đổ sách, cháy, bị che ván | Sách rơi đúng vị trí bàn đọc |
| Lò sưởi | 3×2 | Đá, nến | Cháy, nguội tro, nứt, có Luna Dust cháy thay lửa | Nguồn sáng chính của phòng khách |
| Tranh chân dung | 1×2 | Vàng đồng, vải | Nguyên, rạch mặt, che vải, trống khung | Mặt tranh luôn mờ, không vẽ chi tiết |
| Thảm | 3×4 | Vải đỏ | Nguyên, sờn, thấm máu, cuốn lại | Chỉ là lớp nền, không chặn đường |
| Chân đèn, đèn treo | 1×2 | Vàng đồng, nến | Cháy, tắt, rơi xuống sàn | Tắt hay cháy quyết định độ sáng phòng |
| Hòm, rương | 1×1 hoặc 2×1 | Gỗ, kim loại gỉ | Đóng, mở, bị phá khóa | Mở rồi đổi sprite, không đóng lại |
| Cửa | 1×2 | Gỗ, sắt | Đóng, hé, khóa, chặn bằng đồ, vỡ | Khóa có viền #B8862B khi có chìa |
| Cầu thang | 3×3 | Đá, gỗ | Nguyên, sập một đoạn, đầy bụi | Điểm nối giữa các tầng |
| Cửa sổ vỡ | 2×2 | Đá, #5E8F8C | Còn kính, vỡ, che ván | Tia Luna Dust xuyên vào nếu ban đêm |

**4. Các loại phòng và nội dung sinh ngẫu nhiên**

Mỗi phòng có: vật bắt buộc (để nhận ra loại phòng), vật tùy chọn (bốc ngẫu nhiên theo khe), vết tích kể chuyện (1–2 thứ) và một tông ánh sáng.

| Loại phòng | Vật bắt buộc | Vật tùy chọn (bốc 3–6) | Vết tích kể chuyện (bốc 1–2) | Ánh sáng |
|---|---|---|---|---|
| Đại sảnh | Cầu thang, thảm dài, đèn treo | Ghế rải rác, tranh, tượng, bình vỡ | Vết kéo lê tới cửa, giày bỏ lại | Lạnh, từ cửa sổ cao |
| Phòng ăn | Bàn dài, ghế | Tủ chén, xe đẩy, nến, chai | Bữa tiệc dang dở, ghế chủ tiệc đổ | Vàng ấm yếu từ nến |
| Phòng khách | Lò sưởi, ghế bành | Bàn nhỏ, thảm, tranh, tủ rượu | Hai ly, một ly vỡ | Cam từ lò sưởi |
| Phòng ngủ | Giường, tủ áo | Bàn trang điểm, hòm, thảm, rèm | Giường trống còn ấm dấu, nhật ký | Xám xanh từ cửa sổ |
| Thư phòng | Bàn lớn, tủ sách | Ghế, giá đọc, đèn bàn, bản đồ | Sách mở trang cuối, mực khô | Vàng yếu cục bộ |
| Bếp | Bếp lò, bàn thái | Nồi, treo móc, thùng, chum | Nồi còn nguyên thức ăn mốc | Đỏ xám, ngả mốc |
| Hầm rượu, kho | Giá thùng, thùng gỗ | Hòm, bao tải, xích, bậc thang | Vết máu dẫn xuống hầm, dấu tay | Gần như tối, chỉ có đuốc |
| Phòng cầu nguyện, phòng thờ | Bàn thờ, hàng ghế | Nến, tượng cựu thần bị che, thảm | Tượng bị đục mặt, tro hương | Lạnh, thỉnh thoảng #8FC7C4 nhấp nháy |
| Hành lang | Thảm, cửa dọc hai bên | Chân đèn, tranh, tủ nhỏ, khay đổ | Vệt máu, chuỗi dấu chân | Dải sáng ngắt quãng |
| Phòng chứa Luna Dust (hiếm) | Bệ, tinh thể | Ống thủy tinh, bàn thí nghiệm, xích | Người ngồi hóa đá, tinh thể mọc trên đồ vật | Xanh ngọc #8FC7C4 là chính |

**5. Cách sinh ngẫu nhiên để phòng không giống nhau**

- Mỗi loại phòng có 3–4 khung bố cục (kích thước, vị trí cửa, vị trí vật cố định). Bố cục chia thành các khe vật dụng; mỗi khe bốc từ nhóm vật hợp lý.
- Đòn bẩy biến thể, mỗi phòng bốc ngẫu nhiên:
  - Lật gương ngang cả bố cục (trừ chữ và vật đeo lệch).
  - Mức hư hại 0–3: nguyên, nứt, đổ nát, sập một phần. Mức cao dùng sprite hỏng, không vẽ lại.
  - Mật độ đồ đạc: thưa, vừa, bừa bộn.
  - Tông ánh sáng: lạnh xanh xám, ấm nến, đỏ máu, ngọc Luna Dust. Tông chỉ đổi lớp phủ ánh sáng và 2–3 màu nhấn, không đổi bảng gốc.
  - Vết tích kể chuyện (decal): máu, tro, vết kéo, tinh thể, dấu tay, rêu.
- Luật hợp lý: ghế chỉ sinh quanh bàn; sách chỉ rơi gần tủ sách; máu luôn dẫn từ vật tới cửa hoặc cầu thang; không chặn đường chính giữa hai cửa quá 50% chiều ngang.
- Luật mới lạ: hai phòng liên tiếp cùng loại không được cùng bố cục hoặc cùng tông ánh sáng. Mỗi tầng dinh thự có một "chủ đề" (ví dụ cháy, ngập, Luna Dust nhiễm) đổi mức hư hại và decal của mọi phòng trong tầng.
- Mỗi vùng có 1–2 vật hiếm (khoảng 5% phòng), như tranh còn nguyên mặt hay chiếc ghế đúng một vị trí cố định, để người chơi dừng lại nhìn.
- Seed: bố cục lưu theo seed của lần chơi; quay lại phòng đã khám phá phải giữ nguyên bố cục và vật đã lấy.

**6. Môi trường ngoài dinh thự**

| Địa điểm | Mảnh dựng chính | Màu chủ đạo | Chi tiết nhận dạng |
|---|---|---|---|
| Thị trấn, phố | Tường đá, mái ván, bảng hiệu bang hội, sạp hàng, giếng | #363636, #5A5A4E, gỗ cũ | Màu cờ bang hội theo bảng faction XIII-A; đèn lồng #D9A441 |
| Hang ven biển | Đá ướt, vũng nước, thuyền mục | #121212, #2E4A48, rêu | Sóng nhỏ lặp 4 khung; nước tối #1C2420 |
| Cột Thiên Thủy | Cột nước khổng lồ, đá bị mài | #5E8F8C, #C6E6E2, #AEAEA2 | Cột nước là nguồn sáng duy nhất của cảnh; hạt nước bay lên |
| Vùng Cấm | Cây khô, đá nứt, tinh thể | #121212, #6F7FB8, #9A6FB5 | Tinh thể mọc trên mọi vật; sương dày, tầm nhìn ngắn |
| Bể Huyết | Hồ đặc, xương nổi, cọc gỗ | #580808, #880808, #3E3A32 | Mặt nước đặc dợn chậm; tỏa sương đỏ mờ |
| Aeloria (thành phố lơ lửng) | Đá trắng xám, ban công, cầu treo | #AEAEA2, #8C7A4A, #C9C4B0 | Duy nhất trong game có tông sáng; vẫn giữ viền #060707 |

**7. Cảnh trong trận theo lượt (nền chi tiết)**

- Nền trận lấy từ cùng bộ mảnh nhưng vẽ thành cảnh ngang nhiều lớp: lớp xa (tường, cột, cửa sổ), lớp giữa (đồ đạc phía sau đội hình), lớp sàn (nơi nhân vật đứng, tối nhất để sprite nổi), lớp trước (cột, màn rách, đổ bóng khung hình).
- Sàn đứng của hai bên phải cùng độ sáng, không có vật cao hơn đầu nhân vật chen vào hàng đứng.
- Nền trận tự lấy từ phòng người chơi vừa bước vào: đại sảnh cho nền đại sảnh, hầm rượu cho nền hầm. Số nền gốc: 10 (một mỗi loại phòng) nhân với 4 tông sáng = 40 biến thể từ 10 bản vẽ.
- Độ tương phản: sprite nhân vật luôn sáng hơn nền ít nhất một bậc tone, giữ viền #060707.

**8. Hướng dẫn render bằng AI và kiểm tra**

Mẫu câu lệnh cho vật dụng:

```
Pixel art dark fantasy game prop, [tên vật dụng], [biến thể], [kích thước theo ô 32px], top-down three-quarter view like Fear and Hunger, limited palette: [4 tone của vật liệu từ bảng mục 2], 1px dark outline #060707, flat colors, no anti-aliasing, no gradient, transparent background, no shadow baked in
```

Cảnh nền trận: thêm "side-view layered battle backdrop like Darkest Dungeon, dark floor strip for characters, no characters in scene".

Quy trình:

- Vẽ một tờ mẫu cho mỗi loại phòng gồm toàn bộ vật dụng ở một phong cách, dùng tờ này làm tham chiếu cho mọi lần sinh sau.
- Sinh từng vật riêng trên nền trong suốt, không sinh cả phòng một lần.
- Hậu kỳ giống nhân vật: thu nhỏ nearest neighbor, ép về bảng màu mục 2, đặt vào lưới 32×32, chỉnh tay pixel lạc.
- Mỗi vật làm sẵn các biến thể hư hại (nguyên, nứt, vỡ) từ cùng một bản gốc để giữ hình dạng.

Danh sách kiểm tra:

- Mỗi vật nằm đúng số ô, đáy sát lưới, viền 1 px #060707.
- Chỉ dùng màu trong bảng mục 2; không bóng đổ in sẵn (bóng đổ do game vẽ).
- Hướng nhìn thống nhất: mọi vật cùng một góc nhìn.
- Ghép thử ba phòng cùng loại: vẫn nhận ra loại phòng nhưng không giống nhau.
- Vật tương tác được nổi bật hơn vật trang trí đúng một bậc, không hơn.
- Đặt nhân vật vào cảnh: nhân vật luôn là thứ dễ thấy nhất.

### Phụ lục XIII-J: Tăng độ chi tiết và tỉ lệ generate thành công

Phụ lục này bổ sung cho XIII-H và XIII-I. Mục tiêu: mỗi lần nhờ AI vẽ, kết quả dùng được ngay nhiều hơn, ít phải sửa tay hơn. Các con số về số khung và tỉ lệ đạt là ước lượng để làm kế hoạch, cần đo lại bằng bản thử (mục 9).

**1. Học thêm từ hai game tham chiếu**

| Game | Điều rút ra | Áp dụng vào game này |
|---|---|---|
| Fear & Hunger | Góc nhìn trên map khá gần, nhân vật và đồ vật chi tiết hơn RPG Maker thông thường; bảng màu trầm, đồng nhất; phòng nối nhau bằng góc bo tròn và lối đi đặt xéo để cảnh "ăn hình". Bản 2 pha pixel với tranh kỹ thuật số. | Dùng góc bo tròn ở các góc tường (mục 7) và đặt lối đi xéo ở vài phòng để phá cảm giác ô vuông. Game này vẫn là pixel thuần, nên phần "tranh vẽ" chỉ được dùng cho lớp nền xa rồi ép về bảng màu. |
| Darkest Dungeon | Vẽ tay rồi dựng hoạt ảnh bằng bộ xương (Spine), không vẽ từng khung. Phong cách có bộ luật rõ ràng để tự giữ nhất quán. Bóng hình (silhouette) là thứ quyết định thiết kế nhân vật. Nhìn ngang hoàn toàn giúp ít asset hơn. Áo quần luôn rách tả tơi để gợi cảm giác cũ kỹ. Bản đồ phòng ngẫu nhiên, mỗi phòng nối tối đa 4 phòng theo 4 hướng, một số chuyến có bản đồ cố định, nội dung phòng chỉ lộ khi bước vào. | Học cách dựng chuyển động: ít khung chính do AI vẽ, phần còn lại do code (mục 2). Viết bộ luật phong cách thành thẻ nhân vật (mục 3). Thiết kế bóng hình trước, chi tiết sau. Dùng sơ đồ phòng 4 hướng, phòng cốt truyện có bản đồ cố định (mục 7). |

Ý quan trọng nhất: sự "chi tiết" ở Darkest Dungeon đến từ thiết kế bóng hình và dựng chuyển động, chứ không phải từ việc mỗi khung được vẽ lại từ đầu. Đây cũng là cách tăng tỉ lệ thành công: bắt AI vẽ ít khung hơn nhưng vẽ kỹ hơn.

**2. Giảm số khung AI phải vẽ: khung chính do AI, khung phụ do code**

XIII-C đếm khoảng 114 khung mỗi nhân vật nếu vẽ tay hết. Với AI, mỗi khung thêm vào là thêm một cơ hội lệch nhận dạng. Chia như sau (số khung là ước lượng):

| Chuyển động | Khung AI phải vẽ | Phần code làm |
|---|---|---|
| Idle trong trận | 2 (hai điểm thở) | Chuyển giữa hai khung, nhịp 6 khung, nhún 1–2 px |
| Idle đến lượt | 2 | Viền vàng đồng nhấp nháy dưới chân |
| Kỹ năng cận chiến | 3 (chuẩn bị, chạm, thu về) | Lao tới 16–24 px, vệt đòn, rung màn hình ngắn |
| Kỹ năng phép | 3 (gồng, tung, thu) | Hạt sáng Luna Dust, đạn bay, lóe màn hình |
| Kỹ năng hỗ trợ, phòng thủ | 2 mỗi loại | Vòng sáng trên người nhận, khiên hiện ra |
| Trúng đòn nhẹ, nặng | 1 và 2 | Đổi palette #880808 một khung, bật lùi, rung |
| Né, đỡ | 1 mỗi loại | Ảnh mờ dithering, tia lửa |
| Trạng thái bất thường | 1 mỗi loại | Lớp hiệu ứng riêng (tinh thể, máu, độc) chồng lên idle |
| Hấp hối, chết | 1 và 3 | Rơi đồ, tan tro |
| Đi bộ ngoài map | 4 mỗi hướng (hai tư thế chạm đất, hai tư thế đi qua) | Nhấp nhô đầu 1 px, áo choàng lệch |
| Các động tác ngoài map còn lại | 1–2 | Lặp và đảo thứ tự |

Tổng ước tính còn khoảng 30–40 khung do AI cho mỗi nhân vật trong trận, cộng bộ ngoài map. Không phải mọi khung đều đạt ngay, nên kế hoạch nên tính thêm 2–3 lần số lần sinh.

**3. Thẻ nhân vật (character card): độ chi tiết cần điền trước khi generate**

Mỗi nhân vật có một thẻ. Chưa điền đủ thì chưa được sinh. Thẻ càng cụ thể, AI càng ít chỗ để tự bịa.

| Mục | Cách điền | Ví dụ để nhìn ra mức chi tiết cần có |
|---|---|---|
| Bóng hình | Ba từ, đọc được khi tô đen cả nhân vật | "vai rộng, áo choàng rách, kiếm dài" |
| Chiều cao theo đầu | Trận: 6–7 đầu; ngoài map: 3 đầu | Đổi theo bảng XIII-H |
| Ba màu nhận dạng | Mã hex từ XIII-A | Ghi cả vị trí dùng (áo, khăn, vũ khí) |
| Vật liệu và tone | Mỗi bộ phận một vật liệu, bốn tone từ bảng XIII-I mục 2 | Giáp: sắt gỉ; áo: vải #580808 |
| Lớp trang phục | Liệt kê từ trong ra ngoài | áo lót, giáp ngực, áo choàng |
| Phụ kiện | Tối đa hai món, ghi rõ bên trái hay phải | Dây đeo chéo vai phải; khuyên tai trái |
| Tay cầm vũ khí | Tay nào, cầm thế nào, lưỡi hướng đâu khi đứng yên | Tay phải, mũi kiếm chúc xuống |
| Khuôn mặt | Hai đặc điểm duy nhất, không hơn | Sẹo ngang mày trái; mắt hơi lệch màu |
| Dấu hiệu nhiễm Luna Dust | Vị trí và màu từng cấp (xem XIII-A) | Cấp 1: đầu ngón tay #8FC7C4; cấp 2: dọc cổ tay |
| Hướng ánh sáng | Một hướng cố định cho toàn game | Sáng từ trên trái |
| Điều cấm đổi | Danh sách ngắn | Không đổi tay cầm kiếm, không thêm mũ |

**4. Dựng nhân vật theo lớp (paper-doll)**

Tách nhân vật thành các lớp riêng rồi sinh từng lớp. Cách này giảm trôi nhận dạng và cho phép đổi trang bị mà không vẽ lại.

- Lớp thân và đầu (da, tóc, mặt).
- Lớp áo trong và giáp.
- Lớp áo choàng và dây đeo (tách riêng vì hay bay lệch khi chuyển động).
- Lớp vũ khí, có tay cầm để khớp với tay.
- Lớp hiệu ứng trạng thái (tinh thể, máu, độc) nằm trên cùng.

Cảnh báo: tách lớp kiểu pixel không xoay được như rig của Darkest Dungeon mà không vỡ nét. Chỉ cho phép dịch vị trí, lật, đổi khung. Xoay chỉ dùng cho hiệu ứng, không dùng cho nhân vật.

**5. Công thức sinh theo từng bước (để tăng tỉ lệ đạt)**

- **Bản thiết kế lớn:** vẽ hoặc sinh bản chính ở kích thước gấp 4–8 lần, nét sạch, màu phẳng, ba góc nhìn (trước, ngang, sau) và dải màu kèm mã hex. Chưa pixel hóa.
- **Ảnh neo:** chọn 2–8 ảnh neo cho mỗi nhân vật (mặt, bóng hình, trang phục, vũ khí) để đưa vào mọi lần sinh sau. Các công cụ hiện nay hỗ trợ nhiều ảnh tham chiếu cho việc giữ nhận dạng.
- **Khung xương tư thế:** dùng một khung xương cố định cho mỗi tư thế (cùng một bộ khớp, cùng chiều cao, chân đặt trên một dòng đáy) để AI không tự đổi tỉ lệ. Một hướng dẫn quy trình nhận định kiểu animation theo xương là cách ổn định nhất cho pixel, nhưng cần thử lại với công cụ bạn chọn.
- **Sinh theo lô:** mỗi lần sinh 4–6 ứng viên cho cùng một khung, chọn bản đạt rồi mới đi tiếp. Không sinh cả sprite sheet một lần.
- **Pixel hóa sau cùng:** sinh khung ở độ phân giải cao, nhất quán, rồi mới thu nhỏ, ép bảng màu và đặt lưới. Một nghiên cứu về sinh sprite sheet cho kết quả tốt hơn ở các độ đo nhất quán khi pixel hóa sau khi tạo hoạt ảnh, thay vì tạo thẳng bằng pixel.
- **Máy kiểm tự động:** viết script kiểm từng khung (mục 6) trước khi nhìn bằng mắt.
- **Dành ngân sách sửa tay:** dự kiến sửa tay mỗi khung chọn được, ưu tiên mặt, tay cầm vũ khí và viền.

Chuẩn chung cho mọi lần sinh: luôn ghi rõ "pixel art, flat colors, limited palette, no anti-aliasing" trong câu lệnh. Bỏ các từ này là AI trôi dần sang phong cách anime bóng bẩy.

Về công cụ: các công cụ pixel chuyên dụng thay đổi nhanh. Một nguồn cho rằng một công cụ không sinh được hoạt ảnh, trong khi một dịch vụ khác lại đưa mô hình hoạt ảnh của chính công cụ đó vào sản phẩm. Hãy thử thực tế trước khi chốt công cụ cho cả dự án.

**6. Bảng lỗi thường gặp và cách chặn**

| Lỗi | Nguyên nhân thường gặp | Cách chặn |
|---|---|---|
| Trôi sang phong cách bóng bẩy | Câu lệnh thiếu từ khóa pixel | Chèn tự động bộ từ khóa cố định vào mọi câu lệnh; ép bảng màu sau khi sinh |
| Màu lem ngoài bảng | AI không giữ mã hex | Ép về bảng màu XIII-A và XIII-I; máy kiểm báo mọi pixel ngoài bảng |
| Đổi tay cầm vũ khí giữa các khung | Thẻ nhân vật thiếu mục tay cầm | Ghi cứng tay cầm trong thẻ; tách lớp vũ khí |
| Mặt đổi nét | Chỉ có một ảnh tham chiếu | Dùng 2–8 ảnh neo; khuôn mặt chỉ giữ hai đặc điểm |
| Sai số ngón tay, số chân | Khung nhỏ quá | Sinh ở độ phân giải cao rồi thu nhỏ; che bằng bóng hình đơn giản |
| Chân trôi khỏi dòng đáy | Không có khung xương | Đặt dòng đáy và pivot cố định, máy kiểm đo hộp bao |
| Giật khung khi phát lặp | Khung không cùng tỉ lệ | Máy kiểm đo chênh lệch hộp bao giữa các khung liền kề |
| Viền đứt hoặc dày mỏng không đều | AI vẽ viền theo ý | Tự thêm viền 1 px #060707 bằng script sau khi cắt nền |
| Nền không trong suốt | AI vẽ nền | Sinh trên nền đơn sắc rồi tách, hoặc dùng công cụ xuất alpha |
| Chữ, logo lạ chèn vào ảnh | Mẫu câu lệnh để mở | Thêm "no text, no watermark" và kiểm bằng mắt |
| Tile không ghép liền | AI không biết lặp | Ghép thử 3×3, sửa biên bằng tay hoặc dùng công cụ tile liền mạch |

Máy kiểm tự động nên đo: kích thước khung, số màu, màu ngoài bảng, viền 1 px, hộp bao, dòng đáy, tỉ lệ pixel khác nhau giữa hai khung liền kề.

**7. Tăng chi tiết cho môi trường**

Bộ ô nền tối thiểu cho mỗi vật liệu:

- Mặt sàn: 4 biến thể thường, 2 biến thể hư hại, 1 viền chuyển sang vật liệu khác.
- Tường: mặt tường 3 biến thể, đỉnh tường, góc trong, góc ngoài, góc bo tròn (học từ Fear & Hunger), khung cửa, cột.
- Lớp phủ hư hại: nứt, rêu, cháy, máu, tinh thể, mỗi loại 6–8 miếng 32×32 trong suốt để chồng lên bất kỳ ô nào.
- Vật dụng ba cỡ: nhỏ (1×1), vừa (2×2), lớn (3×3 trở lên). Mỗi phòng có đúng một vật lớn làm điểm nhận biết (landmark) để người chơi định hướng, nhất là khi phòng sinh ngẫu nhiên.
- Mặt nạ ánh sáng dựng sẵn: ba cỡ tròn mềm cho nến, đèn, lò sưởi, và một mặt nạ cột sáng cho cửa sổ. Lớp ánh sáng nhân lên màu nền thay vì vẽ lại từng phòng.
- Lớp sương: hai lớp nửa trong suốt, trôi chậm, dùng cho Vùng Cấm, Bể Huyết và hầm.

Sơ đồ phòng theo kiểu Darkest Dungeon:

- Mỗi phòng nối tối đa 4 phòng theo 4 hướng.
- Nội dung phòng chỉ lộ khi bước vào hoặc khi có hành động thám thính.
- Phòng cốt truyện dùng bản đồ cố định, không sinh ngẫu nhiên; phòng thường mới sinh.
- Lối vào phòng ngẫu nhiên luôn có một vật dễ nhận biết (cửa đặc biệt, ánh đèn khác màu) để người chơi đoán loại phòng trước khi vào.

Phiếu mẫu cho mỗi phòng (ví dụ phòng ăn):

| Mục | Giá trị mẫu |
|---|---|
| Kích thước | 12×8 ô |
| Cửa | 2–3, ít nhất một cạnh dài |
| Vật điểm nhận biết | Bàn dài 4×2, đặt gần giữa phòng |
| Khe đồ vừa | 2–3 (tủ chén, xe đẩy) |
| Khe đồ nhỏ | 4–6 (ghế, ly, nến, chai) |
| Khe lớp phủ | 3–5 (máu, tro, nứt) |
| Khe ánh sáng | 1 lớn (đèn treo), 1–2 nhỏ (nến) |
| Vết tích kể chuyện | 1–2 từ danh sách XIII-I mục 4 |
| Tông ánh sáng | Một trong 4 tông |
| Biến thể bố cục | 3 |

**8. Ngân sách asset cho bản chơi thử**

Các con số là ước lượng để lập kế hoạch.

| Nhóm | Số lượng gợi ý | Ghi chú |
|---|---|---|
| Nhân vật chính (3 nhân vật đã biết) | 3, mỗi người khoảng 30–40 khung chính trong trận và 20–30 khung ngoài map | Theo mục 2 |
| Quái cơ bản | 5–6 loại, mỗi loại 8–12 khung | Dùng chung khung xương mẫu |
| Ô nền | 3 vật liệu chính, mỗi vật liệu khoảng 20 ô | Mục 7 |
| Lớp phủ hư hại | 5 loại × 6–8 miếng | Dùng lại cho mọi phòng |
| Vật dụng | 40–60 món, mỗi món 2–4 biến thể hư hại | Theo bảng XIII-I mục 3 |
| Nền trận | 10 bản vẽ gốc × 4 tông | 40 biến thể |
| Mặt nạ ánh sáng | 4 | Dùng chung |

**9. Bản thử trước khi làm cả dự án**

Làm một lát cắt nhỏ trước: một nhân vật (cả trận lẫn ngoài map), một phòng có 3 biến thể bố cục, một nền trận. Đo ba thứ:

- Tỉ lệ khung đạt máy kiểm ngay lần sinh đầu.
- Số phút sửa tay trung bình mỗi khung.
- Người ngoài có nhận ra đó là cùng một nhân vật ở hai chế độ hay không.

Nếu tỉ lệ đạt thấp (đề xuất ngưỡng: dưới một nửa), chuyển các nhân vật chính sang vẽ tay hoặc sửa tay nhiều, giữ AI cho môi trường, quái phụ và bản nháp. Cách lai này cũng là khuyến nghị chung cho nhân vật chính ở các hướng dẫn quy trình sinh sprite.

## Phần XIV–XV: Phát triển lâu dài và câu hỏi tổng kết (câu 109–122)

**Câu 109. Thế giới phát triển trong bao lâu?**

Nhiều năm, qua nhiều canto, không có điểm kết thúc cố định nhưng có cung truyện lớn: mỗi canto đào sâu một lớp bí ẩn (câu 69), đỉnh điểm ở Cột Thiên Thủy.

**Câu 110. Mỗi season có thể thay đổi những yếu tố nào?**

Quyền lực các phe, giá và nguồn Luna Dust, danh sách NPC được phát triển sâu, các chu kỳ quái, một phiên bản lịch sử được nhiều người tin, và vùng mới. Không đổi: danh sách bất khả đảo ngược (câu 21).

**Câu 111. Vùng đất mới mở khóa theo lịch sử?**

Có. Canto 1 mở khu rìa (tàn tích, làng, rừng, hang ven biển). Các canto sau mở dần: hầm mỏ sâu, dịnh thự, chiến trường Hạ Thiên, thành phố nổi, Bể Huyết, Vùng Cấm, cuối cùng là Cột Thiên Thủy.

**Câu 112. Nền văn minh mới xuất hiện sau nhiều năm?**

Có, các ứng viên: Nhiễm Trăng tự lập thành cộng đồng có đất; một giáo đoàn tân thần thành tổ chức; hoặc một liên minh hội đoàn người chơi được công nhận.

**Câu 113. Nhân vật cũ trở thành huyền thoại?**

Có. NPC và bang hội người chơi cũ được giữ trong Biên niên sử, sau đó trở thành di vật, tin đồn và bản khắc trong canto sau, đúng cách các nhân vật ở câu 19 đã thành huyền thoại.

**Câu 114. Sự kiện chỉ xảy ra một lần trên server (gợi ý)**

- Ngôi làng đầu tiên biến mất do tân thần.
- Lần đầu có người hồi sinh ở mỗi vùng.
- Lần đầu một mảnh Luna Dust lớn thức tỉnh.
- Cái chết của Long tộc cuối cùng, nếu cộng đồng để nó xảy ra.
- Lần đầu Cột Thiên Thủy được chạm tới.

**Câu 115. Người chơi mới tham gia sau ba năm sẽ thấy gì khác?**

Họ vào một thế giới đã có lớp lịch sử mới đè lên: mỏ đã đổi chủ, một số ngôi làng chỉ còn trong Biên niên sử, bang hội của người chơi đầu thành huyền thoại hoặc bị quên. Họ không đọc được Canto 1 như nó từng xảy ra, chỉ đọc được những phiên bản của nó. Điều này cùng một gốc với cách thế giới nhận thức quá khứ: người sau luôn đứng trên những câu chuyện đã bị kể lại.

**Câu 116. Mô tả thế giới trong một câu**

Sau khi mặt trăng vỡ, một mạo hiểm giả nhỏ bé đi trên những mảnh ý chí tự do của nhân loại, và phải đối chiếu những phiên bản sự thật mà ai cũng có lý do để kể sai.

**Câu 117. Sự kiện lịch sử khiến người chơi nhớ lâu nhất**

Đêm Mặt Trăng Vỡ (qua người kể chuyện) là ngọn lửa của cả thế giới. Sự kiện khiến người chơi nhớ lâu nhất nên là một sự kiện mà cả server cùng chứng kiến mà không ngăn được (câu 84), ví dụ lần đầu một mảnh Luna Dust lớn thức tỉnh (câu 114) rồi mỗi bang hội ghi lại nó theo cách riêng.

**Câu 118. Nhân vật có thể trở thành biểu tượng của game**

Hiệp sĩ của những vì sao (câu 19). Lý do: gắn đủ ba tầng của game (chiến trường Hạ Thiên, tiếng gọi từ mặt trăng, mảnh giáp phát sáng "nhớ" người), hình ảnh đẹp và bị ám ảnh, và có thể nối với chiếc áo choàng dệt từ những vì sao của vị lãnh chúa cùng thời mà nhân vật chính từng phục vụ (câu 49).

**Câu 119. Bí ẩn lớn nhất người chơi muốn khám phá**

"Mặt trăng thật sự là gì?" (câu 15, bí ẩn 1). Người chơi có thể nghe "tiếng nói" trong mảnh trăng ngay từ Canto 1, nên câu hỏi đến từ nắm trong tay, không phải từ xa.

**Câu 120. Điều khiến thế giới khác các MMO khác**

- Không có nguồn sử tin cậy tuyệt đối; lịch sử là nhiều phiên bản đối chiếu được.
- Người chơi là người kể chuyện nhỏ bé, không phải cứu thế.
- Mối quan hệ giữa người chơi có thể phản bội, truy nã (câu 12).
- Cảm giác cô đơn giữa đám đông đối trọng với cộng đồng quán trọ.
- Cái chết có sức nặng thật và hồi sinh là bí ẩn.

**Câu 121. Nếu cộng đồng ngừng chơi trong thời gian dài**

Thế giới chạy theo "dòng chảy mặc định" ở cấp phe và khu vực, không phải ở cấp NPC (câu 60): chu kỳ mặt trăng và quái vẫn quay, Luna Dust vẫn lan chậm, các phe tiến tới mục tiêu theo kịch bản thô (thường nghiêng về quý tộc và giáo hội). Khi người chơi quay lại, họ thấy hậu quả của sự vắng mặt, được ghi trong Biên niên sử.

**Câu 122. Nếu cộng đồng tạo ra sự kiện lịch sử ngoài dự kiến**

- Ghi nhận: sự kiện được ghi vào Biên niên sử ngay, theo nguyên tắc gợn sóng.
- Hấp thụ: mỗi phe viết về nó theo cách riêng (câu 20), đội ngũ không phải chọn một phiên bản đúng.
- Giới hạn: nếu sự kiện chạm đến danh sách bất khả đảo ngược hoặc sự thật ngầm, đội ngũ giữ nguyên nền và chỉ đổi hậu quả bên ngoài; không xóa hay viết lại sự kiện.

## Phần XVI: Giải quyết các điểm mâu thuẫn (quyết định thiết kế)

Phần này chốt cách hiểu cuối cùng cho 6 điểm mâu thuẫn đã phát hiện. Khi một câu trả lời ở các phần trước khác với phần này thì theo phần này. Nền tảng là quyết định của người thiết kế: người chơi không chọn danh tính, ai cũng là chủ một bang hội và là cựu hiệp sĩ, và về sau ai cũng như ai vì đây là game MMORPG. Các chi tiết gắn "(gợi ý)" là đề xuất, chưa được người thiết kế chốt.

| # | Vấn đề | Quyết định ngắn |
|---|---|---|
| 1 | Nhân vật cố định và MMO | Mỗi người chơi là một "Người Tỉnh Dậy": cùng một khuôn nhân vật, mỗi người một bang hội riêng |
| 2 | Cái chết của người chơi | Không chết vĩnh viễn; chết có giá (rơi đồ, nhiễm bụi, mất mảnh ký ức) rồi tỉnh dậy ở điểm neo |
| 3 | Thời gian của nhân vật chính | Là bí mật cố ý: hắn thuộc thời Vươn Trời và ngủ không rõ bao lâu |
| 4 | Mục tiêu của nhân vật chính | Hai tầng: động cơ cá nhân (làm giàu) và vai trò thế giới giao (người kể chuyện) |
| 5 | NPC tự chủ | Chốt: NPC theo kịch bản; sự sống ở cấp phe và khu vực |
| 6 | Góc nhìn Aeloria | Từ dưới lên là cách thế giới thấy Aeloria, không phải camera; khi lên tới nơi dùng camera khám phá thường |

**1. Nhân vật chính cố định và MMO**

- Mỗi tài khoản là một bản riêng của cùng một kiểu nhân vật. Trong lore gọi là **Người Tỉnh Dậy**: một cựu hiệp sĩ dòng đền thức dậy trên mõm đá hướng ra biển, đau đầu, khuyết ký ức, rồi chạy vào tàn tích gặp hiệp sĩ và nữ tư tế (câu 48).
- Mỗi người chơi có một bang hội riêng, nên có "chủ bang hội" riêng, không dùng chung một nhân vật. Server có nhiều Người Tỉnh Dậy nhưng mỗi người chỉ thấy chuyện của mình và của bang mình. Điều này khớp câu 120: người chơi là người kể chuyện nhỏ bé, mỗi bang một bản Biên niên sử.
- Giải thích trong thế giới: Luna Dust giữ ý chí của những người đáng lẽ đã chết (câu 14, "cái chết bị từ chối"). Các Người Tỉnh Dậy thuộc cùng một dòng đền nên ký ức và dấu vết giống nhau, đó là lý do "ai cũng như ai". Những lần hồi sinh theo từng vùng và từng canto (câu 114) cũng là cách người chơi mới vào sau ba năm xuất hiện (câu 115): họ tỉnh lại ở cùng mõm đá, nhưng thế giới đã dày thêm nhiều lớp lịch sử.
- Điều người chơi không chọn: nguồn gốc, tên khuôn mẫu, ngoại hình gốc, cảnh mở đầu, hai NPC đầu tiên.
- Điều người chơi tự quyết (gợi ý): tên bang hội, huy hiệu và màu chọn từ bảng phe XIII-A, cách điều hành bang hội, lịch sử bang hội trong Biên niên sử. Sự khác biệt giữa người chơi nằm ở bang hội và những gì bang hội đã làm, không nằm ở nhân vật.
- Hệ quả cho asset: chỉ cần một bộ sprite nhân vật chính cho cả server (đúng câu 108), thêm các lớp trang bị và dấu hiệu nhiễm Luna Dust để phân biệt theo thời gian chơi. Nên tiết kiệm đáng kể so với mỗi người một nhân vật.

**2. Cái chết của người chơi**

- Câu 57 chỉ nói về NPC. Với người chơi: nhân vật không chết vĩnh viễn (khớp câu 54), nhưng cái chết vẫn "có sức nặng thật" (câu 120).
- Khi hết máu trong trận, nhân vật ngã xuống và đồ rơi tại chỗ (đúng XIII-C: xác nằm lại, không có hiệu ứng hồi sinh trong trận). Sau trận hoặc khi rời hầm, nhân vật tỉnh dậy ở điểm neo (mõm đá, trạm, nhà bang hội) bằng chuyển động "tỉnh dậy" đã có ở XIII-H.
- Cái giá (gợi ý): đồ rơi tại chỗ, người khác có thể nhặt trước nên dễ sinh phản bội và truy nã (câu 12); mỗi lần chết tăng nồng độ nhiễm Luna Dust, đổi dấu hiệu trên cơ thể theo bảng màu cảm xúc XIII-A; mất một mảnh ký ức trong nhật ký của nhân vật.
- Không có hiệu ứng "hồi sinh" nổi bật cho người chơi, vì hồi sinh vẫn là bí ẩn (câu 120). Nhìn từ bên trong thế giới, người chơi chỉ "tỉnh lại", và không ai biết vì sao.
- Nhiễm cực cao dẫn đến trạng thái "mất mình" ở mức bang hội kể chuyện, không xóa nhân vật (gợi ý, chưa thiết kế chi tiết).
- Thành viên bang hội do NPC đảm nhiệm vẫn theo câu 57: không chết, chỉ mất tích, bị nhiễm hoặc rời đi (câu 64).

**3. Thời gian của nhân vật chính**

- Quyết định: đây là bí mật cố ý, không phải lỗi. Người Tỉnh Dậy là hiệp sĩ thuộc thời Vươn Trời, chết hoặc ngủ quanh Đêm Mặt Trăng Vỡ và tỉnh lại sau một khoảng thời gian không ai biết. Khớp câu 19 ("gần như không ai còn sống"): họ chính là những ngoại lệ hiếm. Khớp câu 14: ký ức khuyết là dấu vết của người hồi sinh.
- Vị lãnh chúa mà nhân vật từng phục vụ (câu 49) chính là **Lãnh chúa của những đêm không ngủ**. Chiếc áo choàng "dệt từ những vì sao" và "không bao giờ tối" là một món đồ, được tả theo hai cách: người nhìn thấy cảm giác siêu thực như sao, người mặc thì không bao giờ ngủ.
- **Hiệp sĩ của những vì sao** là chiến hữu cùng thời. Nên mảnh giáp phát sáng "nhớ" người, và người chơi cảm thấy quen. Câu 118 phải đọc theo hướng này: áo choàng thuộc về lãnh chúa mà nhân vật phục vụ, không thuộc về Hiệp sĩ của những vì sao.
- Khoảng thời gian đã ngủ giữ nguyên bí ẩn đến canto sau. Vùng Cấm và chân Cột Thiên Thủy, nơi thời gian rối loạn, là gợi ý có thể dùng để giải thích.

**4. Mục tiêu của nhân vật chính**

- Hai tầng khác nhau, không mâu thuẫn. **Động cơ** của nhân vật là làm giàu bằng bụi mặt trăng (câu 50). **Vai trò** thế giới giao cho là người kể chuyện chứng kiến bang hội lớn lên hay lụi tàn (câu 48, 52). Độ lệch giữa hai tầng chính là nguồn kịch tính: một kẻ chỉ muốn giàu lại bị đặt đúng chỗ để chứng kiến lịch sử.
- Câu 54 (không thể thất bại) và câu 72 (Lụi tàn): nhân vật không bị đánh bại và không đổi quan điểm, nhưng **bang hội** có thể tan. Lụi tàn là số phận của bang hội trong sử của server; nhân vật vẫn tiếp tục, chỉ đổi vị thế: thành người kể chuyện sau cuộc tan rã, hoặc lập bang mới. Với MMO, người chơi không bị chặn khỏi game khi bang tan.

**5. NPC tự chủ**

- Chốt theo câu 58–60 và 65: NPC không nhớ người chơi, không đổi thái độ, không tự quyết khi người chơi vắng mặt.
- Câu 56 đã được sửa: NPC có câu chuyện riêng do kịch bản canto viết sẵn và chạy ở cấp phe, khu vực. "Tạo ra những câu chuyện độc lập" nghĩa là câu chuyện chạy độc lập với sự có mặt của người chơi, không phải do NPC tự suy nghĩ.
- Phần sinh động của thế giới nằm ở cấp phe và khu vực (danh tiếng bang hội, giá Luna Dust, lệnh truy nã, cục diện mỏ), đúng câu 75 và 121.

**6. Góc nhìn Aeloria**

- Câu 101 "luôn nhìn từ dưới lên" đọc là: đó là cách thế giới thấy Aeloria, không phải một chế độ camera. Từ khu ổ chuột, bờ biển và hầm, Aeloria hiện ra trên bầu trời ở lớp nền xa (parallax), nền trời trong trận và cắt cảnh.
- Trong game không có cảnh khám phá nào dùng góc nhìn từ dưới lên.
- Khi người chơi thật sự lên tới Aeloria (canto sau), khu vực này dùng camera khám phá từ trên xuống như mọi nơi khác, đúng XIII-I (ban công, cầu treo). Ngôn ngữ "xa, sạch, lạnh" được giữ bằng bảng màu sáng riêng (đá trắng xám, #AEAEA2, #8C7A4A, #C9C4B0) thay cho góc nhìn.
- Lần đầu lên tới nơi nên là một cảnh cắt đáng nhớ: camera đảo từ dưới lên sang từ trên xuống ngay lúc bước chân lên bậc đầu tiên.

**Điểm cần xác nhận từ người thiết kế**

- Mức giá của cái chết (rơi đồ, nhiễm bụi, mất mảnh ký ức) và trạng thái "mất mình" là gợi ý, có thể nặng hoặc nhẹ hơn.
- Bang hội có thể tách khỏi nhân vật khi Lụi tàn hay không (người chơi lập bang mới thế nào).
- Câu hỏi về NPC theo kịch bản ở câu 65 đã được chốt trong phần này; nếu muốn NPC tự chủ thật sự thì phải sửa lại câu 58–60.

## Phần XVII: Truyện mở đầu Canto 1: Người Tỉnh Dậy

Văn bản lore đọc được trong game (nhật ký mở đầu), ngôi thứ nhất, từ lúc tỉnh trên mõm đá đến khi về bàng hội. Giọng văn: lạc quan, ngần ngơ, thẳng thắn, càng trong bóng tối càng ngớp ngẩn, gợi cảm giác hiệp sĩ vui tính trong Dark Souls nhưng là nhân vật gốc. Chỉ hai NPC đầu tiên (hiệp sĩ và nữ tư tế) được giữ ẩn danh, vì tên chưa chốt. Bảng hiệu bang hội để trống để người chơi tự đặt tên (Phần XVI mục 1).

**Cảnh 1: Tiếng sóng**

Điều đầu tiên ta cảm thấy là cái đầu. Không phải đau kiểu bị ai đập bằng chùy. Đau như thể ai đó nhét cả một cái chuông nhà thờ vào sọ ta rồi quên không tháo dây, và giờ nó cứ ngân, ngân mãi.

Điều thứ hai là đá. Lạnh, ẩm, cấn vào lưng qua lớp giáp. Điều thứ ba là tiếng sóng, đều đều, hiền lành, như có ai đang thở cạnh tai.

Ta mở mắt. Bầu trời có màu của tro nguội. Và trên trời có những mảnh. Những mảnh lớn nhỏ lơ lửng, rìa sáng xanh nhạt, trôi chậm như đám băng vỡ trên mặt hồ. Ta nhìn chúng rất lâu mà không biết vì sao cổ họng mình nghẹn lại.

"Chào," ta nói, với không ai cả. Giọng khàn đặc. "Ta vẫn nói được. Tốt. Khởi đầu tốt đấy."

Ta bật cười. Cười rồi mới thấy sợ. Nỗi sợ là một cảm giác kỳ lạ khi nó đến muộn như vậy: nó chờ ta cười xong rồi mới leo lên ngực.

**Cảnh 2: Kiểm kê bản thân**

Ta ngồi dậy, từng khớp một, kêu răng rắc như cánh cửa hầm lâu ngày không mở. Giáp còn đủ, à, gần đủ. Vai trái mất một miếng. Ống chân phải thủng một lỗ bằng nắm tay, như thể ai đó lấy nó làm chỗ gõ cửa. Thanh kiếm nằm bên cạnh, vỏ đã mục, lưỡi vẫn sáng. Ta ôm nó vào lòng như ôm một con chó trung thành đã đợi chủ suốt đêm.

Rồi ta kiểm kê thứ quan trọng hơn: ta là ai.

Ta là hiệp sĩ. Dòng đền. Ta nhớ lời thề, nhớ mùi hương trầm, nhớ tiếng giày sắt trên nền đá lát của một đại sảnh cao. Ta nhớ rằng ta từng đứng sau lưng một vị lãnh chúa, mà tấm áo choàng của người như được dệt từ những vì sao. Nhìn lâu một chút là thấy chóng mặt, như đang đứng trên mép của một đêm không có đáy.

Ta không nhớ mặt người. Ta không nhớ tên người. Ta không nhớ vì sao ta nằm đây.

Ta cúi xuống nhìn bóng mình.

Không có bóng. Mặt đá dưới chân ta phẳng, xám, sạch bóng, như thể ta là một thứ không đáng để ánh sáng bận tâm. Ta soi mặt xuống vũng nước đọng: hai con mắt nhìn lại, và trong mỗi con mắt có một đốm sáng xanh nhạt, nhỏ như đầu kim, không chớp.

"À," ta nói. "Ra là thế."

Ta không biết "thế" là thế nào. Nhưng ta đã nói ra, và nói ra thì đỡ hơn. Một hiệp sĩ dòng đền được dạy rằng nỗi sợ nên được gọi tên trước khi nó tự đặt tên cho mình.

**Cảnh 3: Mõm đá**

Ta đứng dậy. Mõm đá chìa ra biển như một ngón tay chỉ vào chỗ không có gì. Bên dưới, nước đen và nặng, trên mặt có những vệt sáng mỏng cùng màu với đám mảnh trên trời, tụ lại rồi tan, như bụi phấn hòa vào sữa. Ta biết thứ đó. Ta không nhớ ai đã dạy, nhưng ta biết: bụi mặt trăng. Luna Dust. Nó trôi theo thủy triều vào bờ, làm quái vật mọc thêm sừng, làm người ta mơ lạ, và làm cho thương nhân... giàu.

Ta nuốt nước bọt. Ta liếc lại vệt sáng ấy một lần nữa. Rồi lại một lần nữa.

"Chỉ nhìn thôi," ta tự nhủ. "Nhìn không mất tiền."

Nhưng tay ta đã sờ vào túi bên hông, nơi có một cái lọ nhỏ rỗng. Đúng kích cỡ. Hóa ra có những thứ cơ thể nhớ lâu hơn trí óc.

Ngước lên, xa tít trên trời cao có một thứ khác: một thành phố. Nó treo lơ lửng, trắng, sạch, nhìn từ dưới lên như một chiếc đèn bị bỏ quên giữa bầu trời. Aeloria. Cái tên tự đến trong đầu ta, kèm theo một cảm giác khó tả: thèm, ghét, và nhớ nhà, cùng một lúc. Ta chưa từng sống ở đó. Ta gần như chắc chắn.

Gần như.

**Cảnh 4: Tàn tích**

Có khói. Khói nhỏ, mỏng, bay lên từ sau một dải tường đổ. Ta chạy. Giáp kêu loảng xoảng. Một miếng giáp tay lỏng lẻo rơi mất, ta nhặt, đeo lại, rơi, nhặt, rồi nhét luôn vào túi. Nực cười. Một hiệp sĩ chạy về phía khói trong khi chính mình còn chưa biết mình sống hay chết. Nhưng chân ta cứ thế đi, và ta nghĩ: có lẽ đó là phần duy nhất của ta còn nhớ cách làm hiệp sĩ.

Trong tàn tích, bên một ngọn lửa sắp tàn, có hai người. Một hiệp sĩ ngồi dựa tường, giáp loang vết đen, tay cầm khư khư một thanh kiếm gãy. Một nữ tư tế đứng, áo trắng lấm bẩn, chuỗi hạt trong tay cuộn lại thành nắm đấm.

Cả hai nhìn ta. Nữ tư tế nhìn vào mắt ta, rồi lùi nửa bước.

"Ánh sáng trong mắt," cô nói khẽ, không phải với ta. "Lại thêm một người."

"Lại thêm một?" ta hỏi. "Vậy ta không phải người đầu tiên à? Thế thì tốt! Nghĩa là có người biết chuyện gì đang xảy ra! Ha ha... hả?"

Không ai cười. Hiệp sĩ nhìn ta, nhìn bộ giáp thủng của ta, nhìn thanh kiếm ta đang ôm như ôm thú cưng. Rồi ông hơi nghiêng đầu.

"Ngươi nhớ được bao nhiêu?"

"Lời thề. Mùi trầm. Một cái áo choàng." Ta đếm trên ngón tay. "Và ta hơi đói."

Nữ tư tế cười khẽ lần đầu, miệng nhanh chóng mím lại như hối hận vì đã cười.

"Vậy thì ngươi còn hơn khối người," cô nói. "Đa số chỉ nhớ tên mình. Một số chỉ nhớ cách đau."

Cô đưa ta chút nước, một mẩu bánh cứng như đá, và vài lời chỉ đường: dưới chân đồi có một khu dân cư nghèo, và ở đó có một hội quán bỏ hoang mà ai cũng nói là của ta. Bàng hội của ta. Ta, chủ một bàng hội. Ta nhai cái bánh và phải thừa nhận: nghe cũng... oai.

"Chỉ có một điều," hiệp sĩ nói, khi ta đã đi tới cửa vòm. Ông không ngẩng đầu. "Đừng tin hoàn toàn bất cứ điều gì ngươi nhớ. Lúc này, trí nhớ là kẻ nói dối khéo nhất."

Ta quay lại, giơ ngón cái đang cầm bánh. "Ghi nhớ! ...Nếu ta còn nhớ!"

Ta nghĩ ông ấy suýt cười.

**Cảnh 5: Đường xuống đồi**

Con đường xuống chân đồi dài và đầy dấu hiệu của một thế giới đã quen sống trong khó khăn. Một chiếc xe lật, nửa chìm trong bụi sáng. Vài con quái nhỏ gặm xác một con quái khác, và cây mọc ra từ cả hai. Trên một tảng đá, ai đó khắc một dòng chữ cũ: nửa là lời cầu nguyện, nửa là bảng giá.

Ta gặp một thương nhân bụi ở chân dốc. Ông nhìn vào mắt ta một chút, nhìn vào túi ta lâu hơn, rồi niềm nở: "Hiệp sĩ! Lọ rỗng à? Ta có bụi tươi mỗi sáng. Bang hội cần rất nhiều lọ."

Ta không có tiền. Ta có một lời hứa, một nuội tiếc, và đúng một ý tưởng tồi: "Ghi sổ nhé?" Ông cười lộng, như hỏi thì chắc ông đã sẵn sàng ghi sổ ta từ lâu. Ta nắm cái lọ đầy bụi sáng xanh vào lòng bàn tay: ấm, nhẹ, nhịp nhàng như một trái tim nhỏ.

Ta nhận ra mình đang cười ngớ ngẩn. Ta nhận ra mình đã đứng đó lâu hơn cần thiết. Và rồi, ngay lúc ta sắp nhét lọ vào túi, ta nghe một thứ gì đó: không phải tiếng, không phải lời, chỉ là một âm thanh nhỏ đến mức ta phải nhín thở mới nghe được, nghe gần như một câu hỏi.

*Ngươi còn nhớ ta không?*

Ta rùng mình. Ta nhét nút lọ lại, thật chặt, như đóng một cái cửa. Ta không nhắc chuyện này với thương nhân. Ông ấy chắc chắn đã nghe nhiều lời hơn thế, và bán được nhiều lọ hơn thế.

**Cảnh 6: Về bàng hội**

Khu dân cư nghèo hiện ra trong ánh chiều xám, những mái nhà thấp vá bằng đủ thứ vật liệu: ván tàu, bạt buồm, cả một cánh cửa nhà thờ. Những người qua đường nhìn ta, rồi nhìn đi chỗ khác, rồi lại nhìn ta, đúng kiểu nhìn một thứ không chắc là người. Một đứa trẻ chạy mất. Một bà lão nắm chặt chuỗi hạt.

Ta mỉm cười chào họ. Ta không biết còn làm gì khác. Và trong ngực ta có một cái gì đó nhói lên, nhỏ thôi, như một con cá quạy đuôi trong lòng hồ cạn: ta muốn chứng minh rằng mình không đáng sợ.

Hội quán nằm cuối dãy phố, sát vách đá. Hai tầng, mái dột, cửa gãy bản lề, một bên cửa sổ vỡ được che bằng tấm vải rách. Phía trên cửa treo một tấm bảng gỗ cũ, sạch trơn. Không tên. Một tấm bảng đợi người viết lên nó một cái gì đó.

Ta đã nghĩ mình sẽ khóc. Thứ đầu tiên làm ta cười, cười thật, cười đến cả giáp rải. Tấm bảng trống. Ai đã treo nó lên? Một người đồng đội bấy lâu? Hay chính ta, trước khi quên? Ta không biết. Nhưng chủ bàng hội mà không đặt được tên cho bàng hội thì cũng buồn cười thật.

Ta đẩy cánh cửa. Bên trong lạnh và tối, mùi ẩm mốc, một cái bàn dài thiếu chân, hai ba chiếc ghế đổ lệch, và một lò sưởi đá đen, tro nguội. Ta quỳ xuống trước lò, mở nắp lọ, và rắc vào một nhúm bụi mặt trăng nhỏ xíu.

Lửa xanh ngọc bật lên, êm, lạnh mà vẫn ấm lạ, và chiếu lên tường những mảng sáng nhấp nháy như những người đang quay về.

Ta ngồi xuống, dựa lưng vào tường đá, ôm thanh kiếm trên đầu gối, và nói với căn phòng trống:

"Chào các vị. Ta về rồi."

Ta nghĩ một lúc.

"Ý ta là, ta nghĩ thế."

Ngoài cửa sổ, những mảnh trăng vỡ vẫn trôi, chậm, lạnh lùng, như những con mắt không chớp. Ta không biết mình là ai. Ta không biết mình đã ngủ bao lâu. Nhưng ta biết tấm bảng ngoài cửa cần một cái tên, và ta biết trong túi ta còn một lọ đầy bụi, và đêm nay lò sưởi sẽ không tắt.

**Ghi chú thiết kế**

| Cảnh | Khoảnh khắc trong game | Asset liên quan |
|---|---|---|
| 1–2 | Màn mở đầu, kiểm kê nhân vật (UI hướng dẫn) | Chuyển động "tỉnh dậy" XIII-H; mắt phát sáng, không có bóng; #8FC7C4 |
| 3 | Nhìn biển, thấy Aeloria trên trời | Aeloria ở nền trời, nhìn từ dưới lên (Phần XVI mục 6) |
| 4 | Gặp hiệp sĩ và nữ tư tế trong tàn tích | Hai NPC đầu tiên (câu 62); bố cục phòng hoàng mốc |
| 5 | Thương nhân bụi, lọ Luna Dust đầu tiên | Quản lý túi đồ, tiếng thì thầm của mảnh trăng (câu 119) |
| 6 | Về bàng hội, đặt tên bàng hội | Điểm neo; lò sưởi Luna Dust XIII-I; bảng hiệu trống để người chơi đặt tên |

## Phần XVIII: Canto 1 mở đầu, hướng dẫn chơi (tàn tích, thoát map, về bang hội)

Phần này là bản triển khai gameplay của cảnh 3–6 trong Phần XVII. Thời lượng dự kiến 12–15 phút. Mọi con số về chiến đấu là số khởi điểm (gợi ý) để cân bằng lại khi chạy thử, vì hệ thống chiến đấu chi tiết chưa được thiết kế.

Cách hiểu các yêu cầu:

- “Hiệp sĩ đánh thuê” là hiệp sĩ trong cặp NPC đầu tiên (câu 62, XIII-F). “Nữ tu” là nữ tư tế. Cả hai chưa có tên. Hiệp sĩ là lính đánh thuê do nữ tư tế trả tiền, nên anh chỉ chiến đấu khi hợp đồng cho phép.
- “Quái 4 con” hiểu là tổng 4 con chia thành 3 trận (1 + 1 + 2), mỗi trận dạy thêm một cơ chế. Nếu muốn một trận 4 con duy nhất, xem mục 13.

**1. Mục tiêu và nguyên tắc**

- Người chơi học theo thứ tự: di chuyển, tương tác, túi đồ, chiến đấu cơ bản, trạng thái bất thường, đội hình, thoát map, đặt tên bang hội.
- Mỗi cơ chế chỉ được dạy một lần, đúng lúc cần, bằng một dòng gợi ý ngắn. Có thể tắt gợi ý trong cài đặt.
- Không chết thật trong phần này. Hết máu thì ngã, tỉnh lại ở đống lửa tàn trong tàn tích, giữ nguyên đồ, không tăng nhiễm bụi (xem Phần XVI mục 2).
- NPC chạy theo kịch bản, không nhớ người chơi (câu 58–60). Hai NPC chỉ là khách đi cùng một đoạn, rồi ở lại tàn tích.
- Không có đụng độ ngẫu nhiên. Cả 4 con quái đứng sẵn ở vị trí cố định, người chơi thấy trước khi chạm.
- Z0–Z1 là khu riêng cho từng người chơi (instance). Từ Z3 trở đi mới là thế giới chung.

**2. Bản đồ**

Ô tính theo tile 32×32. Các khu nối theo sơ đồ 4 hướng như Darkest Dungeon (XIII-J mục 7).

| Khu | Tên | Kích thước | Nội dung | Lối ra | Ánh sáng |
|---|---|---|---|---|---|
| Z0 | Mõm đá | 20×14 | Chỗ tỉnh dậy, vũng nước, thanh kiếm, biển | Phía đông sang Z1a | Xám lạnh, mảnh trăng trên trời, vệt #8FC7C4 trên mặt biển |
| Z1a | Sân tàn tích | 24×18 | Đống lửa tàn, khói, hai NPC, vết nứt tường (nơi quái xuất hiện) | Tây về Z0, bắc sang Z1b | Cam yếu của lửa tàn (#D9A441), phần còn lại tối |
| Z1b | Gian thờ đổ | 16×14 | Bàn thờ đổ, rương gãy, mảnh giáp phát sáng, cửa sập khắc dấu | Nam về Z1a, đông sang Z1c (cửa sập, mở bằng mảnh giáp) | Ngọc nhạt từ mảnh giáp |
| Z1c | Hành lang sập | 30×10 | Xác lính cũ, cổng ra, quái chặn | Đông sang Z2 | Tối, có tia sáng từ khe đá |
| Z2 | Đường xuống đồi | 40×16 | Xe lật, quái ăn quái, tảng đá khắc, bụi sáng rải rác | Chân đồi Z3 | Xám chiều, bụi phát sáng |
| Z3 | Chân đồi | 20×14 | Thương nhân bụi | Z4 | Xám, lồng đèn vàng |
| Z4 | Khu dân cư nghèo | 30×20 | Dân làng e dè, đứa trẻ, bà lão | Z5 ở cuối phố | Xám ấm |
| Z5 | Hội quán | 12×8 (bên trong) | Bàn thiếu chân, ghế đổ, lò sưởi đá tắt, bảng hiệu trống | Là điểm neo | Lạnh, sau đó xanh ngọc khi nhóm lửa |

Vị trí quái: trận 1 ở Z1a, trận 2 ở Z1b, trận 3 ở Z1c.

**3. Chuỗi sự kiện**

| ID | Khu | Kích hoạt | Diễn biến | Mở khóa |
|---|---|---|---|---|
| T01 | Z0 | Bắt đầu | Cảnh tỉnh dậy, kiểm kê (Phần XVII cảnh 1–2) | Di chuyển |
| T02 | Z0 | Nhặt kiếm | Trang bị thanh kiếm gỉ và giáp thủng | Túi đồ |
| T03 | Z0 | Tương tác vũng nước | Nhìn thấy mắt phát sáng, không có bóng | Nhật ký nhân vật |
| T04 | Z0 | Tới mép biển | Thấy Aeloria trên trời, nhận lọ rỗng trong túi | Lối sang Z1 |
| T05 | Z1a | Vào sân | Thấy khói, hai NPC, hội thoại A | Hội thoại |
| T06 | Z1a | Hết hội thoại A | Quái chui ra khỏi vết nứt: trận 1 (người chơi một mình) | Chiến đấu |
| T07 | Z1a | Thắng trận 1 | Hội thoại B, nhận đồ, hiệp sĩ gia nhập tạm | Đội hình 2 người |
| T08 | Z1b | Vào gian thờ | Rương, rễ bụi: trận 2 (người chơi và hiệp sĩ) | Trạng thái bất thường |
| T09 | Z1b | Thắng trận 2 | Nhặt mảnh giáp, hội thoại C, nữ tư tế gia nhập tạm | Đội hình 3 người, cửa sập mở |
| T10 | Z1c | Qua cửa | Trận 3 (cả 3 người) | Đổi hạng |
| T11 | Z1c | Thắng trận 3 | Hội thoại D, hai NPC ở lại | Thoát Z1 |
| T12 | Z2 | Đi qua | Cảnh dọc đường, bụi rải rác | Thu thập |
| T13 | Z3 | Gặp thương nhân | Ghi sổ lọ bụi, nghe tiếng thì thầm | Mua bán, giấy ghi nợ |
| T14 | Z4 | Đi qua phố | Dân làng e dè (không tương tác bắt buộc) | Hội quán |
| T15 | Z5 | Vào hội quán | Nhóm lửa, đặt tên bang hội, đặt huy hiệu | Điểm neo, Biên niên sử |

**4. Kịch bản thoại**

Các lựa chọn của người chơi chỉ đổi lời đáp, không đổi diễn biến (nhân vật chính không đổi quan điểm, câu 54).

*Hội thoại A: gặp nhau (Z1a)*

- [Hiệp sĩ đánh thuê] (tay giữ chặt thanh kiếm gãy) “Dừng ở đó. Để tay ta nhìn thấy.”
- Lựa chọn: (1) “Ta chỉ đi theo khói.” (2) “Ta lạc đường. Và hơi đói.” (3) (hạ kiếm xuống đất) “Ta không có ý xấu.”
- [Nữ tư tế] (nhìn vào mắt người chơi, lùi nửa bước) “Ánh sáng trong mắt. Lại thêm một người.”
- [Người chơi] “Lại thêm một? Vậy ta không phải người đầu tiên à? Thế thì tốt! Nghĩa là có người biết chuyện gì đang xảy ra! Ha ha... hả?”
- [Hiệp sĩ] (nhìn bộ giáp thủng, nhìn thanh kiếm người chơi đang ôm) “Ngươi nhớ được bao nhiêu?”
- Lựa chọn: (1) “Lời thề. Mùi trầm. Một cái áo choàng.” (2) “Chỉ có cái tên của sự đói.” (3) “Nhiều hơn các vị nghĩ. Hoặc ít hơn.”
- [Nữ tư tế] (cười khẽ rồi mím miệng lại) “Vậy thì ngươi còn hơn khối người. Đa số chỉ nhớ tên mình. Một số chỉ nhớ cách đau.”
- [Hiệp sĩ] “Ta là kẻ làm thuê. Nàng trả tiền để ta đưa nàng lên đây, vì nàng nghe nói đêm khuyết sẽ có ánh xanh trên mõm đá. Hóa ra nàng nghe đúng.”
- [Nữ tư tế] “Ta đến để xem ai tỉnh dậy. Không phải để làm gì họ.” (nhìn ra ngoài) “Có những nơi người như ngươi bị săn.”
- (Tiếng cào trong tường, quái lao ra từ vết nứt.)
- [Hiệp sĩ] “Hợp đồng của ta chỉ có nàng. (nhìn người chơi) Ngươi có kiếm. Dùng nó.”

*Hội thoại B: sau trận 1 (Z1a)*

- [Hiệp sĩ] “Cách ngươi cầm kiếm là cách của kẻ đã cầm nó hàng nghìn lần. Còn đầu óc ngươi thì không biết điều đó.”
- [Nữ tư tế] (đưa nước, bánh cứng, hai cuộn băng vải) “Ăn đi. Lúc này thân thể nhớ giúp ngươi nhiều hơn trí nhớ.”
- Người chơi nhận đồ: ITM_004, ITM_005, ITM_006.
- [Nữ tư tế] “Dưới chân đồi có một hội quán bỏ hoang. Ai cũng nói nó thuộc về một người như ngươi. Một bang hội. Ta đoán đó là nơi ngươi nên về.”
- [Người chơi] “Ta, chủ một bang hội? (nhai bánh) Nghe cũng... oai.”
- [Hiệp sĩ] “Gian thờ phía bắc có thứ phát sáng. Nó nằm đúng đường ra. Ta vẫn chưa được trả tiền cho đoạn đó, nhưng nàng vừa nói đi cùng. Đi.”
- (Hiệp sĩ gia nhập đội tạm thời.)

*Hội thoại C: mảnh giáp (Z1b, sau trận 2)*

- (Mảnh giáp trên bàn thờ nhấp nháy khi người chơi lại gần.)
- [Nữ tư tế] “Nó... nhận ra ngươi.”
- [Người chơi] “Nhận ra ta? Ta chưa từng... ta nghĩ vậy.”
- [Hiệp sĩ] “Đừng chạm vào thứ nhận ra ngươi khi ngươi chưa nhận ra nó.”
- Lựa chọn: (1) “Ta chạm.” (2) “Ta để lại.” Cả hai đều dẫn đến cùng một kết quả: nếu chọn (2), nữ tư tế nhặt mảnh giáp đưa người chơi và nói “Nó không phải thứ để lại.”
- Người chơi nhận ITM_007. Cửa sập phát sáng theo mảnh giáp và mở ra.
- [Nữ tư tế] (nhìn cửa) “Ta sẽ đi với các ngươi. Ta không chữa được trí nhớ. Nhưng vết thương thì được.”
- (Nữ tư tế gia nhập đội tạm thời.)

*Hội thoại D: chia tay (Z1c, sau trận 3)*

- [Hiệp sĩ] (không ngẩng đầu) “Chỉ có một điều. Đừng tin hoàn toàn bất cứ điều gì ngươi nhớ. Lúc này, trí nhớ là kẻ nói dối khéo nhất.”
- [Người chơi] (giơ ngón cái) “Ghi nhớ! ...Nếu ta còn nhớ.”
- [Nữ tư tế] “Nếu hội quán còn đứng, hãy thắp lửa. Người ta nhìn thấy lửa từ rất xa.”
- (Hai NPC ở lại tàn tích, trở thành NPC đứng cố định ở Z1a. Đội hình trở về 1 người.)

**5. Hướng dẫn chơi theo bước**

| Bước | Thời điểm | Dòng gợi ý (chuỗi hiển thị) | Hoàn thành khi |
|---|---|---|---|
| G1 | T01 | Dùng phím mũi tên hoặc WASD (chạm và kéo trên điện thoại) để di chuyển | Đi 5 ô |
| G2 | T02 | Nhấn E để xem hoặc nhặt vật | Nhặt thanh kiếm |
| G3 | T02 | Mở túi bằng I: bốn ô trang bị. Kéo kiếm vào ô vũ khí | Trang bị kiếm |
| G4 | T03 | Lại gần nước, nhấn E để soi | Hết cảnh soi nước |
| G5 | T04 | Giữ Shift để chạy | Chạy qua 10 ô |
| G6 | T05 | Chọn lời thoại bằng phím số | Qua hội thoại A |
| G7 | Trận 1, lượt 1 | Mỗi bên có 4 hạng. Hạng 1 gần kẻ địch nhất | Xem đội hình |
| G8 | Trận 1 | Chọn kỹ năng ở thanh dưới rồi chọn mục tiêu | Dùng Chém đứng |
| G9 | Trận 1, máu dưới 50% | Thế phòng thủ giảm sát thương nhận vào | Dùng Thế phòng thủ hoặc bỏ qua |
| G10 | T07 | Dùng băng vải từ túi để hồi máu ngoài trận | Dùng 1 băng vải |
| G11 | Trận 2 | Rễ bụi làm nhiễm bụi. Tẩy hoặc chịu đựng | Thấy trạng thái |
| G12 | Trận 2 | Chảy máu mất máu mỗi lượt. Băng vải xóa nó | Dùng băng vải trong trận |
| G13 | Trận 3 | Một số kỹ năng chỉ dùng ở một số hạng. Dùng ô di chuyển để đổi hạng | Đổi hạng 1 lần |
| G14 | Trận 3 | Che chắn nhận đòn thay đồng đội. Chữa lành hồi máu | Dùng 1 kỹ năng hỗ trợ |
| G15 | T12 | Bụi mặt trăng phát sáng có thể nhặt. Nhấn E | Nhặt 1 bụi |
| G16 | T13 | Thương nhân bán lọ bụi, có thể ghi sổ | Hoàn tất giao dịch |
| G17 | T15 | Nhấn E vào lò sưởi để nhóm lửa. Điểm neo là nơi bạn tỉnh lại | Nhóm lửa |
| G18 | T15 | Đặt tên bang hội (3–24 ký tự) và chọn huy hiệu | Bấm xác nhận |

Thanh dưới cùng khi chiến đấu theo XIII-D: chân dung, tên, năm ô kỹ năng (bốn chiêu, một ô di chuyển, một ô bỏ lượt). Trong tutorial không có nút bỏ chạy.

**6. Đội hình và kỹ năng**

*Chỉ số khởi điểm (gợi ý)*

| Nhân vật | Máu | Tốc | Hạng đứng | Kỹ năng (hạng dùng, hạng nhắm) |
|---|---|---|---|---|
| Người chơi | 30 | 5 | Hạng 2 | Chém đứng 4–6 (1–2, nhắm 1–2); Xung kích tiến 3–5 (2–4, nhắm 1–2, tiến lên 1 hạng); Thế phòng thủ (giảm 50% sát thương 1 lượt); Ra lệnh (+2 sát thương đồng đội 1 lượt) |
| Hiệp sĩ đánh thuê | 36 | 4 | Hạng 1 | Đâm xuyên 5–7 (1–2, nhắm 1–3); Đập khiên 3–4 và đẩy lùi 1 hạng; Che chắn (nhận đòn thay đồng đội 1 lượt); Tiếng gọi (+2 sát thương cả đội) |
| Nữ tư tế | 24 | 3 | Hạng 3 | Chữa lành +6 (nhắm đồng đội); Lời nguyện (một nửa khả năng +4 máu cả đội, một nửa không có gì); Xâu cần thánh 2–3; Tẩy bụi (xóa 1 mức nhiễm bụi) |

Tên kỹ năng lấy từ XIII-F. Thứ tự lượt theo chỉ số Tốc, người có Tốc cao đi trước (gợi ý).

*Quái (gợi ý, đều là quái trong câu 88)*

| Quái | Máu | Tốc | Kỹ năng | Hành vi | Lưu ý animation |
|---|---|---|---|---|---|
| Quái Mắt Triều | 14 | 4 | Cắn 3–5 (nhắm hạng 1–2); phiên bản trận 3 có 25% gây chảy máu | Đánh người máu thấp nhất | Mắt phát sáng #8FC7C4, bò sát đất |
| Rễ Bụi (nhỏ) | 18 | 1 | Quấn 2–3 và +1 nhiễm bụi; Hút bụi: tự hồi 3 máu nếu mục tiêu đang nhiễm | Không di chuyển, đứng đầu hàng | Thân rễ cắm vào xác, tinh thể nhỏ |
| Kẻ Lặp Lại | 12 | 3 | Chém lặp 4 | Lượt 1 chém thường, các lượt sau lặp đúng nhát đó; hiện biểu tượng nhát kế tiếp trên đầu | Bóng lính mờ, đường viền nhấp nháy; nếu bị Thế phòng thủ khi lặp thì đứng hình 1 lượt |

Mỗi quái cần bộ khung theo XIII-C (đứng, cắn hoặc đánh, trúng đòn, chết, tối thiểu 8–12 khung).

*Ba trận*

| Trận | Phe ta | Quái | Dạy gì | Thắng khi | Phần thưởng |
|---|---|---|---|---|---|
| 1 (Z1a) | Người chơi | 1 Quái Mắt Triều ở hạng 1 | Lượt, mục tiêu, thanh máu, kỹ năng | Hết quái | Răng Mắt Triều, 1 mảnh bụi |
| 2 (Z1b) | Người chơi, hiệp sĩ | 1 Rễ Bụi ở hạng 1 | Trạng thái, dùng vật phẩm trong trận | Hết quái | Hạt Rễ Bụi, 1 mảnh bụi |
| 3 (Z1c) | Người chơi, hiệp sĩ, nữ tư tế | 1 Kẻ Lặp Lại ở hạng 1, 1 Quái Mắt Triều ở hạng 2 | Đổi hạng, hỗ trợ, đọc dấu hiệu đòn | Hết quái | Mảnh bụi, huy hiệu dòng đền (cảnh) |

Trong trận 2, hiệp sĩ bị ngã ở lượt 4 theo kịch bản (trạng thái “ngã”, không phải chết) để người chơi học cách dùng băng vải. Hết trận anh tự đứng dậy (NPC không chết, câu 57).

**7. Danh sách vật phẩm**

| ID | Tên | Loại | Nơi có | Tác dụng | Mô tả trong game |
|---|---|---|---|---|---|
| ITM_001 | Thanh kiếm gỉ | Vũ khí | Z0 | Sát thương 4–6 | Vỏ mục, lưỡi vẫn sáng. |
| ITM_002 | Giáp thủng | Giáp | Z0 (đang mặc) | Giáp 2 | Còn đủ. Gần đủ. |
| ITM_003 | Lọ nhỏ rỗng | Tiện ích | Z0 (trong túi) | Chứa 1 mảnh bụi để nhóm lửa | Kích cỡ vừa tay. Có những thứ cơ thể nhớ lâu hơn trí óc. |
| ITM_004 | Bánh cứng | Dùng được | Z1a (nữ tư tế) | Hồi 4 máu ngoài trận | Cứng như đá. |
| ITM_005 | Nước đục | Dùng được | Z1a (nữ tư tế) | Hồi 3 máu | Có vị biển. |
| ITM_006 | Băng vải sạch (3) | Dùng được | Z1a (2), rương Z1b (1) | Hồi 6, xóa chảy máu | Vải trắng cuối cùng. |
| ITM_007 | Mảnh giáp nhớ | Vật cốt truyện | Z1b | Mở cửa sập; chữ mô tả đổi theo nồng độ Luna Dust (câu 19) | Mảnh giáp phát sáng, yếu gần Luna Dust, mạnh gần chiến trường cũ. |
| ITM_008 | Chuỗi hạt gãy | Vật lore | Z1a | Không có tác dụng | Hạt đá xanh, một hạt bị cắn mòn. |
| ITM_009 | Huy hiệu dòng đền | Vật cốt truyện | Z1c (xác lính) | Mở dòng nhật ký về lời thề | Dấu của một dòng đền. Ngươi biết dấu này. |
| ITM_010 | Trang giấy rách | Vật lore | Z1b | Hiện nội dung: ghi chép về ánh xanh trên mõm đá mỗi đêm khuyết | Mực nhòe, chữ viết vội. |
| ITM_011 | Răng Mắt Triều | Nguyên liệu | Rơi từ quái | Dùng chế tạo sau | Răng nhỏ, sáng ở rìa. |
| ITM_012 | Hạt Rễ Bụi | Nguyên liệu | Rơi từ quái | Dùng chế tạo sau | Còn ấm. |
| ITM_013 | Mảnh bụi mặt trăng | Tiền tệ, nguyên liệu | Rơi từ quái, rải ở Z2 (3 điểm) | Tiền theo độ tinh khiết (câu 96) | Phát sáng xanh nhạt. |
| ITM_014 | Lọ bụi đầy | Vật cốt truyện | Z3 (thương nhân ghi sổ) | Dùng nhóm lò sưởi hội quán | Ấm. Nhịp đập nhẹ. |
| ITM_015 | Giấy ghi nợ | Vật cốt truyện | Z3 | Nợ thương nhân 1 lọ bụi | Chữ viết nắn nót, ông ta ghi sổ từ lâu. |

Các ô trang bị (câu 12) mặc định: vũ khí, giáp, tiện ích 1, tiện ích 2.

**8. Thoát khỏi tàn tích, đường xuống đồi và thương nhân**

- Cửa sập ở Z1b chỉ mở khi người chơi mang ITM_007 lại gần dấu khắc trên cửa. Đây là cổng chặn nhẹ, không cần giải đố.
- Cổng ở Z1c mở sau khi thắng trận 3 và nghe hội thoại D.
- Z2 là cảnh dọc đường, không có chiến đấu: xe lật chìm trong bụi sáng, quái nhỏ ăn xác quái khác với cây mọc từ cả hai (câu 87), tảng đá khắc nửa lời cầu nguyện nửa bảng giá. Rải 3 mảnh bụi để người chơi nhặt.
- Z3: thương nhân bụi chào “Hiệp sĩ! Lọ rỗng à? Ta có bụi tươi mỗi sáng. Bang hội cần rất nhiều lọ.” Người chơi chọn ghi sổ. Nhận ITM_014 và ITM_015.
- Ngay lúc người chơi cầm lọ đầy, phát âm thanh thì thầm kèm dòng chữ nghiêng: *Ngươi còn nhớ ta không?* (câu 119). Nhân vật tự nút lọ lại. Thương nhân không nghe thấy.
- Z4: dân làng nhìn người chơi rồi nhìn đi chỗ khác, đứa trẻ chạy mất, bà lão nắm chuỗi hạt. Chỉ là cảnh, không có tương tác bắt buộc.

**9. Về hội và kết thúc phần mở đầu**

- Vào Z5: camera dừng ở bảng hiệu trống rồi chuyển vào trong. Cảnh nhật ký ngắn, đúng Phần XVII cảnh 6.
- Người chơi nhấn E vào lò sưởi, mở lọ (ITM_014) và rắc một nhúm bụi. Lò sưởi chuyển sang lửa xanh ngọc #8FC7C4, chiếu mảng sáng lên tường. Đây là điểm neo đầu tiên.
- Người chơi nhấn E vào bảng hiệu để đặt tên bang hội: 3–24 ký tự, cho phép chữ tiếng Việt có dấu, không trùng tên trên server, có lọc từ cấm. Cho sửa một lần trong 24 giờ (gợi ý).
- Chọn huy hiệu và màu từ bảng phe XIII-A. Bảng hiệu cập nhật ngay trên sprite.
- Câu chốt hiện trên màn hình đen: “Ta không biết mình là ai. Nhưng tấm bảng ngoài cửa đã có tên.”
- Mở nhiệm vụ đầu tiên (gợi ý): thu bụi đầu tiên ở bờ biển để trả nợ thương nhân. Đây là động cơ làm giàu của nhân vật (Phần XVI mục 4).
- Bản ghi nhật ký mở đầu và tên bang hội được lưu vào Biên niên sử của bang (câu 20, 75).

Kết thúc phần mở đầu khi cờ FLAG_GUILD_NAMED được bật.

**10. Chết, lỗi và lưu tiến độ**

- Ngã trong tutorial: tỉnh dậy ở đống lửa tàn Z1a, giữ đồ, máu đầy, trận hiện tại đặt lại.
- Lưu tại đầu mỗi khu và sau mỗi trận. Mất kết nối thì tiếp tục từ điểm lưu gần nhất.
- Sau khi hoàn thành, không chơi lại phần này. Nếu cần xem lại, dùng mục Nhật ký.

**11. Danh sách asset cho đoạn này**

| Nhóm | Asset | Ghi chú |
|---|---|---|
| Tile | Đá bờ biển, nước tối, đất đường mòn, tường tàn tích, nền đá lát, tường nhà nghèo | Bộ ô nền theo XIII-J mục 7 |
| Prop | Đống lửa tàn, bàn thờ đổ, rương gãy, cửa sập khắc dấu, xe lật, tảng đá khắc, vết nứt tường, bảng hiệu (2 trạng thái: trống và có tên), lò sưởi 3×2 (tro, lửa xanh), bàn thiếu chân, ghế đổ | Dùng chung với XIII-I |
| Nhân vật ngoài map | Nhân vật chính, hiệp sĩ đánh thuê, nữ tư tế, thương nhân bụi, bà lão, đứa trẻ | Theo XIII-B và XIII-H |
| Nhân vật chiến đấu | Nhân vật chính, hiệp sĩ, nữ tư tế (đủ bộ XIII-C, 30–40 khung chính do AI vẽ theo XIII-J mục 2) | Quái ba loại, mỗi loại 8–12 khung |
| Chân dung hội thoại | Nhân vật chính, hiệp sĩ, nữ tư tế, mỗi người 3 biểu cảm (bình thường, ngạc nhiên, nghi ngờ) | Gợi ý, chưa có trong tài liệu trước |
| Nền trận | Một nền tàn tích theo XIII-C (4 tông ánh sáng, dùng 1–2) | Theo XIII-J mục 7 |
| UI | Khung gợi ý hướng dẫn, form đặt tên bang hội, danh sách huy hiệu, ô túi đồ | Màu theo XIII-D (#34352F, #121212, #D2D2C6) |
| Hiệu ứng | Khói, bụi mặt trăng nhặt được, ánh mảnh giáp, lửa xanh lò sưởi, các hiệu ứng XIII-E | Màu #8FC7C4 cho Luna Dust |

**12. Cờ sự kiện và nghiệm thu**

| Cờ | Bật khi | Dùng để |
|---|---|---|
| FLAG_WOKE | Hết cảnh T01 | Mở di chuyển |
| FLAG_GEAR | Trang bị kiếm | Mở lối sang Z1 |
| FLAG_MET_PAIR | Hết hội thoại A | Kích trận 1 |
| FLAG_B1_DONE | Thắng trận 1 | Mở hội thoại B, lối sang Z1b |
| FLAG_B2_DONE | Thắng trận 2 | Mở hội thoại C |
| FLAG_SHARD | Nhận ITM_007 | Mở cửa sập sang Z1c |
| FLAG_B3_DONE | Thắng trận 3 | Mở hội thoại D, cổng ra Z1 |
| FLAG_MERCHANT | Ghi sổ ở Z3 | Cấp ITM_014 và ITM_015 |
| FLAG_FIRE_LIT | Nhóm lò sưởi | Mở điểm neo |
| FLAG_GUILD_NAMED | Xác nhận tên bang hội | Hoàn thành phần mở đầu |

Kiểm tra nghiệm thu:

- Người chơi mới hoàn thành đủ từ Z0 đến Z5 trong 12–15 phút, không cần hỏi ai.
- Mọi lựa chọn hội thoại đều đi đến cùng một diễn biến.
- Cả 3 trận đều thắng được chỉ bằng kỹ năng đã được dạy.
- Ngã ở bất kỳ trận nào đều tỉnh dậy ở Z1a không mất đồ.
- ITM_007 bắt buộc nhặt được trước khi cửa sập mở, và không thể bỏ sót.
- Lò sưởi chỉ nhóm được khi có ITM_014.
- Tên bang hội được lọc, không trùng, không rỗng.
- Không có sprite hoặc tile nào dùng màu ngoài bảng XIII-A và XIII-I.

**13. Điểm cần xác nhận từ người thiết kế**

- Quái 4 con: hiện chia 3 trận (1 + 1 + 2). Nếu muốn một trận 4 con duy nhất thì thay trận 3 bằng đội 3 đánh 4 con và dời phần dạy đổi hạng lên trận 2.
- Hệ thống chiến đấu thật (tỉ lệ trúng, thứ tự lượt, căng thẳng, nhiễm bụi) chưa chốt, nên mọi con số ở mục 6 chỉ là khởi điểm.
- Hiệp sĩ đánh thuê trả công bằng gì (nữ tư tế trả tiền, nhận được thêm gì khi đi cùng người chơi) mới ở mức ý tưởng.
- Quy định đặt tên bang hội (độ dài, lọc từ, sửa lại) và nhiệm vụ đầu tiên sau khi về hội là gợi ý.
- Hai NPC đầu tiên vẫn chưa có tên.
