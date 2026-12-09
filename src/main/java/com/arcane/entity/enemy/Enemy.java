package com.arcane.entity.enemy;

import com.arcane.core.World;
import com.arcane.entity.Damageable;
import com.arcane.entity.Entity;
import com.arcane.entity.status.SlowEffect;
import com.arcane.entity.status.StatusEffect;
import com.arcane.fx.EnemySpriteBank;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.Palette;
import com.arcane.fx.SpriteCache;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Base class for all hostile creatures. Supports Elite promotion, frontal
 * armor mitigation, status effects (burn, slow, stun, freeze), hit-flash,
 * knockback, and guaranteed single-shot death notification.
 */
public abstract class Enemy extends Entity implements Damageable {
    public static final int MAX_MERGE_TIER = 4;
    private static final float FLASH_DURATION = 0.12f;
    private static final Stroke ELITE_STROKE = new BasicStroke(2.2f);
    private static final Stroke AURA_STROKE = new BasicStroke(1.6f);
    private static final Stroke STATUS_STROKE = new BasicStroke(2f);
    private static final Color AURA_COLOR = new Color(201, 59, 75, 58);

    protected final EnemyType type;
    protected int hp;
    protected int maxHp;
    protected float speed;
    protected int contactDamage;
    protected int xpValue;
    protected boolean elite;
    protected EliteAffix affix = EliteAffix.NONE;
    protected float hitFlashTimer;
    protected float knockVx;
    protected float knockVy;
    protected float anim;
    private float teleportTimer = 4.5f;
    private int mergeTier = 1;
    private boolean commanderBuffed;
    private boolean deathNotified;
    private Consumer<Enemy> onDeath;
    private final List<StatusEffect> statuses = new ArrayList<>(4);

    protected Enemy(EnemyType type, float x, float y, float radius,
                    int maxHp, float speed, int contactDamage, int xpValue) {
        super(x, y, radius);
        this.type = type;
        this.maxHp = Math.max(1, maxHp);
        this.hp = this.maxHp;
        this.speed = speed;
        this.contactDamage = Math.max(1, contactDamage);
        this.xpValue = Math.max(1, xpValue);
    }

    /** Promotes this enemy into a golden-crowned Elite Champion. */
    public void makeElite(float hpMult, float dmgMult) {
        makeElite(hpMult, dmgMult, EliteAffix.NONE);
    }

    /** Promotes this enemy into an Elite Champion carrying a tactical {@link EliteAffix}. */
    public void makeElite(float hpMult, float dmgMult, EliteAffix affix) {
        if (elite || isBoss()) {
            return;
        }
        this.elite = true;
        this.affix = affix != null ? affix : EliteAffix.NONE;
        this.maxHp = Math.max(1, Math.round(this.maxHp * hpMult));
        this.hp = this.maxHp;
        this.contactDamage = Math.max(1, Math.round(this.contactDamage * dmgMult));
        this.xpValue *= 3;
        if (this.affix == EliteAffix.SWIFT) {
            this.speed *= 1.40f;
        }
    }

    public int mergeTier() {
        return mergeTier;
    }

    /** True when this enemy can merge with another same-type, same-tier enemy during Monster Convergence. */
    public boolean canMerge() {
        return alive && !isBoss() && !isMiniBoss() && !isTreasureGoblin() && mergeTier < MAX_MERGE_TIER;
    }

    /**
     * Absorbs {@code other} (same type and same merge tier) to ascend to {@code mergeTier + 1},
     * scaling HP, damage, speed, and XP while silently removing {@code other} without death drops.
     */
    public boolean absorbMerge(Enemy other) {
        if (other == null || other == this || !canMerge() || !other.canMerge()) {
            return false;
        }
        if (this.type != other.type || this.mergeTier != other.mergeTier) {
            return false;
        }
        other.killSilently();
        this.mergeTier++;
        this.maxHp = Math.max(this.maxHp + 10, Math.round(this.maxHp * 1.85f));
        this.hp = Math.min(this.maxHp, Math.round(this.hp * 1.85f) + Math.round(this.maxHp * 0.25f));
        this.contactDamage = Math.max(this.contactDamage + 2, Math.round(this.contactDamage * 1.35f));
        this.speed *= 1.05f;
        this.xpValue *= 2;
        this.hitFlashTimer = FLASH_DURATION;
        return true;
    }

