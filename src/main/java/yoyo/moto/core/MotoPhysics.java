package yoyo.moto.core;

/** 騎乘物理，不引用任何 Minecraft 類別。長度單位是格，時間單位是刻（1/20 秒）。 */
public class MotoPhysics {
    /** 車頭（倒車時是車尾）離中心多遠，用來擋住車頭插進牆裡。 */
    static final double NOSE = 0.75;
    static final double GRAVITY = 0.08;
    public static final double RIDDEN_HEIGHT = 1.95;

    public double speed;
    public float steer, turn;
    private double vy, climbVel, climbBase;
    private boolean climbing;
    /** 這一刻是被液體表面撐住的。 */
    public boolean onLiquid;

    public void reset(double y) {
        speed = vy = climbVel = 0;
        steer = turn = 0;
        climbing = onLiquid = false;
        climbBase = y;
    }

    /**
     * 油門和轉向。gas、side 是 -1、0、1（side 正的是往左）。
     * boost 是氮氣倍率，沒在噴就傳 1；drag 是拖累，一般是 1，泡在水裡會小於 1。回傳這一刻要轉幾度。
     */
    public float control(float gas, float side, double topSpeed, double boost, double drag) {
        double max = topSpeed * boost * drag;
        if (boost > 1) speed = Math.min(max, Math.max(speed, 0) + topSpeed * 0.2);
        else if (speed > max) speed = Math.max(max, speed - 0.05);
        else if (gas > 0) speed = speed < 0 ? speed + 0.06 : Math.min(max, speed + max * 0.045 * (1.12 - speed / max));
        if (gas < 0 && boost <= 1) speed = speed > 0 ? Math.max(0, speed - 0.05) : Math.max(-topSpeed * drag * 0.25, speed - 0.012);
        if (gas == 0 && boost <= 1) {
            speed *= 0.982;
            speed = Math.abs(speed) < 0.004 ? 0 : speed - Math.signum(speed) * 0.002;
        }
        steer += (side - steer) * 0.25f;
        if (Math.abs(steer) < 0.01f) steer = 0;
        double grip = Math.min(1, Math.abs(speed) / 0.18);
        return turn = (float) (-steer * Math.signum(speed) * grip * (6.5 - 3.3 * Math.min(1, Math.abs(speed) / topSpeed)));
    }

    /** 依照目前速度和車頭方向走一步。 */
    public void step(Terrain t, double yawDegrees, double climbLimit) {
        double rad = Math.toRadians(yawDegrees), s = speed < 0 ? -1 : 1;
        double dx = -Math.sin(rad) * s, dz = Math.cos(rad) * s, dist = Math.abs(speed);
        double x0 = t.x(), y0 = t.y(), z0 = t.z();
        boolean grounded = t.onGround() || onLiquid;

        double dy;
        double target = dist > 0 ? probe(t, dx, dz, dist, climbLimit, grounded) : Double.NaN;
        if (!Double.isNaN(target)) {
            climbing = true;
            vy = 0;
            double left = target - y0;
            climbVel = left <= 0 ? 0 : Math.min(climbVel + 0.25, 0.9);
            dy = left <= 0 ? Math.max(left, -0.25) : Math.min(left, Math.min(climbVel, left * 0.6 + 0.12));
        } else {
            climbing = false;
            climbVel = 0;
            vy = grounded ? -GRAVITY : (vy - GRAVITY) * 0.98;
            dy = vy;
        }

        // 液體表面當成地面；萬一已經泡進去了，直接拉回表面
        onLiquid = false;
        double surface = t.liquidSurface(x0 + dx * dist, y0, y0 + dy, z0 + dz * dist);
        if (surface >= y0 + dy) {
            dy = surface - y0;
            onLiquid = true;
            vy = 0;
        }

        t.move(dx * dist, dy, dz * dist, dist > 0 ? dx * NOSE : 0, dist > 0 ? dz * NOSE : 0);

        if (t.onGround() || onLiquid) climbBase = t.y();
        else climbBase = Math.min(climbBase, t.y());
        if (t.onGround()) vy = 0;
        double went = (t.x() - x0) * dx + (t.z() - z0) * dz;
        // 爬高牆時車頭頂著牆不算撞停，速度慢慢掉一點就好
        if (went < dist - 0.01) speed = climbing ? speed * 0.97 : s * Math.max(0, went);
    }

    /**
     * 看前面要抬多高才過得去。前面沒東西、太高或上面被擋住就是 NaN。
     * 會提早幾格開始抬，所以看起來像騎上斜坡，不是撞到牆才跳上去。
     */
    private double probe(Terrain t, double dx, double dz, double dist, double climbLimit, boolean grounded) {
        double y = t.y(), h = climbing ? y - 0.6 : y, start = h;
        double limit = (grounded ? y : Math.min(climbBase, y)) + climbLimit + 1e-3;
        double reach = NOSE + dist * 3.5, prev = 0;
        boolean found = false;
        for (double d = climbing ? 0 : 0.2; ; d += 0.25) {
            d = Math.min(d, reach);
            double need = h;
            for (int i = 0; i < 40 && need <= limit; i++) {
                double top = t.topOf(t.x() + dx * d, need, t.z() + dz * d);
                if (top <= need) break;
                need = top;
            }
            if (need > h) {
                if (need > limit) break;
                // 抬升的那一柱不能有屋簷或天花板
                if (need > y && !t.free(t.x() + dx * prev, Math.max(h, y), t.z() + dz * prev, need + RIDDEN_HEIGHT)) break;
                h = need;
                found = true;
            }
            prev = d;
            if (d >= reach) break;
        }
        // 多抬 0.0001 格：伺服器檢查載具時會往下偏一點點，貼齊頂面會被當成撞牆拉回來
        return found && h > start && (h > y + 1e-4 || climbing) ? h + 1e-4 : Double.NaN;
    }
}
