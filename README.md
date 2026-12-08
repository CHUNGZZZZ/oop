# Arcane Survivors — v2.0 *Crimson Eclipse*

Game sinh tồn đấu trường 2D (Arena Survival / Bullet Heaven kiểu *Vampire Survivors*) viết bằng **Java 17**, **Java Swing (`Graphics2D` active rendering)** và **Maven**, thiết kế theo kiến trúc hướng đối tượng (OOP).

## Yêu cầu môi trường
- **JDK 17+** (đã kiểm tra với Temurin 17.0.20.1)
- **Apache Maven 3.9+**

## Cách build, chạy test, đo FPS và chơi game

```bash
# 1. Chạy toàn bộ 16 bộ test JUnit 5 (37 test cases)
mvn test

# 2. Đóng gói file JAR có thể chạy trực tiếp
mvn -q package

# 3. Chạy game
java -jar target/arcane-survivors.jar

# 4. Đo benchmark hiệu năng render & mô phỏng (mục tiêu < 16.6 ms / > 60 FPS)
java -jar target/arcane-survivors.jar --bench

# 5. Chụp bộ 10 ảnh QA các màn hình (lưu vào production/qa/evidence/)
java -jar target/arcane-survivors.jar --capture-evidence production/qa/evidence
```

## Điều khiển trong game
- **W / A / S / D** hoặc **Phím mũi tên**: Di chuyển 8 hướng (phép thuật tự động kích hoạt)
- **SPACE**: **Dash** lướt nhanh kèm bóng mờ (afterimage) & bất tử ngắn (`3s` cooldown)
- **Q**: **Class Ultimate** — tung chiêu cuối riêng của từng Class khi thanh **Fury** đạt `100%`
- **1 / 2 / 3** hoặc **Click chuột**: Chọn Class ở Menu, hoặc chọn 1 trong 3 thẻ nâng cấp khi lên cấp (`LEVEL UP`)
- **R** (trong `LEVEL UP`): **Reroll** đổi mới 3 thẻ nâng cấp với giá `10` Gold trong trận
- **D** (ở Menu): Đổi chế độ độ khó (`Chuẩn` / `Ác Mộng` / `Vô Tận`)
- **L** (ở Menu) hoặc Click nút góc phải: Chuyển đổi ngôn ngữ **Tiếng Việt / English** (tự lưu)
- **T** (ở Menu): Đổi bản đồ đấu trường đã mở khóa (`Thánh Đường Hắc Diện` / `Hầm Mộ Băng Giá` / `Phế Tích Tro Tàn`)
- **S** (ở Menu): Mở **Arcane Shop** nâng cấp chỉ số vĩnh viễn và mở khóa bản đồ mới bằng Vàng
- **C** (ở Menu): Tiếp tục ván chơi đã lưu dở (`Continue Run` — Memento Pattern)
- **V**: Bật / tắt âm thanh tổng hợp (`SFX ON / OFF`)
- **ESC** hoặc **P**: Tạm dừng (`PAUSED`) — bên trong có **`[K]` Save & Quit** để lưu ván chơi dở
- **ENTER / R / M**: Bắt đầu, chơi lại, hoặc về màn hình chính

## Tính năng nổi bật (v2.0 *Crimson Eclipse*)
Mọi thông số gameplay nằm hoàn toàn trong [`src/main/resources/config/game.properties`](src/main/resources/config/game.properties), đọc qua `GameConfig`:

- **3 Chế độ độ khó (`DifficultyMode`)**:
  - **Standard**: Cân bằng lại theo chuẩn v2.0 (sinh tồn `05:00` + hạ Boss Golem 3 Phase).
  - **Nightmare**: Quái `1.5x HP`, `1.25x Speed`, `1.35x Damage`, `+25%` tốc độ sinh quái (`+50% Gold`).
  - **Endless Surge**: Không giới hạn thời gian — quái và Boss Golem lặp lại leo thang vô hạn (`+35% Gold`).
