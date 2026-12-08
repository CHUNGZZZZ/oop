# Arcane Survivors — v4.1 *Arcane Cataclysm & Grand Emporium*

Game sinh tồn đấu trường 2D (Arena Survival / Bullet Heaven kiểu *Vampire Survivors*) viết bằng **Java 17**, **Java Swing (`Graphics2D` active rendering)** và **Maven**, thiết kế theo kiến trúc hướng đối tượng (OOP) chuẩn mực, giao diện **Pixel Art thủ công** (không gradient bóng AI) và **0 thư viện runtime bên ngoài**.

## Yêu cầu môi trường
- **JDK 17+** (đã kiểm tra với Temurin 17.0.20.1)
- **Apache Maven 3.9+**

## Cách build, chạy test, đo FPS và chơi game

```bash
# 1. Chạy toàn bộ 24 bộ test JUnit 5 (61 test cases)
mvn test

# 2. Đóng gói file JAR có thể chạy trực tiếp
mvn -q package

# 3. Chạy game
java -jar target/arcane-survivors.jar

# 4. Đo benchmark hiệu năng render & mô phỏng (mục tiêu < 16.6 ms / > 60 FPS)
java -jar target/arcane-survivors.jar --bench

# 5. Chụp toàn bộ ảnh QA các màn hình (lưu vào production/qa/evidence/)
java -jar target/arcane-survivors.jar --capture-evidence production/qa/evidence
```

## Điều khiển trong game

### Chế độ 1 Người (Solo)
- **W / A / S / D** hoặc **Phím mũi tên**: Di chuyển 8 hướng (phép thuật tự động kích hoạt)
- **SPACE**: **Dash** lướt nhanh kèm bóng mờ (afterimage) & bất tử ngắn (`3s` cooldown)
- **Q**: **Class Ultimate** — tung chiêu cuối riêng của từng Class khi thanh **Fury** đạt `100%`

### Chế độ 2 Người cùng bàn phím (2P Local Co-op — bật bằng `[P]` ở Menu)
- **Người chơi 1 (P1)**: **W / A / S / D** di chuyển • **SPACE** Dash • **Q** Tuyệt chiêu
- **Người chơi 2 (P2)**: **Phím mũi tên** di chuyển • **SHIFT** Dash • **`/`** (hoặc **M**) Tuyệt chiêu
- **Cứu đồng đội**: Khi 1 người gục xuống, người còn lại đứng vào vòng tròn vàng `2.5s` để hồi sinh đồng đội ở mức `50% HP`!

### Phím tắt Menu & Hệ thống
- **1 / 2 / 3 / 4** hoặc **Click chuột**: Chọn 1 trong 4 Hero ở Menu, hoặc chọn thẻ nâng cấp / gộp vũ khí khi lên cấp (`LEVEL UP`)
- **R** (trong `LEVEL UP`): **Reroll** đổi mới 3 thẻ nâng cấp với giá `10` Gold trong trận
- **K** (ở Menu): Đổi **Skin nhân vật** đã mở khóa
- **P** (ở Menu): Chuyển **1P Solo / 2P Local Co-op**
- **D** (ở Menu): Đổi chế độ chơi (**Chuẩn** / **Ác Mộng** / **Vô Tận** / **Săn Boss**)
- **T** (ở Menu): Đổi bản đồ đấu trường đã mở khóa (`Thánh Đường Hắc Diện` / `Hầm Mộ Băng Giá` / `Phế Tích Tro Tàn`)
- **L** (ở Menu) hoặc trong Cài đặt: Chuyển đổi ngôn ngữ **Tiếng Việt / English** (tự lưu)
- **S** (ở Menu): Mở **Cửa Hàng Ma Pháp Mở Rộng 4 Tab** (27 vật phẩm: 9 Phúc lợi vĩnh viễn có Capstone, 6 Bình thuốc tiêu hao đầu trận, 6 Bùa Khởi Đầu, 2 Bản đồ, `Shadow Reaper` & 3 Skin độc quyền; đổi Tab bằng Click / `[Q]/[E]` / `[TAB]` / `[F1–F4]`)
- **B** (ở Menu): Mở **Sổ Tay Quái Vật (Bestiary)**
- **A** (ở Menu): Mở **Thành Tựu & Mở Khóa (Achievements)**
- **O** (ở Menu hoặc khi Pause): Mở **Cài Đặt (Settings)** — âm lượng SFX/BGM riêng, rung màn hình, hiện số sát thương, ngôn ngữ và **Reset Toàn Bộ Nhân Vật (xác nhận 2 bước khi vào từ Menu)**
- **C** (ở Menu): Tiếp tục ván chơi đã lưu dở (`Continue Run` — Memento Pattern)
- **V**: Bật / tắt nhanh âm thanh
- **ESC** hoặc **P** (trong trận): Tạm dừng (`PAUSED`) — có **`[O]` Cài đặt** và **`[K]` Lưu & Thoát**

