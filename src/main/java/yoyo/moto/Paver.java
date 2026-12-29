package yoyo.moto;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import yoyo.moto.core.Paving;

import java.util.HashMap;
import java.util.Map;

/** 在伺服器上鋪路面和恢復。只在記憶體裡記到期時間；原本的方塊記在方塊狀態裡。 */
public class Paver {
    /** 不更新鄰居：旁邊的水不會流、海草不會斷。 */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Map<ServerLevel, Paving> ALL = new HashMap<>();
    /** 從存檔裡撿到、沒人管的路面累計幾塊。 */
    public static int orphans;

    private static Paving of(ServerLevel l) { return ALL.computeIfAbsent(l, k -> new Paving()); }
    public static int count(ServerLevel l) { return of(l).size(); }

    static void register() {
        PavingBlock.register();
        ServerChunkEvents.CHUNK_LOAD.register(Paver::findOrphans);
        ServerChunkEvents.CHUNK_UNLOAD.register((l, c) -> {
            long id = c.getPos().toLong();
            of(l).forget(p -> ChunkPos.asLong(BlockPos.getX(p) >> 4, BlockPos.getZ(p) >> 4) == id);
        });
        ServerTickEvents.END_WORLD_TICK.register(l -> { Paving v = of(l); for (long p : v.due(l.getGameTime())) restore(l, v, p); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> ALL.forEach((l, v) -> { for (long p : v.all()) restore(l, v, p); }));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> ALL.clear());
    }

    /** 上次當掉或區塊卸載時留下來的，載入後馬上恢復。 */
    private static void findOrphans(ServerLevel l, LevelChunk c) {
        LevelChunkSection[] sections = c.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection s = sections[i];
            if (s.hasOnlyAir() || !s.maybeHas(b -> b.getBlock() instanceof PavingBlock)) continue;
            int y0 = c.getSectionYFromSectionIndex(i) << 4;
            for (int n = 0; n < 4096; n++) {
                int x = n & 15, z = n >> 4 & 15, y = n >> 8;
                if (!(s.getBlockState(x, y, z).getBlock() instanceof PavingBlock)) continue;
                of(l).keep(BlockPos.asLong(c.getPos().getMinBlockX() + x, y0 + y, c.getPos().getMinBlockZ() + z), l.getGameTime());
                orphans++;
            }
        }
    }

    private static void restore(ServerLevel l, Paving v, long at) {
        BlockPos p = BlockPos.of(at);
        LevelChunk c = l.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
        if (c == null) return; // 還沒完全載入就下一刻再試；卸載時會整塊忘掉，下次載入再撿
        v.done(at);
        BlockState s = c.getBlockState(p);
        if (!(s.getBlock() instanceof PavingBlock b)) return;
        BlockState back = b.original(s);
        l.setBlock(p, back, QUIET);
        FluidState f = back.getFluidState();
        // 流動的水放回去時會自己排一次更新，那時旁邊可能還是冰，它會以為沒有水源而乾掉
        if (!f.isEmpty() && !f.isSource()) l.getFluidTicks().clearArea(new BoundingBox(p));
    }

    static void pave(ServerLevel l, MotoEntity m, double radius, int keepTicks) {
        Paving v = of(l);
        long until = l.getGameTime() + keepTicks;
        int bx = Mth.floor(m.getX()), by = Mth.floor(m.getY() + 1e-3), bz = Mth.floor(m.getZ());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Paving.disc(radius, (dx, dz) -> {
            int x = bx + dx, z = bz + dz;
            LevelChunk c = l.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (c == null) return;
            boolean wet = c.getBlockState(p.set(x, by + 3, z)).getFluidState().is(FluidTags.WATER);
            for (int y = by + 2; y >= by - 6; y--) {
                BlockState s = c.getBlockState(p.set(x, y, z));
                if (s.getBlock() instanceof PavingBlock) { v.keep(p.asLong(), until); return; }
                boolean water = s.getFluidState().is(FluidTags.WATER);
                if (water && !wet) {
                    BlockState ice = PavingBlock.ICE.cover(s);
                    if (ice != null) { l.setBlock(p, ice, QUIET); v.keep(p.asLong(), until); }
                    return;
                }
                wet = water;
            }
        });
    }
}
