package yoyo.moto;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Moto implements ModInitializer {
    public static final String ID = "yoyo-moto";
    public static final Logger LOG = LoggerFactory.getLogger(ID);
    public static ResourceLocation id(String p) { return new ResourceLocation(ID, p); }

    public static final EntityType<MotoEntity> MOTO = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("moto"),
        FabricEntityTypeBuilder.<MotoEntity>create(MobCategory.MISC, MotoEntity::new)
            .dimensions(EntityDimensions.scalable(MotoEntity.WIDTH, MotoEntity.HEIGHT))
            .fireImmune().trackRangeChunks(10).trackedUpdateRate(2).build());

    public static final ResourceLocation PKT_CONFIG = id("config"), PKT_NITRO = id("nitro"), PKT_FX = id("fx"), PKT_HORN = id("horn"), PKT_HELP = id("help"), PKT_SET_CONFIG = id("set_config");
    /** 喇叭最短間隔幾刻。 */
    public static final int HORN_TICKS = 8;
    public static final int FX_STORE = 0, FX_SUMMON = 1, FX_NITRO = 2, FX_HORN = 3;

    /** 通知附近的人播一次音效；except 不會收到。 */
    static void fx(int kind, MotoEntity e, ServerPlayer except) {
        FriendlyByteBuf b = PacketByteBufs.create();
        b.writeByte(kind);
        b.writeDouble(e.getX()); b.writeDouble(e.getY()); b.writeDouble(e.getZ());
        for (ServerPlayer p : ((ServerLevel) e.level()).players())
            if (p != except && p.distanceToSqr(e) < 32 * 32) ServerPlayNetworking.send(p, PKT_FX, PacketByteBufs.copy(b));
    }

    /** 在半空下車的人，落地前不受摔落傷害。 */
    public static final Map<UUID, Integer> SAFE_FALL = new HashMap<>();
    /** 有熔岩核心時騎車的人防火，值是下車後還剩幾刻。 */
    public static final Map<UUID, Integer> SAFE_FIRE = new HashMap<>();
    private static final List<MotoEntity> LOADED = new ArrayList<>();

    @Override public void onInitialize() {
        MotoConfig.load();
        ModItems.register();
        Paver.register();
        RecipeMode.register();
        MotoCommands.register();

        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof MotoEntity m) LOADED.add(m); });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (!LOADED.isEmpty()) {
                List<MotoEntity> list = new ArrayList<>(LOADED);
                LOADED.clear();
                list.forEach(MotoEntity::discardIfStale);
            }
            SAFE_FIRE.entrySet().removeIf(en -> {
                ServerPlayer p = s.getPlayerList().getPlayer(en.getKey());
                if (p == null) return true;
                p.clearFire();
                return en.setValue(en.getValue() - 1) <= 0;
            });
            // 值是「還要保護幾刻」：在空中一直補滿，落地後再多保護 20 刻，伺服器卡頓也不會漏掉
            SAFE_FALL.entrySet().removeIf(en -> {
                ServerPlayer p = s.getPlayerList().getPlayer(en.getKey());
                if (p == null || p.isPassenger()) return true;
                p.resetFallDistance();
                if (!p.onGround() && !p.isInWater() && !p.getAbilities().flying) en.setValue(20);
                return en.setValue(en.getValue() - 1) <= 0;
            });
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> !(src.is(DamageTypeTags.IS_FIRE) && SAFE_FIRE.containsKey(e.getUUID())));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> !(src.is(DamageTypeTags.IS_FALL)
            && (e.getVehicle() instanceof MotoEntity || SAFE_FALL.containsKey(e.getUUID()))));
        ServerPlayNetworking.registerGlobalReceiver(PKT_NITRO, (s, p, h, buf, sender) -> s.execute(() -> {
            if (p.getVehicle() instanceof MotoEntity m) m.serverNitro();
        }));
        ServerPlayNetworking.registerGlobalReceiver(PKT_HORN, (s, p, h, buf, sender) -> s.execute(() -> {
            if (p.getVehicle() instanceof MotoEntity m && m.getControllingPassenger() == p) m.serverHorn(p);
        }));
        ServerPlayNetworking.registerGlobalReceiver(PKT_SET_CONFIG, (s, p, h, buf, sender) -> {
            double[] v = new double[Math.min(64, buf.readableBytes() / 8)];
            for (int i = 0; i < v.length; i++) v[i] = buf.readDouble();
            s.execute(() -> {
                if (!MotoCommands.canReload(p.createCommandSourceStack())) return;
                int mode = MotoConfig.local.recipeMode();
                MotoConfig.update(v, false, true);
                s.getPlayerList().getPlayers().forEach(Moto::sendConfig);
                if (mode != MotoConfig.local.recipeMode()) s.reloadResources(s.getPackRepository().getSelectedIds());
            });
        });
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> sendConfig(h.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { LOADED.clear(); SAFE_FALL.clear(); SAFE_FIRE.clear(); });
    }

    public static void sendConfig(ServerPlayer p) {
        FriendlyByteBuf b = PacketByteBufs.create();
        MotoConfig.local.write(b);
        ServerPlayNetworking.send(p, PKT_CONFIG, b);
    }

    /** 找到目前載入中的那一台，沒載入或收起來了就是 null。 */
    public static MotoEntity findActive(MinecraftServer s, MotoState.Data d) {
        if (d == null || d.active == null) return null;
        for (ServerLevel l : s.getAllLevels())
            if (l.getEntity(d.active) instanceof MotoEntity m && !m.isRemoved()) return m;
        return null;
    }
}
