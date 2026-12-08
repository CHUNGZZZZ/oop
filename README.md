# Arcane Survivors — v3.0 *Eclipse Reforged*

Game sinh tồn đấu trường 2D (Arena Survival / Bullet Heaven kiểu *Vampire Survivors*) viết bằng **Java 17**, **Java Swing (`Graphics2D` active rendering)** và **Maven**, thiết kế theo kiến trúc hướng đối tượng (OOP) chuẩn mực, giao diện **Pixel Art thủ công** (không gradient bóng AI) và **0 thư viện runtime bên ngoài**.

## Yêu cầu môi trường
- **JDK 17+** (đã kiểm tra với Temurin 17.0.20.1)
- **Apache Maven 3.9+**

## Cách build, chạy test, đo FPS và chơi game

```bash
# 1. Chạy toàn bộ 20 bộ test JUnit 5 (48 test cases)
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
- **S** (ở Menu): Mở **Cửa Hàng Ma Pháp** (6 Phúc lợi vĩnh viễn + 2 Bản đồ + Hero bí ẩn `Shadow Reaper`)
- **B** (ở Menu): Mở **Sổ Tay Quái Vật (Bestiary)**
- **A** (ở Menu): Mở **Thành Tựu & Mở Khóa (Achievements)**
- **O** (ở Menu hoặc khi Pause): Mở **Cài Đặt (Settings)** — âm lượng SFX/BGM riêng, rung màn hình, hiện số sát thương, ngôn ngữ
- **C** (ở Menu): Tiếp tục ván chơi đã lưu dở (`Continue Run` — Memento Pattern)
- **V**: Bật / tắt nhanh âm thanh
- **ESC** hoặc **P** (trong trận): Tạm dừng (`PAUSED`) — có **`[O]` Cài đặt** và **`[K]` Lưu & Thoát**

## Tính năng nổi bật (v3.0 *Eclipse Reforged*)
Mọi thông số gameplay nằm hoàn toàn trong [`src/main/resources/config/game.properties`](src/main/resources/config/game.properties), đọc qua `GameConfig`:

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
  - **Hiệu năng > 60 FPS**: `--bench` đạt **`15.87 ms / frame` (`63.0 FPS`)** với 220 quái hỗn hợp + 400 hạt + dung nham + hazard + chakram.

## Kiến trúc OOP
Xem sơ đồ lớp chi tiết và bảng ánh xạ nguyên lý OOP / Design Patterns tại [`docs/uml-class-diagram.md`](docs/uml-class-diagram.md).

## Kiểm thử (`src/test/java/com/arcane/`) — 20 bộ test JUnit 5 (48 test cases)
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
