package yoyo.moto;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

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
            .then(Commands.literal("version").executes(c -> {
                c.getSource().sendSuccess(() -> Component.literal(version()), false);
                return 1;
            }))));
    }

    /** 單人世界沒開作弊也要能重新載入。 */
    private static boolean canReload(CommandSourceStack s) {
        return s.hasPermission(2) || s.getPlayer() != null && s.getServer().isSingleplayerOwner(s.getPlayer().getGameProfile());
    }

    static String version() {
        String v = FabricLoader.getInstance().getModContainer(Moto.ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
        String log = "";
        try (InputStream in = Moto.class.getResourceAsStream("/CHANGELOG.md")) {
            if (in != null) log = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceFirst("(?s)^.*?(?=## v)", "").replaceAll("(?m)^#+ *", "").replaceAll("\\n{2,}", "\n").trim();
        } catch (Exception ignored) { }
        return "yoyo-moto v" + v + "  by 大鼻子哥布林\n" + log;
    }
}
