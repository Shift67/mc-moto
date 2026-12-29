package yoyo.moto.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yoyo.moto.MotoEntity;
import yoyo.moto.client.RiderPose;

@Mixin(PlayerRenderer.class)
public abstract class RiderLeanMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V", at = @At("TAIL"))
    private void yoyoMoto$lean(AbstractClientPlayer p, PoseStack ps, float age, float bodyYaw, float dt, CallbackInfo ci) {
        if (p.getVehicle() instanceof MotoEntity m) RiderPose.lean(m, ps, dt);
    }
}
