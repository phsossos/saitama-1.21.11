package com.saitama.tsb.mixin;

import com.saitama.tsb.client.CutsceneDirector;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves only the rendered camera during a cutscene; the player and server are unaffected. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("TAIL"))
    private void saitama$cutscene(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
                                  float partialTick, CallbackInfo ci) {
        CutsceneDirector.Frame f = CutsceneDirector.frame(partialTick);
        if (f == null) return;
        setRotation(f.yaw(), f.pitch());
        setPosition(f.position());
    }
}
