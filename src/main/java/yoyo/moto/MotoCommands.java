package yoyo.moto;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class MotoCommands {
    static void register() {
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> d.register(Commands.literal("moto")
            .then(Commands.literal("reload").requires(MotoCommands::canReload).executes(c -> {
                boolean ok = MotoConfig.load();
                c.getSource().getServer().getPlayerList().getPlayers().forEach(Moto::sendConfig);
                if (ok) c.getSource().sendSuccess(() -> Component.literal("機車設定已重新載入"), false);
                else c.getSource().sendFailure(Component.literal("設定檔讀不懂，先沿用原本的數值。檢查 config/yoyo-moto.json5 有沒有少逗號或引號"));
                return ok ? 1 : 0;
            }))
            .then(Commands.literal("help").executes(c -> {
                ServerPlayer p = c.getSource().getPlayer();
                if (p != null && ServerPlayNetworking.canSend(p, Moto.PKT_HELP)) ServerPlayNetworking.send(p, Moto.PKT_HELP, PacketByteBufs.empty());
                else help().forEach(l -> c.getSource().sendSuccess(() -> l, false));
                return 1;
            }))
            .then(Commands.literal("version").executes(c -> {
                c.getSource().sendSuccess(() -> Component.literal(version()), false);
                return 1;
            }))));
    }

    /** 第一次拿到車時給玩家看的操作說明，按鍵會顯示玩家自己設定的那個。 */
    public static List<Component> help() {
        return List.of(Component.translatable("help.yoyo-moto.title").withStyle(ChatFormatting.GREEN), Component.translatable("help.yoyo-moto.key"),
            Component.translatable("help.yoyo-moto.nitro", Component.keybind("key.jump")), Component.translatable("help.yoyo-moto.horn", Component.keybind("key.yoyo-moto.horn")),
            Component.translatable("help.yoyo-moto.off", Component.keybind("key.sneak")), Component.translatable("help.yoyo-moto.use"), Component.translatable("help.yoyo-moto.again"));
    }

    /** 單人世界沒開作弊也要能重新載入。 */
    static boolean canReload(CommandSourceStack s) {
        return s.hasPermission(2) || s.getPlayer() != null && s.getServer().isSingleplayerOwner(s.getPlayer().getGameProfile());
    }

    static String version() {
        String v = FabricLoader.getInstance().getModContainer(Moto.ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
        String log = "";
        try (InputStream in = Moto.class.getResourceAsStream("/CHANGELOG.md")) {
            if (in != null) log = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceFirst("(?s)^.*?(?=## v)", "").replaceAll("(?m)^#+ *", "").replaceAll("\\n{2,}", "\n").trim();
        } catch (Exception ignored) { }
        return "McMotor v" + v + "  by 大鼻子哥布林\n" + log;
    }
}