- **Combat Frenzy (`D → C → B → A → S`) & Class Ultimate (`[Q]`)**:
  - Giết quái liên tiếp để leo hạng `D → S`, tăng tới `+25%` tốc độ đánh và `+60%` Gold/XP; bị trúng đòn sẽ rớt chuỗi về `D` (Fury vẫn được giữ).
  - Thanh **Fury** đầy `100%` kích hoạt `[Q]` riêng cho mỗi Class: **Arcanist** (*Arcane Supernova* nổ & đóng băng), **Blade Dancer** (*Phantom Tempest* lốc xoáy bất tử 3.5s), **Storm Caller** (*Judgment Skyfall* giáng 12 tia sét gây choáng).
- **6 Vũ khí đa hình + Tiến hóa (Weapon Evolution) — Giới hạn tối đa 4 ô vũ khí**:
  - **Magic Bolt** + *Empower* → **Void Ray** (3 tia tím xuyên thấu gây cháy *Burn*).
  - **Orbit Blades** + *Swift Boots* → **Tempest Ring** (7 lưỡi kiếm băng làm chậm *Slow*).
  - **Chain Lightning** + *Rune Magnet* → **Thunderstorm** (sét vàng 9 lần nhảy gây choáng *Stun*).
  - **Runic Chakram** (boomerang bay xuyên hai lượt) + *Swift Boots* → **Blood Moon Glaive** (3 đại đao kéo quái vào tâm & thiêu đốt).
  - **Inferno Meteor** (mưa thiên thạch để lại vùng dung nham `GroundZone.Kind.LAVA_POOL`) + *Empower* → **Cataclysm** (3 thiên thạch liên hoàn).
  - **Frost Nova** (xung băng đóng băng `FreezeEffect`) + *Arcane Vitality* → **Absolute Zero** (*Ice Shatter* nổ mảnh băng lan khi quái bị đóng băng chết).
- **8 Chủng loại quái, Tinh anh & Boss 3 Phase (`EnemyFactory`)**:
  - Cơ bản & mới: **Slime**, **Bat** (theo đàn), **Shadow Charger** (bắn tia laser cảnh báo rồi húc `520 px/s`), **Volatile Wisp** (tự nổ AoE lan sát thương sang quái xung quanh), **Skull Mage** (bắn chùm 3 đạn lửa), **Iron Sentinel** (khiên định hướng giảm `50%` sát thương đạn từ phía trước).
  - **Elite Champions**: Quái tinh anh vương miện vàng rơi rương *Supply Chest* khi bị hạ.
  - **Mid-Boss `Crimson Lich`** (`90s`): Bắn xoáy ốc 6 cầu lửa xoay vòng + triệu hồi Bat, rơi rương thưởng khi chết.
  - **Boss Golem 3 Phase** (`180s`): **Phase 1** (>65% HP) nhảy dậm *Seismic Leap*; **Phase 2** (30–65% HP) phóng **Magma Nova 8 hướng** + gọi *Volatile Wisp*; **Phase 3 Enraged** (≤30% HP) tốc độ cao, cooldown ngắn và **Magma Nova 12 hướng**.
- **Wave Director & Cursed Challenge Altar (`CursedAltar`)**:
  - Sự kiện theo chu kỳ: **Ring Ambush** mỗi `50s`, **Elite Champion** mỗi `45s`, **Sky Meteor Hazards** (`RED_HAZARD`) mỗi `16s`.
  - **Cursed Altar** mỗi `65s`: đứng trong vòng tròn tím `3.0s` để triệu hồi Elite + đàn dơi và nhận ngay `+40 Gold` cùng `+1 Level`.
