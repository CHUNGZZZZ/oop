# Sơ đồ lớp OOP — Arcane Survivors

Tài liệu tổng hợp kiến trúc hướng đối tượng (OOP) và các Design Patterns áp dụng trong dự án **Arcane Survivors v3.0 (*Eclipse Reforged*)** (Java 17 + Swing + Maven).

## 1. Sơ đồ lớp đầy đủ (Mermaid Class Diagram)

```mermaid
classDiagram
    %% === Core & Bridge Rendering ===
    class Main {
        +main(String[] args)$
    }
    class GameLoop {
        -Game game
        -JFrame frame
        -Canvas canvas
        +start()
        +run()
    }
    class Game {
        -GameConfig cfg
        -ScoreManager scores
        -MetaProgression meta
        -SaveManager saves
        -SoundManager sound
        -GameSettings settings
        -GameRenderer renderer
        -StateManager states
        -UpgradePool upgradePool
        +startNewRun(long seed) PlayingState
        +startNewRun(long seed, CharacterClass, ArenaTheme, DifficultyMode, boolean coop) PlayingState
        +continueSavedRun() PlayingState
        +showSettings(GameState returnTo)
        +showBestiary()
        +showAchievements()
        +update(float dt)
        +render(Graphics2D g)
    }
    class GameRenderer {
        <<interface>>
        +renderWorld(World world, Graphics2D g)
        +renderHud(World world, int w, int h, int fps, boolean muted, Graphics2D g)
    }
    class SwingGraphicsRenderer {
        -ArenaRenderer arenaRenderer
        -HudRenderer hudRenderer
    }
    class World {
        -Player player
        -Player player2
        -List~Player~ players
        -ArenaTheme theme
        -DifficultyMode difficulty
        -FrenzySystem frenzy
        -GameSettings settings
        -RunStats runStats
        -List~Obstacle~ obstacles
        -List~GroundZone~ groundZones
        -List~CursedAltar~ altars
        -List~ChakramProjectile~ chakrams
        -List~WorldPickup~ pickups
        -WaveSpawner spawner
        -CollisionSystem collisions
        -ExperienceSystem experience
        -ParticleSystem particles
        -EventBus events
        +update(float dt)
        +triggerClassUltimate(Player actor) boolean
        +collectFusionCore(float x, float y)
        +grantBossRushIntermission(int clearedWave)
        +unlockAchievement(Achievement ach)
        +nearestLivingPlayer(float x, float y) Player
        +createSnapshot() RunSnapshot
        +restoreSnapshot(RunSnapshot snap)
    }
    class GameConfig {
        -Properties props
        +loadDefault()$ GameConfig
        +f(String key) float
        +i(String key) int
    }

    %% === Entity Hierarchy & Status Decorators ===
    class Entity {
        <<abstract>>
        #Vector2 pos
        #float radius
        #boolean alive
        +update(float dt, World world)*
        +render(Graphics2D g)*
        +overlaps(Entity other) boolean
        +clampTo(float size)
    }
    class Damageable {
        <<interface>>
        +takeDamage(int amount)
        +isDead() boolean
    }
    class Player {
        -CharacterClass characterClass
        -HeroSkin skin
        -int playerIndex
        -int hp
        -int maxHp
        -int armor
        -int revivesRemaining
        -int fusionCores
        -List~Weapon~ weapons
        -Set~String~ passives
        +tryDash() boolean
        +tryPhoenixRevive() boolean
        +advanceCoopRevive(float dt) boolean
        +takeDamage(int amount)
        +addWeapon(Weapon w)
        +removeWeapon(String id) boolean
    }
    class CharacterClass {
        <<enumeration>>
        ARCANIST
        BLADE_DANCER
        STORM_CALLER
        SHADOW_REAPER
        +createStarterWeapon(GameConfig cfg) Weapon
        +isDefaultUnlocked() boolean
    }
    class HeroSkin {
        <<enumeration>>
        DEFAULT
        SHADOW_ROBE
        CRIMSON_ECLIPSE
        FROSTBORN
        GOLDEN_ARCHMAGE
    }
    class Obstacle
    class WorldPickup {
        <<abstract>>
        +collect(World world)*
    }
    class SupplyChest
    class MagnetOrb
    class FusionCore
    class Projectile {
        -int damage
        -int pierce
        -boolean appliesBurn
        -String sourceWeaponId
    }
    class EnemyProjectile
    class XpGem {
        +forcePull()
    }

    class StatusEffect {
        <<interface>>
        +id() String
        +tick(float dt, Enemy target, World world)
        +speedMultiplier() float
        +isStunned() boolean
    }
    class BurnEffect
    class SlowEffect
    class StunEffect
    class FreezeEffect

    %% === Enemy Hierarchy, Affixes & Factory ===
    class EliteAffix {
        <<enumeration>>
        NONE
        SWIFT
        VAMPIRIC
        EXPLOSIVE
        FROSTBOUND
        TELEPORTER
        +randomAffix(Rng rng)$ EliteAffix
    }
    class Enemy {
        <<abstract>>
        #EnemyType type
        #int hp
        #float speed
        #boolean elite
        #EliteAffix affix
        -List~StatusEffect~ statuses
        +makeElite(float hpMult, float dmgMult, EliteAffix affix)
        +onHitPlayer(World world)
        +takeDamage(int amount)
        +takeProjectileDamage(int amt, float srcX, float srcY, World w)
        #filterDamage(int amt, boolean proj, float sx, float sy) int
        +applyStatus(StatusEffect effect)
        +effectiveSpeed() float
        #behave(float dt, World world)*
    }
    class Slime
    class Bat
    class ShadowCharger
    class VolatileWisp
    class SkullMage
    class IronSentinel
    class CrimsonLich
    class BossGolem
    class EnemyFactory {
        +create(EnemyType type, float x, float y, float hpMult, float spdMult, float dmgMult) Enemy
    }

    %% === Weapon Hierarchy, Evolution & Legendary Fusion ===
    class Weapon {
        <<abstract>>
        #int level
        #boolean evolved
        +evolve()
        +isLegendary() boolean
        +requiredPassiveId()* String
        +evolvedName()* String
        +update(float dt, Player owner, World world)*
        +render(Graphics2D g, Player owner)*
    }
    class MagicBolt
    class OrbitBlades
    class ChainLightning
    class RunicChakram
    class InfernoMeteor
    class FrostNova
    class AstralOblivion
    class GlacialMaelstrom
    class SolarEclipse
    class FusionRecipe {
        <<enumeration>>
        ASTRAL_OBLIVION
        GLACIAL_MAELSTROM
        SOLAR_ECLIPSE
        +canFuse(Player player) boolean
        +applyFusion(Player player, GameConfig cfg) Weapon
    }
    class ChakramProjectile
    class GroundZone
    class CursedAltar
    class DifficultyMode {
        <<enumeration>>
        STANDARD
        NIGHTMARE
        ENDLESS
        BOSS_RUSH
    }
    class FrenzySystem {
        +onKill(boolean eliteOrBoss)
        +onPlayerHit()
        +consumeUltimate() boolean
        +attackSpeedMultiplier() float
    }

    %% === Upgrade Strategy ===
    class Upgrade {
        <<interface>>
        +id() String
        +title() String
        +apply(Player player)
    }
    class WeaponUnlock
    class WeaponLevelUp
    class WeaponEvolution
    class WeaponFusion
    class StatBoost
    class UpgradePool {
        +roll(Player player, Rng rng) List~Upgrade~
    }

    %% === State Pattern ===
    class StateManager {
        -GameState current
        +setState(GameState next)
    }
    class GameState {
        <<interface>>
        +update(float dt)
        +render(Graphics2D g)
    }
    class MenuState
    class ShopState
    class SettingsState
    class BestiaryState
    class AchievementsState
    class PlayingState
    class PausedState
    class LevelUpState
    class EndState {
        <<abstract>>
    }
    class GameOverState
    class VictoryState

    %% === Systems, Memento, Pixel UI & Audio ===
    class EventBus {
        +subscribe(Class~T~, Listener~T~)
        +publish(T event)
    }
    class SoundManager {
        +play(SoundEffect effect)
        +setBgm(BgmTrack track)
        +setSfxVolume(int pct)
        +setBgmVolume(int pct)
        +toggleMute() boolean
    }
    class GameSettings {
        -int sfxVolume
        -int bgmVolume
        -boolean screenShake
        -boolean showDamageNumbers
    }
    class Achievement {
        <<enumeration>>
        FIRST_BLOOD
        FRENZY_MASTER
        LICH_SLAYER
        GOLEM_BREAKER
        ALTAR_BRAVE
        LEGEND_FORGER
        BOSS_RUSHER
        NIGHTMARE_SURVIVOR
    }
    class RunStats {
        +recordDamage(String sourceId, int amount)
        +sortedBreakdown() List~Entry~
    }
    class MetaProgression {
        -int gold
        +buyUpgrade(MetaStat stat, GameConfig cfg) boolean
        +unlockTheme(ArenaTheme theme, GameConfig cfg) boolean
        +unlockClass(CharacterClass cls, GameConfig cfg) boolean
        +unlockAchievement(Achievement ach) boolean
        +recordEnemyKill(EnemyType type)
    }
    class PixelUi {
        +drawPanel(Graphics2D g, ...)$
        +drawButton(Graphics2D g, ...)$
        +drawBar(Graphics2D g, ...)$
        +drawTitle(Graphics2D g, ...)$
    }
    class RunSnapshot
    class SaveManager
    class SpatialGrid
    class CollisionSystem
    class WaveSpawner
    class ExperienceSystem
    class ParticleSystem
    class ScoreManager
    class CharacterSpriteBank
    class EnemySpriteBank
    class FxSpriteBank
    class WorldSpriteBank
    class UiIconBank
    class Language {
        <<enumeration>>
        EN
        VI
    }
    class I18n

    Main --> GameLoop
    GameLoop --> Game
    Game *-- StateManager
    Game *-- UpgradePool
    Game *-- ScoreManager
    Game *-- MetaProgression
    Game *-- SaveManager
    Game *-- SoundManager
    Game *-- GameSettings
    Game o-- GameRenderer
    GameRenderer <|.. SwingGraphicsRenderer

    StateManager o-- GameState
    GameState <|.. MenuState
    GameState <|.. ShopState
    GameState <|.. SettingsState
    GameState <|.. BestiaryState
    GameState <|.. AchievementsState
    GameState <|.. PlayingState
    GameState <|.. PausedState
    GameState <|.. LevelUpState
    GameState <|.. EndState
    EndState <|-- GameOverState
    EndState <|-- VictoryState
    PlayingState *-- World

    World "1" *-- "1..2" Player
    World *-- WaveSpawner
    World *-- CollisionSystem
    World *-- ExperienceSystem
    World *-- FrenzySystem
    World *-- RunStats
    World *-- ParticleSystem
    World *-- EventBus
    World *-- EnemyFactory
    World --> DifficultyMode
    World --> GameSettings
    World o-- Obstacle
    World o-- GroundZone
    World o-- CursedAltar
    World o-- ChakramProjectile
    World o-- WorldPickup
    World ..> RunSnapshot
    SaveManager ..> RunSnapshot
    CollisionSystem *-- SpatialGrid
    WaveSpawner --> EnemyFactory

    Entity <|-- Player
    Entity <|-- Enemy
    Entity <|-- Projectile
    Entity <|-- ChakramProjectile
    Entity <|-- EnemyProjectile
    Entity <|-- GroundZone
    Entity <|-- CursedAltar
    Entity <|-- XpGem
    Entity <|-- WorldPickup
    WorldPickup <|-- SupplyChest
    WorldPickup <|-- MagnetOrb
    WorldPickup <|-- FusionCore
    Damageable <|.. Player
    Damageable <|.. Enemy

    Player --> CharacterClass
    Player --> HeroSkin
    Player ..> CharacterSpriteBank
    MetaProgression --> Language
    MetaProgression --> Achievement
    MetaProgression --> HeroSkin
    I18n --> Language
    Enemy --> EliteAffix
    Enemy o-- StatusEffect
    Enemy ..> EnemySpriteBank
    MenuState ..> PixelUi
    ShopState ..> PixelUi
    SettingsState ..> PixelUi
    BestiaryState ..> PixelUi
    AchievementsState ..> PixelUi
    LevelUpState ..> PixelUi
    PausedState ..> PixelUi
    EndState ..> PixelUi
    HudRenderer ..> PixelUi
    StatusEffect <|.. BurnEffect
    StatusEffect <|.. SlowEffect
    StatusEffect <|.. StunEffect
    StatusEffect <|.. FreezeEffect

    Enemy <|-- Slime
    Enemy <|-- Bat
    Enemy <|-- ShadowCharger
    Enemy <|-- VolatileWisp
    Enemy <|-- SkullMage
    Enemy <|-- IronSentinel
    Enemy <|-- CrimsonLich
    Enemy <|-- BossGolem
    EnemyFactory ..> Enemy

    Player "1" o-- "*" Weapon
    Weapon <|-- MagicBolt
    Weapon <|-- OrbitBlades
    Weapon <|-- ChainLightning
    Weapon <|-- RunicChakram
    Weapon <|-- InfernoMeteor
    Weapon <|-- FrostNova
    Weapon <|-- AstralOblivion
    Weapon <|-- GlacialMaelstrom
    Weapon <|-- SolarEclipse

    Upgrade <|.. WeaponUnlock
    Upgrade <|.. WeaponLevelUp
    Upgrade <|.. WeaponEvolution
    Upgrade <|.. WeaponFusion
    Upgrade <|.. StatBoost
    WeaponFusion --> FusionRecipe
    UpgradePool ..> Upgrade
```

