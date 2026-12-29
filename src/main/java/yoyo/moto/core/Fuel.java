package yoyo.moto.core;

/** 油量計算。油量用 0 到 1 的比例存，之後改滿油里程也不會弄壞存檔。不引用 Minecraft 類別。 */
public final class Fuel {
    private Fuel() { }
    /** 沒油時的極速，每刻幾格（每秒 6 格）。 */
    public static final double EMPTY_SPEED = 6 / 20.0;
    /** 低於這個比例就提醒。 */
    public static final double LOW = 0.2;
    /** 一刻內移動超過這麼多格當成傳送，不扣油。 */
    private static final double TELEPORT = 60;

    public static double afterMove(double fuel, double blocks, double range) {
        return blocks <= 0 || blocks > TELEPORT ? fuel : Math.max(0, fuel - blocks / range);
    }
    public static double afterNitro(double fuel, double cost, double range) { return Math.max(0, fuel - cost / range); }
    public static double topSpeed(double normal, boolean empty) { return empty ? Math.min(normal, EMPTY_SPEED) : normal; }
}
