package yoyo.mototest;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 把目前載入的配方畫成一張表，截圖給人看。 */
class RecipeSheet extends Screen {
    private final List<String> ids;
    RecipeSheet(List<String> ids) { super(Component.literal("")); this.ids = ids; }
    @Override public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, width, height, 0xFFF2F2F2);
        int cw = width / 3, ch = height / 3;
        for (int i = 0; i < ids.size(); i++) {
            CraftingRecipe r = (CraftingRecipe) minecraft.level.getRecipeManager().byKey(new ResourceLocation("yoyo-moto", ids.get(i))).orElseThrow();
            int x = 10 + i % 3 * cw, y = 6 + i / 3 * ch;
            ItemStack out = r.getResultItem(minecraft.level.registryAccess());
            g.drawString(font, out.getHoverName(), x, y, 0xFF141414, false);
            int w = r instanceof ShapedRecipe s ? s.getWidth() : 3;
            Map<String, Integer> need = new LinkedHashMap<>();
            int n = Math.max(3, w), sh = (n - 3) * 18;
            for (int k = 0; k < n * n; k++) slot(g, x + k % n * 18, y + 12 + k / n * 18);
            for (int k = 0; k < r.getIngredients().size(); k++) {
                ItemStack[] opts = r.getIngredients().get(k).getItems();
                if (opts.length == 0) continue;
                g.renderItem(opts[opts.length - 1], x + k % w * 18 + 1, y + 13 + k / w * 18);
                need.merge(opts[opts.length - 1].getHoverName().getString(), 1, Integer::sum);
            }
            g.drawString(font, "→", x + 58 + sh, y + 35 + sh / 2, 0xFF141414, false);
            slot(g, x + 72 + sh, y + 30 + sh / 2); g.renderItem(out, x + 73 + sh, y + 31 + sh / 2); g.renderItemDecorations(font, out, x + 73 + sh, y + 31 + sh / 2);
            int ty = y + 12;
            for (var e : need.entrySet()) { g.drawString(font, e.getKey() + " ×" + e.getValue(), x + 96 + sh, ty, 0xFF3A3A3A, false); ty += 11; }
        }
    }
    private static void slot(GuiGraphics g, int x, int y) { g.fill(x, y, x + 18, y + 18, 0xFF6E6E6E); g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF); g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B); }
}
