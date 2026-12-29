package yoyo.moto.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongPredicate;

/** 一個維度裡鋪出來的路面什麼時候該恢復。不引用任何 Minecraft 類別，位置用一個 long 表示。 */
public class Paving {
    public interface Column { void at(int dx, int dz); }

    private final Map<Long, Long> until = new HashMap<>();

    /** 走過以車為中心的圓裡每一根柱子。 */
    public static void disc(double radius, Column c) {
        int r = (int) Math.floor(radius);
        double edge = (radius + 0.5) * (radius + 0.5); // 多半格，圓的四個端點才不會只剩一格寬
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                if (x * x + z * z <= edge) c.at(x, z);
    }

    public void keep(long pos, long untilTick) { until.merge(pos, untilTick, Math::max); }
    public void forget(LongPredicate which) { until.keySet().removeIf(which::test); }
    public int size() { return until.size(); }
    public List<Long> all() { return new ArrayList<>(until.keySet()); }
    public List<Long> due(long now) {
        List<Long> l = new ArrayList<>();
        until.forEach((p, t) -> { if (t <= now) l.add(p); });
        return l;
    }
    public void done(long pos) { until.remove(pos); }
}
