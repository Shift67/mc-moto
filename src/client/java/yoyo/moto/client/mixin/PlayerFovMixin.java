package yoyo.moto.client.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yoyo.moto.client.NitroClient;

@Mixin(AbstractClientPlayer.class)
public abstract class PlayerFovMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void yoyoMoto$nitroFov(CallbackInfoReturnable<Float> cir) {
        float k = NitroClient.fovFactor((AbstractClientPlayer) (Object) this);
        if (k != 1) cir.setReturnValue(cir.getReturnValueF() * k);
    }
}
