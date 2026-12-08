# Sơ đồ lớp OOP — Arcane Survivors

Tài liệu tổng hợp kiến trúc hướng đối tượng (OOP) và các Design Patterns áp dụng trong dự án **Arcane Survivors v2.0 (*Crimson Eclipse*)** (Java 17 + Swing + Maven).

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
        -GameRenderer renderer
        -StateManager states
        -UpgradePool upgradePool
        +startNewRun(long seed) PlayingState
        +continueSavedRun() PlayingState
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
        -ArenaTheme theme
        -DifficultyMode difficulty
        -FrenzySystem frenzy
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
        +triggerClassUltimate() boolean
        +spendRunGold(int cost) boolean
        +createSnapshot() RunSnapshot
        +restoreSnapshot(RunSnapshot snap)
        +magnetizeAllGems()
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
        -int hp
        -int maxHp
        -float speed
        -List~Weapon~ weapons
        -Set~String~ passives
        +tryDash() boolean
        +update(float dt, World world)
        +takeDamage(int amount)
        +addWeapon(Weapon w)
    }
    class CharacterClass {
        <<enumeration>>
        ARCANIST
        BLADE_DANCER
        STORM_CALLER
        +createStarterWeapon(GameConfig cfg) Weapon
    }
    class Obstacle
    class WorldPickup {
        <<abstract>>
        +collect(World world)*
    }
    class SupplyChest
    class MagnetOrb
    class Projectile {
        -int damage
        -int pierce
        -boolean appliesBurn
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

    %% === Enemy Hierarchy & Factory ===
    class Enemy {
        <<abstract>>
        #EnemyType type
        #int hp
        #float speed
        -boolean elite
        -List~StatusEffect~ statuses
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

    %% === Weapon Hierarchy & Evolution ===
    class Weapon {
        <<abstract>>
        #int level
        #boolean evolved
        +evolve()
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
    class ChakramProjectile
    class GroundZone
    class CursedAltar
    class DifficultyMode {
        <<enumeration>>
        STANDARD
        NIGHTMARE
        ENDLESS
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
    class PlayingState
    class PausedState
    class LevelUpState
    class EndState {
        <<abstract>>
    }
    class GameOverState
    class VictoryState

    %% === Systems, Memento & Audio ===
    class EventBus {
        +subscribe(Class~T~, Listener~T~)
        +publish(T event)
    }
    class SoundManager {
        +play(SoundEffect effect)
        +toggleMute() boolean
    }
    class MetaProgression {
        -int gold
        +buyUpgrade(MetaStat stat, GameConfig cfg) boolean
        +unlockTheme(ArenaTheme theme, GameConfig cfg) boolean
    }
    class RunSnapshot
    class SaveManager {
        +save(RunSnapshot snapshot)
        +load() RunSnapshot
        +clear()
    }
    class SpatialGrid
    class CollisionSystem
    class WaveSpawner
    class ExperienceSystem
    class ParticleSystem
    class ScoreManager
    class CharacterSpriteBank {
        +hasSprites(CharacterClass cls)$ boolean
        +frameIndex(boolean moving, float animTime)$ int
        +frame(CharacterClass cls, int idx, float dir)$ BufferedImage
        +ghostFrame(CharacterClass cls, int idx, float dir)$ BufferedImage
        +portrait(CharacterClass cls)$ BufferedImage
    }
    class EnemySpriteBank {
        +hasSprites(EnemyType type)$ boolean
        +frame(EnemyType type, float animTime, boolean hitFlash)$ BufferedImage
        +eliteCrown()$ BufferedImage
    }
    class FxSpriteBank {
        +has(Sheet s)$ boolean
        +frame(Sheet s, float animTime)$ BufferedImage
        +drawRotated(Graphics2D g, BufferedImage img, float x, float y, double angle)$
    }
    class WorldSpriteBank {
        +floorTile(ArenaTheme theme)$ BufferedImage
        +pillar(ArenaTheme theme)$ BufferedImage
        +cursedAltarFrame(float animTime)$ BufferedImage
        +xpGem(int tier)$ BufferedImage
        +supplyChest()$ BufferedImage
        +magnetOrb()$ BufferedImage
        +goldCoin()$ BufferedImage
    }
    class UiIconBank {
        +upgradeIcon(String upgradeId)$ BufferedImage
        +weaponIcon(String weaponId)$ BufferedImage
        +shopIcon(MetaStat stat)$ BufferedImage
    }
    class Language {
        <<enumeration>>
        EN
        VI
    }
    class I18n {
        +t(String key)$ String
        +tf(String key, Object... args)$ String
        +setLanguage(Language lang)$
    }

    Main --> GameLoop
    GameLoop --> Game
    Game *-- StateManager
    Game *-- UpgradePool
    Game *-- ScoreManager
    Game *-- MetaProgression
    Game *-- SaveManager
    Game *-- SoundManager
    Game o-- GameRenderer
    GameRenderer <|.. SwingGraphicsRenderer

    StateManager o-- GameState
    GameState <|.. MenuState
    GameState <|.. ShopState
    GameState <|.. PlayingState
    GameState <|.. PausedState
    GameState <|.. LevelUpState
    GameState <|.. EndState
    EndState <|-- GameOverState
    EndState <|-- VictoryState
    PlayingState *-- World

    World *-- Player
    World *-- WaveSpawner
    World *-- CollisionSystem
    World *-- ExperienceSystem
    World *-- FrenzySystem
    World *-- ParticleSystem
    World *-- EventBus
    World *-- EnemyFactory
    World --> DifficultyMode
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
    Damageable <|.. Player
    Damageable <|.. Enemy

    Player --> CharacterClass
    Player ..> CharacterSpriteBank
    MenuState ..> CharacterSpriteBank
    MetaProgression --> Language
    I18n --> Language
    Enemy o-- StatusEffect
    Enemy ..> EnemySpriteBank
    ArenaRenderer ..> WorldSpriteBank
    HudRenderer ..> UiIconBank
    ShopState ..> UiIconBank
    LevelUpState ..> UiIconBank
    Projectile ..> FxSpriteBank
    ChakramProjectile ..> FxSpriteBank
    GroundZone ..> FxSpriteBank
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

    Upgrade <|.. WeaponUnlock
    Upgrade <|.. WeaponLevelUp
    Upgrade <|.. WeaponEvolution
    Upgrade <|.. StatBoost
    UpgradePool ..> Upgrade
```

---

## 2. Ánh xạ 4 trụ cột OOP & Design Patterns

| Khái niệm / Pattern | Vị trí triển khai | Vai trò trong game |
|---|---|---|
| **Encapsulation (Đóng gói)** | `Player`, `Enemy`, `ExperienceSystem`, `FrenzySystem`, `ScoreManager`, `MetaProgression` | Toàn bộ `hp`, `gold`, `xp`, `fury`, `streak`, `dashCooldown` được bảo vệ; mọi thay đổi chỉ đi qua các method hợp lệ có kiểm tra điều kiện biên. |
| **Inheritance (Kế thừa)** | `Entity` → `Player`/`Enemy`/`Projectile`/`ChakramProjectile`/`GroundZone`/`CursedAltar`/`XpGem`/`WorldPickup`; `Enemy` → 8 loại quái; `Weapon` → 6 vũ khí; `EndState` → 2 màn kết | Tái sử dụng vị trí, va chạm, `hitFlash`, knockback, `filterDamage` định hướng, scaling theo cấp và trạng thái tiến hóa. |
| **Polymorphism (Đa hình)** | `List<Enemy>`, `List<Weapon>`, `List<StatusEffect>`, `List<GroundZone>`, `List<WorldPickup>`, `GameState` | Gọi chung `update()`, `render()`, `tick()`, `collect()`, `filterDamage()`, nhưng mỗi lớp con thực thi hành vi riêng. |
| **Abstraction (Trừu tượng)** | `Entity`, `Enemy`, `Weapon`, `WorldPickup`, `EndState`, `Damageable`, `Upgrade`, `StatusEffect`, `GameState`, `GameRenderer` | Tách giao diện hợp đồng khỏi chi tiết cụ thể. |
| **Factory Pattern** | `EnemyFactory`, `CharacterClass.createStarterWeapon` | Tạo 8 chủng loại quái (`hpScale`, `spdScale`, `dmgScale`) và vũ khí khởi đầu chuẩn hóa từ `GameConfig`. |
| **State Pattern** | `StateManager` + `GameState`, `ShadowCharger.State`, `BossGolem.Action` | Quản lý luồng màn hình và hành vi chiến đấu đa pha (`CHASE` → `WINDUP` → `LUNGE`/`LEAP`). |
| **Strategy / Decorator** | `Upgrade`, `StatusEffect` (`BurnEffect`, `SlowEffect`, `StunEffect`, `FreezeEffect`), `DifficultyMode` | Gắn linh hoạt hành vi nâng cấp, đóng băng/thiêu đốt/choáng và hệ số độ khó runtime. |
| **Observer Pattern** | `EventBus` | Kết nối lỏng lẻo sự kiện chiến đấu với hạt nổ, màn hình, XP, vàng, âm thanh (`SoundManager`) và thông báo banner. |
| **Memento Pattern** | `RunSnapshot` + `SaveManager` | Lưu ảnh chụp toàn bộ ván chơi dở (`[K] Save & Quit`) và khôi phục nguyên trạng (`[C] Continue Run`). |
| **Bridge Pattern** | `GameRenderer` + `SwingGraphicsRenderer` | Tách biệt hoàn toàn mô phỏng `World` khỏi tầng vẽ `Graphics2D`, sẵn sàng đổi sang backend GPU (LibGDX/OpenGL) sau này. |
| **Object Pool Pattern** | `ParticleSystem` + `Particle` (600 hạt), `SpatialGrid` (list pool) | Tránh cấp phát bộ nhớ liên tục trong vòng lặp 60 FPS. |
| **Dependency Injection** | `GameConfig`, `Rng`, `MetaProgression`, `SaveManager`, `SoundManager`, `Path` | Tiêm phụ thuộc qua constructor để kiểm thử tất định 100%, không dùng singleton toàn cục. |
