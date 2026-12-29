package yoyo.moto;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class ModItems {
    static final List<Item> ALL = new ArrayList<>();

    public static final Item MOTO = add("moto", new MotoItem(new Item.Properties().stacksTo(1)));
    public static final Item KEY = add("moto_key", new MotoKeyItem(new Item.Properties().stacksTo(1)));
    public static final Item CAN_EMPTY = add("fuel_can_empty", new Item(new Item.Properties().stacksTo(16)));
    public static final Item CAN_FULL = add("fuel_can_full", new Item(new Item.Properties().stacksTo(16)));
    public static final Item SEA_CORE = add("sea_core", new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final Item LAVA_CORE = add("lava_core", new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    static {
        for (String part : new String[]{"engine_piston", "cylinder", "crankshaft", "gearbox", "ignition", "engine",
            "frame", "exhaust", "wheel", "front_fork", "fuel_tank", "fairing", "seat",
            "metal_sheet", "steel_tube", "painted_panel", "black_leather", "spring", "gear", "spark_plug", "radiator",
            "crankcase", "shock_absorber", "brake_disc", "handlebar", "headlight", "muffler"})
            add(part, new Item(new Item.Properties()));
    }

    private static Item add(String name, Item item) {
        ALL.add(item);
        return Registry.register(BuiltInRegistries.ITEM, Moto.id(name), item);
    }

    static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Moto.id("items"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.yoyo-moto")).icon(() -> new ItemStack(MOTO))
            .displayItems((p, out) -> ALL.forEach(out::accept)).build());
    }

    /** 組裝好的整台車：用了就永久綁定，並送一把鑰匙。 */
    static class MotoItem extends Item {
        MotoItem(Properties p) { super(p); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp) {
                MotoState st = MotoState.get(sp.server);
                if (st.peek(sp.getUUID()) != null) {
                    sp.displayClientMessage(Component.translatable("msg.yoyo-moto.already_owned"), true);
                    return InteractionResultHolder.fail(stack);
                }
                st.create(sp.getUUID());
                stack.shrink(1);
                ItemStack key = new ItemStack(KEY);
                sp.displayClientMessage(Component.translatable("msg.yoyo-moto.bound"), true);
                ServerPlayNetworking.send(sp, Moto.PKT_HELP, PacketByteBufs.empty());
                if (stack.isEmpty()) return InteractionResultHolder.success(key);
                if (!sp.getInventory().add(key)) sp.drop(key, false);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}
