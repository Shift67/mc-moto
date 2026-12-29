package yoyo.moto;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;

import java.nio.file.Files;
import java.nio.file.Path;

/** 所有可調數值都在這裡。欄位順序就是設定檔的順序。 */
public class MotoConfig {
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
    };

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
                    double d = o.get(key).getAsDouble();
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
        StringBuilder s = new StringBuilder("// yoyo-moto 設定檔。改完存檔，在遊戲裡輸入 /moto reload 就會套用，不用重開。\n{\n");
        for (int i = 0; i < DEFS.length; i++) {
            s.append("  // ").append(DEFS[i][4]).append("可以填 ").append(DEFS[i][2]).append(" 到 ").append(DEFS[i][3])
             .append("，預設 ").append(DEFS[i][1]).append("。\n  \"").append(DEFS[i][0]).append("\": ").append(v[i])
             .append(i < DEFS.length - 1 ? ",\n\n" : "\n");
        }
        Files.createDirectories(path().getParent());
        Files.writeString(path(), s.append("}\n").toString());
    }

    public void write(FriendlyByteBuf b) { for (double d : v) b.writeDouble(d); }
    public static MotoConfig read(FriendlyByteBuf b) {
        MotoConfig c = new MotoConfig();
        for (int i = 0; i < c.v.length; i++) c.v[i] = b.readDouble();
        return c;
    }
}
