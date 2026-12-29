package yoyo.moto.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import yoyo.moto.MotoConfig;
import yoyo.moto.MotoEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 會照亮前方的大燈。只在自己的畫面裡放一格隱形光源，伺服器和存檔完全不知道，
 * 所以不會留下東西，也不會影響生怪。
 */
final class Headlight {
    private static final BlockState LAMP = Blocks.LIGHT.defaultBlockState();
    private static final int EVERY = 4, MAX = 4;
    private static final Map<Integer, BlockPos> LIT = new HashMap<>();
    private static ClientLevel world;

    static void tick(ClientLevel level) {
        if (level != world) { LIT.clear(); world = level; } // 換世界時舊的畫面整個丟掉了，不用收
        if (level == null) return;
        boolean on = MotoConfig.local.headlight();
        for (Iterator<Map.Entry<Integer, BlockPos>> it = LIT.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, BlockPos> en = it.next();
            if (!on || !(level.getEntity(en.getKey()) instanceof MotoEntity m) || !m.isVehicle()) { off(en.getValue()); it.remove(); }
        }
        if (!on) return;
        for (var e : level.entitiesForRendering())
            if (e instanceof MotoEntity m && m.isVehicle() && (m.tickCount + m.getId()) % EVERY == 0 && (LIT.containsKey(m.getId()) || LIT.size() < MAX)) aim(m);
    }

    private static void aim(MotoEntity m) {
        BlockPos old = LIT.get(m.getId()), at = spot(m);
        if (at != null && at.equals(old) && world.getBlockState(old).is(Blocks.LIGHT)) return;
        if (at != null) world.setBlock(at, LAMP, Block.UPDATE_KNOWN_SHAPE);
        if (old != null && !old.equals(at)) off(old);
        if (at == null) LIT.remove(m.getId()); else LIT.put(m.getId(), at);
    }

    /** 往前找一格空氣放光源；白天的戶外不需要，回傳 null。 */
    private static BlockPos spot(MotoEntity m) {
        Vec3 eye = m.position().add(0, 1.1, 0), dir = Vec3.directionFromRotation(0, m.getYRot());
        BlockPos here = BlockPos.containing(eye);
        if (world.getBrightness(LightLayer.SKY, here) - dark() > 9) return null;
        BlockHitResult hit = world.clip(new ClipContext(eye, eye.add(dir.scale(8)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
        double far = Math.max(0, hit.getLocation().distanceTo(eye) - 0.6);
        for (double d = far; d >= 0; d -= 1) {
            BlockPos p = BlockPos.containing(eye.add(dir.scale(d)));
            BlockState s = world.getBlockState(p);
            if (s.isAir() || s.is(Blocks.LIGHT) && LIT.containsValue(p)) return p;
        }
        return null;
    }

    /** 晚上天空少幾級亮度。客戶端的 getSkyDarken 不會更新，自己照原版的公式算。 */
    private static int dark() {
        double k = 0.5 + 2 * Mth.clamp(Mth.cos(world.getTimeOfDay(1) * (float) Math.PI * 2), -0.25, 0.25);
        return (int) ((1 - k * (1 - world.getRainLevel(1) * 5 / 16) * (1 - world.getThunderLevel(1) * 5 / 16)) * 11);
    }

    private static void off(BlockPos p) { if (world.getBlockState(p).equals(LAMP)) world.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE); }

    static BlockPos lit(MotoEntity m) { return LIT.get(m.getId()); }
    private Headlight() { }
}
