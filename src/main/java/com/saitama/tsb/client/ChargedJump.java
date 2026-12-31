package com.saitama.tsb.client;

import com.saitama.tsb.combat.JumpPower;
import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Hold jump to fill the bar, release to jump. A quick tap is an ordinary jump. */
public final class ChargedJump {
    private static int ticks;
    private static double pending;      // upward speed for the jump happening this tick

    private ChargedJump() {}

    public static void input(LocalPlayer p, Input input) {
        pending = 0;
        if (!usable(p)) { ticks = 0; return; }
        if (input.jumping) {
            ticks = Math.min(JumpPower.FULL_TICKS, ticks + 1);
            input.jumping = false;                      // stay on the ground while the bar fills
        } else if (ticks > 0) {
            if (ticks > JumpPower.TAP_TICKS) pending = JumpPower.velocityFor(JumpPower.height(ClientState.level, ticks));
            ticks = 0;
            input.jumping = true;                       // the normal jump happens now; boost() raises it
        }
    }

    private static boolean usable(LocalPlayer p) {
        return SaitamaConfig.I.enableChargedJump && ClientState.enabled && Minecraft.getInstance().screen == null
                && p.onGround() && !p.isInWater() && !p.isInLava() && !p.onClimbable() && !p.isPassenger()
                && !p.getAbilities().flying && !CutsceneDirector.active();
    }

    /** Called from the jump event, right after vanilla set the jump speed. */
    public static void boost(LivingEntity e) {
        if (pending <= 0 || e != Minecraft.getInstance().player) return;
        Vec3 v = e.getDeltaMovement();
        e.setDeltaMovement(v.x, pending, v.z);
        pending = 0;
    }

    public static void render(GuiGraphics ctx) {
        if (ticks <= 0 || Minecraft.getInstance().options.hideGui) return;
        int cx = ctx.guiWidth() / 2, y = ctx.guiHeight() / 2 + 14, w = 70;
        float f = Math.max(0, (ticks - JumpPower.TAP_TICKS) / (float) (JumpPower.FULL_TICKS - JumpPower.TAP_TICKS));
        int colour = f >= 1 ? 0xFFFF5A3C : f > 0.5f ? 0xFFFFC93C : 0xFF4CE07A;
        ctx.fill(cx - w / 2 - 1, y - 1, cx + w / 2 + 1, y + 6, 0xAA000000);
        ctx.fill(cx - w / 2, y, cx - w / 2 + Math.round(w * f), y + 5, colour);
        String label = Math.round(JumpPower.height(ClientState.level, ticks)) + " block" + (f >= 1 ? "  MAX" : "");
        ctx.drawCenteredString(Minecraft.getInstance().font, label, cx, y + 9, 0xFFFFFFFF);
    }

    public static void reset() { ticks = 0; pending = 0; }
}
