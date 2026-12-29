package yoyo.moto.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import yoyo.moto.Moto;
import yoyo.moto.MotoEntity;

/** 喇叭和「開啟設定」兩個按鍵，都可以在原版的按鍵設定裡改。 */
final class Horn {
    static final KeyMapping KEY = new KeyMapping("key.yoyo-moto.horn", InputConstants.KEY_H, "key.categories.yoyo-moto");
    static final KeyMapping SETTINGS = new KeyMapping("key.yoyo-moto.settings", InputConstants.UNKNOWN.getValue(), "key.categories.yoyo-moto");
    private static int wait;
    static int played;

    static void register() { KeyBindingHelper.registerKeyBinding(KEY); KeyBindingHelper.registerKeyBinding(SETTINGS); }

    static void tick(Minecraft mc) {
        if (wait > 0) wait--;
        boolean press = false;
        while (KEY.consumeClick()) press = true;
        MotoEntity m = NitroClient.myBike();
        if (press && m != null && wait == 0) {
            wait = Moto.HORN_TICKS;
            played++;
            MotoSounds.on(MotoSounds.HORN, 1f, m);
            if (ClientPlayNetworking.canSend(Moto.PKT_HORN)) ClientPlayNetworking.send(Moto.PKT_HORN, PacketByteBufs.empty());
        }
        while (SETTINGS.consumeClick()) if (mc.screen == null) mc.setScreen(new SettingsScreen(null));
    }
    private Horn() { }
}
