# Required Character Assets Specification — Arcane Survivors (HD Pixel Art)

Tài liệu đặc tả danh sách file ảnh nhân vật cần thiết cho **Arcane Survivors (v4.1+)** với **độ phân giải tăng cường gấp 4 lần điểm ảnh** so với bộ cũ (`48×48` → **`96×96 px/frame`**; tùy chọn siêu nét **`128×128 px/frame`**).

---

## 1. Quy chuẩn kỹ thuật chung (Technical Standards)

| Thuộc tính | Bản cũ (v1–v4.1) | **Chuẩn mới — HD Pixel Art (Khuyên dùng)** | Tùy chọn Ultra-HD |
|---|---|---|---|
| **Kích thước 1 Frame** | `48 × 48 px` (`2,304 px`) | **`96 × 96 px` (`9,216 px` — gấp 4× điểm ảnh)** | `128 × 128 px` (`16,384 px` — gấp 7.1×) |
| **Spritesheet (8 frame ngang)** | `384 × 48 px` | **`768 × 96 px`** (`8 × 96` ngang, `1` hàng) | `1024 × 128 px` (`8 × 128` ngang) |
| **Ảnh chân dung tĩnh (Portrait)** | `48 × 48 px` | **`96 × 96 px`** (hoặc `128 × 128 px` cho thẻ Menu/Shop) | `128 × 128 px` |
| **Định dạng file** | PNG-32 RGBA | **PNG-32 RGBA (nền trong suốt 100%, không chống răng cưa viền ngoài)** | PNG-32 RGBA |
| **Góc nhìn (Perspective)** | Top-down 3/4 | **Top-down 3/4 RPG (giống Vampire Survivors / Enter the Gungeon)** | Top-down 3/4 RPG |
| **Hướng mặt mặc định** | Quay sang **PHẢI (`Right`)** | Quay sang **PHẢI (`Right`)** — engine tự lật ngang khi đi trái | Quay sang **PHẢI (`Right`)** |
| **Viền (Outline)** | Ink tối `#14101d` (`1px`) | **Viền đậm tối `#14101d` (`1–2px`)** — giữ nguyên để hệ thống tint Skin bảo toàn nét viền (`r+g+b < 75`) | `#14101d` (`2px`) |
| **Vùng vẽ an toàn (Padding)** | Cách mép `4px` | **Cách mép `6–8px`**, bàn chân chạm trục `y = 84–88px` (căn giữa ngang `x = 48px`) | Chân tại `y = 114–118px` |
| **Bóng chân (Shadow)** | Không vẽ vào sprite | **KHÔNG vẽ bóng dưới chân** (engine tự vẽ bóng oval động phía dưới) | KHÔNG vẽ bóng |

### Bố cục 8 Frame ngang trên mọi `*_sheet.png`
Tất cả spritesheet nhân vật phải có **đúng 8 ô bằng nhau nằm trên 1 hàng ngang** (không chừa khoảng trống/grid line giữa các ô):

| Chỉ số Frame | Tọa độ X (chuẩn `96×96`) | Nhóm hoạt ảnh | Nhịp trong game | Mô tả tư thế |
|---|---|---|---|---|
| **Frame 0** | `x = 0..95` | Idle 1 | `220 ms/frame` | Đứng nghỉ trung tính, vũ khí giữ chắc |
| **Frame 1** | `x = 96..191` | Idle 2 | `220 ms/frame` | Nhún thở nhẹ xuống `1–2px`, áo choàng/khăn phất nhẹ |
| **Frame 2** | `x = 192..287` | Idle 3 | `220 ms/frame` | Hơi nâng ngực/vũ khí phát sáng ma pháp nhẹ |
| **Frame 3** | `x = 288..383` | Idle 4 | `220 ms/frame` | Trở về tư thế nghỉ êm ái để nối vòng về Frame 0 |
| **Frame 4** | `x = 384..479` | Walk 1 | `120 ms/frame` | Chân phải bước tới, thân nghiêng nhẹ về trước `5–8°` |
| **Frame 5** | `x = 480..575` | Walk 2 | `120 ms/frame` | Tư thế qua giữa (passing), người hơi nhô cao `2px` |
| **Frame 6** | `x = 576..671` | Walk 3 | `120 ms/frame` | Chân trái bước tới, áo choàng bay ngược về sau |
| **Frame 7** | `x = 672..767` | Walk 4 | `120 ms/frame` | Tư thế qua giữa ngược lại, chuẩn bị nối về Frame 4 |

