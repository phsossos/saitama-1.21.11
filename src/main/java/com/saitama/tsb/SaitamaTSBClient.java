package com.saitama.tsb;

import com.saitama.tsb.client.*;
import com.saitama.tsb.entity.ModEntities;
import com.saitama.tsb.network.SkillPackets;
import com.saitama.tsb.network.SaitamaClientNetwork;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;

/** Client entrypoint. Rendering, key input and custom payload handlers are initialized here. */
public final class SaitamaTSBClient implements ClientModInitializer {
    private static boolean lastAttackDown;
    private static boolean lastBlockDown;

    @Override
    public void onInitializeClient() {
        SaitamaKeyBindings.register();

        EntityRendererRegistry.register(ModEntities.LAM_TRIEU, TideRenderer::new);
        TideParticles.register();
        SaitamaClientNetwork.register();

        HudElementRegistry.addLast(SaitamaTSB.id("saitama_hud"), (graphics, deltaTracker) -> {
            float partial = deltaTracker.getGameTimeDeltaPartialTick(false);
            SaitamaHUD.render(graphics, partial);
            ChargedJump.render(graphics);
            UltTitle.render(graphics, partial);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(DomainRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> resetClientState());
    }

    private static void tick(Minecraft mc) {
        if (mc.isPaused()) return;
        ClientState.tick();
        CameraShake.tick();
        ScreenEffects.tick();
        SaitamaAnimations.tick();
        CutsceneDirector.tick();
        UltTitle.tick();
        DomainRenderer.tick();

        if (mc.player == null) {
            lastAttackDown = false;
            lastBlockDown = false;
            return;
        }

        boolean active = mc.screen == null && ClientState.enabled;
        while (SaitamaKeyBindings.HUD.consumeClick()) ClientState.hud = !ClientState.hud;
        while (SaitamaKeyBindings.SERIOUS.consumeClick()) {
            if (active) SaitamaClientNetwork.sendToServer(new SkillPackets.SeriousActivateC2S());
        }
        for (int i = 0; i < 4; i++) {
            final int slot = i;
            while (SaitamaKeyBindings.SKILLS[slot].consumeClick()) {
                if (active) SaitamaClientNetwork.sendToServer(new SkillPackets.SkillRequestC2S(slot));
            }
        }
        while (SaitamaKeyBindings.TIME.consumeClick()) {
            if (active) SaitamaClientNetwork.sendToServer(new SkillPackets.SkillRequestC2S(4));
        }

        boolean blockDown = active && ClientState.kj && SaitamaKeyBindings.BLOCK.isDown();
        if (blockDown != lastBlockDown) SaitamaClientNetwork.sendToServer(new SkillPackets.BlockC2S(blockDown));
        lastBlockDown = blockDown;

        boolean attackDown = mc.options.keyAttack.isDown();
        if (attackDown && !lastAttackDown && active) {
            boolean lookingAtBlock = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
            if (!lookingAtBlock || !mc.player.onGround()) SaitamaClientNetwork.sendToServer(new SkillPackets.M1RequestC2S());
        }
        lastAttackDown = attackDown;
    }

    private static void resetClientState() {
        lastAttackDown = false;
        lastBlockDown = false;
        ClientState.reset();
        CutsceneDirector.stop();
        SaitamaAnimations.reset();
        ChargedJump.reset();
        UltTitle.reset();
        DomainRenderer.reset();
    }
}