- **Song ngữ Tiếng Việt / English (`I18n`, `Language`)**: Toàn bộ giao diện Menu, Shop, HUD, thẻ nâng cấp, vũ khí, thông báo chiến đấu và màn kết thúc hỗ trợ Tiếng Việt có dấu đầy đủ qua bundle UTF-8 (`messages_vi.properties` / `messages_en.properties`), chuyển trực tiếp bằng `[L]`.
- **Bộ Asset Pixel Art & Âm thanh hoàn chỉnh (Phần 1 → 6)**:
  - **Nhân vật & Quái vật (`CharacterSpriteBank`, `EnemySpriteBank`)**: 3 Hero `48×48` (Idle + Walk + Dash ghosts), 8 Quái vật/Boss (`Slime`, `Bat`, `ShadowCharger`, `VolatileWisp`, `SkullMage`, `IronSentinel`, `CrimsonLich`, `BossGolem`) kèm vương miện Tinh Anh `16×16`.
  - **Vũ khí, Đạn & Phép thuật (`FxSpriteBank`)**: 12 spritesheet pixel art cho *Magic Bolt*, *Void Ray*, *Orbit Blades*, *Tempest Ring*, *Chain Lightning*, *Runic Chakram*, *Blood Moon Glaive*, *Inferno Meteor*, *Lava Pool*, *Frost Nova*, *Ice Crystal*, *Enemy Ember*.
  - **Bản đồ, Tế đàn, Vật phẩm & UI (`WorldSpriteBank`, `UiIconBank`)**: Gạch nền seamless `80×80` + cột đá `68×68` cho cả 3 bản đồ, Tế Đàn Nguyền Rủa `64×64` (4 frame), 3 cấp Ngọc XP `16×16`, Rương `36×36`, Nam châm `24×24`, Đồng vàng `16×16` và toàn bộ 15 icon UI `32×32` (vũ khí, bị động, cửa hàng).
  - **Âm thanh PCM 16-bit WAV (`SoundManager`)**: 13 hiệu ứng SFX `.wav` thực (`44.1 kHz`) kết hợp 2 bản nhạc nền loop liền mạch (`bgm_battle.wav` tự chuyển sang `bgm_boss.wav` khi đụng Trung Boss / Boss), hỗ trợ fallback bộ tổng hợp nếu thiết bị không có mixer.
  - **Hiệu năng 75+ FPS**: Tối ưu VRAM surface & `1:1` direct blit (`--bench`: `13.17 ms / frame` — **`75.9 FPS`** với 220 quái hỗn hợp + lava + hazard + chakram).

## Kiến trúc OOP
Xem sơ đồ lớp chi tiết và bảng ánh xạ nguyên lý OOP / Design Patterns tại [`docs/uml-class-diagram.md`](docs/uml-class-diagram.md).

- **4 trụ cột OOP**: `Entity` / `Enemy` / `Weapon` / `WorldPickup` / `EndState` (Kế thừa & Trừu tượng), `List<Enemy>` / `List<Weapon>` / `List<StatusEffect>` / `List<GroundZone>` / `GameState` (Đa hình), `Player` / `Enemy` / `ExperienceSystem` / `FrenzySystem` / `MetaProgression` (Đóng gói).
- **Design Patterns**: Factory (`EnemyFactory`), State (`StateManager`), Strategy/Decorator (`Upgrade`, `StatusEffect`, `DifficultyMode`), Observer (`EventBus`), Memento (`RunSnapshot`, `SaveManager`), Bridge (`GameRenderer` / `SwingGraphicsRenderer`), Object Pool (`ParticleSystem`, `SpatialGrid`), Dependency Injection.

## Kiểm thử (`src/test/java/com/arcane/`) — 16 bộ test JUnit 5 (37 test cases)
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
- `FrenzyAndUltimateTest`: leo hạng Frenzy `D → S`, rớt streak khi dính đòn, decay theo thời gian và chiêu cuối `[Q]` cho cả 3 Class.
- `NewWeaponsTest`: boomerang `RunicChakram` 2 chiều, vũng dung nham `InfernoMeteor` + cháy, `FrostNova` đóng băng & `Absolute Zero` nổ mảnh băng.
- `V2EnemiesAndBossTest`: laser húc `ShadowCharger`, nổ dây chuyền `VolatileWisp`, khiên định hướng `IronSentinel`, xoáy 6 cầu `CrimsonLich` và 3 Phase `BossGolem`.
- `DifficultyAndAltarTest`: hệ số `NIGHTMARE`, bất tử thời gian của `ENDLESS`, nghi lễ `CursedAltar` và `[R]` Reroll trong `LevelUpState`.
- `LocalizationAndAssetsTest`: tải đầy đủ toàn bộ asset Phần 1–6 (Hero, Enemy/Boss, FX, Bản đồ/Vật phẩm, 15 UI Icon, 15 file WAV âm thanh), chuyển ngữ `EN ↔ VI` UTF-8 và lưu tùy chọn qua phím `[L]`.
