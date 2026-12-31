package com.saitama.tsb.ability;

import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.awakening.SeriousModeManager;
import com.saitama.tsb.combat.CooldownManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.progression.SaitamaProgression;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

public final class AbilityManager {
    public static final Ability[] NORMAL = {
            new NormalPunchAbility(), new ConsecutivePunchesAbility(), new ShoveAbility(), new UppercutAbility()};
    public static final Ability[] SERIOUS = {
            new DeathCounterAbility(), new TableFlipAbility(), new SeriousPunchAbility(), new OmniDirectionalPunchAbility()};

    public static final Ability TIME = new TimeChangerAbility();
    public static final int TIME_SLOT = 4;

    public static void useSlot(ServerPlayer p, int slot) {
        SaitamaConfig cfg = SaitamaConfig.I;
        AwakeningData d = AwakeningManager.peek(p);
        if (!cfg.enableSaitamaMode || d == null || !d.enabled || slot < 0 || slot > TIME_SLOT) return;
        if (!p.isAlive() || p.isSpectator()) return;
        long now = p.getServer().getTickCount();
        if (now - d.lastRequest < 3) return;          // anti packet-spam
        d.lastRequest = now;
        if (now < d.busyUntil || d.blocking) return;
        Ability a = slot == TIME_SLOT ? TIME : set(d)[slot];
        if (slot == TIME_SLOT && SaitamaProgression.getLevel(p) < cfg.timeChangerUnlockLevel) {
            p.displayClientMessage(Component.literal("TIME CHANGER unlocks at Saitama Lv." + cfg.timeChangerUnlockLevel), true);
            return;
        }
        if (!CooldownManager.ready(d, a.id(), now)) {
            p.displayClientMessage(Component.literal(a.displayName() + " cooldown: "
                    + String.format("%.1f", CooldownManager.remaining(d, a.id(), now) / 20.0) + "s"), true);
            return;
        }
        if (!a.canActivate(p)) {
            p.displayClientMessage(Component.literal(a.displayName() + ": no valid target"), true);
            return;
        }
        // Springtide is a timed form: using its moves does not end it
        boolean ultimate = slot != TIME_SLOT && d.serious && !d.tide;
        boolean redTitle = slot != TIME_SLOT && d.serious;
        if (ultimate && d.kj) {
            // 20 Series: each move once; the fourth needs damage dealt first and ends the mode
            if ((d.seriesUsed & (1 << slot)) != 0) return;
            if (slot == 3 && d.seriesDamage < cfg.kjFlexDamageRequired) {
                p.displayClientMessage(Component.literal("Deal " + cfg.kjFlexDamageRequired + " damage first (" + (int) d.seriesDamage + ")"), true);
                return;
            }
            d.seriesUsed |= 1 << slot;
            if (slot == 3) SeriousModeManager.end(p);
        } else if (ultimate) SeriousModeManager.end(p);       // any Awakening skill ends Serious Mode
        CooldownManager.start(d, a.id(), a.cooldownTicks(), now);
        float stretch = com.saitama.tsb.combat.Timing.of(a.id());
        d.busyUntil = now + Math.round(a.busyTicks() * stretch);
        d.dirty = true;
        EffectPackets.title(p, a.displayName() + "!", redTitle);
        AnimPacket.play(p, a.id());
        com.saitama.tsb.combat.TaskScheduler.stretched(stretch, () -> a.activate(p));
    }

    private static Ability[] set(AwakeningData d) {
        if (d.tide) return d.serious ? TideAbilities.SPRINGTIDE : TideAbilities.CALM;
        if (d.kj) return d.serious ? KjAbilities.ULTIMATE : KjAbilities.NORMAL;
        return d.serious ? SERIOUS : NORMAL;
    }

    /** bit 0: playing KJ; bits 1-4: skill slot locked or spent; bit 5: playing Lam Trieu. */
    public static int flags(AwakeningData d) {
        if (d.tide) return 1 << 5;
        if (!d.kj) return 0;
        int locked = d.serious ? d.seriesUsed : 0;
        if (d.serious && d.seriesDamage < SaitamaConfig.I.kjFlexDamageRequired) locked |= 1 << 3;
        return 1 | (locked << 1);
    }

    public static void fillCooldowns(AwakeningData d, long now, int[] rem, int[] tot) {
        Ability[] set = set(d);
        for (int i = 0; i < 4; i++) {
            rem[i] = CooldownManager.remaining(d, set[i].id(), now);
            tot[i] = d.cooldownTotal.getOrDefault(set[i].id(), set[i].cooldownTicks());
        }
        rem[TIME_SLOT] = CooldownManager.remaining(d, TIME.id(), now);
        tot[TIME_SLOT] = d.cooldownTotal.getOrDefault(TIME.id(), TIME.cooldownTicks());
    }
}
