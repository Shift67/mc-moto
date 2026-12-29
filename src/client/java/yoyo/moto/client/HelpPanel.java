package yoyo.moto.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import yoyo.moto.MotoCommands;

import java.util.List;

/** 第一次拿到機車時，左上角的操作說明。放這裡才不會蓋到氮氣條、提示文字和聊天室。 */
final class HelpPanel {
    private static final int TICKS = 400;
    private static int left;

    static void show() { left = TICKS; }
    static void tick(Minecraft mc) { if (mc.player == null) left = 0; else if (left > 0 && mc.screen == null && !mc.isPaused()) left--; }

    static void render(GuiGraphics g, float dt) {
        Minecraft mc = Minecraft.getInstance();
        if (left <= 0 || mc.options.hideGui || mc.options.renderDebug) return;
        List<Component> lines = MotoCommands.help();
        int w = 0;
        for (Component c : lines) w = Math.max(w, mc.font.width(c));
        g.fill(4, 4, w + 16, 12 + lines.size() * 11, 0xC0101012);
        g.fill(4, 4, 6, 12 + lines.size() * 11, 0xFF3FB950);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, lines.get(i), 11, 9 + i * 11, 0xFFF0F0F0);
    }
    private HelpPanel() { }
}
