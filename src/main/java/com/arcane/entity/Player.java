package com.arcane.entity;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.fx.CharacterSpriteBank;
import com.arcane.fx.GlowCache;
import com.arcane.fx.HeroSkin;
import com.arcane.fx.Palette;
import com.arcane.fx.PixelUi;
import com.arcane.system.MetaProgression;
import com.arcane.weapon.Weapon;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The wizard the player controls: moves, dashes with afterimages, owns weapons, collects XP. */
public final class Player extends Entity implements Damageable {
    private static final class Afterimage {
        float x;
        float y;
        float facing;
        int frameIdx;
        float life;
        final float maxLife = 0.24f;
    }

    private final CharacterClass characterClass;
    private final int playerIndex;
    private final HeroSkin skin;
    private final float iframes;
    private final float dashSpeed;
    private final float dashDuration;
    private final float dashCooldown;
    private final float dashIframes;

    private int hp;
    private int maxHp;
    private int armor;
    private int revivesRemaining;
    private int fusionCores;
    private int fusionsCrafted;
    private float coopReviveProgress;
    private float speed;
    private float magnet;
    private float damageMultiplier = 1f;
    private float invulnerable;
    private float moveX;
    private float moveY;
    private float facing = 1f;
    private float anim;

    private float dashTimer;
    private float dashCooldownTimer;
    private float dashDirX;
    private float dashDirY;
    private float afterimageSpawnTimer;
    private float tempestTimer;
    private float tempestTickTimer;
    private final List<Afterimage> afterimages = new ArrayList<>();

    private final List<Weapon> weapons = new ArrayList<>();
    private final Set<String> passives = new HashSet<>();

    /** Backwards-compatible default constructor (Arcanist without meta bonuses). */
    public Player(GameConfig cfg, float x, float y) {
        this(cfg, CharacterClass.ARCANIST, MetaProgression.inMemory(), x, y, 1, HeroSkin.DEFAULT);
    }

    /** Creates the player at (x, y) using {@code cls} stats plus {@code meta} upgrades. */
    public Player(GameConfig cfg, CharacterClass cls, MetaProgression meta, float x, float y) {
        this(cfg, cls, meta, x, y, 1, meta != null ? meta.selectedSkin() : HeroSkin.DEFAULT);
    }

    /** Full constructor supporting P1/P2 co-op index and unlockable HeroSkin. */
    public Player(GameConfig cfg, CharacterClass cls, MetaProgression meta, float x, float y,
                  int playerIndex, HeroSkin skin) {
        super(x, y, cfg.f("player.radius"));
        this.characterClass = cls;
        this.playerIndex = playerIndex;
        this.skin = skin != null ? skin : HeroSkin.DEFAULT;
        String pfx = cls.configPrefix();
        this.maxHp = cfg.i(pfx + ".hp") + meta.hpBonus(cfg);
        this.hp = maxHp;
        this.armor = meta.armorBonus(cfg);
        this.revivesRemaining = meta.revivesBonus(cfg);
        this.speed = cfg.f(pfx + ".speed") * meta.speedMultiplier(cfg);
        this.damageMultiplier = cfg.f(pfx + ".damage") + meta.damageBonus(cfg);
        this.magnet = cfg.f(pfx + ".magnet");
        this.iframes = cfg.f("player.iframes");

        this.dashSpeed = cfg.f("dash.speed");
        this.dashDuration = cfg.f("dash.duration");
        this.dashCooldown = cfg.f("dash.cooldown");
        this.dashIframes = cfg.f("dash.iframes");
    }