    /** Removes this enemy without firing death callbacks (used when absorbed into a higher-tier merge). */
    public void killSilently() {
        this.deathNotified = true;
        this.alive = false;
        this.hp = 0;
    }

    public EliteAffix affix() {
        return affix;
    }

    /** Triggered when this enemy damages a player (handles Vampiric lifesteal). */
    public void onHitPlayer(World world) {
        if (affix == EliteAffix.VAMPIRIC && alive && hp > 0 && hp < maxHp) {
            int heal = Math.max(10, Math.round(maxHp * 0.12f));
            hp = Math.min(maxHp, hp + heal);
            if (world != null) {
                world.particles().ring(pos.x, pos.y, EliteAffix.VAMPIRIC.accent(), 10, 90f, 3.5f, 0.28f);
            }
        }
    }

    /** Registers a listener invoked at most once when this enemy dies. */
    public void setOnDeath(Consumer<Enemy> listener) {
        this.onDeath = listener;
    }

    @Override
    public void takeDamage(int amount) {
        takeFilteredDamage(amount, false, pos.x, pos.y);
    }

    /** Applies projectile damage originating from {@code (srcX, srcY)} with directional armor checks. */
    public void takeProjectileDamage(int amount, float srcX, float srcY, World world) {
        takeFilteredDamage(amount, true, srcX, srcY);
    }

    private void takeFilteredDamage(int amount, boolean isProjectile, float srcX, float srcY) {
        if (!alive || hp <= 0 || amount <= 0) {
            return;
        }
        int finalDamage = filterDamage(amount, isProjectile, srcX, srcY);
        if (!elite && commanderBuffed) {
            finalDamage = Math.max(1, Math.round(finalDamage * 0.75f));
        }
        if (finalDamage <= 0) {
            return;
        }
        hp = Math.max(0, hp - finalDamage);
        hitFlashTimer = FLASH_DURATION;
        if (hp <= 0) {
            alive = false;
            onBeforeDeath();
            if (!deathNotified) {
                deathNotified = true;
                if (onDeath != null) {
                    onDeath.accept(this);
                }
            }
        }
    }

    /** Hook allowing armored subclasses (e.g. {@link IronSentinel}) to mitigate frontal hits. */
    protected int filterDamage(int amount, boolean isProjectile, float srcX, float srcY) {
        return amount;
    }

    /** Hook invoked immediately when HP drops to zero before notifying listeners. */
    protected void onBeforeDeath() {
    }

    @Override
    public boolean isDead() {
        return hp <= 0;
    }

    /**
     * Attaches a {@link StatusEffect}; if an effect with the same id is already
     * active, refreshes its remaining duration instead of stacking duplicates.
     * Bosses resist full stun/freeze and receive a partial slow instead.
     */
    public void applyStatus(StatusEffect effect) {
        if (effect == null || !alive) {
            return;
        }
        StatusEffect actual = ((isBoss() || isMiniBoss()) && effect.isStunned())
                ? new SlowEffect(effect.remaining(), 0.75f)
                : effect;

        for (int i = 0; i < statuses.size(); i++) {
            StatusEffect existing = statuses.get(i);
            if (existing.id().equals(actual.id())) {
                existing.refresh(actual.remaining());
                return;
            }
        }
        statuses.add(actual);
    }

    /** Movement speed scaled by active slow/chill effects (0 if stunned/frozen). */
    public float effectiveSpeed() {
        if (isStunned()) {
            return 0f;
        }
        if (affix == EliteAffix.FROSTBOUND) {
            return speed;
        }
        float mult = 1f;
        for (int i = 0; i < statuses.size(); i++) {
            mult *= statuses.get(i).speedMultiplier();
        }
        if (!elite && commanderBuffed) {
            mult *= 1.28f;
        }
        return speed * mult;
    }