---

## 2. Danh sách Asset BẮT BUỘC — 4 Anh Hùng chính (`src/main/resources/assets/`)

> Lưu ý: Hiện tại `SHADOW_REAPER` đang dùng lại sprite của `BLADE_DANCER` và nhuộm màu đỏ trong code. Khi có bộ file riêng `player_shadow_reaper.png` + `player_shadow_reaper_sheet.png`, chỉ cần đưa vào thư mục `assets/` để nâng cấp diện mạo độc lập hoàn toàn.

| # | Nhân vật | Tên file bắt buộc | Loại | Kích thước mới (`HD`) | Bảng màu chuẩn (Hex) | Vũ khí & Điểm nhấn thiết kế |
|---|---|---|---|---|---|---|
| 1 | **Pháp Sư Huyền Bí** (`Arcanist`) | `player_arcanist.png` | Portrait | `96 × 96` | Áo trên `#7b4dff` • Áo dưới `#2b1675` • Phát sáng `#4ee8ff` | Mũ phù thủy chóp nhọn viền vàng, áo choàng tím huyền bí có cổ ngữ, cầm **Quyền trượng tinh thể xanh Cyan** (Magic Bolt / Arcane Supernova). |
| 2 | **Pháp Sư Huyền Bí** (`Arcanist`) | `player_arcanist_sheet.png` | 8-Frame Sheet | `768 × 96` | Như trên | Mũ & tà áo phất rõ khi chạy; đầu trượng nhấp nháy ánh lam ở Idle 3. |
| 3 | **Vũ Công Kiếm** (`Blade Dancer`) | `player_blade_dancer.png` | Portrait | `96 × 96` | Áo trên `#1ec8b5` • Áo dưới `#0b4c57` • Phát sáng `#52e58c` | Kiếm sĩ nhẹ giáp ngọc lam, khăn choàng bay dài, mặt nạ/tóc gọn cơ động, cầm **Song kiếm ma thuật phát sáng lục bảo** (Orbit Blades / Phantom Tempest). |
| 4 | **Vũ Công Kiếm** (`Blade Dancer`) | `player_blade_dancer_sheet.png` | 8-Frame Sheet | `768 × 96` | Như trên | Dáng đứng tấn thấp linh hoạt; khăn choàng tung bay rõ rệt trong 4 frame Walk. |
| 5 | **Triệu Hồi Bão Tố** (`Storm Caller`) | `player_storm_caller.png` | Portrait | `96 × 96` | Áo trên `#ff9f3b` • Áo dưới `#6b2814` • Phát sáng `#f5c84c` | Pháp sư bão tố tóc trắng dựng tích điện, vai giáp đồng cổ, áo choàng cam-đỏ hoàng hôn, cầm **Trượng Lôi Điện đầu hình tia sét vàng** (Chain Lightning / Judgment Skyfall). |
| 6 | **Triệu Hồi Bão Tố** (`Storm Caller`) | `player_storm_caller_sheet.png` | 8-Frame Sheet | `768 × 96` | Như trên | Tia sét nhỏ lóe quanh đầu trượng/vai ở Idle 2–3; dáng chạy oai vệ. |
| 7 | **Tử Thần Bóng Tối** (`Shadow Reaper`) — *MỚI TÁCH RIÊNG* | `player_shadow_reaper.png` | Portrait | `96 × 96` | Áo trên `#c93b4b` • Áo dưới `#281024` • Phát sáng `#f08c3a` | Sát thủ mũ trùm kín mặt với đôi mắt đỏ rực, áo choàng rách viền huyết nguyệt, cầm **Luân Xa Cổ Ngữ / Lưỡi Liềm Nhật Thực** (Runic Chakram / Eclipse Slash). |
| 8 | **Tử Thần Bóng Tối** (`Shadow Reaper`) — *MỚI TÁCH RIÊNG* | `player_shadow_reaper_sheet.png` | 8-Frame Sheet | `768 × 96` | Như trên | Dáng sát thủ hơi khom tốc độ cao; vạt áo choàng xé rách bay mạnh khi lướt/chạy. |

