package yoyo.moto;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.List;

/**
 * 鋪在水面或岩漿上的暫時路面。原本是什麼方塊直接記在方塊狀態裡，跟區塊一起存檔，
 * 所以不管當機、強制關閉還是區塊卸載，看到這個方塊就知道要變回什麼。
 * ORIGINAL 的編號會寫進存檔，只能往後加，不能改順序。
 */
public class PavingBlock extends Block {
    public static final IntegerProperty ORIGINAL = IntegerProperty.create("original", 0, 47);

    private static final List<BlockState> WATERS = new ArrayList<>(), LAVAS = new ArrayList<>();
    static {
        for (int i = 0; i < 16; i++) LAVAS.add(Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, i));
        for (int i = 0; i < 16; i++) WATERS.add(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, i));
        WATERS.add(Blocks.SEAGRASS.defaultBlockState());
        for (DoubleBlockHalf h : new DoubleBlockHalf[]{DoubleBlockHalf.LOWER, DoubleBlockHalf.UPPER})
            WATERS.add(Blocks.TALL_SEAGRASS.defaultBlockState().setValue(TallSeagrassBlock.HALF, h));
        for (int i = 0; i <= 25; i++) WATERS.add(Blocks.KELP.defaultBlockState().setValue(KelpBlock.AGE, i));
        WATERS.add(Blocks.KELP_PLANT.defaultBlockState());
        for (boolean down : new boolean[]{true, false}) WATERS.add(Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, down));
    }

    public static final PavingBlock ICE = Registry.register(BuiltInRegistries.BLOCK, Moto.id("sea_ice"), new PavingBlock(WATERS,
        Properties.of().mapColor(MapColor.ICE).strength(-1, 3600000).noLootTable().noOcclusion().sound(SoundType.GLASS)
            .pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));

    /** 亮度跟岩漿一樣，鋪路和恢復時才不用重算光照。 */
    public static final PavingBlock ROAD = Registry.register(BuiltInRegistries.BLOCK, Moto.id("lava_road"), new PavingBlock(LAVAS,
        Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().noOcclusion().sound(SoundType.STONE).lightLevel(s -> 15)
            .pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));

    private final List<BlockState> originals;

    private PavingBlock(List<BlockState> originals, Properties p) { super(p); this.originals = originals; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ORIGINAL); }

    /** 這個方塊能不能換成路面；不能就是 null。 */
    public BlockState cover(BlockState s) {
        int i = originals.indexOf(s);
        return i < 0 ? null : defaultBlockState().setValue(ORIGINAL, i);
    }
    public BlockState original(BlockState s) { return originals.get(Math.min(s.getValue(ORIGINAL), originals.size() - 1)); }

    @Override public boolean skipRendering(BlockState s, BlockState next, Direction d) { return next.is(this) || super.skipRendering(s, next, d); }

    /** 創造模式也不能打掉，不然原本的水會不見。 */
    static void register() { PlayerBlockBreakEvents.BEFORE.register((l, p, pos, s, be) -> !(s.getBlock() instanceof PavingBlock)); }
}
