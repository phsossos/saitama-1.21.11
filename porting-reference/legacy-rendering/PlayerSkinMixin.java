package com.saitama.tsb.mixin;

import com.saitama.tsb.client.SaitamaAnimations;
import com.saitama.tsb.client.TideLayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Players who play Lam Trieu are drawn with that skin and the wide-arm model it was painted for. */
@Mixin(AbstractClientPlayer.class)
public abstract class PlayerSkinMixin {
    @Inject(method = "getSkinTextureLocation", at = @At("HEAD"), cancellable = true)
    private void saitama$tideSkin(CallbackInfoReturnable<ResourceLocation> cir) {
        Boolean wild = SaitamaAnimations.tideLook(((AbstractClientPlayer) (Object) this).getId());
        if (wild != null) cir.setReturnValue(wild ? TideLayer.SKIN_WILD : TideLayer.SKIN);
    }

    @Inject(method = "getModelName", at = @At("HEAD"), cancellable = true)
    private void saitama$tideModel(CallbackInfoReturnable<String> cir) {
        if (SaitamaAnimations.tideLook(((AbstractClientPlayer) (Object) this).getId()) != null) cir.setReturnValue("default");
    }
}