---

## 3. Asset Mở Rộng Khuyên Dùng — NPC & Nhân Vật Sự Kiện v4.0/v4.1

Hiện tại 2 nhân vật sự kiện v4.0 dưới đây đang được vẽ tạm bằng hình khối code Java2D. Bổ sung sprite pixel-art HD sẽ giúp đồng bộ chất lượng hình ảnh toàn game:

| # | Nhân vật | Tên file đề xuất | Loại | Kích thước (`HD`) | Mô tả thiết kế |
|---|---|---|---|---|---|
| 9 | **Goblin Kho Báu** (`TreasureGoblin`) | `npc_treasure_goblin.png` | Static / Icon | `96 × 96` | Goblin tinh quái đội mũ da, vác bao tải vàng khổng lồ trên lưng đầy đồng xu vàng `#f5c84c` và ngọc tím lấp lánh. |
| 10 | **Goblin Kho Báu** (`TreasureGoblin`) | `npc_treasure_goblin_sheet.png` | 4-Frame Walk | `384 × 96` | 4 frame chạy hớt hải quay mặt phải, bao vàng nảy theo từng bước chân. |
| 11 | **Thương Nhân Chợ Đen** (`BlackMarketMerchant`) | `npc_black_market.png` | Static / Icon | `96 × 96` | Thương nhân bí ẩn khoác áo choàng tím sẫm `#47266b` trùm kín đầu, mắt sáng xanh băng `#58d4f0`, thắt lưng vàng, tay cầm đèn lồng tím & túi cổ vật. |
| 12 | **Thương Nhân Chợ Đen** (`BlackMarketMerchant`) | `npc_black_market_sheet.png` | 4-Frame Idle | `384 × 96` | 4 frame đứng vẫy nhẹ đèn lồng huyền bí và áo choàng đung đưa. |

---

## 4. Bảng màu Skin tham chiếu (Dùng chung cho toàn bộ 4 Hero)

Mặc định game áp dụng nhuộm màu tự động lên sprite gốc thông qua `HeroSkin` (giữ nguyên nét viền tối `#14101d`), **không bắt buộc** phải vẽ riêng 8 bộ sheet cho từng Skin. Tuy nhiên, nếu bạn muốn vẽ riêng phiên bản trang phục đặc biệt cho **3 Skin Độc Quyền Cửa Hàng**, đặt theo quy ước tên `player_<class>_<skin>_sheet.png`:

| Skin ID | Tên hiển thị | Nguồn mở khóa | Màu chủ đạo (Hex) | Phong cách |
|---|---|---|---|---|
| `shadow_robe` | Áo Choàng Bóng Tối | Thành tựu | `#4b3575` (Tím đêm) | Ma thuật bóng tối |
| `crimson_eclipse` | Nhật Thực Huyết Đỏ | Thành tựu | `#c93048` (Đỏ thẫm) | Huyết nguyệt |
| `frostborn` | Hàn Băng Tộc | Thành tựu | `#58d4f0` (Xanh băng) | Băng tinh thể |
| `golden_archmage` | Đại Pháp Sư Hoàng Kim | Thành tựu | `#f0c248` (Vàng ròng) | Hoàng gia |
| `void_monarch` | **Quân Vương Hư Không** | Cửa Hàng (`380G`) | `#321c78` + viền tím sáng | Vòng vương miện hư không |
| `solar_knight` | **Kỵ Sĩ Mặt Trời** | Cửa Hàng (`460G`) | `#f27d1e` + ánh kim cam | Giáp thái dương rực cháy |
| `emerald_sage` | **Hiền Triết Ngọc Lục** | Cửa Hàng (`420G`) | `#1fb36b` + phát sáng lục | Áo choàng cổ thụ tinh linh |

