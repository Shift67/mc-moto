package yoyo.moto.client;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import yoyo.moto.Moto;
import yoyo.moto.MotoConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** 遊戲內設定。畫面和聲音類的只存在自己電腦；影響玩法的以伺服器為準，要有權限才能改。 */
public class SettingsScreen extends Screen {
    private final Screen parent;
    private final double[] edit = new double[MotoConfig.count()];
    private final List<OptionInstance<?>> options = new ArrayList<>();
    private final boolean canPlay;
    private OptionsList list;

    public SettingsScreen(Screen parent) {
        super(Component.translatable("screen.yoyo-moto.settings"));
        this.parent = parent;
        Minecraft mc = Minecraft.getInstance();
        canPlay = mc.player == null || mc.hasSingleplayerServer() || mc.player.hasPermissions(2);
        for (int i = 0; i < edit.length; i++) edit[i] = (MotoConfig.isClient(i) ? MotoConfig.local : MotoConfig.active).v[i];
        for (int i = 0; i < edit.length; i++) options.add(option(i));
    }

    private OptionInstance<?> option(int i) {
        String name = MotoConfig.name(i);
        String[] labels = MotoConfig.labels(i);
        OptionInstance.TooltipSupplier<Integer> tip = n -> Tooltip.create(Component.literal(MotoConfig.help(i)));
        if (i == MotoConfig.RECIPE_MODE) { // 設定檔裡有三種，畫面上只問要不要用 Create 的材料
            boolean has = FabricLoader.getInstance().isModLoaded("create");
            return new OptionInstance<>("screen.yoyo-moto.create", n -> Tooltip.create(Component.translatable("screen.yoyo-moto.create.tip")),
                (c, n) -> Component.translatable("screen.yoyo-moto.create." + (n == 2 ? "off" : has ? "on" : "missing")),
                new OptionInstance.Enum<>(List.of(0, 2), Codec.INT), edit[i] == 2 ? 2 : 0, n -> edit[i] = n);
        }
        if (labels != null)
            return new OptionInstance<>(name, tip, (c, n) -> labels.length == 2 ? n == 1 ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF : Component.literal(labels[n]),
                new OptionInstance.Enum<>(IntStream.range(0, labels.length).boxed().toList(), Codec.INT), (int) edit[i], n -> edit[i] = n);
        double min = MotoConfig.min(i), step = MotoConfig.step(i);
        int steps = (int) Math.round((MotoConfig.sliderMax(i) - min) / step);
        // 設定檔可以填超過拉桿的數字；沒去動拉桿就不會改到
        int now = (int) Math.max(0, Math.min(steps, Math.round((edit[i] - min) / step)));
        boolean[] moved = {false};
        return new OptionInstance<>(name, tip,
            (c, n) -> c.copy().append("：").append(number(moved[0] || n != now ? min + n * step : edit[i], step)),
            new OptionInstance.IntRange(0, steps), now, n -> { moved[0] = true; edit[i] = Math.round((min + n * step) * 1000) / 1000.0; });
    }

    private static String number(double d, double step) { return step >= 1 && d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(Math.round(d * 100) / 100.0); }

    @Override protected void init() {
        list = new OptionsList(minecraft, width, height, 32, height - 32, 25);
        list.addSmall(options.toArray(OptionInstance[]::new));
        if (!canPlay) for (int i = 0; i < edit.length; i++) if (!MotoConfig.isClient(i)) {
            AbstractWidget w = list.findOption(options.get(i));
            if (w != null) { w.active = false; w.setTooltip(Tooltip.create(Component.translatable("screen.yoyo-moto.locked"))); }
        }
        addWidget(list);
        addRenderableWidget(Button.builder(Component.translatable("screen.yoyo-moto.save"), b -> { save(); onClose(); }).bounds(width / 2 - 155, height - 27, 150, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).bounds(width / 2 + 5, height - 27, 150, 20).build());
    }

    void save() {
        boolean online = minecraft.player != null;
        MotoConfig.update(edit, true, !online);
        if (online && canPlay && ClientPlayNetworking.canSend(Moto.PKT_SET_CONFIG)) {
            FriendlyByteBuf b = PacketByteBufs.create();
            for (double d : edit) b.writeDouble(d);
            ClientPlayNetworking.send(Moto.PKT_SET_CONFIG, b);
        }
    }

    double[] values() { return edit; }

    @Override public void render(GuiGraphics g, int x, int y, float dt) {
        renderBackground(g);
        list.render(g, x, y, dt);
        g.drawCenteredString(font, title, width / 2, 13, 0xFFFFFF);
        super.render(g, x, y, dt);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
