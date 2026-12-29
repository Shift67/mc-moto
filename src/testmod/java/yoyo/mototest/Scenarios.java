package yoyo.mototest;

import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.Vec3;
import yoyo.moto.*;

import java.util.*;

import static yoyo.mototest.MotoTest.*;

class Scenarios {
    static void run(String s) throws Exception {
        for (String part : s.split(",")) switch (part) {
            case "ride" -> { openWorld("ZZ_moto_test_ride"); rideTest(); }
            case "climb" -> { openWorld("ZZ_moto_test_climb"); climbTest(); }
            case "terrain" -> { openWorld("ZZ_moto_test_terrain"); terrainTest(); }
            case "fall" -> { openWorld("ZZ_moto_test_fall"); fallTest(); }
            case "park" -> { openWorld("ZZ_moto_test_park"); parkTest(); }
            case "recall" -> { openWorld("ZZ_moto_test_recall"); recallTest(); }
            case "nitro" -> { openWorld("ZZ_moto_test_nitro"); nitroTest(); }
            case "oldsave" -> oldsaveTest();
            case "craft" -> { openWorld("ZZ_moto_test_craft"); craftTest(); }
            case "fuel" -> { openWorld("ZZ_moto_test_fuel"); fuelTest(); }
            case "look" -> { openWorld("ZZ_moto_test_look"); lookTest(); }
            default -> throw new IllegalArgumentException(part);
        }
    }

    /** 清出一條往 +Z 的跑道。 */
    static void lane(int x, int len) throws Exception {
        fill(x - 6, G, -8, x + 6, G + 16, len, Blocks.AIR);
        fill(x - 6, G - 1, -8, x + 6, G - 1, len, Blocks.GRASS_BLOCK);
    }

    static void rideTest() throws Exception {
        lane(0, 130);
        mountAt(0.5, G, 0.5, 0);
        check("第一次用鑰匙就得到車並騎上", bikes().size() == 1, bikes().size());
        clientDo(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)); ticks(5); shot("back");
        clientDo(() -> mc.options.setCameraType(CameraType.FIRST_PERSON)); ticks(3); shot("first");
        Log l = ride(130);
        check("極速每秒 17 格", Math.abs(l.end(20) - 17) < 0.1, f(l.end(20)));
        info("一秒 / 兩秒時速度 " + f(l.avg(18, 22)) + " / " + f(l.avg(38, 42)));
        held.clear(); releaseKeys(); l = new Log(); ticks(20); l.stop();
        check("放開油門會滑行，不是急停", l.end(3) > 5 && l.end(3) < 15, f(l.end(3)));
        Vec3 sv = server(p -> p.getVehicle().position()), cv = client(() -> bike().position());
        check("伺服器和客戶端位置一致", sv.distanceTo(cv) < 1.5, f(sv.distanceTo(cv)));

