package yoyo.moto;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.loader.api.FabricLoader;

/** 決定要載入 Create 還是原版那套配方。Create 是選用的，這裡只看它有沒有裝，不碰它的類別。 */
public class RecipeMode {
    static void register() {
        ResourceConditions.register(Moto.id("recipe_mode"), json -> json.get("mode").getAsString().equals(current()));
        // /reload 時先重讀設定檔，配方模式才會跟著換
        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((s, rm) -> { MotoConfig.load(); warn(); });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> s.getPlayerList().getPlayers().forEach(Moto::sendConfig));
        warn();
    }

    private static boolean hasCreate() { return FabricLoader.getInstance().isModLoaded("create"); }

    public static String current() {
        int m = MotoConfig.local.recipeMode();
        return hasCreate() && m != 2 ? "create" : "vanilla";
    }

    private static void warn() {
        if (MotoConfig.local.recipeMode() == 1 && !hasCreate()) Moto.LOG.warn("配方模式選了 Create，但沒有安裝 Create，自動改用原版配方");
        Moto.LOG.info("配方模式：{}", current().equals("create") ? "Create" : "原版");
    }
}
