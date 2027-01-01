package com.saitama.tsb.client;

import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.network.StateSyncPacket;

/** Client-only packet handling; never loaded on a dedicated server. */
public final class ClientPacketHandlers {
    public static void state(StateSyncPacket s) { ClientState.apply(s); }

    public static void anim(AnimPacket a) {
        if (a.anim().equals("tide_awaken") || a.anim().equals("kj_awaken")) {   // everyone close by watches a boss transform
            var mc = net.minecraft.client.Minecraft.getInstance();
            var boss = mc.level == null ? null : mc.level.getEntity(a.entityId());
            // players use kj_awaken too: only the KJ boss starts this camera for onlookers
            if (a.anim().equals("kj_awaken") && !(boss instanceof com.saitama.tsb.entity.KjBossEntity)) boss = null;
            if (boss != null && mc.player != null && mc.player.distanceTo(boss) < 48) CutsceneDirector.startOn(a.anim(), boss);
        }
        SaitamaAnimations.start(a.entityId(), a.anim());
    }

    public static void effect(EffectPackets.EffectS2C p) {
        switch (p.kind()) {
            case EffectPackets.SHAKE -> CameraShake.start(p.value(), p.ticks());
            case EffectPackets.FLASH -> ScreenEffects.flash(p.value(), p.ticks());
            case EffectPackets.TITLE -> ScreenEffects.title(p.text(), p.value() > 0.5f, p.ticks());
            default -> { }
        }
    }
}
