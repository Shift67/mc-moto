package yoyo.moto;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** 所有可調數值都在這裡。欄位順序就是設定檔的順序。 */
public class MotoConfig {
    private static final String[] BOOL = {"false", "true"};
    private static final Object[][] DEFS = {
        {"極速", 17.0, 1.0, 60.0, "每秒幾格。調高跑更快，但地形來不及載入、也更容易衝過頭；調低比較好控制。"},
        {"氮氣倍率", 1.6, 1.0, 4.0, "噴氮氣時極速乘以多少。調高衝更猛；調到 1 等於沒有氮氣。"},
        {"氮氣秒數", 1.0, 0.1, 10.0, "噴一次維持幾秒。調高噴比較久；調低只是短短一下。"},
        {"冷卻秒數", 5.0, 0.0, 120.0, "噴完要等幾秒才能再噴。調高等比較久；調低可以更常噴。"},
        {"爬坡高度", 10.0, 1.0, 32.0, "能自動騎上幾格高的牆。調高連高懸崖都上得去；調低遇到高牆會停下來。"},
        {"冰面半徑", 12.0, 3.0, 24.0, "平常鋪冰或鋪路的半徑幾格，噴氮氣時會自動再多 4 格。調高更安全但更吃效能；調低省效能但高速容易跑出冰面。"},
        {"恢復秒數", 3.0, 0.5, 60.0, "離開範圍幾秒後變回原本的水或岩漿。調高留得久；調低恢復得快。"},
        {"召回距離", 32.0, 4.0, 256.0, "車離你超過幾格時，右鍵鑰匙是叫回腳下而不是收起來。調高比較常收起來；調低比較常叫回來。"},
        {"視野變化", 1.0, 0.0, 2.0, "噴氮氣時視野變寬的程度。調高更有速度感；調到 0 完全關掉。"},
        {"音量", 1.0, 0.0, 2.0, "這台車所有聲音的大小。調高更大聲；調到 0 靜音。"},
        {"開啟燃油", 1.0, 0.0, 1.0, "true 是會耗油；false 是不耗油，油量條也會隱藏。", BOOL},
        {"滿油里程", 10000.0, 100.0, 1000000.0, "加滿一次能跑幾格。調高更省油；調低要更常加油。"},
        {"氮氣耗油", 50.0, 0.0, 10000.0, "噴一次氮氣多扣幾格的油。調高噴氮氣更傷油；調到 0 噴氮氣不多扣。"},
        {"配方模式", 0.0, 0.0, 2.0, "「自動」是有裝 Create 就用 Create 配方，沒裝就用原版；也可以指定「Create」或「原版」。改完要用 /reload 才會換配方。", new String[]{"自動", "Create", "原版"}},
        {"開啟大燈", 1.0, 0.0, 1.0, "true 是天黑或在洞穴裡騎車時會照亮前方；false 是關掉，比較省效能。只影響自己的畫面。", BOOL},
    };

    /** 設定畫面的拉桿：最大值和每一格多少，順序跟上面一樣。設定檔可以填到更大。 */
    private static final double[][] SLIDER = {{40, 0.5}, {4, 0.1}, {10, 0.1}, {60, 0.5}, {32, 1}, {24, 1}, {30, 0.5}, {128, 1}, {2, 0.05}, {2, 0.05},
        {1, 1}, {50100, 500}, {1000, 10}, {2, 1}, {1, 1}};
    /** 只影響自己畫面和聲音的設定，不歸伺服器管。 */
    public static boolean isClient(int i) { return i == 8 || i == 9 || i == 14; }
    public static final int RECIPE_MODE = 13;
    public static int count() { return DEFS.length; }
    public static String name(int i) { return (String) DEFS[i][0]; }
    public static double min(int i) { return (double) DEFS[i][2]; }
    public static double sliderMax(int i) { return SLIDER[i][0]; }
    public static double step(int i) { return SLIDER[i][1]; }
    public static String[] labels(int i) { String[] o = options(i); return o == BOOL ? new String[]{"關", "開"} : o; }
    public static String help(int i) {
        String s = (String) DEFS[i][4];
        return s.replace("true 是", "開：").replace("false 是", "關：").replace("改完要用 /reload 才會換配方。", "存檔後會自動重新載入配方。");
    }

    /** 本機設定檔的內容。 */
    public static MotoConfig local = new MotoConfig();
    /** 實際拿來算物理的數值；連到別人的伺服器時以伺服器為準。 */
    public static MotoConfig active = local;

    public final double[] v = new double[DEFS.length];

    public MotoConfig() { for (int i = 0; i < v.length; i++) v[i] = (double) DEFS[i][1]; }

