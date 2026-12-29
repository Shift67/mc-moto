package yoyo.moto.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import yoyo.moto.MotoEntity;

/** 讓測試看得到畫面狀態，只在測試模組裡。 */
public class TestAccess {
    private static int frames;
    static { WorldRenderEvents.END.register(c -> { frames++; bench(); }); }

    private static java.util.List<Double>[] got;
    private static long last;
    private static int step;
    private static void bench() {
        if (got == null) return;
        long now = System.nanoTime();
        int mode = step / 12 % 4;
        if (step % 12 > 2) got[mode].add((now - last) / 1e6); // 剛換的前幾格不算，顯示卡還在畫上一種
        last = now;
        step++;
        mode = step / 12 % 4;
        hide(mode == 0); meshOff(mode == 1); gpu(mode != 2);
    }
    @SuppressWarnings("unchecked") public static boolean startBench() {
        got = new java.util.List[4];
        for (int i = 0; i < 4; i++) got[i] = new java.util.ArrayList<>();
        last = System.nanoTime(); step = 0;
        return true;
    }
    /** 每種的截尾平均（去掉最慢的一成）和樣本數。 */
    public static double[][] stopBench() {
        double[][] r = new double[4][];
        for (int i = 0; i < 4; i++) {
            var l = got[i]; java.util.Collections.sort(l);
            r[i] = new double[]{l.subList(0, l.size() * 9 / 10).stream().mapToDouble(d -> d).average().orElse(0), l.size()};
        }
        got = null; hide(false); meshOff(false); gpu(true);
        return r;
    }
    public static void gpu(boolean on) { MotoGpu.enabled = on; }
    public static void hide(boolean on) { MotoRenderer.hidden = on; }
    /** 0 全部、1 不畫車身只留影子：拆開看時間花在哪。 */
    private static MotoMesh kept;
    public static void meshOff(boolean off) { if (off) { if (MotoRenderer.mesh != null) kept = MotoRenderer.mesh; MotoRenderer.mesh = null; } else if (kept != null) MotoRenderer.mesh = kept; }
    public static boolean gpuUsable() { return MotoGpu.usable(); }
    public static int frames() { return frames; }
    public static double lean(MotoEntity e) { return MotoAnim.of(e).lean(1); }
    public static double wheel(MotoEntity e) { return MotoAnim.of(e).wheel(1); }
    public static boolean sound() { var s = MotoSounds.resolved(); return s != null && s.shouldStream(); }
    public static net.minecraft.client.gui.screens.Screen settings() { return new SettingsScreen(null); }
    public static void setAndSave(int i, double v) { SettingsScreen s = (SettingsScreen) net.minecraft.client.Minecraft.getInstance().screen; s.values()[i] = v; s.save(); s.onClose(); }
    public static net.minecraft.client.KeyMapping horn() { return Horn.KEY; }
    public static int hornPlayed() { return Horn.played; }
    public static net.minecraft.core.BlockPos lit(MotoEntity e) { return Headlight.lit(e); }
}
