package yoyo.moto.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import yoyo.moto.MotoEntity;

/** 讓測試看得到畫面狀態，只在測試模組裡。 */
public class TestAccess {
    private static int frames;
    static { WorldRenderEvents.END.register(c -> frames++); }
    public static int frames() { return frames; }
    public static double lean(MotoEntity e) { return MotoAnim.of(e).lean(1); }
    public static double wheel(MotoEntity e) { return MotoAnim.of(e).wheel(1); }
    public static boolean sound() { var s = MotoSounds.resolved(); return s != null && s.shouldStream(); }
}