    /** Sets the desired move direction; diagonals are normalised. */
    public void setMoveInput(float dx, float dy) {
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len > 0f) {
            moveX = dx / len;
            moveY = dy / len;
        } else {
            moveX = 0f;
            moveY = 0f;
        }
    }

    /**
     * Triggers an active dash burst along the current movement vector (or facing
     * direction if stationary), granting brief invulnerability.
     *
     * @return true if the dash activated, false if still on cooldown or already dashing
     */
    public boolean tryDash() {
        if (dashCooldownTimer > 0f || dashTimer > 0f || hp <= 0) {
            return false;
        }
        if (moveX != 0f || moveY != 0f) {
            dashDirX = moveX;
            dashDirY = moveY;
        } else {
            dashDirX = facing;
            dashDirY = 0f;
        }
        dashTimer = dashDuration;
        dashCooldownTimer = dashCooldown;
        invulnerable = Math.max(invulnerable, dashIframes);
        afterimageSpawnTimer = 0f;
        return true;
    }

    /** Activates Blade Dancer's invulnerable whirlwind ultimate for {@code duration} seconds. */
    public void activateTempest(float duration) {
        this.tempestTimer = Math.max(this.tempestTimer, duration);
        this.invulnerable = Math.max(this.invulnerable, duration);
        this.tempestTickTimer = 0f;
    }

    public boolean isTempestActive() {
        return tempestTimer > 0f;
    }

    @Override
    public void update(float dt, World world) {
        anim += dt;
        if (hp <= 0) {
            return;
        }
        if (invulnerable > 0f) {
            invulnerable = Math.max(0f, invulnerable - dt);
        }
        if (dashCooldownTimer > 0f) {
            dashCooldownTimer = Math.max(0f, dashCooldownTimer - dt);
        }
        if (tempestTimer > 0f) {
            tempestTimer = Math.max(0f, tempestTimer - dt);
            tempestTickTimer -= dt;
            if (tempestTickTimer <= 0f) {
                tempestTickTimer = 0.18f;
                List<com.arcane.entity.enemy.Enemy> hit = new ArrayList<>();
                world.queryEnemies(pos.x, pos.y, 125f, hit);
                int dmg = Math.max(10, Math.round(24 * damageMultiplier));
                for (int i = 0; i < hit.size(); i++) {
                    world.hurtEnemy(hit.get(i), dmg, 0f, 0f, true, "ultimate");
                }
            }
        }

        for (int i = afterimages.size() - 1; i >= 0; i--) {
            Afterimage img = afterimages.get(i);
            img.life -= dt;
            if (img.life <= 0f) {
                afterimages.remove(i);
            }
        }

        if (dashTimer > 0f) {
            dashTimer = Math.max(0f, dashTimer - dt);
            pos.x += dashDirX * dashSpeed * dt;
            pos.y += dashDirY * dashSpeed * dt;
            if (dashDirX != 0f) {
                facing = Math.signum(dashDirX);
            }
            afterimageSpawnTimer -= dt;
            if (afterimageSpawnTimer <= 0f) {
                afterimageSpawnTimer = 0.03f;
                Afterimage ai = new Afterimage();
                ai.x = pos.x;
                ai.y = pos.y;
                ai.facing = facing;
                ai.frameIdx = CharacterSpriteBank.frameIndex(true, anim);
                ai.life = ai.maxLife;
                afterimages.add(ai);
            }
        } else {
            float spd = tempestTimer > 0f ? speed * 1.8f : speed;
            pos.x += moveX * spd * dt;
            pos.y += moveY * spd * dt;
            if (moveX != 0f) {
                facing = Math.signum(moveX);
            }
        }
        clampTo(world.arenaSize());
    }

    /** Updates every owned weapon scaled by Frenzy attack speed. */
    public void updateWeapons(float dt, World world) {
        if (hp <= 0) {
            return;
        }
        float weaponDt = dt * world.frenzy().attackSpeedMultiplier();
        for (int i = 0; i < weapons.size(); i++) {
            weapons.get(i).update(weaponDt, this, world);
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (invulnerable > 0f || hp <= 0) {
            return;
        }
        int mitigated = Math.max(1, amount - armor);
        hp = Math.max(0, hp - mitigated);
        invulnerable = iframes;
    }

    /** Consumes 1 Phoenix Revive token if HP hit 0, restoring 60% max HP and 2.5s i-frames. */
    public boolean tryPhoenixRevive() {
        if (hp > 0 || revivesRemaining <= 0) {
            return false;
        }
        revivesRemaining--;
        hp = Math.max(1, Math.round(maxHp * 0.60f));
        invulnerable = 2.5f;
        coopReviveProgress = 0f;
        return true;
    }

    /** Revives a downed Co-op teammate at 50% max HP with 2.0s invulnerability. */
    public void reviveFromCoop() {
        hp = Math.max(1, Math.round(maxHp * 0.50f));
        invulnerable = 2.0f;
        coopReviveProgress = 0f;
    }

    public boolean advanceCoopRevive(float dt) {
        if (hp > 0) {
            coopReviveProgress = 0f;
            return false;
        }
        coopReviveProgress += dt;
        if (coopReviveProgress >= 2.5f) {
            reviveFromCoop();
            return true;
        }
        return false;
    }

    public void decayCoopRevive(float dt) {
        coopReviveProgress = Math.max(0f, coopReviveProgress - dt * 0.5f);
    }

    public float coopReviveRatio() {
        return Math.max(0f, Math.min(1f, coopReviveProgress / 2.5f));
    }

    public int revivesRemaining() {
        return revivesRemaining;
    }

    public void addRevive(int count) {
        revivesRemaining = Math.max(0, revivesRemaining + count);
    }

    public int armor() {
        return armor;
    }

    public int fusionCores() {
        return fusionCores;
    }

    public void addFusionCore() {
        fusionCores++;
    }

    public boolean consumeFusionCore() {
        if (fusionCores <= 0) {
            return false;
        }
        fusionCores--;
        return true;
    }

    public void recordFusionCrafted() {
        fusionsCrafted++;
    }

    public int fusionsCrafted() {
        return fusionsCrafted;
    }

    public int playerIndex() {
        return playerIndex;
    }

    public HeroSkin skin() {
        return skin;
    }

    @Override
    public boolean isDead() {
        return hp <= 0;
    }

    public boolean isInvulnerable() {
        return invulnerable > 0f;
    }

    public boolean isDashing() {
        return dashTimer > 0f;
    }

    public float dashCooldownRemaining() {
        return dashCooldownTimer;
    }

    public float dashReadyRatio() {
        if (dashCooldown <= 0f) {
            return 1f;
        }
        return Math.max(0f, Math.min(1f, 1f - dashCooldownTimer / dashCooldown));
    }

    /** Restores hit points up to the maximum. */
    public void heal(int amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    /** Raises max HP and heals by the same amount. */
    public void addMaxHp(int amount) {
        maxHp += amount;
        heal(amount);
    }

    /** Multiplies move speed by (1 + fraction). */
    public void addSpeedFraction(float fraction) {
        speed *= 1f + fraction;
    }

    /** Extends the XP gem pickup radius. */
    public void addMagnet(float amount) {
        magnet += amount;
    }

    /** Adds to the global weapon damage multiplier. */
    public void addDamageFraction(float fraction) {
        damageMultiplier += fraction;
    }

    /** Records a passive upgrade id (used to unlock weapon evolutions). */
    public void recordPassive(String passiveId) {
        if (passiveId != null && !passiveId.isBlank()) {
            passives.add(passiveId);
        }
    }

    public boolean hasPassive(String passiveId) {
        return passives.contains(passiveId);
    }

    public Set<String> passives() {
        return Collections.unmodifiableSet(passives);
    }

    /** Direct position setter used by obstacle push-out and snapshot restore. */
    public void setPosition(float x, float y) {
        pos.set(x, y);
    }

    /** Restores exact stats from a {@link com.arcane.system.RunSnapshot}. */
    public void restoreStats(int hp, int maxHp, float speed, float magnet, float damageMultiplier) {
        this.maxHp = Math.max(1, maxHp);
        this.hp = Math.max(1, Math.min(this.maxHp, hp));
        this.speed = speed;
        this.magnet = magnet;
        this.damageMultiplier = damageMultiplier;
    }

    /** Equips a new weapon. */
    public void addWeapon(Weapon weapon) {
        weapons.add(weapon);
    }

    /** Removes an owned weapon by id (used by Legendary Fusion). */
    public boolean removeWeapon(String id) {
        return weapons.removeIf(w -> w.id().equals(id));
    }

    /** The owned weapon with this id, or null. */
    public Weapon findWeapon(String id) {
        for (Weapon w : weapons) {
            if (w.id().equals(id)) {
                return w;
            }
        }
        return null;
    }

    public boolean hasWeapon(String id) {
        return findWeapon(id) != null;
    }

    public List<Weapon> weapons() {
        return Collections.unmodifiableList(weapons);
    }

    public CharacterClass characterClass() {
        return characterClass;
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return maxHp;
    }

    public float speed() {
        return speed;
    }

    public float magnet() {
        return magnet;
    }

    public float damageMultiplier() {
        return damageMultiplier;
    }

    /** Draws the weapons that render around the player (orbit blades, lightning, frost nova). */
    public void renderWeapons(Graphics2D g) {
        for (Weapon w : weapons) {
            w.render(g, this);
        }
        if (tempestTimer > 0f) {
            g.setColor(new Color(93, 255, 143, 75));
            g.setStroke(new BasicStroke(3f));
            int r = 118;
            g.drawOval(Math.round(pos.x) - r, Math.round(pos.y) - r, r * 2, r * 2);
            double a = anim * 18.0;
            for (int k = 0; k < 4; k++) {
                double ang = a + k * (Math.PI / 2.0);
                int bx = Math.round(pos.x + (float) Math.cos(ang) * 95f);
                int by = Math.round(pos.y + (float) Math.sin(ang) * 95f);
                g.setColor(Palette.GOLD);
                g.fillOval(bx - 6, by - 6, 12, 12);
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        // Downed co-op partner visual state (translucent + golden revive circle)
        if (hp <= 0) {
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            var sprite = CharacterSpriteBank.frame(characterClass, skin, 0, facing);
            if (sprite != null) {
                CharacterSpriteBank.drawSprite(g, sprite, pos.x, pos.y - 4f,
                        CharacterSpriteBank.FRAME_SIZE, facing);
            }
            g.setComposite(old);
            int r = 46;
            g.setColor(PixelUi.GOLD);
            g.setStroke(new BasicStroke(2f));
            g.drawOval(Math.round(pos.x) - r, Math.round(pos.y) - r, r * 2, r * 2);
            if (coopReviveProgress > 0f) {
                PixelUi.drawBar(g, Math.round(pos.x) - 24, Math.round(pos.y) - 34, 48, 8,
                        coopReviveRatio(), PixelUi.JADE, PixelUi.PANEL_INSET, 0);
            }
            return;
        }

        boolean hasSprite = CharacterSpriteBank.hasSprites(characterClass);

        // Render dash afterimages first
        Composite oldComp = g.getComposite();
        for (int i = 0; i < afterimages.size(); i++) {
            Afterimage ai = afterimages.get(i);
            float alpha = Math.max(0f, (ai.life / ai.maxLife) * 0.55f);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            if (hasSprite) {
                var ghost = CharacterSpriteBank.ghostFrame(characterClass, skin, ai.frameIdx, ai.facing);
                if (ghost != null) {
                    CharacterSpriteBank.drawSprite(g, ghost, ai.x, ai.y - 4f,
                            CharacterSpriteBank.FRAME_SIZE, ai.facing);
                }
            } else {
                drawWizardBody(g, ai.x, ai.y, ai.facing, 0f, true);
            }
        }
        g.setComposite(oldComp);

        // Blink while invulnerable (unless actively dashing, where dash glow is visible)
        if (!isDashing() && invulnerable > 0f && ((int) (invulnerable * 20)) % 2 == 0) {
            return;
        }
        boolean moving = moveX != 0f || moveY != 0f || isDashing();

        g.setColor(Palette.SHADOW);
        g.fill(new Ellipse2D.Float(pos.x - 14, pos.y + 13, 28, 9));

        if (hasSprite) {
            int idx = CharacterSpriteBank.frameIndex(moving, anim);
            var sprite = CharacterSpriteBank.frame(characterClass, skin, idx, facing);
            if (sprite != null) {
                CharacterSpriteBank.drawSprite(g, sprite, pos.x, pos.y - 4f,
                        CharacterSpriteBank.FRAME_SIZE, facing);
            }
        } else {
            float bob = moving ? (float) Math.sin(anim * 12) * 1.8f : (float) Math.sin(anim * 3) * 0.8f;
            drawWizardBody(g, pos.x, pos.y, facing, bob, false);

            // Staff orb (drawn unflipped so the glow stays centred)
            float orbX = pos.x + 15 * facing;
            float orbY = pos.y + bob - 21;
            GlowCache.draw(g, orbX, orbY, characterClass.accent(), 18, 0.9f);
            g.setColor(new Color(0xd9fbff));
            g.fill(new Ellipse2D.Float(orbX - 3.5f, orbY - 3.5f, 7, 7));
        }

        // Mini dash cooldown gauge beneath feet while recharging
        if (dashCooldownTimer > 0f) {
            float bw = 28f;
            float bx = pos.x - bw / 2f;
            float by = pos.y + 22f;
            g.setColor(new Color(12, 16, 30, 200));
            g.fill(new Rectangle2D.Float(bx, by, bw, 4));
            g.setColor(Palette.ARCANE_CYAN);
            g.fill(new Rectangle2D.Float(bx + 0.5f, by + 0.5f, (bw - 1f) * dashReadyRatio(), 3));
        }
    }

    private void drawWizardBody(Graphics2D g, float wx, float wy, float dir, float bob, boolean ghost) {
        AffineTransform old = g.getTransform();
        g.translate(wx, wy + bob);
        g.scale(dir, 1);

        if (!ghost) {
            // staff (behind body)
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(0x7a4a26));
            g.draw(new Line2D.Float(12, 13, 15, -20));
        }

        // robe
        Path2D robe = new Path2D.Float();
        robe.moveTo(-13, 14);
        robe.quadTo(0, 18, 13, 14);
        robe.lineTo(7, -5);
        robe.lineTo(-7, -5);
        robe.closePath();
        if (ghost) {
            g.setColor(characterClass.accent());
        } else {
            g.setPaint(new GradientPaint(0, -5, characterClass.robeTop(), 0, 16, characterClass.robeBottom()));
        }
        g.fill(robe);
        if (!ghost) {
            g.setColor(new Color(0x1a0d45));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(robe);
            g.setColor(Palette.GOLD);
            g.fill(new Rectangle2D.Float(-8.5f, 3, 17, 2.5f));

            // face + beard
            g.setColor(new Color(0xf2c9a2));
            g.fill(new Ellipse2D.Float(-6, -15, 12, 11));
            Path2D beard = new Path2D.Float();
            beard.moveTo(-6, -8);
            beard.quadTo(0, 6, 6, -8);
            beard.closePath();
            g.setColor(new Color(0xeeeef5));
            g.fill(beard);
            g.setColor(new Color(0x1a1030));
            g.fill(new Ellipse2D.Float(1.5f, -12, 2.2f, 2.2f));
        }

        // hat
        Path2D hat = new Path2D.Float();
        hat.moveTo(-10, -12);
        hat.lineTo(10, -12);
        hat.quadTo(4, -24, -3, -34);
        hat.quadTo(-2, -22, -10, -12);
        hat.closePath();
        if (ghost) {
            g.setColor(characterClass.accent());
        } else {
            g.setPaint(new GradientPaint(0, -34, characterClass.robeTop(), 0, -12, characterClass.robeBottom()));
        }
        g.fill(hat);
        if (!ghost) {
            g.setColor(new Color(0x24145f));
            g.fill(new Ellipse2D.Float(-13, -14, 26, 5));
            g.setColor(Palette.GOLD);
            g.fill(star(-1, -21, 3.2f));
        }

        g.setTransform(old);
    }

    private static Path2D star(float cx, float cy, float r) {
        Path2D p = new Path2D.Float();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? r : r * 0.45f;
            float px = cx + (float) Math.cos(a) * rr;
            float py = cy + (float) Math.sin(a) * rr;
            if (i == 0) {
                p.moveTo(px, py);
            } else {
                p.lineTo(px, py);
            }
        }
        p.closePath();
        return p;
    }
}
