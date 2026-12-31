package com.saitama.tsb.sound;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Uses vanilla sounds so a resource pack can replace them (override the vanilla events). */
public final class ModSounds {
    public static final SoundEvent PUNCH = SoundEvents.PLAYER_ATTACK_STRONG;
    public static final SoundEvent HEAVY = SoundEvents.GENERIC_EXPLODE;
    public static final SoundEvent WIND = SoundEvents.ENDER_DRAGON_FLAP;
    public static final SoundEvent IMPACT = SoundEvents.LIGHTNING_BOLT_IMPACT;
    public static final SoundEvent BOOM = SoundEvents.WARDEN_SONIC_BOOM;
    public static final SoundEvent THUNDER = SoundEvents.LIGHTNING_BOLT_THUNDER;
    public static final SoundEvent SWEEP = SoundEvents.PLAYER_ATTACK_SWEEP;
    public static final SoundEvent CRIT = SoundEvents.PLAYER_ATTACK_CRIT;
    public static final SoundEvent KNOCKBACK = SoundEvents.PLAYER_ATTACK_KNOCKBACK;
    private ModSounds() {}
}