---

## 5. Prompt mẫu sẵn dùng (Cho Aseprite / Pixel Art Generator)

Bạn có thể copy nhanh các prompt dưới đây để tạo sprite mới ở chuẩn **`96×96 px/frame`** (`768×96` 8-frame strip):

- **Arcanist (`player_arcanist_sheet.png`)**:
  > `Crisp high-detail 96x96 pixel art character spritesheet, 8 frames in a single horizontal row (768x96), transparent background, no grid lines, no drop shadow. Top-down 3/4 RPG dark fantasy wizard (Arcanist) facing right, pointed purple arcane hat with gold trim, deep violet robe (#7b4dff, #2b1675), glowing cyan crystal staff (#4ee8ff), crisp dark ink outline (#14101d). Frames 1-4 breathing idle animation, frames 5-8 smooth running cycle.`
- **Blade Dancer (`player_blade_dancer_sheet.png`)**:
  > `Crisp high-detail 96x96 pixel art character spritesheet, 8 frames in a single horizontal row (768x96), transparent background, no grid lines, no drop shadow. Top-down 3/4 RPG agile teal duelist (Blade Dancer) facing right, flowing scarf, teal & dark cyan light armor (#1ec8b5, #0b4c57), glowing emerald twin blades (#52e58c), crisp dark ink outline (#14101d). Frames 1-4 combat idle stance, frames 5-8 fast running cycle with billowing scarf.`
- **Storm Caller (`player_storm_caller_sheet.png`)**:
  > `Crisp high-detail 96x96 pixel art character spritesheet, 8 frames in a single horizontal row (768x96), transparent background, no grid lines, no drop shadow. Top-down 3/4 RPG tempest mage (Storm Caller) facing right, spiky silver hair crackling with sparks, burnt orange & crimson storm cloak (#ff9f3b, #6b2814), golden lightning bolt staff (#f5c84c), crisp dark ink outline (#14101d). Frames 1-4 idle with subtle lightning glint, frames 5-8 running cycle.`
- **Shadow Reaper (`player_shadow_reaper_sheet.png`)**:
  > `Crisp high-detail 96x96 pixel art character spritesheet, 8 frames in a single horizontal row (768x96), transparent background, no grid lines, no drop shadow. Top-down 3/4 RPG eclipse assassin (Shadow Reaper) facing right, dark tattered hood with glowing crimson eyes, crimson & obsidian cloak (#c93b4b, #281024), holding a glowing amber-crimson runic chakram blade (#f08c3a), crisp dark ink outline (#14101d). Frames 1-4 crouched stealth idle, frames 5-8 swift assassin run cycle.`

---

## 6. Ghi chú tích hợp vào Engine Java khi nhận file mới

Hiện tại `CharacterSpriteBank.java` đang dùng hằng số `FRAME_SIZE = 48` (cắt mỗi ô `48×48`). Khi bạn đưa bộ file mới `96×96` (hoặc `128×128`) vào `src/main/resources/assets/`:
1. Cập nhật `CharacterSpriteBank.java` đọc động kích thước khung hình theo `frameSize = rawSheet.getHeight()` (tự tương thích mọi độ phân giải `48×48`, `96×96`, `128×128` mà không cần sửa tay khi nâng cấp độ nét!).
2. Trỏ `CharacterClass.SHADOW_REAPER` sang file riêng `player_shadow_reaper` thay vì dùng chung `player_blade_dancer` (có fallback về `player_blade_dancer` nếu chưa có file).
3. Giữ nguyên `drawSize` trong đấu trường (`52–56px`) và tăng độ sắc nét chân dung trên thẻ Menu/Shop (`76×76` / `68×68`) bằng nội suy sắc nét.
