package yoyo.moto.core;

/** 氮氣計時：噴幾刻、冷卻幾刻。不引用 Minecraft 類別。 */
public class Nitro {
    private int left, cooldown, cooldownTotal = 1;

    public boolean active() { return left > 0; }
    public boolean ready() { return left == 0 && cooldown == 0; }

    /** slack 是容許提早幾刻，伺服器端用來抵銷網路延遲。 */
    public boolean start(int ticks, int cooldownTicks, int slack) {
        if (left > 0 || cooldown > slack) return false;
        left = ticks;
        cooldown = cooldownTotal = Math.max(1, cooldownTicks);
        return true;
    }

    /** 走一刻。回傳 true 代表剛好在這一刻冷卻完成。噴完才開始冷卻。 */
    public boolean tick() {
        if (left > 0) { left--; return false; }
        return cooldown > 0 && --cooldown == 0;
    }

    /** 冷卻條：1 是可以噴，0 是剛噴完。噴的時候會從 1 降到 0。 */
    public float charge(int boostTicks) {
        if (left > 0) return Math.min(1, (float) left / boostTicks);
        return 1 - (float) cooldown / cooldownTotal;
    }
}