---

## 2. Ánh xạ 4 trụ cột OOP & Design Patterns

| Khái niệm / Pattern | Vị trí triển khai | Vai trò trong game |
|---|---|---|
| **Encapsulation (Đóng gói)** | `Player`, `Enemy`, `ExperienceSystem`, `FrenzySystem`, `ScoreManager`, `MetaProgression`, `GameSettings`, `RunStats` | Toàn bộ `hp`, `armor`, `revivesRemaining`, `fusionCores`, `gold`, `xp`, `fury`, `streak`, volume và thống kê sát thương được đóng gói chặt chẽ qua API có kiểm tra biên. |
| **Inheritance (Kế thừa)** | `Entity` → 9 lớp con (`Player`, `Enemy`, `WorldPickup` → `SupplyChest`/`MagnetOrb`/`FusionCore`, ...); `Enemy` → 8 loại quái; `Weapon` → 9 vũ khí (6 cơ bản + 3 Thần Khí gộp); `EndState` → 2 màn kết | Tái sử dụng vị trí, va chạm, `hitFlash`, knockback, `filterDamage` định hướng, thuộc tính Elite Affix, tiến hóa và Thần Khí `isLegendary()`. |
| **Polymorphism (Đa hình)** | `List<Enemy>`, `List<Weapon>`, `List<StatusEffect>`, `List<GroundZone>`, `List<WorldPickup>`, `List<Player>`, `GameState` | Gọi chung `update()`, `render()`, `tick()`, `collect()`, `filterDamage()`, `apply()` — hỗ trợ cả Solo 1P, Co-op 2P và 3 Thần Khí Huyền Thoại mà không sửa vòng lặp chính. |
| **Abstraction (Trừu tượng)** | `Entity`, `Enemy`, `Weapon`, `WorldPickup`, `EndState`, `Damageable`, `Upgrade`, `StatusEffect`, `GameState`, `GameRenderer` | Tách giao diện hợp đồng khỏi chi tiết cụ thể. |
| **Factory Pattern** | `EnemyFactory`, `CharacterClass.createStarterWeapon`, `FusionRecipe.createWeapon` | Tạo 8 chủng loại quái (`hpScale`, `spdScale`, `dmgScale`), 4 vũ khí khởi đầu và 3 Thần Khí gộp từ `GameConfig`. |
| **State Pattern** | `StateManager` + 10 `GameState` (`Menu`, `Shop`, `Settings`, `Bestiary`, `Achievements`, `Playing`, `Paused`, `LevelUp`, `GameOver`, `Victory`), `ShadowCharger.State`, `BossGolem.Action` | Quản lý luồng toàn bộ màn hình (kể cả quay lại đúng `Menu` hoặc `Paused` từ `SettingsState`) và AI chiến đấu đa pha. |
| **Strategy / Decorator** | `Upgrade` (gồm `WeaponFusion`), `StatusEffect` (`Burn`/`Slow`/`Stun`/`Freeze`), `DifficultyMode`, `EliteAffix` | Gắn linh hoạt hành vi gộp binh khí, hiệu ứng khống chế, hệ số độ khó/Boss Rush và 5 thuộc tính Tinh Anh (`SWIFT`/`VAMPIRIC`/`EXPLOSIVE`/`FROSTBOUND`/`TELEPORTER`). |
| **Observer Pattern** | `EventBus` | Kết nối lỏng lẻo sự kiện chiến đấu với hạt nổ, màn hình, XP, vàng, âm thanh (`SoundManager`), sổ tay Bestiary và Thành tựu trực tiếp. |
| **Memento Pattern** | `RunSnapshot` + `SaveManager` | Lưu ảnh chụp toàn bộ ván chơi dở (`[K] Save & Quit`) và khôi phục nguyên trạng (`[C] Continue Run`). |
| **Bridge Pattern** | `GameRenderer` + `SwingGraphicsRenderer` | Tách biệt hoàn toàn mô phỏng `World` khỏi tầng vẽ `Graphics2D` và bộ vẽ Pixel UI (`PixelUi`). |
| **Object Pool Pattern** | `ParticleSystem` + `Particle` (600 hạt), `SpatialGrid` (list pool) | Tránh cấp phát bộ nhớ liên tục trong vòng lặp 60 FPS. |
| **Dependency Injection** | `GameConfig`, `Rng`, `MetaProgression`, `GameSettings`, `SaveManager`, `SoundManager`, `Path` | Tiêm phụ thuộc qua constructor giúp 20 bộ test JUnit 5 (48 test cases) chạy hoàn toàn tất định. |
