package yoyo.moto.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import yoyo.moto.Moto;
import yoyo.moto.MotoConfig;
import yoyo.moto.MotoEntity;

/** 氮氣在客戶端的部分：按鍵、視野、冷卻條。 */
public class NitroClient {
    private static boolean riding, wasDown;
    private static float fov;

    static MotoEntity myBike() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.getVehicle() instanceof MotoEntity m && m.getControllingPassenger() == p ? m : null;
    }

    /** 回傳 true 代表跳躍鍵被這台車吃掉了。 */
    public static boolean captureJump(boolean down) {
        MotoEntity m = myBike();
        if (m == null) { riding = false; return false; }
        // 連點得很快時 isDown 可能剛好漏掉，所以也看點擊次數
        boolean clicked = false;
        while (Minecraft.getInstance().options.keyJump.consumeClick()) clicked = true;
        boolean press = riding && !wasDown && (down || clicked);
        wasDown = down;
        riding = true;
        if (press) fire(m);
        return true;
    }

    private static void fire(MotoEntity m) {
        MotoConfig c = MotoConfig.active;
        if (m.nitro.start(c.nitroTicks(), c.cooldownTicks(), 0)) ClientPlayNetworking.send(Moto.PKT_NITRO, PacketByteBufs.empty());
    }

    static void tick() {
        MotoEntity m = myBike();
        boolean on = m != null && m.nitro.active();
        fov += ((on ? 1 : 0) - fov) * (on ? 0.4f : 0.15f);
        if (fov < 0.001f) fov = 0;
    }

    public static float fovFactor(AbstractClientPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        if (p != mc.player || fov == 0) return 1;
        return 1 + 0.3f * fov * (float) MotoConfig.local.fov() * mc.options.fovEffectScale().get().floatValue();
    }

    static void hud(GuiGraphics g, float dt) {
        Minecraft mc = Minecraft.getInstance();
        MotoEntity m = myBike();
        if (m == null || mc.options.hideGui) return;
        int w = 60, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 68;
        float k = m.nitro.charge(MotoConfig.active.nitroTicks());
        g.fill(x - 1, y - 1, x + w + 1, y + 4, 0xB0101012);
        g.fill(x, y, x + w, y + 3, 0xFF3A3A3E);
        g.fill(x, y, x + Math.round(w * k), y + 3, m.nitro.ready() || m.nitro.active() ? 0xFFC8141C : 0xFFB8B8BC);
    }
}
