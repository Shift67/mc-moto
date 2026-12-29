package yoyo.moto;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class MotoKeyItem extends Item {
    public MotoKeyItem(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp && !sp.isSpectator()) {
            toggle(sp);
            sp.getCooldowns().addCooldown(this, 8); // 防止按住右鍵一直收放
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** 車在附近就收起來，不在就叫到腳下並騎上去。 */
    public static void toggle(ServerPlayer p) {
        MotoState state = MotoState.get(p.server);
        MotoState.Data d = state.peek(p.getUUID());
        if (d == null) {
            p.displayClientMessage(Component.translatable("msg.yoyo-moto.no_moto"), true);
            return;
        }
        state.setDirty();
        MotoEntity now = Moto.findActive(p.server, d);
        if (now != null && (p.getVehicle() == now
                || now.level() == p.level() && now.distanceTo(p) <= MotoConfig.local.recallDistance())) {
            Moto.fx(Moto.FX_STORE, now, null);
            now.vanish();
            d.active = null;
            p.displayClientMessage(Component.translatable("msg.yoyo-moto.stored"), true);
            return;
        }
        MotoEntity fresh = new MotoEntity(Moto.MOTO, p.level());
        fresh.setup(p, d);
        if (!fresh.fits()) {
            p.displayClientMessage(Component.translatable("msg.yoyo-moto.no_space"), true);
            return;
        }
        if (p.isPassenger()) p.stopRiding();
        if (now != null) now.vanish();
        d.active = fresh.getUUID(); // 停在沒載入區塊的舊車，之後載入時對不上這個 UUID 就會消失
        p.serverLevel().addFreshEntity(fresh);
        p.startRiding(fresh, true);
        Moto.fx(Moto.FX_SUMMON, fresh, null);
    }
}
