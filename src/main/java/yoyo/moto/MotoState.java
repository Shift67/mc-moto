package yoyo.moto;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 存在世界存檔裡的機車資料，一個玩家一筆。 */
public class MotoState extends SavedData {
    public static class Data {
        public int color = 14; // DyeColor.RED
        public boolean sea, lava;
        /** 目前唯一有效的那台實體；null 代表收起來了。其他 UUID 的機車一律作廢。 */
        public UUID active;
    }

    private final Map<UUID, Data> all = new HashMap<>();

    public static MotoState get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(MotoState::load, MotoState::new, "yoyo_moto");
    }

    public Data peek(UUID player) { return player == null ? null : all.get(player); }
    public Data of(UUID player) { setDirty(); return all.computeIfAbsent(player, k -> new Data()); }

    static MotoState load(CompoundTag t) {
        MotoState s = new MotoState();
        CompoundTag players = t.getCompound("players");
        for (String k : players.getAllKeys()) {
            try {
                CompoundTag c = players.getCompound(k);
                Data d = new Data();
                if (c.contains("color")) d.color = Math.floorMod(c.getInt("color"), 16);
                d.sea = c.getBoolean("sea");
                d.lava = c.getBoolean("lava");
                if (c.hasUUID("active")) d.active = c.getUUID("active");
                s.all.put(UUID.fromString(k), d);
            } catch (Exception e) { Moto.LOG.error("跳過一筆壞掉的機車資料 {}", k, e); }
        }
        return s;
    }

    @Override public CompoundTag save(CompoundTag t) {
        CompoundTag players = new CompoundTag();
        all.forEach((k, d) -> {
            CompoundTag c = new CompoundTag();
            c.putInt("color", d.color);
            c.putBoolean("sea", d.sea);
            c.putBoolean("lava", d.lava);
            if (d.active != null) c.putUUID("active", d.active);
            players.put(k.toString(), c);
        });
        t.put("players", players);
        t.putInt("format", 1);
        return t;
    }
}