    public void setCommanderBuffed(boolean buffed) {
        this.commanderBuffed = buffed;
    }

    public boolean isCommanderBuffed() {
        return commanderBuffed;
    }

    public boolean isTreasureGoblin() {
        return false;
    }

    public boolean isBurning() {
        for (int i = 0; i < statuses.size(); i++) {
            if ("burn".equals(statuses.get(i).id())) {
                return true;
            }
        }
        return false;
    }

    public boolean isChilledOrFrozen() {
        for (int i = 0; i < statuses.size(); i++) {
            String sid = statuses.get(i).id();
            if ("slow".equals(sid) || "freeze".equals(sid)) {
                return true;
            }
        }
        return false;
    }

    /** True while any active status stuns or freezes this enemy. */
    public boolean isStunned() {
        for (int i = 0; i < statuses.size(); i++) {
            if (statuses.get(i).isStunned()) {
                return true;
            }
        }
        return false;
    }

    /** True when frozen solid by {@link com.arcane.entity.status.FreezeEffect}. */
    public boolean isFrozen() {
        for (int i = 0; i < statuses.size(); i++) {
            if ("freeze".equals(statuses.get(i).id())) {
                return true;
            }
        }
        return false;
    }

    public List<StatusEffect> statuses() {
        return Collections.unmodifiableList(statuses);
    }

    /** Applies an impulse velocity scaled by {@link #knockbackResist()}. */
    public void applyKnockback(float kx, float ky) {
        float resist = knockbackResist();
        knockVx += kx * resist;
        knockVy += ky * resist;
    }

    /** Fraction of knockback accepted (1.0 normal, lower for heavy enemies). */
    protected float knockbackResist() {
        return elite ? 0.35f : 1.0f;
    }

    /** Moves the enemy along a vector, used by collision separation and obstacles. */
    public void nudge(float dx, float dy) {
        pos.x += dx;
        pos.y += dy;
    }

