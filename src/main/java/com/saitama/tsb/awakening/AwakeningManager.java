package com.saitama.tsb.awakening;

import com.saitama.tsb.ability.AbilityManager;
import com.saitama.tsb.combat.TaskScheduler;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.network.StateSyncPacket;
import com.saitama.tsb.progression.SaitamaProgression;
import com.saitama.tsb.network.SaitamaNetwork;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AwakeningManager {
    private static final Map<UUID, AwakeningData> DATA = new HashMap<>();

    public static AwakeningData get(ServerPlayer p) { return DATA.computeIfAbsent(p.getUUID(), k -> new AwakeningData()); }
    public static AwakeningData peek(ServerPlayer p) { return DATA.get(p.getUUID()); }

    public static void remove(ServerPlayer p) {
        TaskScheduler.cancel(p.getUUID());
        DATA.remove(p.getUUID());
    }

    public static void onDeath(ServerPlayer p) {
        TaskScheduler.cancel(p.getUUID());
        AwakeningData d = DATA.get(p.getUUID());
        if (d != null && d.enabled) {
            d.reset();
            d.enabled = true;
            d.kj = SaitamaProgression.isKj(p);
            d.tide = SaitamaProgression.isTide(p);
            sync(p);
        }
    }

    public static void enable(ServerPlayer p) {
        AwakeningData d = get(p);
        d.enabled = true; d.dirty = true;
        d.kj = SaitamaProgression.isKj(p);
        d.tide = SaitamaProgression.isTide(p);
        if (!d.tide) com.saitama.tsb.network.AnimPacket.play(p, "tide_look_off");
        sync(p);
    }

    public static void disable(ServerPlayer p) {
        TaskScheduler.cancel(p.getUUID());
        AwakeningData d = get(p);
        d.reset(); d.enabled = false;
        com.saitama.tsb.network.AnimPacket.play(p, "tide_look_off");
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        sync(p);
    }

    public static void reset(ServerPlayer p) {
        TaskScheduler.cancel(p.getUUID());
        AwakeningData d = get(p);
        boolean en = d.enabled;
        d.reset(); d.enabled = en;
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        sync(p);
    }

    public static boolean isReady(AwakeningData d) {
        return d.awakening >= SaitamaConfig.I.awakeningRequiredPoints;
    }

    /** True while a mod skill is dealing its own hit, so the global damage listener does not count it twice. */
    public static boolean ownHit;

    public static void addDamage(ServerPlayer p, double amount) {
        AwakeningData d = peek(p);
        if (d == null || !d.enabled) return;
        if (d.serious) {
            if (d.kj) { d.seriesDamage += Math.min(100, amount); d.dirty = true; }
            return;
        }
        int req = SaitamaConfig.I.awakeningRequiredPoints;
        d.awakening = Math.min(req, d.awakening + Math.min(40, amount) * SaitamaConfig.I.awakeningGainMultiplier);
        d.dirty = true;
        if (d.awakening >= req && !d.readyAnnounced) {
            d.readyAnnounced = true;
            EffectPackets.title(p, d.tide ? "SPRINGTIDE READY!" : d.kj ? "20 SERIES READY!" : "SERIOUS MODE READY!", true);
        }
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            AwakeningData d = DATA.get(p.getUUID());
            if (d == null || !d.enabled) continue;
            if (d.counterUntil >= 0 && now > d.counterUntil) {
                d.counterUntil = -1;
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                p.displayClientMessage(Component.literal("Death Counter expired"), true);
            }
            com.saitama.tsb.combat.DefenseManager.tick(p, d, now);
            if (d.serious && d.kj) endSeriesIfDone(p, d, now);
            if (d.tide) com.saitama.tsb.ability.TideAbilities.tick(p, d, now);
            if (d.kj && now % 20 == 0) com.saitama.tsb.network.AnimPacket.play(p, "kj_stance");
            if (d.dirty || now % 10 == 0) {
                d.dirty = false;
                sync(p);
            }
        }
    }

    /** 20 Series ends when its moves are spent, or when its time runs out. Never in the middle of a move. */
    private static void endSeriesIfDone(ServerPlayer p, AwakeningData d, long now) {
        if (now % 20 == 0) d.dirty = true;
        if (now < d.busyUntil || now < d.cutsceneUntil) return;
        boolean threeSpent = (d.seriesUsed & 7) == 7;
        if (threeSpent && d.flexUntil == 0) {
            // Flex Works already earned: 20 more seconds to use it. Otherwise revert at once.
            d.flexUntil = d.seriesDamage >= SaitamaConfig.I.kjFlexDamageRequired ? now + 400 : now;
        }
        if (now >= d.seriesUntil || (d.flexUntil != 0 && now >= d.flexUntil)) {
            SeriousModeManager.end(p);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("20 Series ended"), true);
        }
    }

    public static void sync(ServerPlayer p) {
        AwakeningData d = get(p);
        int[] rem = new int[5], tot = new int[5];
        AbilityManager.fillCooldowns(d, p.getServer().getTickCount(), rem, tot);
        SaitamaNetwork.send(p, new StateSyncPacket(d.enabled, d.serious, d.serious && (d.kj || d.tide) ? (int) Math.max(0, (d.seriesUntil - p.getServer().getTickCount()) / 20) : (int) d.awakening,
                !d.serious ? SaitamaConfig.I.awakeningRequiredPoints : d.kj ? SaitamaConfig.I.kjSeriesSeconds
                        : d.tide ? SaitamaConfig.I.tidePowerFormSeconds : SaitamaConfig.I.awakeningRequiredPoints, rem, tot,
                SaitamaProgression.getLevel(p), SaitamaProgression.getXp(p),
                SaitamaProgression.getXpToNext(p), SaitamaProgression.getKills(p),
                SaitamaProgression.getIronHearts(p), AbilityManager.flags(d), (int) d.seriesDamage));
    }
}
