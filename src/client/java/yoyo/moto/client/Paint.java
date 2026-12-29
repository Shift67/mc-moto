package yoyo.moto.client;

/** 16 種染料的車漆。紅白黑藍綠黃銀七色照模型檔的 paint_colors，其他自己配。索引是 DyeColor 的編號。 */
final class Paint {
    private static final int[] MAIN = {0xe9e9e6, 0xe8741a, 0xb83aae, 0x4aa8e0, 0xf0b90f, 0x7cc41f, 0xe888a8, 0x4a4e54,
        0x9aa0a8, 0x1a8f96, 0x7030a8, 0x1a4fc4, 0x6e4426, 0x1f8f3e, 0xc8141c, 0x26272b};
    private static final int[] DARK = {0xa9abad, 0x94460c, 0x74226d, 0x2a6a94, 0xa87a05, 0x4b7a10, 0xa45673, 0x2c2f33,
        0x62676e, 0x0f585c, 0x441b68, 0x0f2f7a, 0x412715, 0x125526, 0x7d0c12, 0x141518};
    static int main(int i) { return MAIN[i & 15]; }
    static int dark(int i) { return DARK[i & 15]; }
    private Paint() { }
}
