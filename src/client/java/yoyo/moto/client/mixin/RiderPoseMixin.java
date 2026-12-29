package yoyo.moto.client.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yoyo.moto.MotoEntity;
import yoyo.moto.client.RiderPose;

/** 騎車姿勢：手伸到把手、腳踩在腳踏。上半身往前趴在 RiderLeanMixin。 */
@Mixin(HumanoidModel.class)
public abstract class RiderPoseMixin {
    @Shadow @Final public ModelPart head, hat, rightArm, leftArm, rightLeg, leftLeg;
    @Unique private boolean yoyoMoto$changed;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void yoyoMoto$pose(LivingEntity e, float a, float b, float c, float yaw, float pitch, CallbackInfo ci) {
        if (e.getVehicle() instanceof MotoEntity) {
            RiderPose.apply(head, hat, rightArm, leftArm, rightLeg, leftLeg);
            yoyoMoto$changed = true;
        } else if (yoyoMoto$changed) {
            rightLeg.yScale = leftLeg.yScale = 1;
            head.zRot = hat.zRot = 0;
            yoyoMoto$changed = false;
        }
    }
}
