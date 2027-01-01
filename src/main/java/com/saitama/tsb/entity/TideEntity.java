package com.saitama.tsb.entity;

import com.saitama.tsb.SaitamaTSB;
import com.saitama.tsb.combat.KnockbackManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.ModParticles;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.particle.TideFx;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Boss: Lam Trieu, a water martial artist. When beaten, water closes around the body and bursts into Springtide.
 * Health above 1024 and armor above 30 are beyond vanilla attributes, so both are applied to incoming damage here.
 */
public class TideEntity extends PathfinderMob implements Enemy {
    public static final int BASE = 0, TRANSFORMING = 1, SPRINGTIDE = 2;
    public static final int TRANSFORM_TICKS = 220, SWAP_TICK = 140;
    public static final ResourceKey<DamageType> TRUE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, SaitamaTSB.id("true_damage"));

    /** Players that cannot be hurt while the transformation cutscene plays (uuid -> game time). */
    private static final Map<UUID, Long> PROTECTED = new HashMap<>();

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(TideEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WILD_LOOK = SynchedEntityData.defineId(TideEntity.class, EntityDataSerializers.BOOLEAN);

    private record Task(int at, Runnable run) {}
    private final List<Task> tasks = new ArrayList<>();
    protected final ServerBossEvent bar = new ServerBossEvent(Component.literal("Lam Tri\u1ec1u"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private int busyUntil, nextAbyss, nextDodge;
    protected int counterUntil, riposteUntil, transformAge;

    public TideEntity(EntityType<? extends TideEntity> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1024).add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    public static boolean isProtected(ServerPlayer p) {
        return PROTECTED.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime();
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, BASE);
        entityData.define(WILD_LOOK, false);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            net.minecraft.world.entity.SpawnGroupData data, CompoundTag tag) {
        setHealth(getMaxHealth());
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    public int phase() { return entityData.get(PHASE); }
    public boolean wildLook() { return entityData.get(WILD_LOOK); }
    protected boolean wild() { return phase() == SPRINGTIDE; }

    // ---------------- what another boss can change ----------------

    protected String title(boolean awakened) { return awakened ? "Lam Tri\u1ec1u, Springtide" : "Lam Tri\u1ec1u"; }
    protected double bossHealth(boolean awakened) { return awakened ? SaitamaConfig.I.springtideHealth : SaitamaConfig.I.tideHealth; }
    protected double bossArmor(boolean awakened) { return awakened ? SaitamaConfig.I.springtideArmor : SaitamaConfig.I.tideArmor; }
    protected double bossDamage(boolean awakened) {
        return (awakened ? SaitamaConfig.I.springtideDamage : SaitamaConfig.I.tideDamage) * SaitamaConfig.I.tideDamageScale;
    }
    protected String transformAnim() { return "tide_awaken"; }
    protected int transformTicks() { return TRANSFORM_TICKS; }
    protected void dropTasks() { tasks.clear(); }

    /** Looks, stance and aura, once per tick. */
    protected void ambient(ServerLevel w) {
        if (tickCount % 20 == 0) AnimPacket.playEntity(this, wildLook() ? "tide_look_wild" : "tide_look");
        if (wild() && tickCount % 4 == 0) TideFx.splash(w, position().add(0, 0.3, 0), 3, 0.5, 0.12);
        if (wild() && tickCount % 24 == 0) TideFx.ripple(w, position(), 1.4);
    }

    protected void dodgeEffect(ServerLevel w, Vec3 side) {
        AnimPacket.playEntity(this, "tide_dodge");
        TideFx.trail(w, position(), position().add(side.scale(2.2)));
        TideFx.ripple(w, position(), 1.6);
    }

    // ---------------- health and armor ----------------

    public float virtualMaxHealth() {
        return (float) bossHealth(wild());
    }

    private float damageScale() { return 1024f / Math.max(1f, virtualMaxHealth()); }

    public float armorPoints() {
        return (float) bossArmor(wild());
    }

    @Override protected float getDamageAfterArmorAbsorb(DamageSource src, float amount) {
        if (!src.is(DamageTypeTags.BYPASSES_ARMOR)) {
            double k = SaitamaConfig.I.bossArmorConstant;
            amount *= (float) (k / (k + armorPoints()));
        }
        return amount * damageScale();
    }

    @Override public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypes.GENERIC_KILL)) return super.hurt(src, amount);
        if (phase() == TRANSFORMING) return false;
        if (!level().isClientSide && counterUntil > tickCount) {
            if (src.getDirectEntity() instanceof Projectile pr) { pr.discard(); return false; }
            if (src.getEntity() instanceof LivingEntity attacker && attacker != this && distanceTo(attacker) < 9) {
                counterUntil = 0;
                riposte(attacker);
                return false;
            }
        }
        if (!level().isClientSide && tryDodge(src)) return false;
        return super.hurt(src, amount);
    }

    /** Grabbed or knocked away by a skill: whatever he was doing is broken off, so he cannot act or dodge. */
    public void stagger(int ticks) {
        if (level().isClientSide) return;
        tasks.clear();
        counterUntil = 0;
        busyUntil = Math.max(busyUntil, tickCount + ticks);
        getNavigation().stop();
    }

    /** True just after a counter: the blow he answered does not throw him. */
    public boolean countering() { return tickCount < riposteUntil; }

    /** Between moves he can slip an attack and answer it. Environment damage is never dodged. */
    private boolean tryDodge(DamageSource src) {
        if (tickCount < busyUntil || tickCount < nextDodge || !isAlive()) return false;
        if (!(src.getEntity() instanceof LivingEntity attacker) || attacker == this) return false;
        if (random.nextDouble() >= SaitamaConfig.I.bossDodgeChance) return false;
        nextDodge = tickCount + 40;
        getNavigation().stop();
        face(attacker);
        Vec3 away = toward(attacker);
        Vec3 side = new Vec3(-away.z, 0, away.x).scale(random.nextBoolean() ? 0.9 : -0.9);
        setDeltaMovement(side.x, 0.25, side.z);
        hasImpulse = true;
        dodgeEffect((ServerLevel) level(), side);
        followUp(10, () -> { if (reaches(attacker, 6)) combo(attacker); });
        return true;
    }

    @Override public void die(DamageSource src) {
        if (phase() == BASE && !src.is(DamageTypes.GENERIC_KILL)) {
            setHealth(1f);
            if (!level().isClientSide) beginTransformation();
            return;
        }
        super.die(src);
        if (!level().isClientSide) {
            bar.removeAllPlayers();
            if (wild()) level().addFreshEntity(new ItemEntity(level(), getX(), getY() + 0.5, getZ(), new ItemStack(Items.NETHER_STAR, 3)));
        }
    }

    // ---------------- transformation ----------------

    private void beginTransformation() {
        ServerLevel w = (ServerLevel) level();
        entityData.set(PHASE, TRANSFORMING);
        tasks.clear();
        transformAge = 0;
        counterUntil = 0;
        getNavigation().stop();
        setTarget(null);
        setDeltaMovement(Vec3.ZERO);
        removeAllEffects();
        ServerPlayer nearest = null;
        for (ServerPlayer p : w.players()) {
            if (p.distanceToSqr(this) > 48 * 48) continue;
            PROTECTED.put(p.getUUID(), w.getGameTime() + transformTicks() + 10);
            if (nearest == null || p.distanceToSqr(this) < nearest.distanceToSqr(this)) nearest = p;
        }
        if (nearest != null) face(nearest);
        AnimPacket.playEntity(this, transformAnim());
        SaitamaParticleManager.sound(w, position(), SoundEvents.BEACON_DEACTIVATE, 3f, 0.5f);
    }

    protected void transformTick(ServerLevel w) {
        int t = ++transformAge;
        setDeltaMovement(Vec3.ZERO);
        Vec3 feet = position(), c = feet.add(0, 1, 0);
        if (t < 44 && t % 14 == 1) SaitamaParticleManager.sound(w, c, SoundEvents.WARDEN_HEARTBEAT, 3f, 0.6f);
        if (t == 20) say("The tide turns.");
        if (t >= 20 && t < SWAP_TICK && t % 10 == 0) TideFx.ripple(w, feet, 2 + (t - 20) * 0.05);
        if (t >= 44 && t < SWAP_TICK && t % 2 == 0) TideFx.whirlpool(w, feet, 2.5 + (t - 44) * 0.05, t);
        if (t >= 60 && t < SWAP_TICK && t % 3 == 0) {                    // water closes around the body
            TideFx.shell(w, c, 1.5, Math.min(1.0, (t - 60) / 50.0), t);
            if (t % 15 == 0) SaitamaParticleManager.sound(w, c, SoundEvents.CONDUIT_ACTIVATE, 2f, 0.6f + (t - 60) * 0.008f);
        }
        if (t == SWAP_TICK) {                                            // the shell bursts
            entityData.set(WILD_LOOK, true);
            SaitamaParticleManager.burst(w, ParticleTypes.FLASH, c, 2, 0.3, 0.3, 0.3, 0);
            TideFx.splash(w, c, 220, 1.6, 0.8);
            TideFx.column(w, feet, 8);
            for (int k = 0; k < 6; k++) TideFx.column(w, feet.add(Math.cos(k * 1.047) * 4, 0, Math.sin(k * 1.047) * 4), 4);
            TideFx.slam(w, feet, 8);
            SaitamaParticleManager.sound(w, c, ModSounds.THUNDER, 4f, 0.8f);
            SaitamaParticleManager.sound(w, c, SoundEvents.TRIDENT_RIPTIDE_3, 3f, 0.6f);
            EffectPackets.shakeNear(w, c, 2f, 30);
        }
        if (t >= SWAP_TICK && t < 180 && t % 8 == 0) {
            double r = 3 + (t - SWAP_TICK) * 0.3;
            TideFx.ripple(w, feet, r);
            for (int k = 0; k < 8; k++) {
                Vec3 out = new Vec3(Math.cos(k * Math.PI / 4), 0, Math.sin(k * Math.PI / 4));
                TideFx.wave(w, feet.add(out.scale(r * 0.5)), out, 2.2);
            }
        }
        if (t >= 150 && t % 3 == 0) TideFx.splash(w, c, 6, 0.5, 0.2);
        if (t == 190) say("SPRINGTIDE");
        if (t >= TRANSFORM_TICKS) finishTransformation();
    }

    protected void finishTransformation() {
        entityData.set(PHASE, SPRINGTIDE);
        entityData.set(WILD_LOOK, true);
        setNoGravity(false);
        setHealth(getMaxHealth());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.44);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        bar.setColor(BossEvent.BossBarColor.PINK);
        busyUntil = tickCount + 30;
        nextAbyss = tickCount + 160;
    }

    // ---------------- brain ----------------

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        ServerLevel w = (ServerLevel) level();
        bar.setProgress(Math.max(0f, Math.min(1f, getHealth() / getMaxHealth())));
        if (tickCount % 5 == 0) {
            String name = phase() == TRANSFORMING ? "???" : title(wild());
            bar.setName(Component.literal(name + "   " + Math.round(getHealth() / getMaxHealth() * virtualMaxHealth())
                    + " / " + Math.round(virtualMaxHealth()) + "   Armor " + Math.round(armorPoints())));
        }
        if (phase() == TRANSFORMING) { transformTick(w); return; }

        List<Task> due = new ArrayList<>();
        for (Iterator<Task> it = tasks.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.at() <= tickCount) { due.add(t); it.remove(); }
        }
        due.forEach(t -> t.run().run());

        ambient(w);
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || tickCount < busyUntil) return;
        double dist = distanceTo(target);
        if (tickCount % 5 == 0 && dist > 2.5) getNavigation().moveTo(target, wild() ? 1.25 : 1.1);
        if (dist > 18 && !wild()) return;
        chooseMove(w, target, dist);
    }

    protected void chooseMove(ServerLevel w, LivingEntity t, double dist) {
        face(t);
        if (wild()) {
            if (tickCount >= nextAbyss && dist < 16) abyssCrash(w, t);
            else if (dist > 9) { if (random.nextBoolean()) leviathanPalm(w, t); else hundredTides(w, t); }
            else {
                int r = random.nextInt(6);
                if (r < 2 && dist < 3.5) combo(t);
                else if (r < 3) maelstrom(w);
                else if (r < 5) hundredTides(w, t);
                else leviathanPalm(w, t);
            }
            return;
        }
        boolean rampage = getHealth() < getMaxHealth() * 0.6f;
        if (dist > 6) { if (rampage && random.nextInt(3) == 0) stomp(w, t); else breakerChain(w, t); return; }
        switch (random.nextInt(rampage ? 7 : 6)) {
            case 0, 1 -> { if (dist < 3.5) combo(t); else breakerChain(w, t); }
            case 2 -> breakerChain(w, t);
            case 3 -> undertow(w, t);
            case 4 -> risingSurf(w, t);
            case 5 -> slipstream(w);
            default -> stomp(w, t);
        }
    }

    // ---------------- helpers ----------------

    protected void later(int delay, Runnable r) { tasks.add(new Task(tickCount + delay, r)); }

    /** Stays committed until the chained move starts, so chooseMove cannot cut in. */
    protected void followUp(int delay, Runnable move) {
        busyUntil = Math.max(busyUntil, tickCount + delay + 1);
        later(delay, move);
    }

    protected void begin(String name, String anim, int busy) {
        busyUntil = tickCount + busy;
        getNavigation().stop();
        if (anim != null) AnimPacket.playEntity(this, anim);
        if (name != null) say(name);
    }

    protected void say(String text) {
        for (ServerPlayer p : ((ServerLevel) level()).players())
            if (p.distanceToSqr(this) < 40 * 40) EffectPackets.title(p, text, true);
    }

    protected void face(LivingEntity t) {
        Vec3 d = t.position().subtract(position());
        float yaw = (float) (Math.atan2(d.z, d.x) * 180 / Math.PI) - 90f;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    protected Vec3 toward(LivingEntity t) {
        Vec3 d = t.position().subtract(position());
        Vec3 f = new Vec3(d.x, 0, d.z);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    protected Vec3 front(LivingEntity t, double dist) { return position().add(toward(t).scale(dist)); }

    protected void dash(LivingEntity t, double speed) {
        face(t);
        Vec3 v = toward(t).scale(Math.min(speed, Math.max(0, distanceTo(t) - 1.2)));
        setDeltaMovement(v.x, 0.05, v.z);
        hasImpulse = true;
    }

    protected boolean reaches(LivingEntity t, double r) { return t.isAlive() && distanceTo(t) <= r; }

    private float power() { return (float) bossDamage(wild()); }

    /** True damage: ignores armor, enchantments and resistance. share = fraction of the move's damage. */
    protected void strike(LivingEntity t, float share) {
        if (!t.isAlive()) return;
        t.invulnerableTime = 0;
        t.hurt(new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(TRUE_DAMAGE), this), power() * share);
        swing(random.nextBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }

    protected List<LivingEntity> victims(Vec3 c, double r) {
        return level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(r), e ->
                e != this && e.isAlive() && e.position().distanceToSqr(c) <= r * r
                        && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e == getTarget() || e == getLastHurtByMob()));
    }

    protected void area(Vec3 c, double r, float share, double push, double lift) {
        for (LivingEntity e : victims(c, r)) {
            strike(e, share);
            KnockbackManager.launch(e, e.position().subtract(c), push, lift);
        }
    }

    protected static Vec3 mid(LivingEntity e) { return e.position().add(0, e.getBbHeight() * 0.6, 0); }

    // ---------------- Tide form ----------------

    protected void combo(LivingEntity t) {
        ServerLevel w = (ServerLevel) level();
        begin(null, null, wild() ? 34 : 42);
        int[] at = {0, 7, 14, 23};
        for (int i = 0; i < 4; i++) {
            int n = i;
            later(at[i], () -> { face(t); AnimPacket.playEntity(this, "tide_m1_" + n); });
            later(at[i] + (n == 3 ? 5 : 3), () -> {
                if (!reaches(t, 4)) return;
                strike(t, 0.25f);
                TideFx.strike(w, mid(t), toward(t), n == 3 ? 1.7 : 0.9, n % 2 == 0 ? 0.5 : -0.5);
                if (n == 3) {
                    KnockbackManager.launch(t, toward(t), 1.4, 0.7);
                    if (random.nextFloat() < 0.3f) followUp(14, () -> {          // chase the launched target
                        if (!reaches(t, 12)) return;
                        if (wild()) hundredTides(w, t); else breakerChain(w, t);
                    });
                }
            });
        }
    }

    private void rush(ServerLevel w, LivingEntity t, int from, int to, double speed) {
        for (int i = from; i < to; i++) later(i, () -> {
            Vec3 was = position();
            dash(t, speed);
            TideFx.trail(w, was, was.add(getDeltaMovement()));
        });
    }

    private void breakerChain(ServerLevel w, LivingEntity t) {
        begin("BREAKER CHAIN", "tide_breaker", 46);
        rush(w, t, 1, 9, 1.2);
        int[] hits = {9, 14, 18, 23, 28};
        for (int i = 0; i < hits.length; i++) {
            int n = i;
            later(hits[i], () -> {
                if (!reaches(t, 4.5)) return;
                face(t);
                KnockbackManager.hold(t, front(t, 1.6));
                strike(t, 0.12f);
                TideFx.strike(w, mid(t).add(0, (n % 2) * 0.4 - 0.2, 0), toward(t), 1.0, n * 1.3);
            });
        }
        later(34, () -> {
            if (!reaches(t, 5)) return;
            strike(t, 0.4f);
            TideFx.strike(w, mid(t), toward(t), 2.3, 1.57);
            TideFx.wave(w, t.position(), toward(t), 2.4);
            KnockbackManager.launch(t, toward(t), 2.6, 0.6);
            if (getHealth() < getMaxHealth() * 0.6f && random.nextFloat() < 0.4f)
                followUp(14, () -> { if (reaches(t, 12)) stomp(w, t); });
        });
    }

    private void undertow(ServerLevel w, LivingEntity t) {
        begin("UNDERTOW THROW", "tide_undertow", 40);
        rush(w, t, 1, 5, 1.2);
        later(6, () -> {
            if (!reaches(t, 5)) return;
            face(t);
            Vec3 dir = toward(t);
            for (int i = 0; i <= 10; i++) {
                int n = i;
                later(i, () -> {                                         // over the shoulder, front to back
                    if (!reaches(t, 8)) return;
                    double a = Math.PI * n / 10.0;
                    Vec3 to = position().add(dir.scale(Math.cos(a) * 1.5)).add(0, Math.sin(a) * 2.2, 0);
                    TideFx.streak(w, t.position().add(0, 1, 0), to.add(0, 1, 0));
                    KnockbackManager.hold(t, to);
                    if (n == 10) {
                        strike(t, 1f);
                        TideFx.slam(w, to, 3.5);
                        KnockbackManager.launch(t, dir.scale(-1), 0.3, 0.6);
                    }
                });
            }
        });
    }

    private void slipstream(ServerLevel w) {
        begin("SLIPSTREAM", "tide_slip", 34);
        counterUntil = tickCount + 30;
        for (int i = 0; i < 30; i += 6) later(i, () -> {
            if (counterUntil <= tickCount) return;
            TideFx.ripple(w, position(), 1.8);
            TideFx.foam(w, position().add(0, 0.2, 0), 5, 0.6);
        });
    }

    protected void riposte(LivingEntity t) {
        ServerLevel w = (ServerLevel) level();
        tasks.clear();
        begin("RIPOSTE!", "tide_riposte", 38);
        riposteUntil = tickCount + 30;
        Vec3 look = t.getViewVector(1f);
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() > 1e-4) blink(w, t.position().subtract(flat.normalize().scale(1.6)));
        face(t);
        for (int i = 1; i < 26; i++) later(i, () -> { if (reaches(t, 8)) KnockbackManager.hold(t, front(t, 1.5)); });
        later(7, () -> { if (reaches(t, 8)) { strike(t, 0.25f); TideFx.strike(w, mid(t), toward(t), 1.1, 0.2); } });
        later(11, () -> { if (reaches(t, 8)) { strike(t, 0.25f); TideFx.strike(w, mid(t), toward(t), 1.1, -2.9); } });
        later(27, () -> {
            if (!reaches(t, 8)) return;
            strike(t, 0.6f);
            TideFx.slam(w, t.position(), 3.5);
            KnockbackManager.launch(t, toward(t), 3.0, 0.9);
        });
    }

    private void risingSurf(ServerLevel w, LivingEntity t) {
        begin("RISING SURF", "tide_surf", 38);
        face(t);
        rush(w, t, 1, 5, 1.0);
        later(7, () -> {                                                  // low sweep
            TideFx.ripple(w, position(), 2.8);
            TideFx.crescent(w, position().add(toward(t)).add(0, 0.3, 0), 1.8, 3.14);
            if (!reaches(t, 3.5)) return;
            strike(t, 0.25f);
            KnockbackManager.launch(t, toward(t), 0.1, 0.45);
        });
        later(17, () -> {                                                 // rising knee into palm
            if (!reaches(t, 4.5)) return;
            face(t);
            strike(t, 0.75f);
            TideFx.column(w, t.position(), 4);
            TideFx.strike(w, mid(t), new Vec3(0, 1, 0), 1.8, 1.57);
            KnockbackManager.launch(t, toward(t), 0.2, 1.35);
        });
    }

    private void stomp(ServerLevel w, LivingEntity t) {
        begin("CRASHING TIDE", "tide_stomp", 46);
        later(10, () -> {
            face(t);
            Vec3 d = toward(t).scale(Math.min(8, distanceTo(t)) * 0.11);
            setDeltaMovement(d.x, 0.75, d.z);
            hasImpulse = true;
        });
        for (int i = 11; i < 24; i++) later(i, () -> TideFx.trail(w, position().subtract(getDeltaMovement()), position()));
        later(24, () -> { setDeltaMovement(0, -1.2, 0); hasImpulse = true; });
        later(27, () -> {
            TideFx.slam(w, position(), 5);
            area(position(), 5, 0.9f, 1.6, 0.8);
        });
    }

    // ---------------- Springtide ----------------

    private void leviathanPalm(ServerLevel w, LivingEntity t) {
        begin("LEVIATHAN PALM", "tide_leviathan", 50);
        face(t);
        for (int i = 2; i < 20; i++) {
            int n = i;
            later(i, () -> {
                if (n < 16) face(t);
                SaitamaParticleManager.gather(w, position().add(0, 1.0, 0), 2.4 - n * 0.08, 7, ModParticles.FOAM.get());
                if (n % 5 == 0) TideFx.ripple(w, position(), 1.5 + n * 0.1);
                if (n % 6 == 0) SaitamaParticleManager.sound(w, position(), SoundEvents.CONDUIT_AMBIENT_SHORT, 2.5f, 0.6f + n * 0.04f);
            });
        }
        later(22, () -> {
            Vec3 dir = Vec3.directionFromRotation(0, getYRot()), from = position();
            Set<UUID> done = new HashSet<>();
            TideFx.halo(w, from.add(dir.scale(1.2)).add(0, 1.3, 0), dir, 3.2);
            SaitamaParticleManager.sound(w, from, ModSounds.BOOM, 3f, 0.8f);
            EffectPackets.shakeNear(w, from, 2f, 24);
            for (int i = 0; i < 16; i++) {
                int s = i;
                later(i, () -> {
                    Vec3 at = from.add(dir.scale(1.5 + s * 1.5));
                    TideFx.wave(w, at, dir, 3.2 + s * 0.1);
                    TideFx.foam(w, at.add(0, 0.3, 0), 6, 1.2);
                    TideFx.splash(w, at.add(0, 1, 0), 10, 1.0, 0.25);
                    for (LivingEntity e : victims(at.add(0, 1, 0), 2.8))
                        if (done.add(e.getUUID())) {
                            strike(e, 1.2f);
                            KnockbackManager.launch(e, dir, 2.4, 0.7);
                        }
                });
            }
        });
    }

    private void maelstrom(ServerLevel w) {
        begin("MAELSTROM", "tide_maelstrom", 62);
        Vec3 c = position();
        later(8, () -> { setDeltaMovement(0, 0.65, 0); hasImpulse = true; });
        for (int i = 8; i < 40; i++) {
            int n = i;
            later(i, () -> {
                if (n > 14 && n < 36) { setDeltaMovement(0, 0.02, 0); hasImpulse = true; }
                TideFx.whirlpool(w, c, 9, n);
                if (n % 4 == 0)
                    for (LivingEntity e : victims(c, 9)) KnockbackManager.launch(e, c.subtract(e.position()), 0.45, 0.08);
                if (n % 7 == 0) SaitamaParticleManager.sound(w, c, SoundEvents.GENERIC_SWIM, 3f, 0.5f);
            });
        }
        later(40, () -> { setDeltaMovement(0, -1.4, 0); hasImpulse = true; });
        later(43, () -> {
            TideFx.column(w, c, 6);
            for (int k = 0; k < 5; k++) TideFx.column(w, c.add(Math.cos(k * 1.2566) * 5, 0, Math.sin(k * 1.2566) * 5), 2.7);
            TideFx.slam(w, c, 9);
            area(c, 9, 1f, 1.2, 1.3);
        });
    }

    private void blink(ServerLevel w, Vec3 dest) {
        Vec3 from = position();
        if (!level().noCollision(this, getBoundingBox().move(dest.subtract(from)))) return;
        TideFx.trail(w, from, dest);
        TideFx.splash(w, from.add(0, 1, 0), 16, 0.4, 0.2);
        teleportTo(dest.x, dest.y, dest.z);
        TideFx.splash(w, dest.add(0, 1, 0), 16, 0.4, 0.2);
        SaitamaParticleManager.sound(w, dest, SoundEvents.TRIDENT_RIPTIDE_1, 1.2f, 1.5f);
    }

    private void hundredTides(ServerLevel w, LivingEntity t) {
        begin("HUNDRED TIDES", "tide_blitz", 48);
        for (int i = 0; i < 7; i++) {
            int n = i;
            later(4 + i * 4, () -> {
                if (!reaches(t, 14)) return;
                double a = n * 2.4;
                blink(w, t.position().add(Math.cos(a) * 1.7, 0, Math.sin(a) * 1.7));
                face(t);
                KnockbackManager.hold(t, t.position());
                strike(t, 0.1f);
                TideFx.strike(w, mid(t), toward(t), 1.2, a);
            });
        }
        later(34, () -> {                                                 // heel drop
            if (!reaches(t, 5)) return;
            face(t);
            strike(t, 0.5f);
            TideFx.halo(w, mid(t), new Vec3(0, 1, 0), 2.8);
            TideFx.slam(w, t.position(), 4);
            KnockbackManager.launch(t, toward(t), 1.0, 0.4);
        });
    }

    private void abyssCrash(ServerLevel w, LivingEntity t) {
        nextAbyss = tickCount + 400;
        begin("ABYSS CRASH", "tide_abyss", 68);
        later(10, () -> {
            face(t);
            Vec3 d = t.position().subtract(position());
            setDeltaMovement(d.x / 18.0, 1.25, d.z / 18.0);
            hasImpulse = true;
            TideFx.slam(w, position(), 3);
        });
        for (int i = 11; i < 28; i++) {
            int n = i;
            later(i, () -> {
                TideFx.trail(w, position().subtract(getDeltaMovement()), position());
                if (n % 5 == 0) TideFx.halo(w, position().add(0, 1, 0), new Vec3(0, 1, 0), 2.0);
            });
        }
        later(28, () -> { setDeltaMovement(0, -1.8, 0); hasImpulse = true; });
        later(32, () -> {
            Vec3 c = position();
            TideFx.slam(w, c, 11);
            TideFx.slam(w, c, 6);
            TideFx.column(w, c, 7);
            for (int k = 0; k < 8; k++) {
                Vec3 out = new Vec3(Math.cos(k * Math.PI / 4), 0, Math.sin(k * Math.PI / 4));
                TideFx.wave(w, c.add(out.scale(2.5)), out, 3.0);
            }
            SaitamaParticleManager.sound(w, c, ModSounds.BOOM, 3f, 0.5f);
            EffectPackets.shakeNear(w, c, 2.5f, 36);
            area(c, 11, 1.4f, 2.6, 1.2);
        });
    }

    // ---------------- persistence, boss bar ----------------

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", phase());
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getInt("BossPhase") != BASE) {          // saved mid-transformation: finish it
            entityData.set(PHASE, SPRINGTIDE);
            entityData.set(WILD_LOOK, true);
            float health = tag.getInt("BossPhase") == SPRINGTIDE ? getHealth() : getMaxHealth();
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.44);
            setNoGravity(false);
            setHealth(health);
            bar.setColor(BossEvent.BossBarColor.PINK);
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bar.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bar.removePlayer(p); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource src) { return false; }
}
