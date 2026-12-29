package yoyo.moto.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yoyo.moto.Paver;

/** 把水或岩漿原封不動放回去時，不讓它流動或跟旁邊的液體起反應。 */
@Mixin(LiquidBlock.class)
public class LiquidBlockMixin {
    @Inject(method = "onPlace", at = @At("HEAD"), cancellable = true)
    private void yoyoMoto$quiet(BlockState s, Level l, BlockPos p, BlockState old, boolean moved, CallbackInfo ci) {
        if (!l.isClientSide && Paver.restoring) ci.cancel();
    }
}