        // 轉彎
        fill(100, G, -40, 180, G + 3, 60, Blocks.AIR);
        mountAt(140.5, G, 0.5, 0);
        ride(60); held.add(mc.options.keyLeft);
        float y0 = client(() -> bike().getYRot()); ticks(10); float y1 = client(() -> bike().getYRot());
        check("按左會往左轉", y1 < y0 - 10, f(y1 - y0));

    }

    static void climbTest() throws Exception {
        Log l;
        // 10 格懸崖
        lane(20, 110); fill(14, G, 40, 26, G + 9, 110, Blocks.STONE);
        mountAt(20.5, G, 0.5, 0); l = ride(85);
        check("10 格懸崖騎得上去", Math.abs(l.last()[1] - (G + 10)) < 0.01 && l.last()[2] > 45, f(l.last()[1] - G) + " z=" + f(l.last()[2]));
        check("懸崖每刻上升不超過 0.95 格，沒有瞬移", l.maxRise() <= 0.95, f(l.maxRise()));
        check("爬懸崖沒有卡進方塊", l.inside == 0, l.inside);

        // 11 格：太高
        lane(40, 70); fill(34, G, 40, 46, G + 10, 70, Blocks.STONE);
        mountAt(40.5, G, 0.5, 0); l = ride(90);
        check("11 格牆會停下來", l.last()[1] < G + 0.1 && l.last()[2] < 39.6 && l.end(5) < 0.5, f(l.last()[1] - G) + " z=" + f(l.last()[2]));

        // 屋簷
        lane(60, 70); fill(54, G, 40, 66, G + 4, 60, Blocks.OAK_PLANKS); fill(54, G + 5, 38, 66, G + 5, 62, Blocks.OAK_SLAB);
        mountAt(60.5, G, 0.5, 0); l = ride(90);
        check("有屋簷的房子停在牆邊", l.last()[1] < G + 0.1 && l.last()[2] < 39.6 && l.last()[2] > 38, f(l.last()[1] - G) + " z=" + f(l.last()[2]));
        check("停在牆邊沒有卡進方塊", l.inside == 0, l.inside);
        clientDo(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)); ticks(3); shot("eave");
        held.clear(); releaseKeys(); held.add(mc.options.keyDown); ticks(40); held.clear(); releaseKeys();
        check("停在牆邊之後可以倒車離開", client(() -> bike().getZ()) < 37.5, f(client(() -> bike().getZ())));

    }

    static void terrainTest() throws Exception {
        Log l;
        // 樓梯狀地形
        lane(80, 130); for (int i = 0; i < 9; i++) fill(74, G + i, 30 + i * 4, 86, G + i, 130, Blocks.STONE);
        mountAt(80.5, G, 0.5, 0); l = ride(110);
        check("一格一格的階梯順順上去", l.last()[1] >= G + 8.9 && l.maxRise() < 0.75 && l.inside == 0, "升 " + f(l.last()[1] - G) + " 每刻最多 " + f(l.maxRise()) + " 卡牆 " + l.inside);
        check("上階梯時速度掉不多", l.avg(55, 85) > 14, f(l.avg(55, 85)));

        // 花草雪地毯、耕地
        lane(200, 130);
        for (int z = 40; z < 120; z++) { Block b = List.of(Blocks.GRASS, Blocks.POPPY, Blocks.SNOW, Blocks.WHITE_CARPET, Blocks.COBWEB).get(z / 5 % 5); fill(194, G, z, 206, G, z, b); }
        mountAt(200.5, G, 0.5, 0); l = ride(120);
        check("花草雪地毯不減速", l.end(20) > 16.5, f(l.end(20)));
        lane(220, 130);
        fill(214, G - 1, 10, 226, G - 1, 110, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        fill(214, G, 10, 226, G, 110, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        mountAt(220.5, G, 0.5, 0); ride(80); dismount(); ticks(20);
        int bad = server(p -> { int n = 0; for (BlockPos b : BlockPos.betweenClosed(214, G - 1, 10, 226, G - 1, 110)) if (!p.level().getBlockState(b).is(Blocks.FARMLAND) || !p.level().getBlockState(b.above()).is(Blocks.WHEAT)) n++; return n; });
        check("騎過耕地加下車，作物沒壞", bad == 0, bad);

    }

    static void fallTest() throws Exception {
        Log l;
        // 亂地形：高低差、柱子、樹葉
        lane(240, 200);
        Random r = new Random(5);
        server(p -> { ServerLevel w = p.serverLevel(); for (int x = 234; x <= 246; x++) for (int z = 10; z < 190; z++) { int h = r.nextInt(12) == 0 ? r.nextInt(9) : r.nextInt(4) == 0 ? 1 : 0; for (int y = 0; y < h; y++) w.setBlock(new BlockPos(x, G + y, z), Blocks.STONE.defaultBlockState(), 18); } return null; });
        mountAt(240.5, G, 0.5, 0); l = ride(200);
        check("亂地形 10 秒沒卡進方塊", l.inside == 0, "z=" + f(l.last()[2]) + " 卡牆 " + l.inside + " 最大上升 " + f(l.maxRise()));
        if (l.last()[2] < 80) {
            for (int i = Math.max(0, l.pos.size() - 14); i < l.pos.size(); i++) info(Arrays.toString(l.pos.get(i)));
            int bx = (int) Math.floor(l.last()[0]), bz = (int) Math.floor(l.last()[2]);
            info(server(p -> { StringBuilder q = new StringBuilder("server " + p.getVehicle().position() + " 地形高度 "); for (int z = bz - 3; z < bz + 6; z++) { int h = 0; while (!p.level().getBlockState(new BlockPos(bx, G + h, z)).isAir()) h++; q.append(z).append(":").append(h).append(" "); } return q.toString(); }));
        }
        check("亂地形沒有被卡死", l.last()[2] > 80, f(l.last()[2]));

        // 摔落
        lane(260, 60); fill(256, G + 30, 0, 264, G + 30, 20, Blocks.STONE);
        cmd("gamemode survival @p");
        mountAt(260.5, G + 31, 2.5, 0); ride(80);
        check("騎著從 31 格高掉下來不受傷", server(p -> p.getHealth()) == 20f && client(() -> bike().getY()) < G + 0.1, server(p -> p.getHealth()));
        mountAt(260.5, G + 31, 2.5, 0); ride(48);
        double hy = client(() -> bike().getY());
        dismount(); for (int i = 0; i < 12; i++) { info(server(p -> p.getY() + " 地上=" + p.onGround() + " 摔落距離=" + p.fallDistance + " 保護=" + Moto.SAFE_FALL + " 血=" + p.getHealth())); ticks(4); }
        MotoEntity b = bikes().get(0);
        check("半空下車：人不受傷，車落地定住", hy > G + 5 && server(p -> p.getHealth()) == 20f && b.isParked() && Math.abs(b.getY() - G) < 0.01, "下車高度 " + f(hy - G) + " 血 " + server(p -> p.getHealth()) + " 車 y " + f(b.getY() - G));
    }

    static String pose(MotoEntity b) { return b.getX() + "," + b.getY() + "," + b.getZ() + "," + b.getYRot(); }

    static void parkTest() throws Exception {
        fill(580, G, -20, 620, G + 6, 40, Blocks.AIR); // 離出生點遠一點，出生點的區塊永遠不會卸載
        mountAt(600.5, G, 0.5, 37); ride(25); dismount(); ticks(15);
        MotoEntity b = bikes().get(0); String p0 = pose(b);
        check("下車後定住", b.isParked(), p0);
        shot("parked");
        BlockPos at = b.blockPosition();
        // 水沖
        fill(at.getX() + 2, G, at.getZ(), at.getX() + 2, G, at.getZ(), Blocks.WATER);
        server(p -> { p.serverLevel().scheduleTick(new BlockPos(at.getX() + 2, G, at.getZ()), net.minecraft.world.level.material.Fluids.WATER, 1); return null; });
        ticks(60);
        boolean wet = server(p -> !p.level().getFluidState(at).isEmpty());
        check("水沖不走", wet && pose(b).equals(p0), "車泡在水裡=" + wet);
        fill(at.getX() - 12, G, at.getZ() - 12, at.getX() + 12, G, at.getZ() + 12, Blocks.AIR); ticks(5);
        // 活塞
        BlockPos pp = at.west(2);
        server(p -> { ServerLevel w = p.serverLevel(); w.setBlockAndUpdate(pp, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST)); w.setBlockAndUpdate(pp.east(), Blocks.STONE.defaultBlockState()); w.setBlockAndUpdate(pp.above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); return null; });
        ticks(15);
        boolean pushed = server(p -> p.level().getBlockState(pp.east(2)).is(Blocks.STONE));
        check("活塞推不動", pushed && pose(b).equals(p0), "活塞有動作=" + pushed);
        // TNT
        tp(at.getX() + 0.5, G, at.getZ() + 18, 180);
        server(p -> { p.setInvulnerable(true); for (int i = 0; i < 3; i++) { PrimedTnt t = new PrimedTnt(p.level(), at.getX() + 1.5, G, at.getZ() + .5, null); t.setFuse(5); p.level().addFreshEntity(t); } return null; });
        ticks(25);
        boolean hole = server(p -> p.level().getBlockState(at.below()).isAir());
        check("TNT 炸不動", hole && pose(b).equals(p0), "地面被炸開=" + hole);
        cmd("kill @e[type=yoyo-moto:moto]"); ticks(5);
        check("/kill 沒用", bikes().size() == 1 && pose(bikes().get(0)).equals(p0), bikes().size());
        // 離開很遠再回來
        tp(3000.5, G, 0.5, 0); ticks(60);
        check("離開後車有被卸載", bikes().isEmpty(), bikes().size());
        tp(at.getX() + 0.5, G, at.getZ() + 8, 180); ticks(40);
        List<MotoEntity> back = bikes();
        check("離開很遠再回來位置角度不變", back.size() == 1 && pose(back.get(0)).equals(p0), back.isEmpty() ? "不見了" : pose(back.get(0)));
        String cp = client(() -> { for (var e : mc.level.entitiesForRendering()) if (e instanceof MotoEntity m) return f(m.getX() - back.get(0).getX()) + "," + f(m.getZ() - back.get(0).getZ()) + "," + f(m.getYRot() - back.get(0).getYRot()); return "畫面上沒有"; });
        check("畫面上看到的位置角度也一樣", cp.replace("-", "").equals("0.000,0.000,0.000"), cp);
        // 重開世界後仍然定住 在 reload 測
    }

    static void recallTest() throws Exception {
        mountAt(600.5, G, 0.5, 37); dismount(); BlockPos at = bikes().get(0).blockPosition();
        // 停在沒載入的區塊，叫出新的
        tp(3000.5, G, 0.5, 0); ticks(60);
        key();
        check("遠處召回並直接騎上", client(MotoTest::bike) != null && bikes().size() == 1, bikes().size());
        dismount();
        tp(at.getX() + 0.5, G, at.getZ() + 8, 180); ticks(40);
        check("舊的那台載入後自動消失", bikes().stream().noneMatch(m -> Math.abs(m.getX() - 600) < 100), bikes().size());
        // 別的維度
        server(p -> { ServerLevel n = srv().getLevel(net.minecraft.world.level.Level.NETHER);
            for (BlockPos q : BlockPos.betweenClosed(-4, 99, -4, 4, 104, 4)) n.setBlockAndUpdate(q, (q.getY() == 99 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            p.teleportTo(n, 0.5, 100, 0.5, 0, 0); return null; });
        ticks(60);
        key();
        check("別的維度也能召回", client(MotoTest::bike) != null && bikes().size() == 1, bikes().size());
        dismount(); cmd("execute in minecraft:overworld run tp @p 0.5 " + G + " 30.5"); ticks(40);
        key(); check("從地獄叫回主世界", client(MotoTest::bike) != null && bikes().size() == 1, bikes().size());
        // 收放 50 次
        int worst = 0;
        for (int i = 0; i < 100; i++) { key(); worst = Math.max(worst, bikes().size()); }
        check("收放 50 次永遠最多一台", worst == 1 && client(MotoTest::bike) != null, "最多 " + worst);
        // 騎著收起來
        key(); check("騎著可以直接收", bikes().isEmpty() && client(() -> mc.player.getVehicle() == null), bikes().size());
        // 空間不夠
        fill(98, G, 98, 102, G + 1, 102, Blocks.STONE); fill(100, G, 100, 100, G + 1, 100, Blocks.AIR); fill(98, G + 2, 98, 102, G + 2, 102, Blocks.STONE);
        tp(100.5, G, 100.5, 0); ticks(20);
        key(); info("一格寬兩格高的洞：" + (bikes().isEmpty() ? "提示不夠" : "叫得出來"));
        if (!bikes().isEmpty()) key();
        fill(100, G + 1, 100, 100, G + 1, 100, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
        key(); check("空間不夠就不叫出來", bikes().isEmpty() && client(() -> mc.player.getVehicle() == null), bikes().size());
        // 虛空
        tp(300.5, G, 0.5, 0);
        fill(296, -64, -4, 304, -61, 8, Blocks.AIR); server(p -> { p.setInvulnerable(true); return null; });
        fill(300, G - 1, 0, 300, G - 1, 0, Blocks.STONE); tp(300.5, G, 0.5, 0); key();
        fill(300, G - 1, 0, 300, G - 1, 0, Blocks.AIR); ticks(10); dismount(); cmd("tp @p 320 " + G + " 0"); ticks(100);
        check("掉進虛空也不會消失", bikes().size() == 1, bikes().isEmpty() ? "沒了" : f(bikes().get(0).getY()));
        key(); check("掉進虛空後叫得回來", client(MotoTest::bike) != null && bikes().size() == 1, bikes().size());
        // 重進世界
        dismount(); String before = pose(bikes().get(0));
        openWorld("ZZ_moto_test_recall");
        check("重進世界後位置角度不變", bikes().size() == 1 && pose(bikes().get(0)).equals(before), bikes().isEmpty() ? "沒了" : pose(bikes().get(0)));
    }

    static void tapSpace() throws Exception { held.add(mc.options.keyJump); ticks(2); held.remove(mc.options.keyJump); clientDo(() -> mc.options.keyJump.setDown(false)); }

    static void nitroTest() throws Exception {
        lane(0, 330);
        mountAt(0.5, G, 0.5, 0); ride(75); shot("ready");
        Log l = new Log(); tapSpace(); ticks(12); shot("boost-first");
        check("伺服器知道在噴", server(p -> ((MotoEntity) p.getVehicle()).isBoosting()), "");
        ticks(40);
        tapSpace(); ticks(3); check("冷卻中按了沒反應", !client(() -> bike().isBoosting()), "");
        shot("cooldown");
        for (int i = 0; i < 200 && !client(() -> bike().nitro.ready()); i++) ticks(1);
        ticks(3); l.stop();
        int on = 0, cool = 0, first = -1; double top = 0, fov = 0;
        for (int i = 1; i < l.pos.size(); i++) {
            double[] q = l.pos.get(i);
            if (q[5] == 1) { on++; if (first < 0) first = i; }
            if (q[5] == -1) cool++;
            top = Math.max(top, l.avg(i - 1, i)); fov = Math.max(fov, q[4]);
        }
        check("噴氮氣真的變 1.6 倍（每秒 27.2 格）", Math.abs(top - 27.2) < 0.05, f(top) + "，一秒內跑了 " + f(l.avg(first, first + 20)) + " 格");
        check("按一下噴 1 秒", Math.abs(on - 20) <= 1, on + " 刻");
        check("冷卻 5 秒", Math.abs(cool - 100) <= 1, cool + " 刻");
        check("噴的時候視野變寬", fov > 1.2, f(fov));
        check("噴完速度回到 17、視野縮回", Math.abs(l.end(3) - 17) < 0.05 && l.last()[4] < 1.01, f(l.end(3)) + " / " + f(l.last()[4]));
        double jump = 0; for (int i = 1; i < l.pos.size(); i++) jump = Math.max(jump, l.pos.get(i - 1)[4] - l.pos.get(i)[4]);
        check("視野是平滑縮回", jump < 0.08, "每刻最多縮 " + f(jump));
        held.clear(); releaseKeys();
        // 第三人稱看火焰和光軌
        fill(-6, G, -8, 6, G + 6, 330, Blocks.AIR);
        cmd("time set midnight");
        mountAt(0.5, G, 0.5, 0); clientDo(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)); ride(40);
        for (int i = 0; i < 100 && !client(() -> bike().nitro.ready()); i++) ticks(1);
        tapSpace(); ticks(11); shot("boost-third");
        clientDo(() -> mc.options.setCameraType(CameraType.FIRST_PERSON)); cmd("time set noon");
        // 長按不會連噴
        held.add(mc.options.keyJump); ticks(130); boolean again = client(() -> bike() != null && bike().isBoosting()); held.remove(mc.options.keyJump);
        check("一直按著不會自己連噴", !again, again);
        // 爬坡時噴
        lane(20, 200); fill(14, G, 60, 26, G + 9, 200, Blocks.STONE);
        mountAt(20.5, G, 0.5, 0); l = new Log(); held.add(mc.options.keyUp); ticks(40); tapSpace(); ticks(50); l.stop();
        check("噴著氮氣上 10 格懸崖", l.last()[1] > G + 9.9 && l.inside == 0 && l.maxRise() <= 0.95, f(l.last()[1] - G) + " 卡牆 " + l.inside);
        // 其他時候空白鍵不受影響
        mountAt(100.5, G, 0.5, 0); dismount(); ticks(5);
        double y0 = client(() -> mc.player.getY()); held.add(mc.options.keyJump); ticks(4); double y1 = client(() -> mc.player.getY()); held.clear(); releaseKeys(); ticks(15);
        check("走路時空白鍵照樣跳", y1 > y0 + 0.5, f(y1 - y0));
        server(p -> { var h = net.minecraft.world.entity.EntityType.HORSE.create(p.level()); h.setTamed(true); h.equipSaddle(null); h.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0); p.level().addFreshEntity(h); p.startRiding(h, true); return null; });
        ticks(10); double hy = client(() -> mc.player.getVehicle().getY());
        held.add(mc.options.keyJump); ticks(12); held.remove(mc.options.keyJump); clientDo(() -> mc.options.keyJump.setDown(false));
        double peak = hy; for (int i = 0; i < 8; i++) { ticks(1); peak = Math.max(peak, client(() -> mc.player.getVehicle().getY())); }
        check("騎馬時空白鍵照樣跳", peak > hy + 0.4, f(peak - hy));
        server(p -> { p.stopRiding(); var h = net.minecraft.world.entity.EntityType.BOAT.create(p.level()); h.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0); p.level().addFreshEntity(h); p.startRiding(h, true); return null; });
        ticks(10); held.add(mc.options.keyJump); ticks(3); boolean j = client(() -> mc.player.input.jumping); held.clear(); releaseKeys();
        check("坐船時空白鍵沒被攔", j, j);
    }

    // ---------------------------------------------------------------- 配方

    /** 照配方的擺法放材料，確認只會做出這一樣東西。 */
    static net.minecraft.world.item.ItemStack craft(net.minecraft.server.level.ServerPlayer p, String id, Map<String, Integer> bag, List<String> bad) {
        var rm = srv().getRecipeManager();
        net.minecraft.world.item.crafting.CraftingRecipe r = null;
        for (var x : rm.getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING))
            if (x.getId().getNamespace().equals("yoyo-moto") && x.getId().getPath().replaceAll(".*/", "").equals(id)) {
                if (r != null) bad.add(id + " 有兩份配方");
                r = x;
            }
        if (r == null) { bad.add(id + " 沒有配方"); return net.minecraft.world.item.ItemStack.EMPTY; }
        var menu = new net.minecraft.world.inventory.CraftingMenu(0, p.getInventory());
        var grid = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 3, 3);
        int w = r instanceof net.minecraft.world.item.crafting.ShapedRecipe sr ? sr.getWidth() : 3, i = 0;
        for (var ing : r.getIngredients()) {
            if (!ing.isEmpty()) {
                var st = ing.getItems()[0].copy(); st.setCount(1);
                grid.setItem(i / w * 3 + i % w, st);
                String k = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
                if (k.startsWith("yoyo-moto:")) {
                    int have = bag.getOrDefault(k, 0);
                    if (have < 1) bad.add(id + " 缺 " + k); else bag.put(k, have - 1);
                }
            }
            i++;
        }
        var hits = rm.getRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, p.level());
        if (hits.size() != 1) bad.add(id + " 跟別的配方撞到：" + hits.stream().map(h -> h.getId().toString()).toList());
        var out = r.assemble(grid, p.level().registryAccess());
        bag.merge(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(out.getItem()).toString(), out.getCount(), Integer::sum);
        return out;
    }

    static List<String> buildAll() throws Exception {
        return server(p -> {
            List<String> bad = new ArrayList<>(); Map<String, Integer> bag = new HashMap<>();
            for (int i = 0; i < 4; i++) { craft(p, "engine_piston", bag, bad); craft(p, "cylinder", bag, bad); }
            for (String s : "crankshaft gearbox ignition engine frame exhaust wheel wheel front_fork fuel_tank fairing seat moto moto_key fuel_can_empty fuel_can_full".split(" ")) craft(p, s, bag, bad);
            if (bag.getOrDefault("yoyo-moto:moto", 0) != 1) bad.add("沒有做出機車");
            bag.remove("yoyo-moto:moto"); bag.values().removeIf(v -> v == 0);
            for (String k : List.of("moto_key", "fuel_can_full", "sea_core", "lava_core")) bag.remove("yoyo-moto:" + k);
            if (!bag.isEmpty()) bad.add("多出零件 " + bag);
            return bad;
        });
    }

    static void setConfig(String key, String value) throws Exception {
        java.nio.file.Path c = java.nio.file.Path.of("config/yoyo-moto.json5");
        String t = java.nio.file.Files.readString(c), n = t.replaceAll("\"" + key + "\": [^,\\n]+", "\"" + key + "\": " + value);
        java.nio.file.Files.writeString(c, n);
    }

    static void craftTest() throws Exception {
        boolean create = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("create");
        info("有沒有裝 Create：" + create);
        for (String mode : List.of("自動", "Create", "原版")) {
            setConfig("配方模式", "\"" + mode + "\""); cmd("reload"); Thread.sleep(3000); ticks(20);
            List<String> bad = buildAll();
            check("配方模式「" + mode + "」從零件做到整台車，沒有撞配方", bad.isEmpty(), RecipeMode.current() + " " + bad);
        }
        setConfig("配方模式", "\"自動\""); cmd("reload"); Thread.sleep(2000); ticks(20);
        // 沒有車時用鑰匙
        clientDo(() -> mc.player.getInventory().selected = 0);
        server(p -> { p.getInventory().clearContent(); p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(ModItems.KEY)); return null; }); ticks(5);
        clientDo(() -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND)); ticks(10);
        check("還沒有機車的人用鑰匙叫不出車", bikes().isEmpty() && server(p -> MotoState.get(srv()).peek(p.getUUID()) == null), bikes().size());
        server(p -> { p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(ModItems.MOTO)); return null; }); ticks(5);
        clientDo(() -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND)); ticks(10);
        check("使用機車物品後綁定並得到一把鑰匙", server(p -> MotoState.get(srv()).peek(p.getUUID()) != null && p.getInventory().countItem(ModItems.KEY) == 1 && p.getInventory().countItem(ModItems.MOTO) == 0), server(p -> p.getInventory().getItem(0).toString()));
        server(p -> { p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(ModItems.MOTO)); return null; }); ticks(5);
        clientDo(() -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND)); ticks(10);
        check("已經有車再用機車物品不消耗", server(p -> p.getInventory().countItem(ModItems.MOTO) == 1), "");
        fill(-6, G, -6, 6, G + 4, 6, Blocks.AIR); tp(0.5, G, 0.5, 0); key();
        check("用鑰匙叫得出車", client(MotoTest::bike) != null, "");
        // /moto 指令
        setConfig("極速", "20.0"); cmd("moto reload"); ticks(5);
        check("/moto reload 立刻套用", client(() -> MotoConfig.active.maxSpeed()) == 1.0, client(() -> MotoConfig.active.maxSpeed()));
        setConfig("極速", "17.0"); cmd("moto reload");
        int v = server(p -> srv().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "moto version")); ticks(5); shot("version");
        check("/moto version 有回應", v == 1, v);
    }

    // ---------------------------------------------------------------- 燃油

    static double fuelNow() throws Exception { return server(p -> MotoState.get(srv()).peek(p.getUUID()).fuel); }
    static void setFuel(double v) throws Exception { server(p -> { MotoState.Data d = MotoState.get(srv()).peek(p.getUUID()); d.fuel = v; MotoEntity m = Moto.findActive(srv(), d); if (m != null) m.apply(d); return null; }); ticks(4); }
    static void useOnBike(net.minecraft.world.item.ItemStack st) throws Exception {
        server(p -> { p.getInventory().setItem(0, st); return null; }); ticks(4);
        MotoEntity b = client(() -> { for (var e : mc.level.entitiesForRendering()) if (e instanceof MotoEntity m) return m; return null; });
        clientDo(() -> { mc.player.getInventory().selected = 0; mc.gameMode.interact(mc.player, b, net.minecraft.world.InteractionHand.MAIN_HAND); }); ticks(8);
    }

    static void fuelTest() throws Exception {
        lane(0, 330);
        mountAt(0.5, G, 0.5, 0); setFuel(1);
        Vec3 a = server(p -> p.getVehicle().position()); ride(100); held.clear(); releaseKeys(); for (int i = 0; i < 300 && client(() -> bike().phys.speed) != 0; i++) ticks(1); ticks(5);
        Vec3 b = server(p -> p.getVehicle().position()); double used = (1 - fuelNow()) * 10000;
        check("照實際移動距離扣油", Math.abs(used - a.distanceTo(b)) < 0.5, "騎 " + f(a.distanceTo(b)) + " 扣 " + f(used));
        double f0 = fuelNow(); ticks(30); check("停著不扣油", fuelNow() == f0, f((f0 - fuelNow()) * 10000));
        tapSpace(); ticks(100); Vec3 c = server(p -> p.getVehicle().position());
        double extra = (f0 - fuelNow()) * 10000 - b.distanceTo(c);
        check("噴一次氮氣多扣 50 格", Math.abs(extra - 50) < 0.5, f(extra));
        shot("hud"); setFuel(0.15); ticks(5); shot("hud-low");
        // 沒油
        mountAt(0.5, G, 0.5, 0); setFuel(0); Log l = ride(60);
        check("沒油時極速每秒 6 格", Math.abs(l.end(10) - 6) < 0.05, f(l.end(10)));
        tapSpace(); ticks(5); check("沒油不能噴氮氣", !client(() -> bike().isBoosting()), "");
        lane(20, 60); fill(14, G, 20, 26, G + 9, 60, Blocks.STONE);
        mountAt(20.5, G, 0.5, 0); setFuel(0); l = ride(160);
        check("沒油照樣爬 10 格懸崖", l.last()[1] > G + 9.9 && l.inside == 0, f(l.last()[1] - G));
        // 加油
        mountAt(40.5, G, 0.5, 0); dismount(); setFuel(0.4);
        useOnBike(new net.minecraft.world.item.ItemStack(ModItems.CAN_FULL));
        check("滿油罐加滿並還空油罐", fuelNow() == 1 && server(p -> p.getInventory().countItem(ModItems.CAN_EMPTY) == 1 && p.getInventory().countItem(ModItems.CAN_FULL) == 0), fuelNow());
        useOnBike(new net.minecraft.world.item.ItemStack(ModItems.CAN_FULL));
        check("油是滿的就不消耗", server(p -> p.getInventory().countItem(ModItems.CAN_FULL) == 1), "");
        // 收起來、重開
        setFuel(0.5); key(); key(); if (client(MotoTest::bike) == null) key();
        double half = fuelNow(); key();
        openWorld("ZZ_moto_test_fuel"); key();
        check("油用到一半收起來、重進世界再叫出來一樣", Math.abs(half - 0.5) < 1e-3 && fuelNow() == half && Math.abs(client(() -> bike().fuel()) - half) < 1e-4, f(half) + " / " + f(fuelNow()));
        setConfig("開啟燃油", "false"); cmd("moto reload"); ticks(5); setFuel(0);
        l = ride(80); shot("hud-off"); check("關閉燃油照滿油跑", Math.abs(l.end(5) - 17) < 0.2, f(l.end(5)));
        setConfig("開啟燃油", "true"); cmd("moto reload");
    }

    /** 先把舊版跑出來的 ZZ_moto_test_nitro 存檔複製到 saves，再跑這個。 */
    static void oldsaveTest() throws Exception {
        if (!java.nio.file.Files.exists(java.nio.file.Path.of("saves/ZZ_moto_test_nitro/data/yoyo_moto.dat"))) { check("有舊存檔可以測", false, "先複製存檔"); return; }
        openWorld("ZZ_moto_test_nitro");
        MotoState.Data d = server(p -> MotoState.get(srv()).peek(p.getUUID()));
        check("舊存檔載入後機車資料還在，油是滿的", d != null && d.fuel == 1 && d.color == 14, d == null ? "沒有資料" : "油 " + d.fuel + " 顏色 " + d.color);
        fill(-6, G, -6, 6, G + 4, 6, Blocks.AIR); tp(0.5, G, 0.5, 0); key(); if (client(MotoTest::bike) == null) key();
        check("舊存檔叫得出車", client(MotoTest::bike) != null && bikes().size() == 1, bikes().size());
    }

    // ---------------------------------------------------------------- 外觀

    static void lookTest() throws Exception {
        fill(-30, G, -30, 30, G + 8, 200, Blocks.AIR);
        mountAt(0.5, G, 0.5, 0); dismount();
        server(p -> { p.getInventory().clearContent(); return null; });
        tp(0.5, G, 3.5, 90);
        for (net.minecraft.world.item.DyeColor c : net.minecraft.world.item.DyeColor.values()) {
            useOnBike(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.DyeItem.byColor(c), 2));
            int left = server(p -> p.getInventory().getItem(0).getCount());
            int now = client(() -> { for (var e : mc.level.entitiesForRendering()) if (e instanceof MotoEntity m) return m.color(); return -1; });
            if (now != c.getId() || left != (c.getId() == 14 ? 2 : 1) && left != 1) check("染色 " + c, false, now + " 剩 " + left);
        }
        check("16 色染料都能換色，每次用 1 個", true, "");
        useOnBike(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLUE_DYE, 5));
        useOnBike(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLUE_DYE, 5));
        check("同色不消耗", server(p -> p.getInventory().getItem(0).getCount()) == 5, "");
        // 丟掉鑰匙、收起來再叫，顏色還在
        key(); key(); if (client(MotoTest::bike) == null) key();
        check("收放後顏色還在", client(() -> bike().color()) == 11, client(() -> bike().color()));
        dismount(); useOnBike(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RED_DYE));
        server(p -> { p.getInventory().clearContent(); return null; });
        clientDo(() -> mc.options.hideGui = true);
        // 側面、前面
        mountAt(0.5, G, 0.5, 0); dismount(); server(p -> { p.getInventory().clearContent(); return null; });
        view(-3.0, G + 0.2, 0.6, -90, 12, "side"); view(-2.0, G + 0.3, 2.8, -140, 14, "front"); view(2.2, G + 0.6, -2.2, 45, 18, "rear");
        cmd("time set midnight"); view(-2.0, G + 0.3, 2.8, -140, 14, "night-front"); view(2.2, G + 0.6, -2.2, 45, 18, "night-rear"); cmd("time set noon");
        // 騎乘姿勢和動態
        mountAt(0.5, G, 0.5, 0); server(p -> { p.getInventory().clearContent(); return null; });
        rideView(90, 0, "ride-side"); rideView(-150, 0, "ride-front");
        ride(50); held.add(mc.options.keyLeft); ticks(12);
        clientDo(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)); ticks(2); shot("lean-back"); 
        check("左右轉時車身傾斜", Math.abs(client(() -> yoyo.moto.client.TestAccess.lean(bike()))) > 15, f(client(() -> yoyo.moto.client.TestAccess.lean(bike()))));
        held.remove(mc.options.keyLeft); clientDo(() -> mc.options.keyLeft.setDown(false)); ticks(15);
        double w0 = client(() -> yoyo.moto.client.TestAccess.wheel(bike())), z0 = client(() -> { return mc.player.getVehicle().getX() * -Math.sin(Math.toRadians(bike().getYRot())) + mc.player.getVehicle().getZ() * Math.cos(Math.toRadians(bike().getYRot())); });
        ticks(10);
        double w1 = client(() -> yoyo.moto.client.TestAccess.wheel(bike())), z1 = client(() -> { return mc.player.getVehicle().getX() * -Math.sin(Math.toRadians(bike().getYRot())) + mc.player.getVehicle().getZ() * Math.cos(Math.toRadians(bike().getYRot())); });
        check("輪子轉速跟車速一致", Math.abs((w0 - w1) * 5.86 / 16 - (z1 - z0)) < 0.15, "輪子滾 " + f((w0 - w1) * 5.86 / 16) + " 格，車走 " + f(z1 - z0) + " 格");
        clientDo(() -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; });
        check("音效事件有註冊", client(() -> yoyo.moto.client.TestAccess.sound()), "");
        // FPS
        held.clear(); releaseKeys(); dismount(); tp(0.5, G, -80.5, 180); 
        mountAt(0.5, G, -40.5, 0); dismount(); 
        clientDo(() -> { mc.options.framerateLimit().set(260); mc.getWindow().setFramerateLimit(260); });
        double on = 0, off = 0;
        for (int i = 0; i < 4; i++) { tp(0.5, G, -44.5, 0); on += fps(); tp(0.5, G, -44.5, 180); off += fps(); }
        info("站著看車 / 背對車的平均每格毫秒：" + f(on / 4) + " / " + f(off / 4) + "，掉 " + f((on - off) / on * 100) + "%");
    }
    static double fps() throws Exception {
        long[] f = {0}; long t = System.nanoTime();
        int a = client(() -> yoyo.moto.client.TestAccess.frames()); Thread.sleep(2500); int b = client(() -> yoyo.moto.client.TestAccess.frames());
        return (System.nanoTime() - t) / 1e6 / Math.max(1, b - a);
    }
    static void view(double x, double y, double z, float yaw, float pitch, String name) throws Exception {
        cmd("gamemode spectator @p"); server(p -> { p.teleportTo(p.serverLevel(), x, y - 1.0, z, yaw, pitch); return null; }); ticks(12); shot(name); cmd("gamemode survival @p");
    }
    static void rideView(float yaw, float pitch, String name) throws Exception {
        clientDo(() -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.player.setYRot(bike().getYRot() + yaw); mc.player.setXRot(5); }); ticks(3); shot(name);
        clientDo(() -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }
}