    public double maxSpeed() { return v[0] / 20.0; }
    public double nitroMult() { return v[1]; }
    public int nitroTicks() { return Math.max(1, (int) Math.round(v[2] * 20)); }
    public int cooldownTicks() { return (int) Math.round(v[3] * 20); }
    public double climb() { return v[4]; }
    public double radius(boolean nitro) { return v[5] + (nitro ? 4 : 0); }
    public int restoreTicks() { return (int) Math.round(v[6] * 20); }
    public double recallDistance() { return v[7]; }
    public double fov() { return v[8]; }
    public float volume() { return (float) v[9]; }
    public boolean fuelOn() { return v[10] > 0.5; }
    public double fuelRange() { return v[11]; }
    public double nitroFuel() { return v[12]; }
    /** 0 自動、1 Create、2 原版。 */
    public int recipeMode() { return (int) v[13]; }

    public boolean headlight() { return v[14] > 0.5; }

    /** 從設定畫面改數值並存檔。client 是改自己那幾項，play 是改影響玩法的。看不懂的數字維持原樣。 */
    public static synchronized void update(double[] in, boolean client, boolean play) {
        MotoConfig c = new MotoConfig();
        for (int i = 0; i < c.v.length; i++) {
            boolean take = (isClient(i) ? client : play) && i < in.length && !Double.isNaN(in[i]);
            c.v[i] = take ? Math.max(min(i), Math.min((double) DEFS[i][3], in[i])) : local.v[i];
            if (options(i) != null) c.v[i] = Math.rint(c.v[i]);
        }
        try { c.save(); } catch (Exception e) { Moto.LOG.warn("設定檔存不進去，這次只在遊戲裡生效：{}", e.toString()); }
        boolean shared = active == local;
        local = c;
        if (shared) active = c;
    }

    private static String[] options(int i) { return DEFS[i].length > 5 ? (String[]) DEFS[i][5] : null; }
    private static String show(int i, double d) {
        String[] o = options(i);
        return o == null ? String.valueOf(d) : o == BOOL ? o[(int) d] : "\"" + o[(int) d] + "\"";
    }

    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("yoyo-moto.json5"); }

    /** 讀設定檔。讀不懂就用預設值，並且不覆蓋使用者的檔案。回傳是否成功。 */
    public static boolean load() {
        MotoConfig c = new MotoConfig();
        boolean ok = true;
        try {
            if (Files.exists(path())) {
                // Gson 的寬鬆模式本來就看得懂 // 註解；結尾多的逗號先拿掉
                String text = Files.readString(path()).replaceAll(",(\\s*(//[^\\n]*\\s*)*})", "$1");
                JsonObject o = JsonParser.parseString(text).getAsJsonObject();
                boolean missing = false;
                for (int i = 0; i < DEFS.length; i++) {
                    String key = (String) DEFS[i][0];
                    if (!o.has(key)) { missing = true; continue; }
                    double d;
                    if (options(i) != null) {
                        d = Arrays.asList(options(i)).indexOf(o.get(key).getAsString().trim());
                        if (d < 0) { Moto.LOG.warn("設定「{}」看不懂，用預設值", key); d = (double) DEFS[i][1]; }
                    } else d = o.get(key).getAsDouble();
                    if (Double.isNaN(d)) continue;
                    c.v[i] = Math.max((double) DEFS[i][2], Math.min((double) DEFS[i][3], d));
                }
                if (missing) c.save();
            } else c.save();
        } catch (Exception e) {
            Moto.LOG.warn("設定檔讀不懂，這次先沿用目前的數值：{}", e.toString());
            return false;
        }
        boolean shared = active == local;
        local = c;
        if (shared) active = c;
        return ok;
    }

    private void save() throws Exception {
        StringBuilder s = new StringBuilder("// McMotor 設定檔。改完存檔，在遊戲裡輸入 /moto reload 就會套用，不用重開。\n{\n");
        for (int i = 0; i < DEFS.length; i++) {
            s.append("  // ").append(DEFS[i][4]);
            if (options(i) == null) s.append("可以填 ").append(DEFS[i][2]).append(" 到 ").append(DEFS[i][3]).append("，");
            s.append("預設 ").append(show(i, (double) DEFS[i][1])).append("。\n  \"").append(DEFS[i][0]).append("\": ").append(show(i, v[i]))
             .append(i < DEFS.length - 1 ? ",\n\n" : "\n");
        }
        Files.createDirectories(path().getParent());
        Files.writeString(path(), s.append("}\n").toString());
    }

    public void write(FriendlyByteBuf b) { for (double d : v) b.writeDouble(d); }
    public static MotoConfig read(FriendlyByteBuf b) {
        MotoConfig c = new MotoConfig();
        for (int i = 0; i < c.v.length && b.readableBytes() >= 8; i++) c.v[i] = b.readDouble();
        return c;
    }
}