## Tính năng mới v4.0 (*Arcane Cataclysm*) & Reset Tiến Độ
Mọi thông số gameplay nằm hoàn toàn trong [`src/main/resources/config/game.properties`](src/main/resources/config/game.properties), đọc qua `GameConfig`:

- **Chí Mạng (Crit), 3 Phản Ứng Nguyên Tố & Micro Hit-Stop (`Element`, `stat_crit`)**:
  - Mỗi Hero có tỉ lệ Chí Mạng nền (`Shadow Reaper 20%`, `Blade Dancer 14%`, `Storm Caller 10%`, `Arcanist 8%`), cộng dồn từ cấp hạng **Frenzy (`+0% → +12%`)**, Phúc lợi **Spell Mastery**, bản đồ **Ember Ruins** và thẻ nội tại mới **`stat_crit` (Nhãn Quan Sát Thủ / Assassin's Edge: `+10% Crit Chance`, `+25% Crit Damage`)**.
  - Kích hoạt **3 Phản Ứng Nguyên Tố** tự động khi đánh đòn mang nguyên tố (`FIRE`, `ICE`, `LIGHTNING`):
    - **MELT (`Lửa + Băng`)**: Nhân `2.0x` sát thương đòn đánh.
    - **SUPERCONDUCT (`Sét + Băng`)**: Phóng xung điện AoE làm choáng `0.6s` các mục tiêu xung quanh.
    - **OVERLOAD (`Sét + Cháy` hoặc `Lửa + Choáng`)**: Kích nổ Plasma AoE + hất tung mạnh (`210 px/s`).
  - Hiệu ứng khựng khung **Micro Hit-Stop (`~38ms`)** khi tung chiêu cuối hoặc kết liễu Tinh Anh / Boss.
- **3 Sự Kiện Động Trong Trận (`TreasureGoblin`, `BlackMarketMerchant`, `WeatherEvent`)**:
  - **Goblin Kho Báu (`TreasureGoblin`)**: Thoát chạy trong `15s`; hạ gục để rớt mưa Vàng, XP và `50%` cơ hội rơi **Lõi Dung Hợp** (tách biệt, không làm nhiễu thống kê Slime trong Sổ Tay).
  - **Thương Nhân Chợ Đen (`BlackMarketMerchant`, `MerchantState`, `MerchantDeal`)**: Xuất hiện mỗi `75s` (tồn tại `25s` tại Vòng Tím), mở giao diện 3 thẻ giao dịch (2 thẻ mua bằng Gold trong trận + 1 **Giao Kèo Máu** hiến `25% HP` đổi Lõi Dung Hợp / Chí Mạng / +2 Cấp).
  - **Thời Tiết Chiến Trường (`WeatherEvent`)**: Luân phiên **Giờ Hoàng Kim (`GOLDEN_OVERDRIVE`)** (`+50%` tốc đánh & `2x` Vàng nhưng quái `1.5x`) và **Mưa Thiên Thạch Máu (`BLOOD_METEOR_STORM`)** (thiên thạch gây sát thương cả quái lẫn người chơi, thưởng `+50% XP`).
- **Độ Khó Cao Hơn & AI Quái Thông Minh (`Enemy`, `SkullMage`, `CrimsonLich`, `BossGolem`)**:
  - Tăng mạnh HP/tốc độ/sát thương quái theo thời gian, mở khóa quái sớm hơn (`4.2 → 22.0 quái/giây`), **Hào Quang Chỉ Huy (`190px`)** của Tinh Anh giúp lính xung quanh `+28%` tốc độ & `-25%` sát thương nhận.
  - `SkullMage` bắn **đón đầu hướng di chuyển (`Predictive Lead-Aim`)**, `CrimsonLich` phóng **xoáy 8 cầu ma pháp**, `BossGolem` Phase 2–3 giáng **Seismic Slam** để lại vũng dung nham gây hại.
- **Cửa Hàng Mở Rộng 4 Tab — Grand Arcane Emporium (v4.1 — 27 vật phẩm)**:
  - **Tab 1 — 9 Phúc Lợi Vĩnh Viễn có Capstone (`MetaStat`)**: 6 chỉ số gốc (`Vitality`, `Haste`, `Mastery`, `Greed`, `Revival`, `Armor`) + 3 Phúc lợi mới: **Trí Tuệ Cổ Đại (`WISDOM`)** (`+10% XP`/bậc, Capstone khởi đầu ở Cấp 2 chọn thẻ ngay), **Tinh Nhãn Chí Mạng (`PRECISION`)** (`+4% Crit & +10% ST Crit`/bậc, Capstone Crit giảm `0.25s` hồi Lướt & `+3 Nộ`), **Lò Rèn Cổ Ngữ (`ARSENAL`)** (`+10%` ST Phản Ứng + Đổi Thẻ miễn phí ở bậc 3/5, Capstone `+25%` ST Phản Ứng & Rương đầu trận).
  - **Tab 2 — 6 Bình Thuốc & Bùa Tiêu Hao Đầu Trận (`RunConsumable`)**: Tích trữ nhiều bình trong kho và **Bật/Tắt mang vào trận** ngay trong Shop (tự tiêu hao `1` bình khi bắt đầu ván mới): *Thuốc Cuồng Nộ* (`100%` Fury đầu trận), *Lõi Dung Hợp Đúc Sẵn* (`+1 FusionCore`), *Bùa Khiên Aegis* (chặn hoàn toàn 3 đòn đầu), *Bình Đan Kinh Nghiệm* (`1.5x XP` trong `90s`), *Mồi Nhử Goblin* (gọi Goblin giây `15s` + `+50%` Vàng Goblin), *Vé Vào Chợ Đen* (gọi Chợ Đen giây `20s` + giảm `30%` giá Vàng).
  - **Tab 3 — 6 Bùa Khởi Đầu Vĩnh Viễn (`StarterCharm`)**: Mua 1 lần, chọn gắn `1` Bùa định hình lối chơi: *Nanh Huyết Ma* (`+3 HP` mỗi 15 hạ gục), *Lõi Tích Điện* (`+25%` Nộ & Lướt giật sét), *Ấn Pháo Thủy Tinh* (`+35%` ST & `+10%` Crit, `-25%` Max HP), *Ấn Trái Tim Băng* (`+40%` ST Phản Ứng & đóng băng quái đánh trúng `1.2s`), *Xúc Xắc Hoàng Kim* (`+2` Đổi Thẻ miễn phí & `+30%` Vàng Rương/Goblin), *Khiên Thành Khổng Lồ* (`+50 HP`, `+3 Giáp`, tự tạo `+1` Khiên Aegis mỗi `45s`).
  - **Tab 4 — Bản Đồ, Hero & 3 Skin Độc Quyền Cửa Hàng**: 2 Bản đồ có nội tại riêng (`Hầm Mộ Băng Giá` `350G`, `Phế Tích Tro Tàn` `600G`), Hero `Shadow Reaper` (`900G`) và 3 Skin độc quyền mua bằng Vàng (`Quân Vương Hư Không`, `Kỵ Sĩ Mặt Trời`, `Hiền Triết Ngọc Lục`).
- **Reset Toàn Bộ Nhân Vật (`SettingsState`, `Game.resetAllProgress`)**:
  - Trong **Cài đặt** (khi mở từ Menu chính), nút **`RESET ALL PROGRESS (START FRESH)`** có xác nhận 2 bước để xóa sạch Vàng, Cửa hàng, Hero/Bản đồ/Skin đã mở, Thành tựu, Bestiary, Kỷ lục và ván chơi lưu dở (vẫn giữ nguyên ngôn ngữ `EN/VI` đang chọn).

## Tính năng cốt lõi kế thừa (v3.0 *Eclipse Reforged*)

- **Gộp Binh Khí Huyền Thoại (Weapon Fusion — `FusionRecipe`, `WeaponFusion`, `FusionCore`)**:
  - Hạ gục Trung Boss (`Crimson Lich`), Boss (`Boss Golem`) hoặc Quái Tinh Anh (`35%` tỉ lệ) để nhặt **Lõi Dung Hợp (`FusionCore`)**.
  - Khi sở hữu **2 vũ khí đã tiến hóa đúng cặp + 1 Lõi Dung Hợp**, thẻ **GỘP THẦN KHÍ (`LEGENDARY FUSION!`)** xuất hiện ưu tiên khi lên cấp (hoặc tự gộp khi mở Rương), thay thế 2 vũ khí bằng **1 Thần Khí Huyền Thoại** và **giải phóng 1 ô vũ khí trống**:
    1. **Void Ray** + **Thunderstorm** + 1 Lõi → **Astral Oblivion (Tinh Tú Diệt Vong)**: 5 tia hư không xuyên thấu + bão sét 12 mục tiêu.
    2. **Tempest Ring** + **Absolute Zero** + 1 Lõi → **Glacial Maelstrom (Bão Tố Hàn Băng)**: 8 lưỡi kiếm băng xoay quanh + xung đóng băng kích nổ *Ice Shatter*.
    3. **Blood Moon Glaive** + **Cataclysm** + 1 Lõi → **Solar Eclipse (Nhật Thực Thiêu Đốt)**: 4 đại đao nhật thực quay đầu + thiên thạch đôi dung nham.
- **Giao diện Pixel Art thủ công đồng bộ (`PixelUi`)**:
  - Thiết kế lại toàn bộ 10 màn hình (Menu, Shop, Settings, Bestiary, Achievements, HUD, Level Up, Pause, Victory, Game Over) bằng khung đá 9-slice vuông vắn có đinh tán góc, nút nổi 3D, thanh đo chia vạch sắc nét và font monospace pixel hỗ trợ Tiếng Việt có dấu đầy đủ — loại bỏ hoàn toàn gradient bóng và đèn neon kiểu AI.
- **4 Chế độ chơi (`DifficultyMode`) + 2P Local Co-op**:
  - **Standard (Chuẩn)**: Sinh tồn `05:00` + hạ Boss Golem 3 Phase.
  - **Nightmare (Ác Mộng)**: Quái `1.5x HP`, `1.25x Speed`, `1.35x Damage`, `+25%` tốc độ sinh quái (`+50% Gold`).
  - **Endless Surge (Vô Tận)**: Không giới hạn thời gian — quái và Boss leo thang vô hạn (`+35% Gold`).
  - **Boss Rush (Săn Boss)**: 5 đợt Boss liên hoàn (Lich → Golem → Đôi Lich + Tinh Anh → Golem + Lich → Siêu Golem + 2 Hộ vệ Affix) với phần thưởng nghỉ giữa đợt gồm `FusionCore`, Rương báu, hồi `35% HP` và `+2 Cấp` (`+80% Gold`).
  - **2P Local Co-op**: Chơi 2 người cùng bàn phím với camera theo trung điểm, ràng buộc màn hình thông minh, tự nâng cấp trang bị cho P2 và cơ chế hồi sinh đồng đội `2.5s`.
- **Quái leo thang theo thời gian & 5 Thuộc Tính Tinh Anh (`EliteAffix`)**:
  - Quái tăng dần cả **Máu (bậc hai)**, **Tốc độ** (`+4%/phút`, trần `+35%`) và **Sát thương** (`+10%/phút`).
  - Mỗi Quái Tinh Anh mang 1 trong 5 thuộc tính chiến thuật: **SWIFT** (+40% tốc), **VAMPIRIC** (hút máu khi đánh trúng), **EXPLOSIVE** (nổ AoE khi chết), **FROSTBOUND** (kháng làm chậm + bắn 4 mảnh băng khi chết), **TELEPORTER** (dịch chuyển áp sát mỗi `4.5s`).
- **Cửa Hàng Mở Rộng, Phượng Hoàng Tái Sinh, 4 Hero & 5 Skin (`MetaProgression`, `HeroSkin`, `Achievement`)**:
  - 6 Phúc lợi vĩnh viễn: `Arcane Vitality`, `Windstride`, `Spell Mastery`, `Scholar's Greed`, **Phoenix Revival** (hồi sinh ở `60% HP` + `2.5s` bất tử + nổ đẩy lùi quái) và **Rune Armor** (giảm sát thương cố định mỗi đòn).
  - **4 Hero**: `Arcanist`, `Blade Dancer`, `Storm Caller` và Hero thứ 4 mở khóa **Shadow Reaper (Tử Thần Bóng Tối)** (khởi đầu với `Runic Chakram`, chiêu cuối *Eclipse Slash* chém 340px + hồi `15% HP`, mở bằng thắng Ác Mộng hoặc mua `300G` trong Shop).
  - **8 Thành tựu** thưởng Vàng, 4 **Hero Skin** đổi bảng màu sắc nét (`Shadow Robe`, `Crimson Eclipse`, `Frostborn`, `Golden Archmage`) và `Shadow Reaper`, có thông báo toast trực tiếp trong trận.
- **Sổ Tay Quái Vật (Bestiary), Thống Kê Sát Thương (`RunStats`) & Cài Đặt (`GameSettings`)**:
  - Sổ tay lưu số lượng tiêu diệt trọn đời của cả 8 chủng loại quái/Boss kèm sprite động, chỉ số và bóng mờ `???` khi chưa gặp.
  - Màn hình Victory / Game Over hiển thị **Biểu đồ thanh sát thương theo từng vũ khí** (kèm icon, tổng sát thương và `%` đóng góp).
  - Màn hình Cài đặt (`[O]` ở Menu hoặc khi Pause) lưu cấu hình SFX/BGM độc lập, Rung màn hình, Hiện số sát thương và Ngôn ngữ.
- **Bộ Asset Pixel Art & Âm thanh hoàn chỉnh (Phần 1 → 6)**:
  - Đầy đủ spritesheet nhân vật, 8 quái/Boss, 12 hiệu ứng phép thuật, gạch nền/cột đá 3 bản đồ, Tế Đàn, vật phẩm, 15 icon UI và 15 file âm thanh PCM 16-bit WAV (`13 SFX` + `2 BGM` loop).
  - **Hiệu năng > 60 FPS**: `--bench` đạt **`11.01 ms / frame` (`90.8 FPS`)** với 220 quái hỗn hợp + 400 hạt + dung nham + hazard + chakram + hào quang & hiệu ứng v4.1.

## Kiến trúc OOP
Xem sơ đồ lớp chi tiết và bảng ánh xạ nguyên lý OOP / Design Patterns tại [`docs/uml-class-diagram.md`](docs/uml-class-diagram.md).

## Kiểm thử (`src/test/java/com/arcane/`) — 24 bộ test JUnit 5 (61 test cases)
- `ExperienceSystemTest`: công thức `5 + 4n`, cộng dồn XP thừa qua nhiều cấp.
- `UpgradePoolTest`: rút 3 thẻ không trùng, loại bỏ vũ khí đạt cấp tối đa & giới hạn 4 ô vũ khí, tất định theo seed.
- `CollisionTest`: va chạm hình tròn (`CollisionMath`) và truy vấn `SpatialGrid` qua biên ô.
- `EnemyDamageTest`: trừ máu theo cấu hình, clamp HP về 0, sự kiện chết chỉ bắn 1 lần.
- `WaveSpawnerTest`: đường cong `spawnRate`, tăng máu bậc hai `hpMultiplier`, mở khóa 6 loại quái, Crimson Lich `90s` và Boss `180s`.
- `RunSimulationTest`: mô phỏng trọn vẹn 1 lượt thua (`GameOverState`) và 1 lượt thắng (`VictoryState`).
- `StatusEffectTest`: đốt máu Burn, làm chậm Slow, làm choáng Stun (Boss kháng choáng toàn phần), làm mới hiệu ứng trùng.
- `WeaponEvolutionTest`: chỉ hiện thẻ tiến hóa khi đạt Lv.5 + đủ Passive tương ứng.
- `DashAndObstacleTest`: lướt Dash (tốc độ, i-frames, cooldown) và cột đá đẩy thực thể + chặn đạn quái.
- `MetaProgressionTest`: mua nâng cấp, mở khóa map, kiểm tra giới hạn cấp & lưu/đọc file.
- `SaveRestoreTest`: lưu và khôi phục snapshot Memento (`RunSnapshot` / `SaveManager`) gồm cả `DifficultyMode`.
- `FrenzyAndUltimateTest`: leo hạng Frenzy `D → S`, rớt streak khi dính đòn, decay theo thời gian và chiêu cuối `[Q]`.
- `NewWeaponsTest`: boomerang `RunicChakram` 2 chiều, vũng dung nham `InfernoMeteor` + cháy, `FrostNova` đóng băng & `Absolute Zero` nổ mảnh băng.
- `V2EnemiesAndBossTest`: laser húc `ShadowCharger`, nổ dây chuyền `VolatileWisp`, khiên định hướng `IronSentinel`, xoáy 6 cầu `CrimsonLich` và 3 Phase `BossGolem`.
- `DifficultyAndAltarTest`: hệ số `NIGHTMARE`, bất tử thời gian của `ENDLESS`, nghi lễ `CursedAltar` và `[R]` Reroll trong `LevelUpState`.
- `LocalizationAndAssetsTest`: tải đầy đủ bộ asset Phần 1–6 (Hero, Enemy/Boss, FX, Bản đồ/Vật phẩm, 15 UI Icon, 15 file WAV âm thanh), chuyển ngữ `EN ↔ VI` UTF-8 và lưu tùy chọn qua phím `[L]`.
- `FusionAndLegendaryTest`: nhặt `FusionCore`, điều kiện gộp 2 vũ khí tiến hóa + ưu tiên thẻ `WeaponFusion`, giải phóng 1 ô vũ khí và chiến đấu của cả 3 Thần Khí (`AstralOblivion`, `GlacialMaelstrom`, `SolarEclipse`).
- `CoopAndBossRushTest`: 2P Local Co-op hồi sinh đồng đội sau `2.5s`, chỉ thua khi cả 2 gục; 5 đợt `BOSS_RUSH` kèm thưởng nghỉ `FusionCore` và thắng ở Đợt 5.
- `EliteAffixAndReviveTest`: tốc độ/sát thương quái tăng theo thời gian (có trần tốc độ), 5 `EliteAffix` (`SWIFT`, `VAMPIRIC`, `EXPLOSIVE`, `FROSTBOUND`, `TELEPORTER`), `Rune Armor` giảm sát thương và `Phoenix Revival` hồi sinh 60% HP + nổ đẩy lùi.
- `SettingsBestiaryAchievementsTest`: lưu/đọc `GameSettings` (SFX/BGM/Shake/DamageNumbers), sắp xếp biểu đồ `RunStats`, lưu số hạ quái `Bestiary`, mở khóa `Achievement` + `HeroSkin` + `SHADOW_REAPER` và chiêu cuối *Eclipse Slash*.
- `CataclysmCombatAndShopTest`: cơ chế Chí Mạng + thẻ `stat_crit`, 3 Phản Ứng Nguyên Tố (`MELT`, `SUPERCONDUCT`, `OVERLOAD`), Hào quang Chỉ Huy Tinh Anh (`+28%` tốc độ, `-25%` sát thương nhận) và giá nâng cấp + Capstone bậc tối đa của Cửa Hàng v4.0.
- `EventsAndResetTest`: sự kiện `TreasureGoblin` rơi Vàng không làm bẩn Bestiary & thoát chạy hết giờ, `BlackMarketMerchant` (giao dịch Gold + Giao Kèo Máu `25% HP`), `WeatherEvent` luân phiên và `Game.resetAllProgress()` xóa sạch tiến độ nhưng giữ ngôn ngữ.
- `ShopEmporiumTest`: 3 Phúc lợi mới (`WISDOM`, `PRECISION`, `ARSENAL`) cùng Capstone khởi đầu Lv.2 / Đổi Thẻ miễn phí / Rương đầu trận, tích kho + bật/tắt + tiêu hao 6 `RunConsumable`, 6 `StarterCharm` (Khiên Aegis, Glass Cannon, Frostheart Seal...), 3 Skin độc quyền Shop và xóa sạch khi `resetAll()`.
- `StabilityCrashTest`: kiểm chứng chống crash HUD Cuồng Nộ Phượng Hoàng (EN/VI), Chiêu cuối Storm Caller + Ice Shatter + VolatileWisp + Frostheart Seal (không tràn chỉ số buffer lồng nhau) và mô phỏng 600 frame hỗn chiến 2P + 3 Thần Khí + 2 Boss + Thời tiết.