    @Override
    public final void update(float dt, World world) {
        anim += dt;
        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - dt);
        }
        pos.x += knockVx * dt;
        pos.y += knockVy * dt;
        float damp = Math.max(0f, 1f - 9f * dt);
        knockVx *= damp;
        knockVy *= damp;

        for (int i = statuses.size() - 1; i >= 0; i--) {
            StatusEffect s = statuses.get(i);
            s.tick(dt, this, world);
            if (!alive) {
                statuses.clear();
                break;
            }
            if (s.isExpired() && i < statuses.size()) {
                statuses.remove(i);
            }
        }

        if (alive && !isStunned()) {
            if (affix == EliteAffix.TELEPORTER) {
                teleportTimer -= dt;
                if (teleportTimer <= 0f) {
                    teleportTimer = 4.5f;
                    var target = world.nearestLivingPlayer(pos.x, pos.y);
                    if (target != null) {
                        double ang = world.rng().nextFloat() * Math.PI * 2.0;
                        float tx = target.x() + (float) Math.cos(ang) * 165f;
                        float ty = target.y() + (float) Math.sin(ang) * 165f;
                        world.particles().ring(pos.x, pos.y, EliteAffix.TELEPORTER.accent(), 10, 120f, 3.5f, 0.25f);
                        pos.set(tx, ty);
                        world.particles().ring(pos.x, pos.y, EliteAffix.TELEPORTER.accent(), 12, 140f, 3.5f, 0.28f);
                    }
                }
            }
            behave(dt, world);
        }
        clampTo(world.arenaSize());
    }

    /** Subclass-specific AI movement or attack step. */
    protected abstract void behave(float dt, World world);

    /** Unique sprite cache key for this enemy's appearance. */
    protected abstract String spriteKey();

    /** Canvas size in pixels used by {@link SpriteCache}. */
    protected abstract int spriteSize();

    /** Paints this enemy into an isolated sprite canvas. */
    protected abstract void paintSprite(Graphics2D g, int size);

    /** Accent colour for particle bursts when this enemy dies. */
    public Color burstColor() {
        return elite ? Palette.GOLD : Palette.BLOOD;
    }

    public boolean isElite() {
        return elite;
    }

    public boolean isMiniBoss() {
        return false;
    }

    public boolean isBoss() {
        return false;
    }

    @Override
    public void render(Graphics2D g) {
        int sw = Math.round(radius * 1.8f);
        int sh = Math.max(4, Math.round(radius * 0.55f));
        g.setColor(Palette.SHADOW);
        g.fillOval(Math.round(pos.x - radius * 0.9f), Math.round(pos.y + radius * 0.6f), sw, sh);

        if (elite) {
            int ar = 190;
            g.setColor(AURA_COLOR);
            g.setStroke(AURA_STROKE);
            g.drawOval(Math.round(pos.x) - ar, Math.round(pos.y) - ar, ar * 2, ar * 2);

            int er = Math.round(radius + 6);
            g.setColor(affix.accent());
            g.setStroke(ELITE_STROKE);
            g.drawOval(Math.round(pos.x) - er, Math.round(pos.y) - er, er * 2, er * 2);
        } else if (commanderBuffed) {
            int cx = Math.round(pos.x);
            int cy = Math.round(pos.y - radius - 14);
            g.setColor(com.arcane.fx.PixelUi.CRIMSON);
            g.fillPolygon(new int[]{cx, cx - 4, cx + 4}, new int[]{cy - 4, cy + 2, cy + 2}, 3);
        }

        if (mergeTier > 1) {
            Color tierCol = mergeTier >= 4 ? com.arcane.fx.PixelUi.CRIMSON
                    : (mergeTier == 3 ? com.arcane.fx.PixelUi.MYTHIC : com.arcane.fx.PixelUi.AMETHYST);
            int mr = Math.round(radius * (1f + (mergeTier - 1) * 0.18f) + 5);
            g.setColor(tierCol);
            g.setStroke(ELITE_STROKE);
            g.drawOval(Math.round(pos.x) - mr, Math.round(pos.y) - mr, mr * 2, mr * 2);
        }

        renderStatusesUnder(g);

        int size = spriteSize();
        BufferedImage img = EnemySpriteBank.hasSprites(type)
                ? EnemySpriteBank.frame(type, anim, hitFlashTimer > 0f)
                : (hitFlashTimer > 0f
                        ? SpriteCache.flash(spriteKey(), size, this::paintSprite)
                        : SpriteCache.get(spriteKey(), size, this::paintSprite));
        float bob = isStunned() ? 0f : (float) Math.sin(anim * 7.5f) * 1.6f;

        float scale = (elite ? 1.28f : 1.0f) * (1.0f + (mergeTier - 1) * 0.18f);
        if (scale > 1.01f) {
            int drawSize = Math.round(size * scale);
            g.drawImage(img, Math.round(pos.x - drawSize / 2f), Math.round(pos.y - drawSize / 2f + bob),
                    drawSize, drawSize, null);
        } else {
            g.drawImage(img, Math.round(pos.x - size / 2f), Math.round(pos.y - size / 2f + bob), null);
        }

        renderExtra(g);
        renderStatusesOver(g);

        if (mergeTier > 1) {
            String badge = mergeTier == 2 ? "II" : (mergeTier == 3 ? "III" : "IV");
            Color tierCol = mergeTier >= 4 ? com.arcane.fx.PixelUi.GOLD
                    : (mergeTier == 3 ? com.arcane.fx.PixelUi.MYTHIC : com.arcane.fx.PixelUi.AMETHYST);
            com.arcane.fx.PixelUi.drawCentered(g, badge, Math.round(pos.x),
                    Math.round(pos.y - radius * scale - 10f), com.arcane.fx.PixelUi.bold(11), tierCol);
        }

        if (elite) {
            int cx = Math.round(pos.x);
            int cy = Math.round(pos.y - radius * 1.35f - 8);
            BufferedImage crown = EnemySpriteBank.eliteCrown();
            if (crown != null) {
                g.drawImage(crown, cx - crown.getWidth() / 2, cy - crown.getHeight() / 2, null);
            } else {
                g.setColor(Palette.GOLD);
                g.fillPolygon(
                        new int[]{cx - 8, cx - 8, cx - 3, cx, cx + 3, cx + 8, cx + 8},
                        new int[]{cy + 5, cy - 2, cy + 2, cy - 4, cy + 2, cy - 2, cy + 5},
                        7);
            }
        }

        if (!isBoss() && !isMiniBoss() && hp < maxHp && hp > 0) {
            int bw = Math.max(24, Math.round(radius * 2f));
            int bx = Math.round(pos.x - bw / 2f);
            int by = Math.round(pos.y - radius - (elite ? 20f : 10f));
            g.setColor(new Color(15, 10, 16, 210));
            g.fillRect(bx, by, bw, 4);
            g.setColor(elite ? Palette.GOLD : Palette.HP_RED);
            g.fillRect(bx + 1, by + 1, Math.max(1, Math.round((bw - 2) * ((float) hp / maxHp))), 2);
        }
    }

    /** Hook for extra world-space rendering (e.g., boss slam telegraph, charger laser). */
    protected void renderExtra(Graphics2D g) {
    }

    private void renderStatusesUnder(Graphics2D g) {
        for (int i = 0; i < statuses.size(); i++) {
            String id = statuses.get(i).id();
            if ("slow".equals(id) || "freeze".equals(id)) {
                int r = Math.round(radius + 4);
                g.setColor(new Color(79, 227, 255, "freeze".equals(id) ? 185 : 120));
                g.setStroke(STATUS_STROKE);
                g.drawOval(Math.round(pos.x) - r, Math.round(pos.y) - r, r * 2, r * 2);
            }
        }
    }

    private void renderStatusesOver(Graphics2D g) {
        for (int i = 0; i < statuses.size(); i++) {
            String id = statuses.get(i).id();
            if ("burn".equals(id)) {
                int ox = Math.round((float) Math.sin(anim * 16 + i) * (radius * 0.5f));
                g.setColor(new Color(255, 130, 35, 215));
                g.fillOval(Math.round(pos.x) + ox - 3, Math.round(pos.y - radius - 4), 6, 8);
            } else if ("stun".equals(id)) {
                for (int k = 0; k < 2; k++) {
                    double a = anim * 9 + k * Math.PI;
                    int sx = Math.round(pos.x + (float) Math.cos(a) * 9f);
                    int sy = Math.round(pos.y - radius - 8f + (float) Math.sin(a) * 3f);
                    g.setColor(Palette.GOLD);
                    g.fillOval(sx - 2, sy - 2, 5, 5);
                }
            } else if ("freeze".equals(id)) {
                var crystal = FxSpriteBank.frame(FxSpriteBank.Sheet.ICE_CRYSTAL, anim);
                if (crystal != null) {
                    int cSize = Math.max(28, Math.round(radius * 2.1f));
                    g.drawImage(crystal, Math.round(pos.x) - cSize / 2, Math.round(pos.y) - cSize / 2, cSize, cSize, null);
                } else {
                    int r = Math.round(radius * 0.9f);
                    int cx = Math.round(pos.x);
                    int cy = Math.round(pos.y);
                    g.setColor(new Color(140, 240, 255, 85));
                    g.fillPolygon(
                            new int[]{cx, cx + r, cx, cx - r},
                            new int[]{cy - r, cy, cy + r, cy},
                            4);
                }
            }
        }
    }

    public EnemyType type() {
        return type;
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return maxHp;
    }

    public int contactDamage() {
        return contactDamage;
    }

    public int xpValue() {
        return xpValue;
    }
}
