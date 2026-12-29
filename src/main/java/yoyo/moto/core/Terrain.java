package yoyo.moto.core;

/** 物理需要知道的地形資訊。換 Minecraft 版本時只要重寫這個介面的實作。 */
public interface Terrain {
    double x();
    double y();
    double z();
    boolean onGround();
    /** 以 (x,y,z) 為腳底、人車大小的箱子碰到的方塊最高頂到哪；沒碰到是負無限大。 */
    double topOf(double x, double y, double z);
    /** 以 (x,z) 為中心，從 y0 到 y1 的柱子是不是空的。 */
    boolean free(double x, double y0, double z, double y1);
    /** 從 y0 掉到 y1 途中會碰到的「可以騎的液體」表面高度；沒有就是負無限大。 */
    double liquidSurface(double x, double y0, double y1, double z);
    /** 實際移動，會被方塊擋住。noseX/noseZ 是車頭相對中心的位置。 */
    void move(double dx, double dy, double dz, double noseX, double noseZ);
}
