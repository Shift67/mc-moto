package yoyo.mototest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import yoyo.moto.*;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.function.Supplier;

/** 用真的遊戲客戶端自動跑驗收。測試腳本在自己的執行緒上，要動遊戲時丟回客戶端或伺服器執行緒。 */
public class MotoTest implements ClientModInitializer {
    static final Minecraft mc = Minecraft.getInstance();
    static final Set<KeyMapping> held = ConcurrentHashMap.newKeySet();
    static final Object tickLock = new Object();
    static volatile long ticks;
    static volatile Runnable onTick = () -> { };
    static final List<String> report = new ArrayList<>();
    /** HIDE=1 時視窗縮到最小跑，不擋畫面；要截圖的情境不要用。 */
    static final boolean HIDE = "1".equals(System.getProperty("moto.hide"));
    static boolean hidden;
    static int failed;
    static String scenario = System.getProperty("moto.scenario");
    static final int G = -60; // 超平坦的地面高度

    @Override public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(m -> held.forEach(k -> k.setDown(true)));
        // 測試時不收真的鍵盤滑鼠，也不鎖住游標，這樣可以邊測邊用電腦
        ClientTickEvents.START_CLIENT_TICK.register(m -> {
            long w = m.getWindow().getWindow();
            if (HIDE && !hidden) { hidden = true; org.lwjgl.glfw.GLFW.glfwIconifyWindow(w); }
            org.lwjgl.glfw.GLFW.glfwSetKeyCallback(w, null);
            org.lwjgl.glfw.GLFW.glfwSetCharModsCallback(w, null);
            org.lwjgl.glfw.GLFW.glfwSetCursorPosCallback(w, null);
            org.lwjgl.glfw.GLFW.glfwSetMouseButtonCallback(w, null);
            org.lwjgl.glfw.GLFW.glfwSetScrollCallback(w, null);
            org.lwjgl.glfw.GLFW.glfwSetInputMode(w, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL);
        });
        ClientTickEvents.END_CLIENT_TICK.register(m -> {
            onTick.run();
            synchronized (tickLock) { ticks++; tickLock.notifyAll(); }
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, a) -> { info("受傷事件 " + src.getMsgId() + " " + a + " 保護=" + Moto.SAFE_FALL + " 載具=" + e.getVehicle()); return true; });
        Thread t = new Thread(() -> {
            int code = 0;
            try {
                while (!(mc.screen instanceof TitleScreen) || mc.getOverlay() != null) Thread.sleep(100);
                Scenarios.run(scenario);
            } catch (Throwable e) { e.printStackTrace(); check("腳本沒有中斷", false, e.toString()); }
            write();
            System.out.println("MOTO-TEST-DONE failed=" + failed);
            MinecraftServer ms = srv();
            mc.execute(mc::stop);
            try { for (int i = 0; i < 100 && ms != null && ms.isRunning(); i++) Thread.sleep(100); Thread.sleep(1500); } catch (InterruptedException ignored) { }
            Runtime.getRuntime().halt(code);
        }, "moto-test");
        t.setDaemon(true);
        t.start();
    }

    static void write() {
        try { Files.write(Path.of("result-" + scenario + ".txt"), report); } catch (Exception e) { e.printStackTrace(); }
    }
    static void check(String name, boolean ok, Object detail) {
        if (!ok) failed++;
        String line = (ok ? "PASS " : "FAIL ") + name + "  [" + detail + "]";
        report.add(line);
        System.out.println("MOTO " + line);
    }
    static void info(String s) { report.add("INFO " + s); System.out.println("MOTO INFO " + s); }
    static String f(double d) { return String.format(Locale.ROOT, "%.3f", d); }

    static void ticks(int n) throws Exception {
        long end = ticks + n;
        synchronized (tickLock) { while (ticks < end) tickLock.wait(20000); }
    }
    static <T> T client(Supplier<T> s) throws Exception { return mc.submit(s).get(60, TimeUnit.SECONDS); }
    static void clientDo(Runnable r) throws Exception { mc.submit(r).get(60, TimeUnit.SECONDS); }
    static MinecraftServer srv() { return mc.getSingleplayerServer(); }
    static <T> T server(Function<ServerPlayer, T> fn) throws Exception {
        return srv().submit(() -> fn.apply(srv().getPlayerList().getPlayers().get(0))).get(60, TimeUnit.SECONDS);
    }
    static void cmd(String c) throws Exception {
        server(p -> srv().getCommands().performPrefixedCommand(srv().createCommandSourceStack().withSuppressedOutput().withEntity(p).withLevel(p.serverLevel()).withPosition(p.position()), c));
    }

    static void openWorld(String name) throws Exception {
        held.clear(); onTick = () -> { };
        if (srv() != null) {
            clientDo(() -> { KeyMapping.releaseAll(); mc.level.disconnect(); mc.clearLevel(new TitleScreen()); });
            Thread.sleep(500);
        }
        clientDo(() -> {
            if (mc.getLevelSource().levelExists(name)) mc.createWorldOpenFlows().loadLevel(mc.screen, name);
            else mc.createWorldOpenFlows().createFreshLevel(name,
                new LevelSettings(name, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(67, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        });
        for (int i = 0; i < 600 && (mc.player == null || mc.level == null || mc.screen != null); i++) Thread.sleep(100);
        ticks(20);
        cmd("gamerule doDaylightCycle false");
        cmd("gamerule doWeatherCycle false");
        cmd("gamerule doMobSpawning false");
        cmd("time set noon");
    }

    static void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) throws Exception {
        server(p -> {
            ServerLevel l = p.serverLevel();
            for (BlockPos b : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) l.setBlock(b, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return null;
        });
    }
    static void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) throws Exception { fill(x0, y0, z0, x1, y1, z1, b.defaultBlockState()); }

    static void tp(double x, double y, double z, float yaw) throws Exception {
        server(p -> { p.teleportTo(p.serverLevel(), x, y, z, yaw, 10); return null; });
        ticks(12);
    }
    static MotoEntity bike() { return mc.player.getVehicle() instanceof MotoEntity m ? m : null; }
    static void key() throws Exception {
        clientDo(() -> { mc.player.getInventory().selected = 0; });
        server(p -> { p.getInventory().setItem(0, new ItemStack(ModItems.KEY)); p.getCooldowns().removeCooldown(ModItems.KEY); return null; });
        ticks(3);
        clientDo(() -> { mc.player.getCooldowns().removeCooldown(ModItems.KEY); mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND); });
        boolean was = client(() -> mc.player.isPassenger());
        for (int i = 0; i < 40 && client(() -> mc.player.isPassenger()) == was; i++) ticks(1);
        ticks(3);
    }
    /** 收起舊車，傳送過去，叫出新車並騎上。 */
    static void mountAt(double x, double y, double z, float yaw) throws Exception {
        held.clear(); releaseKeys();
        ticks(1);
        server(p -> { p.stopRiding(); MotoState.Data d = MotoState.get(srv()).create(p.getUUID()); MotoEntity m = Moto.findActive(srv(), d); if (m != null) m.vanish(); d.active = null; return null; });
        tp(x, y, z, yaw);
        for (int i = 0; i < 200 && !client(() -> mc.player.onGround()); i++) ticks(1);
        key();
        if (client(MotoTest::bike) == null) throw new IllegalStateException("叫不出車 at " + x + "," + y + "," + z);
    }
    static void releaseKeys() throws Exception { clientDo(KeyMapping::releaseAll); }
    static void dismount() throws Exception {
        held.clear(); releaseKeys();
        held.add(mc.options.keyShift);
        for (int i = 0; i < 100 && client(() -> mc.player.isPassenger()); i++) ticks(1);
        held.clear(); releaseKeys(); ticks(4);
    }
    static List<MotoEntity> bikes() throws Exception {
        return server(p -> { List<MotoEntity> l = new ArrayList<>(); for (ServerLevel w : srv().getAllLevels()) for (Entity e : w.getAllEntities()) if (e instanceof MotoEntity m) l.add(m); return l; });
    }
    static void shot(String name) throws Exception {
        clientDo(() -> Screenshot.grab(mc.gameDirectory, scenario + "-" + name + ".png", mc.getMainRenderTarget(), c -> { }));
        ticks(2);
    }

    /** 每一刻記一筆客戶端車子的位置。 */
    static class Log {
        final List<double[]> pos = Collections.synchronizedList(new ArrayList<>());
        volatile int inside;
        Log() {
            onTick = () -> {
                MotoEntity b = mc.player == null ? null : bike();
                if (b == null) return;
                pos.add(new double[]{b.getX(), b.getY(), b.getZ(), b.phys.speed, mc.player.getFieldOfViewModifier(), b.nitro.active() ? 1 : b.nitro.ready() ? 0 : -1});
                if (!mc.level.noCollision(b, b.getBoundingBox().deflate(0.05))) inside++;
            };
        }
        Log stop() { onTick = () -> { }; return this; }
        double[] last() { return pos.get(pos.size() - 1); }
        double maxRise() { double m = 0; for (int i = 1; i < pos.size(); i++) m = Math.max(m, pos.get(i)[1] - pos.get(i - 1)[1]); return m; }
        /** 最後 n 刻的平均水平速度，每秒幾格。 */
        double avg(int from, int to) {
            double d = 0; for (int i = from + 1; i <= to; i++) d += Math.hypot(pos.get(i)[0] - pos.get(i - 1)[0], pos.get(i)[2] - pos.get(i - 1)[2]);
            return d / (to - from) * 20;
        }
        double end(int n) { return avg(pos.size() - 1 - n, pos.size() - 1); }
    }
    static Log ride(int n) throws Exception {
        Log l = new Log(); held.add(mc.options.keyUp); ticks(n); return l.stop();
    }
}
