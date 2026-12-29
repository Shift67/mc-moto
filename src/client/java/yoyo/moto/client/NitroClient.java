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
import yoyo.moto.core.Fuel;
import net.minecraft.network.chat.Component;

/** 氮氣在客戶端的部分：按鍵、視野、冷卻條。 */
public class NitroClient {
    private static boolean riding, wasDown;
    private static float fov;
    private static boolean lowWarned, wasReady;
    private static MotoEntity lastBike;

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
        if (m.fuel() <= 0) { Minecraft.getInstance().player.displayClientMessage(Component.translatable("msg.yoyo-moto.no_fuel"), true); return; }
        if (m.nitro.start(c.nitroTicks(), c.cooldownTicks(), 0)) {
            ClientPlayNetworking.send(Moto.PKT_NITRO, PacketByteBufs.empty());
            MotoSounds.on(MotoSounds.NITRO, 0.9f, m);
        }
    }

    static void tick() {
        MotoEntity m = myBike();
        boolean ready = m != null && m.nitro.ready();
        if (ready && !wasReady && m == lastBike) MotoSounds.on(MotoSounds.READY, 0.6f, m);
        wasReady = ready;
        lastBike = m;
        boolean on = m != null && m.nitro.active();
        fov += ((on ? 1 : 0) - fov) * (on ? 0.4f : 0.15f);
        if (fov < 0.001f) fov = 0;
        if (m != null && m.tickCount > 10) {
            boolean low = m.fuel() <= Fuel.LOW;
            if (low && !lowWarned) Minecraft.getInstance().player.displayClientMessage(Component.translatable("msg.yoyo-moto.fuel_low"), true);
            lowWarned = low;
        }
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
        boolean fuel = MotoConfig.active.fuelOn();
        int mid = g.guiWidth() / 2, y = g.guiHeight() - 86;
        bar(g, fuel ? mid - 62 : mid - 25, y, Component.translatable("hud.yoyo-moto.nitro"), m.nitro.charge(MotoConfig.active.nitroTicks()), m.nitro.active() ? RED : m.nitro.ready() ? WHITE : GRAY);
        if (fuel) bar(g, mid + 7, y, Component.translatable("hud.yoyo-moto.fuel"), m.fuel(), m.fuel() <= Fuel.LOW ? RED : WHITE);
    }

    private static final int RED = 0xFFE0262E, WHITE = 0xFFF0F0F0, GRAY = 0xFF9A9AA0;

    private static void bar(GuiGraphics g, int x, int y, Component name, float k, int color) {
        int w = 44;
        g.drawString(Minecraft.getInstance().font, name, x, y - 3, 0xFFF0F0F0);
        x += 11;
        g.fill(x - 1, y - 1, x + w + 1, y + 4, 0xB0101012);
        g.fill(x, y, x + w, y + 3, 0xFF3A3A3E);
        g.fill(x, y, x + (k > 0 ? Math.max(1, Math.round(w * k)) : 0), y + 3, color);
    }
}
