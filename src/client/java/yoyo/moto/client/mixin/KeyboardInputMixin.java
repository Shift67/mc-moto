package yoyo.moto.client.mixin;

import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yoyo.moto.client.NitroClient;

/** 只有騎這台車時才把跳躍鍵拿來噴氮氣，其他時候完全不碰。 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void yoyoMoto$jumpIsNitro(boolean slow, float factor, CallbackInfo ci) {
        if (NitroClient.captureJump(jumping)) jumping = false;
    }
}
