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
            case "old08" -> old08Test();
            case "craft" -> { openWorld("ZZ_moto_test_craft"); craftTest(); }
            case "fuel" -> { openWorld("ZZ_moto_test_fuel"); fuelTest(); }
            case "look" -> { openWorld("ZZ_moto_test_look"); lookTest(); }
            case "sea" -> { openWorld("ZZ_moto_test_sea"); seaTest(); }
            case "searange" -> { openWorld("ZZ_moto_test_sea"); sea(); mountAt(0.5, G, -12.5, 0); giveSea(); seaRange(); mountAt(0.5, G, -32.5, 0); ticks(85); seaFlow(); }
            case "seaunload" -> { openWorld("ZZ_moto_test_sea"); seaUnload(); }
            case "lava" -> { openWorld("ZZ_moto_test_lava"); lavaTest(); }
            case "cover" -> { openWorld("ZZ_moto_test_cover"); coverShots(); }
            case "upgrade" -> { openWorld("ZZ_moto_test_upgrade"); upgradeShots(); }
            case "newitems" -> { openWorld("ZZ_moto_test_held"); newItems(); }
            case "held" -> { openWorld("ZZ_moto_test_held"); heldShots(); }
            case "fps" -> { openWorld("ZZ_moto_test_fps"); fpsTest(); }
            case "extra" -> { openWorld("ZZ_moto_test_extra"); extraTest(); }
            case "ui" -> { openWorld("ZZ_moto_test_ui"); uiShots(); }
            case "guide" -> { openWorld("ZZ_moto_test_guide"); guideTest(); }
            case "seakill" -> { openWorld("ZZ_moto_test_seakill"); seaKill(); }
            case "seacheck" -> { openWorld("ZZ_moto_test_seakill"); seaCheck(); }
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

    static net.minecraft.world.item.crafting.CraftingRecipe find(String id) {
        // 5x5 引擎是 Create 自己的配方種類，不在一般工作台那一類裡，所以要找全部
        for (var x : srv().getRecipeManager().getRecipes())
            if (x instanceof net.minecraft.world.item.crafting.CraftingRecipe c && x.getId().getNamespace().equals("yoyo-moto") && x.getId().getPath().replaceAll(".*/", "").equals(id)) return c;
        return null;
    }
    static String itemId(net.minecraft.world.item.ItemStack st) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).toString(); }

    /** 合成過程的帳：手上有哪些零件、用掉哪些原料、合過哪些配方、出了什麼錯。 */
    static class Book { Map<String, Integer> bag = new TreeMap<>(), raw = new TreeMap<>(); Set<String> done = new TreeSet<>(); List<String> bad = new ArrayList<>(); int crafts; }

    /** 零件不夠就先往下做，再用真的工作台介面放材料、拿成品。 */
    static void make(net.minecraft.server.level.ServerPlayer p, String id, Book k) {
        var r = find(id);
        if (r == null) { k.bad.add(id + " 沒有配方"); return; }
        Map<String, Integer> need = new TreeMap<>();
        for (var ing : r.getIngredients()) if (!ing.isEmpty()) need.merge(itemId(ing.getItems()[0]), 1, Integer::sum);
        for (var e : need.entrySet()) if (e.getKey().startsWith("yoyo-moto:"))
            for (int guard = 0; k.bag.getOrDefault(e.getKey(), 0) < e.getValue() && guard < 20; guard++) make(p, e.getKey().substring(10), k);
        for (var e : need.entrySet()) {
            if (!e.getKey().startsWith("yoyo-moto:")) { k.raw.merge(e.getKey(), e.getValue(), Integer::sum); continue; }
            int left = k.bag.getOrDefault(e.getKey(), 0) - e.getValue();
            if (left < 0) { k.bad.add(id + " 缺 " + e.getKey()); return; }
            k.bag.put(e.getKey(), left);
        }
        var menu = new net.minecraft.world.inventory.CraftingMenu(0, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(p.level(), p.blockPosition()));
        int w = r instanceof net.minecraft.world.item.crafting.ShapedRecipe sr ? sr.getWidth() : 3, i = 0; boolean water = false;
        var grid = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 3, 3);
        for (var ing : r.getIngredients()) {
            if (!ing.isEmpty()) { var st = ing.getItems()[0].copy(); st.setCount(1); water |= st.is(net.minecraft.world.item.Items.WATER_BUCKET); grid.setItem(i / w * 3 + i % w, st); }
            i++;
        }
        var hits = srv().getRecipeManager().getRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, p.level());
        if (hits.size() != 1) k.bad.add(id + " 跟別的配方撞到：" + hits.stream().map(h -> h.getId().toString()).toList());
        for (int n = 0; n < 9; n++) menu.getSlot(n + 1).set(grid.getItem(n).copy());
        var want = r.getResultItem(p.level().registryAccess());
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, p);
        var got = menu.getCarried().copy(); menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        if (!itemId(got).equals("yoyo-moto:" + id) || got.getCount() != want.getCount()) k.bad.add(id + " 工作台拿到 " + got);
        int buckets = 0, other = 0;
        for (int n = 1; n <= 9; n++) { var st = menu.getSlot(n).getItem(); if (st.is(net.minecraft.world.item.Items.BUCKET)) buckets++; else if (!st.isEmpty()) other++; }
        if (buckets != (water ? 1 : 0) || other != 0) k.bad.add(id + " 合成後剩下 桶 " + buckets + " 其他 " + other);
        k.bag.merge("yoyo-moto:" + id, got.getCount(), Integer::sum); k.done.add(id); k.crafts++;
    }

    static final String AFTER = "moto moto_key fuel_can_empty fuel_can_full sea_core lava_core";

    static Book buildAll() throws Exception {
        Book k = new Book();
        boolean big = server(p -> find("engine") instanceof net.minecraft.world.item.crafting.ShapedRecipe r && r.getWidth() > 3);
        if (big) bigEngine(k);
        server(p -> { make(p, "moto", k); return null; });
        if (k.bag.getOrDefault("yoyo-moto:moto", 0) != 1) k.bad.add("沒有做出機車");
        info(RecipeMode.current() + " 整台車合成 " + k.crafts + " 次，原料 " + k.raw + "，剩下 " + k.bag.entrySet().stream().filter(e -> e.getValue() > 0).toList());
        server(p -> { for (String s : AFTER.split(" ")) if (!s.equals("moto")) make(p, s, k); return null; });
        Set<String> all = server(p -> { Set<String> l = new TreeSet<>(); srv().getRecipeManager().getRecipes().forEach(r -> { if (r.getId().getNamespace().equals("yoyo-moto")) l.add(r.getId().getPath().replaceAll(".*/", "")); }); return l; });
        all.removeAll(k.done); if (!all.isEmpty()) k.bad.add("這些沒合到 " + all);
        return k;
    }

    /** 擺 5x5 真的動力合成器，接創造馬達，右鍵把材料一格一格放進去，紅石啟動，等引擎掉出來。 */
    static void bigEngine(Book k) throws Exception {
        List<net.minecraft.world.item.ItemStack> in = server(p -> {
            var r = find("engine"); List<net.minecraft.world.item.ItemStack> l = new ArrayList<>();
            for (var ing : r.getIngredients()) {
                if (ing.isEmpty()) { l.add(net.minecraft.world.item.ItemStack.EMPTY); continue; }
                var st = ing.getItems()[0].copy(); st.setCount(1); String id = itemId(st); l.add(st);
                if (!id.startsWith("yoyo-moto:")) { k.raw.merge(id, 1, Integer::sum); continue; }
                if (k.bag.getOrDefault(id, 0) < 1) make(p, id.substring(10), k);
                k.bag.merge(id, -1, Integer::sum);
            }
            return l;
        });
        if (in.size() != 25) { k.bad.add("引擎配方不是 5x5：" + in.size()); return; }
        fill(-6, G, -6, 10, G + 12, 12, Blocks.AIR); tp(2.5, G, 7.5, 180);
        for (int y = 0; y < 5; y++) for (int x = 0; x < 5; x++)
            cmd("setblock " + x + " " + (G + 6 - y) + " 0 create:mechanical_crafter[facing=south,pointing=" + (x < 4 ? "right" : "down") + "]");
        cmd("setblock -1 " + (G + 4) + " 0 create:cogwheel[axis=z]");
        cmd("setblock -1 " + (G + 4) + " -1 create:creative_motor[facing=south]"); ticks(30);
        String miss = server(p -> {
            List<String> m = new ArrayList<>();
            for (int i = 0; i < 25; i++) {
                var pos = new BlockPos(i % 5, G + 6 - i / 5, 0); var st = p.level().getBlockState(pos);
                if (in.get(i).isEmpty()) continue;
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, in.get(i).copy());
                st.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.SOUTH, pos, false));
                if (!p.getMainHandItem().isEmpty()) m.add(i + ":" + itemId(in.get(i)));
            }
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            return m.toString();
        });
        ticks(10); shot("crafter-filled");
        cmd("setblock 0 " + (G + 7) + " 0 minecraft:redstone_block");
        String out = "";
        for (int t = 0; t < 120 && out.isEmpty(); t++) {
            ticks(20);
            out = server(p -> { StringBuilder b = new StringBuilder(); for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(-6, G - 2, -6, 11, G + 12, 12))) b.append(itemId(e.getItem())).append('x').append(e.getItem().getCount()).append(' '); return b.toString().trim(); });
            if (t == 6) shot("crafter-running");
        }
        boolean ok = out.equals("yoyo-moto:enginex1") && miss.equals("[]");
        check("5x5 動力合成器真的合出一顆引擎", ok, "掉出 " + out + " 放不進去 " + miss);
        shot("crafter-done");
        if (ok) { k.bag.merge("yoyo-moto:engine", 1, Integer::sum); k.done.add("engine"); k.crafts++; } else k.bad.add("引擎沒合成");
        cmd("kill @e[type=item]"); fill(-6, G, -6, 10, G + 12, 12, Blocks.AIR); cmd("kill @e[type=item]"); ticks(5);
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
            Book k = buildAll();
            check("配方模式「" + mode + "」每個配方都用工作台合過，做到整台車，沒有撞配方", k.bad.isEmpty(), RecipeMode.current() + " " + k.done.size() + " 種 " + k.bad);
            String other = RecipeMode.current().equals("create") ? "vanilla/" : "create/";
            List<String> ids = server(p -> srv().getRecipeManager().getRecipes().stream().map(r -> r.getId()).filter(r -> r.getNamespace().equals("yoyo-moto")).map(r -> r.getPath()).toList());
            check("配方模式「" + mode + "」只有這個模式的配方", ids.stream().noneMatch(x -> x.startsWith(other)) && ids.size() == (RecipeMode.current().equals("create") ? 32 : 33), ids.size() + " 個");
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
    /** 用 v0.8 做出來的存檔：車、鑰匙、箱子裡的舊零件都要在。 */
    static void old08Test() throws Exception {
        if (!java.nio.file.Files.exists(java.nio.file.Path.of("saves/ZZ_moto_test_old08/data/yoyo_moto.dat"))) { check("有 v0.8 的存檔可以測", false, "先複製存檔"); return; }
        openWorld("ZZ_moto_test_old08");
        MotoState.Data d = server(p -> MotoState.get(srv()).peek(p.getUUID()));
        check("v0.8 存檔的機車還在，油量、顏色、渡海升級都一樣", d != null && Math.abs(d.fuel - 0.5) < 1e-6 && d.color == 11 && d.sea, d == null ? "沒有資料" : d.fuel + " " + d.color + " " + d.sea);
        String have = server(p -> { StringBuilder b = new StringBuilder(); var c = (net.minecraft.world.Container) p.level().getBlockEntity(new BlockPos(3, G, 3)); for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) b.append(itemId(c.getItem(i)).substring(10)).append('x').append(c.getItem(i).getCount()).append(' '); return b.toString().trim(); });
        check("v0.8 箱子裡的舊零件一個都沒少", have.equals("moto_keyx1 fuel_can_emptyx3 fuel_can_fullx3 sea_corex1 lava_corex1 engine_pistonx3 cylinderx3 crankshaftx3 gearboxx3 ignitionx3 enginex3 framex3 exhaustx3 wheelx3 front_forkx3 fuel_tankx3 fairingx3 seatx3"), have);
        check("v0.8 背包裡的鑰匙還在", server(p -> p.getInventory().countItem(ModItems.KEY)) == 1, "");
        server(p -> { int n = p.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(ModItems.KEY)); var st = p.getInventory().getItem(n); p.getInventory().setItem(n, net.minecraft.world.item.ItemStack.EMPTY); p.getInventory().setItem(0, st); return null; });
        clientDo(() -> mc.player.getInventory().selected = 0); tp(0.5, G, 0.5, 0); ticks(5);
        if (bikes().isEmpty()) { clientDo(() -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND)); ticks(15); }
        check("用舊鑰匙叫得出同一台車", bikes().size() == 1, bikes().size()); shot("old08");
        // 舊零件拿來組新車
        Book k = new Book();
        server(p -> { for (String x : "fairing fuel_tank seat front_fork engine exhaust frame".split(" ")) k.bag.put("yoyo-moto:" + x, 1); k.bag.put("yoyo-moto:wheel", 2); make(p, "moto", k); return null; });
        check("舊零件照樣組得出機車", k.bad.isEmpty() && k.crafts == 1, k.bad);
    }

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
    static double fps() throws Exception { return fps(2500); }
    static double fps(int ms) throws Exception {
        long[] f = {0}; long t = System.nanoTime();
        int a = client(() -> yoyo.moto.client.TestAccess.frames()); Thread.sleep(ms); int b = client(() -> yoyo.moto.client.TestAccess.frames());
        return (System.nanoTime() - t) / 1e6 / Math.max(1, b - a);
    }
    static void view(double x, double y, double z, float yaw, float pitch, String name) throws Exception {
        cmd("gamemode spectator @p"); server(p -> { p.teleportTo(p.serverLevel(), x, y - 1.0, z, yaw, pitch); return null; }); ticks(12); shot(name); cmd("gamemode survival @p");
    }
    static void rideView(float yaw, float pitch, String name) throws Exception {
        clientDo(() -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.player.setYRot(bike().getYRot() + yaw); mc.player.setXRot(5); }); ticks(3); shot(name);
        clientDo(() -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    // ---------------------------------------------------------------- 渡海核心

    static final int SX = 28, SZ = 130;
    /** 海面最上層是 G-1，三格深，岸在 z=-1 以下和 SZ+1 以上。混一些海草和海帶。 */
    static void sea() throws Exception {
        for (int x : new int[]{-3, 0, 3}) for (int z = -40; z <= SZ + 40; z += 32) cmd("forceload add " + x * 16 + " " + z);
        fill(-SX - 8, G, -40, SX + 8, G + 12, SZ + 40, Blocks.AIR);
        fill(-SX - 8, G - 3, -40, SX + 8, G - 1, SZ + 40, Blocks.STONE);
        fill(-SX, G - 3, 0, SX, G - 1, SZ, Blocks.WATER);
        server(p -> {
            ServerLevel l = p.serverLevel(); int q = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            for (int x = -SX; x <= SX; x += 3) for (int z = 2; z < SZ; z += 5) {
                BlockPos t = new BlockPos(x, G - 1, z);
                switch (Math.floorMod(x + z, 4)) {
                    case 0 -> { l.setBlock(t.below(2), Blocks.KELP_PLANT.defaultBlockState(), q); l.setBlock(t.below(), Blocks.KELP_PLANT.defaultBlockState(), q); l.setBlock(t, Blocks.KELP.defaultBlockState().setValue(KelpBlock.AGE, 25), q); }
                    case 1 -> { l.setBlock(t.below(), Blocks.STONE.defaultBlockState(), q); l.setBlock(t, Blocks.SEAGRASS.defaultBlockState(), q); }
                    case 2 -> { l.setBlock(t.below(2), Blocks.STONE.defaultBlockState(), q); l.setBlock(t.below(), Blocks.TALL_SEAGRASS.defaultBlockState(), q); l.setBlock(t, Blocks.TALL_SEAGRASS.defaultBlockState().setValue(TallSeagrassBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), q); }
                    default -> { }
                }
            }
            return null;
        });
        ticks(20);
        info("海面上不是水的方塊：" + snap(-SX, 0, SX, SZ).stream().filter(q -> q.contains(", " + (G - 1) + ", ") && !q.contains("minecraft:water") && !q.contains("kelp") && !q.contains("seagrass")).limit(4).toList());
    }
    static List<String> snap(int x0, int z0, int x1, int z1) throws Exception {
        return server(p -> { List<String> l = new ArrayList<>(); for (BlockPos b : BlockPos.betweenClosed(x0, G - 3, z0, x1, G + 1, z1)) l.add(b.toShortString() + " " + p.serverLevel().getBlockState(b)); return l; });
    }
    static int diff(List<String> a, List<String> b) { int n = 0; for (int i = 0; i < a.size(); i++) if (!a.get(i).equals(b.get(i))) { if (n++ < 3) info("不一樣：" + a.get(i) + " 變成 " + b.get(i)); } return n; }
    static int ice() throws Exception { return server(p -> Paver.count(p.serverLevel())); }

    /** 自動駕駛：急左急右地蛇行到對岸，到了就掉頭再回來。每一刻記高度。 */
    static class Pilot {
        volatile int crossings, sunk, boosts; volatile double low = 1e9, fast; double cx = 0; int dir = 1; int t; boolean nitro; double zmin = 1e9;
        void tick() {
            MotoEntity b = mc.player == null ? null : bike(); if (b == null) return;
            t++;
            low = Math.min(low, b.getY()); if (b.getY() < G - 0.01) sunk++;
            fast = Math.max(fast, b.phys.speed * 20);
            if (dir > 0 && b.getZ() > SZ + 6 || dir < 0 && b.getZ() < -7) { crossings++; dir = -dir; }
            double zig = Math.sin(t / 16.0) > 0 ? 55 : -55;
            if (Math.abs(b.getX() - cx) > SX - 10) zig = -Math.signum(b.getX() - cx) * dir * -60;
            double want = dir > 0 ? zig : 180 + zig;
            double off = net.minecraft.util.Mth.wrapDegrees(want - b.getYRot());
            press(mc.options.keyUp, true); press(mc.options.keyRight, off > 4); press(mc.options.keyLeft, off < -4);
            if (nitro && b.nitro.ready() && Math.abs(off) < 90) { b.nitro.start(MotoConfig.active.nitroTicks(), MotoConfig.active.cooldownTicks(), 0); net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(Moto.PKT_NITRO, net.fabricmc.fabric.api.networking.v1.PacketByteBufs.empty()); boosts++; }
        }
        static void press(net.minecraft.client.KeyMapping k, boolean on) { if (on) held.add(k); else held.remove(k); k.setDown(on); }
        void run(int n, int maxTicks) throws Exception { onTick = this::tick; for (int i = 0; i < maxTicks / 5 && crossings < n; i++) ticks(5); onTick = () -> { }; held.clear(); releaseKeys(); }
    }
    static void giveSea() throws Exception { server(p -> { MotoState.Data d = MotoState.get(srv()).create(p.getUUID()); d.sea = true; d.fuel = 1; MotoEntity m = Moto.findActive(srv(), d); if (m != null) m.apply(d); return null; }); ticks(4); }

    static void seaTest() throws Exception {
        sea();
        // 升級
        mountAt(0.5, G, -12.5, 0); dismount();
        useOnBike(new net.minecraft.world.item.ItemStack(ModItems.SEA_CORE));
        check("渡海核心右鍵升級並消耗", client(() -> { for (var e : mc.level.entitiesForRendering()) if (e instanceof MotoEntity m) return m.hasSea(); return false; }) && server(p -> p.getInventory().countItem(ModItems.SEA_CORE) == 0), "");
        useOnBike(new net.minecraft.world.item.ItemStack(ModItems.SEA_CORE));
        check("已經升級過就不消耗", server(p -> p.getInventory().countItem(ModItems.SEA_CORE) == 1), "");
        net.minecraft.world.level.block.state.BlockState st = PavingBlock.ICE.defaultBlockState();
        check("冰不滑、挖不掉、活塞推不動", st.getBlock().getFriction() == 0.6f && st.getDestroySpeed(mc.level, BlockPos.ZERO) < 0 && st.getPistonPushReaction() == net.minecraft.world.level.material.PushReaction.BLOCK, "");
        List<String> before = snap(-SX, 0, SX, SZ);

        seaRange();

        // 來回跨海
        mountAt(0.5, G, -12.5, 0); setFuel(1); Pilot a = new Pilot(); a.run(10, 5000);
        check("每秒 17 格急轉彎來回跨海 10 次不沉", a.crossings >= 10 && a.sunk == 0, a.crossings + " 次，最低 " + f(a.low - G) + "，最快 " + f(a.fast));
        mountAt(0.5, G, -12.5, 0); setFuel(1); a = new Pilot(); a.nitro = true; a.run(10, 5000);
        check("噴著氮氣來回跨海 10 次不沉", a.crossings >= 10 && a.sunk == 0 && a.fast > 27, a.crossings + " 次，噴 " + a.boosts + " 次，最低 " + f(a.low - G) + "，最快 " + f(a.fast));

        // 伺服器卡頓
        mountAt(0.5, G, -12.5, 0); setFuel(1); a = new Pilot(); a.nitro = true; Pilot pl = a; onTick = pl::tick;
        for (int i = 0; i < 8; i++) { ticks(18); srv().execute(() -> { try { Thread.sleep(500); } catch (InterruptedException e) { } }); }
        ticks(40); onTick = () -> { }; held.clear(); releaseKeys(); ticks(5);
        Vec3 sv = server(p -> p.getVehicle().position()), cv = client(() -> bike().position());
        check("伺服器卡 0.5 秒 8 次都不沉", a.sunk == 0 && sv.y > G - 0.01, "最低 " + f(a.low - G) + " 伺服器差 " + f(sv.distanceTo(cv)));

        // 硬塞進水裡
        mountAt(0.5, G, -6.5, 0); ride(50); held.clear(); releaseKeys(); ticks(80);
        for (double deep : new double[]{0.4, 1.6, 2.5}) {
            clientDo(() -> bike().setPos(bike().getX(), G - deep, bike().getZ())); ticks(2);
            double y = client(() -> bike().getY()); check("沉進水裡 " + deep + " 格馬上拉回水面", Math.abs(y - G) < 0.02, f(y - G));
        }
        // 沒油
        setFuel(0); Log l = ride(80); double lowest = l.pos.stream().mapToDouble(q -> q[1]).min().orElse(0);
        check("海中央沒油不會沉，還能慢慢騎", lowest > G - 0.01 && l.end(10) > 5.5, "最低 " + f(lowest - G) + " 速度 " + f(l.end(10)));
        // 海中央下車、停車、再上車
        setFuel(1); held.clear(); releaseKeys(); ticks(60); dismount(); ticks(100);
        MotoEntity pb = server(p -> Moto.findActive(srv(), MotoState.get(srv()).peek(p.getUUID())));
        check("海中央下車，車停在水面不動", pb != null && pb.isParked() && Math.abs(pb.getY() - G) < 0.02, pb == null ? "車不見" : f(pb.getY() - G));
        key(); if (client(MotoTest::bike) == null) key(); ticks(10);
        check("泡在海裡叫車，車浮在水面", client(MotoTest::bike) != null && Math.abs(client(() -> bike().getY()) - G) < 0.02, client(MotoTest::bike) == null ? "叫不出來" : f(client(() -> bike().getY()) - G));

        // 恢復
        mountAt(0.5, G, -32.5, 0); ticks(85);
        check("離開 3 秒後冰全部恢復", ice() == 0 && diff(before, snap(-SX, 0, SX, SZ)) == 0, "剩 " + ice());

        seaUnload();
        seaFlow();
        server(p -> { MotoState.get(srv()).peek(p.getUUID()).sea = false; MotoEntity m = (MotoEntity) p.getVehicle(); m.apply(MotoState.get(srv()).peek(p.getUUID())); return null; });
        mountAt(0.5, G, -6.5, 0); ride(40); 
        check("沒有渡海核心不會鋪冰", ice() == 0 && client(() -> bike().getY()) < G - 0.5, f(client(() -> bike().getY()) - G)); held.clear(); releaseKeys();
    }

    /** 出生點附近的區塊永遠不會卸載，所以在 600 格外測。 */
    static void seaUnload() throws Exception {
        fill(570, G - 3, -16, 630, G - 1, 90, Blocks.STONE); fill(570, G, -16, 630, G + 6, 90, Blocks.AIR); fill(572, G - 3, 0, 628, G - 1, 88, Blocks.WATER);
        List<String> before = snap(570, -16, 630, 90);
        setConfig("恢復秒數", "60.0"); cmd("moto reload");
        mountAt(600.5, G, -6.5, 0); giveSea(); ride(80); held.clear(); releaseKeys(); int had = ice(), seen = Paver.orphans;
        server(p -> { p.stopRiding(); p.teleportTo(p.serverLevel(), 0.5, G, -20.5, 0, 0); return null; });
        boolean gone = false;
        for (int i = 0; i < 40 && !gone; i++) { ticks(10); gone = ice() == 0; } // 真的卸載時才會從清單裡忘掉；這時離 60 秒的恢復時間還很久
        tp(600.5, G, -12.5, 0); ticks(60);
        check("帶著冰卸載區塊，回來後冰全部恢復", gone && Paver.orphans - seen > 300 && ice() == 0 && diff(before, snap(570, -16, 630, 90)) == 0, "離開時有 " + had + " 塊，載入時撿到 " + (Paver.orphans - seen) + "，有卸載 " + gone);
        setConfig("恢復秒數", "3.0"); cmd("moto reload");
    }
    static void seaFlow() throws Exception {
        Log l;
        // 流動的水
        fill(194, G - 2, -10, 206, G - 2, 110, Blocks.STONE); fill(194, G - 1, -10, 206, G - 1, 110, Blocks.STONE); fill(196, G, -10, 204, G + 6, 110, Blocks.AIR);
        fill(197, G - 1, 6, 203, G - 1, 90, Blocks.AIR);
        for (int z = 6; z <= 90; z += 14) fill(197, G - 1, z, 203, G - 1, z, Blocks.WATER);
        tp(200.5, G, -8.5, 0); ticks(160);
        List<String> flow = snap(194, -10, 206, 110); long flowing = flow.stream().filter(q -> q.contains("minecraft:water}[level=") && !q.contains("level=0]")).count();
        mountAt(200.5, G, -8.5, 0); l = ride(130); double slow = 99, dip = 99; for (int i = 70; i < l.pos.size(); i++) slow = Math.min(slow, l.pos.get(i)[3] * 20);
        for (double[] q : l.pos) dip = Math.min(dip, q[1]);
        check("流動的水不減速、不沉", flowing > 100 && slow > 16.9 && dip > G - 0.01, "流動水 " + flowing + " 格，最慢 " + f(slow) + "，最低 " + f(dip - G));
        held.clear(); releaseKeys(); mountAt(200.5, G, -40.5, 0); ticks(140);
        check("流動的水恢復後一模一樣", diff(flow, snap(194, -10, 206, 110)) == 0, "");
    }
    static void seaRange() throws Exception {
        // 範圍
        mountAt(0.5, G, -6.5, 0); ride(60); 
        int[] r = server(p -> { int a = 0, w = 0; BlockPos c = p.getVehicle().blockPosition().below(); for (int i = 0; i < 25; i++) { if (p.serverLevel().getBlockState(c.offset(i, 0, 0)).is(PavingBlock.ICE)) a = i; if (p.serverLevel().getBlockState(c.offset(-i, 0, 0)).is(PavingBlock.ICE)) w = i; } return new int[]{a, w}; });
        check("平常冰面半徑 12 格", r[0] == 12 && r[1] == 12, r[0] + " / " + r[1]);
        shot("ride"); clientDo(() -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.player.setXRot(35); }); ticks(3); shot("ride-back"); clientDo(() -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        held.clear(); releaseKeys(); ticks(60);
        clientDo(() -> bike().phys.speed = 0);
        tapSpace(); ticks(12);
        int far = server(p -> { int a = 0; BlockPos c = p.getVehicle().blockPosition().below(); for (int i = 0; i < 25; i++) if (p.serverLevel().getBlockState(c.offset(i, 0, 0)).is(PavingBlock.ICE)) a = i; return a; });
        check("噴氮氣時半徑 16 格", far >= 16 && far <= 17, far);
    }

    static final int LX = 600;
    /** 岩漿海，左邊緊貼一排水，用來確認恢復時不會變成黑曜石。 */
    static void lavaSea() throws Exception {
        fill(LX - SX - 8, G, -40, LX + SX + 8, G + 12, SZ + 40, Blocks.AIR);
        fill(LX - SX - 8, G - 3, -40, LX + SX + 8, G - 1, SZ + 40, Blocks.STONE);
        server(p -> { // 靜靜放好，不觸發液體反應
            Paver.restoring = true;
            for (BlockPos b : BlockPos.betweenClosed(LX - SX, G - 3, 0, LX + SX, G - 1, SZ)) p.serverLevel().setBlock(b, (b.getX() == LX - 6 && b.getZ() > 20 && b.getZ() < 30 ? Blocks.WATER : Blocks.LAVA).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            Paver.restoring = false; return null; });
        ticks(20);
    }
    static void giveLava() throws Exception { giveSea(); server(p -> { MotoState.Data d = MotoState.get(srv()).create(p.getUUID()); d.lava = true; MotoEntity m = Moto.findActive(srv(), d); if (m != null) m.apply(d); return null; }); ticks(4); }
    static float hp() throws Exception { return server(p -> p.getHealth()); }

    static void lavaTest() throws Exception {
        lavaSea();
        mountAt(LX + 0.5, G, -12.5, 0); dismount();
        useOnBike(new net.minecraft.world.item.ItemStack(ModItems.LAVA_CORE));
        check("沒有渡海核心不能裝熔岩核心，也不消耗", server(p -> p.getInventory().countItem(ModItems.LAVA_CORE) == 1 && !MotoState.get(srv()).peek(p.getUUID()).lava), "");
        useOnBike(new net.minecraft.world.item.ItemStack(ModItems.SEA_CORE));
        mountAt(LX + 0.5, G, -5.5, 0); ticks(20);
        int onlySea = server(p -> { int n = 0; for (BlockPos b : BlockPos.betweenClosed(LX - SX, G - 1, 0, LX + SX, G - 1, 30)) if (p.serverLevel().getBlockState(b).is(PavingBlock.ROAD)) n++; return n; });
        check("只有渡海核心不會鋪岩漿", onlySea == 0, onlySea); dismount();
        useOnBike(new net.minecraft.world.item.ItemStack(ModItems.LAVA_CORE));
        check("熔岩核心右鍵升級並消耗", server(p -> p.getInventory().countItem(ModItems.LAVA_CORE) == 0 && MotoState.get(srv()).peek(p.getUUID()).lava), "");
        List<String> before = snap(LX - SX, 0, LX + SX, SZ);
        mountAt(LX + 0.5, G, -6.5, 0); Log l = ride(80); double low = l.pos.stream().mapToDouble(q -> q[1]).min().orElse(0);
        check("騎上岩漿不沉、不減速、不扣血", low > G - 0.01 && l.end(10) > 16.9 && hp() == 20 && !server(p -> p.isOnFire()), "最低 " + f(low - G) + " 速度 " + f(l.end(10)) + " 血 " + hp());
        clientDo(() -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.player.setXRot(35); }); ticks(3); shot("ride-back"); clientDo(() -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        held.clear(); releaseKeys(); ticks(80);
        for (double deep : new double[]{0.4, 1.6, 2.5}) {
            clientDo(() -> bike().setPos(bike().getX(), G - deep, bike().getZ())); ticks(2);
            double y = client(() -> bike().getY()); check("沉進岩漿 " + deep + " 格馬上拉回表面", Math.abs(y - G) < 0.02 && hp() == 20, f(y - G) + " 血 " + hp());
        }
        setFuel(0); l = ride(80); low = l.pos.stream().mapToDouble(q -> q[1]).min().orElse(0);
        check("岩漿中央沒油不會沉", low > G - 0.01 && l.end(10) > 5.5 && hp() == 20, "最低 " + f(low - G) + " 速度 " + f(l.end(10)));
        held.clear(); releaseKeys(); setFuel(1); ticks(60);
        // 下車後防火 10 秒：3 秒後路面變回岩漿，人會泡進去
        long out = server(p -> p.serverLevel().getGameTime()); dismount(); ticks(150);
        boolean soaked = server(p -> p.isInLava());
        check("下車後泡在岩漿裡，10 秒內不受傷", soaked && hp() == 20, "泡著=" + soaked + " 血 " + hp());
        long hurtAt = -1; for (int i = 0; i < 40 && hurtAt < 0; i++) { ticks(3); if (hp() < 20) hurtAt = server(p -> p.serverLevel().getGameTime()) - out; }
        server(p -> { p.teleportTo(p.serverLevel(), LX + 0.5, G, -20.5, 0, 0); p.clearFire(); p.setHealth(20); return null; });
        check("防火大約 10 秒後結束", hurtAt >= 198 && hurtAt < 260, "第 " + hurtAt + " 刻開始受傷"); ticks(40);
        server(p -> { p.clearFire(); p.setHealth(20); return null; });
        // 急轉彎加氮氣加卡頓
        mountAt(LX + 0.5, G, -12.5, 0); setFuel(1); Pilot a = new Pilot(); a.cx = LX; a.nitro = true; a.run(10, 5000);
        check("噴著氮氣來回過岩漿海 10 次不沉、不扣血", a.crossings >= 10 && a.sunk == 0 && hp() == 20, a.crossings + " 次，最低 " + f(a.low - G) + "，最快 " + f(a.fast) + " 血 " + hp());
        mountAt(LX + 0.5, G, -12.5, 0); a = new Pilot(); a.cx = LX; a.nitro = true; Pilot pl = a; onTick = pl::tick;
        for (int i = 0; i < 6; i++) { ticks(18); srv().execute(() -> { try { Thread.sleep(500); } catch (InterruptedException e) { } }); }
        ticks(20); onTick = () -> { }; held.clear(); releaseKeys();
        check("岩漿上伺服器卡 0.5 秒 6 次都不沉", a.sunk == 0 && hp() == 20, "最低 " + f(a.low - G) + " 血 " + hp());
        mountAt(LX + 0.5, G, -34.5, 0); ticks(90);
        check("離開 3 秒後岩漿全部恢復，貼著水也沒變黑曜石", ice() == 0 && diff(before, snap(LX - SX, 0, LX + SX, SZ)) == 0, "剩 " + ice());
        // 帶著路面卸載區塊
        setConfig("恢復秒數", "60.0"); cmd("moto reload"); mountAt(LX + 0.5, G, -6.5, 0); ride(80); held.clear(); releaseKeys(); int had = ice(), seen = Paver.orphans;
        server(p -> { p.stopRiding(); p.teleportTo(p.serverLevel(), 0.5, G, -20.5, 0, 0); return null; });
        for (int i = 0; i < 40 && ice() > 0; i++) ticks(10);
        boolean gone = ice() == 0; tp(LX + 0.5, G, -30.5, 0); ticks(60);
        check("帶著岩漿路卸載區塊，回來後全部恢復", gone && Paver.orphans - seen > 300 && ice() == 0 && diff(before, snap(LX - SX, 0, LX + SX, SZ)) == 0, "離開時 " + had + "，撿到 " + (Paver.orphans - seen));
        setConfig("恢復秒數", "3.0"); cmd("moto reload");
    }

    static void seaKill() throws Exception {
        lavaSea(); mountAt(LX + 0.5, G, -12.5, 0); giveLava(); java.nio.file.Files.write(java.nio.file.Path.of("lava-before.txt"), snap(LX - SX, 0, LX + SX, SZ));
        setConfig("恢復秒數", "60.0"); cmd("moto reload"); ride(60); held.clear(); releaseKeys();
        server(p -> srv().saveEverything(true, true, true)); info("存檔時岩漿路 " + ice() + " 塊");
        sea(); mountAt(0.5, G, -12.5, 0); giveSea();
        java.nio.file.Files.write(java.nio.file.Path.of("sea-before.txt"), snap(-SX, 0, SX, SZ));
        ride(80); server(p -> srv().saveEverything(true, true, true)); ticks(5);
        info("強制關閉時有 " + ice() + " 塊冰"); write();
        System.out.println("MOTO-TEST-DONE killed"); Runtime.getRuntime().halt(1);
    }
    static void seaCheck() throws Exception {
        setConfig("恢復秒數", "3.0"); cmd("moto reload");
        ticks(40); List<String> was = java.nio.file.Files.readAllLines(java.nio.file.Path.of("sea-before.txt"));
        info("重開時還騎著車：" + client(() -> bike() != null) + "，冰 " + ice()); tp(0.5, G, -20.5, 0); ticks(100); // 重開時人還在車上會繼續鋪冰，離開後要等滿 3 秒
        check("海中央強制關閉再重開，冰全部變回水", Paver.orphans > 300 && ice() == 0 && diff(was, snap(-SX, 0, SX, SZ)) == 0, "載入時撿到 " + Paver.orphans + " 塊");
        List<String> lw = java.nio.file.Files.readAllLines(java.nio.file.Path.of("lava-before.txt")); int seen = Paver.orphans;
        tp(LX + 0.5, G, -20.5, 0); ticks(60);
        check("岩漿路強制關閉再重開，全部變回岩漿", Paver.orphans - seen > 100 && ice() == 0 && diff(lw, snap(LX - SX, 0, LX + SX, SZ)) == 0, "載入時撿到 " + (Paver.orphans - seen) + " 塊");
        key(); if (client(MotoTest::bike) == null) key();
        check("重開後升級還在", client(() -> bike() != null && bike().hasSea() && bike().hasLava()), "");
    }

    // ---------------------------------------------------------------- 封面素材

    /** 綠色背景的車（之後去背）和幾張遊玩畫面，給 tools/make_cover.py 用。 */
    static void coverShots() throws Exception {
        clientDo(() -> { mc.options.hideGui = true; mc.options.entityShadows().set(false); });
        fill(-14, G - 1, -14, 14, G + 14, 14, Blocks.LIME_CONCRETE); fill(-13, G, -13, 13, G + 13, 13, Blocks.LIGHT);
        mountAt(0.5, G, 0.5, 0); dismount(); server(p -> { p.getInventory().clearContent(); return null; });
        clientDo(() -> mc.options.fov().set(30));
        view(-3.6, G + 0.5, 4.2, -140, 9, "cut-front"); view(-5.4, G + 0.3, 0.6, -90, 6, "cut-side"); view(3.6, G + 0.7, -3.8, 42, 11, "cut-rear");
        clientDo(() -> { mc.options.fov().set(70); mc.options.entityShadows().set(true); });
        sea(); giveSea(); mountAt(0.5, G, -6.5, 0); giveSea(); server(p -> { p.getInventory().clearContent(); return null; });
        clientDo(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        ride(70); clientDo(() -> { mc.player.setYRot(bike().getYRot() + 28); mc.player.setXRot(20); }); tapSpace(); ticks(9); shot("sea");
        lavaSea(); mountAt(LX + 0.5, G, -6.5, 0); giveLava(); server(p -> { p.getInventory().clearContent(); return null; });
        ride(70); clientDo(() -> { mc.player.setYRot(bike().getYRot() - 28); mc.player.setXRot(20); }); tapSpace(); ticks(9); shot("lava");
        held.clear(); releaseKeys(); clientDo(() -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; });
    }

    /** 原廠、渡海、渡海加熔岩的外觀對照。 */
    static void upgradeShots() throws Exception {
        clientDo(() -> { mc.options.hideGui = true; mc.options.fov().set(30); });
        fill(-14, G - 1, -14, 14, G - 1, 14, Blocks.SMOOTH_STONE); fill(-14, G, -14, 14, G + 8, 14, Blocks.AIR);
        mountAt(0.5, G, 0.5, 0); dismount(); server(p -> { p.getInventory().clearContent(); return null; });
        for (String s : new String[]{"stock", "sea", "both"}) {
            if (s.equals("sea")) giveSea(); if (s.equals("both")) giveLava();
            view(-3.6, G + 0.5, 4.2, -140, 9, s + "-front"); view(3.6, G + 0.9, -3.8, 42, 13, s + "-rear");
            cmd("time set midnight"); view(-3.6, G + 0.5, 4.2, -140, 9, s + "-night"); cmd("time set noon"); ticks(5);
        }
        clientDo(() -> { mc.options.fov().set(70); mc.options.hideGui = false; });
    }

    /** 拿在手上的近照，後面放亮綠色，有縫的話會透出來。 */
    /** v0.9 的 14 種新物品：圖示、中英文名稱和說明、拿手上、丟地上。 */
    static final String[] NEW = "metal_sheet steel_tube painted_panel black_leather spring gear spark_plug radiator crankcase shock_absorber brake_disc handlebar headlight muffler".split(" ");
    static net.minecraft.world.item.ItemStack stack(String id) { return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation("yoyo-moto", id))); }
    static void newItems() throws Exception {
        fill(-8, G, -4, 8, G + 10, 10, Blocks.AIR); cmd("time set noon"); cmd("weather clear");
        List<String> bad = client(() -> { List<String> l = new ArrayList<>(); var sh = mc.getItemRenderer().getItemModelShaper(); var gone = mc.getModelManager().getMissingModel();
            var lang = net.minecraft.locale.Language.getInstance();
            for (String n : NEW) { var st = stack(n); if (st.isEmpty() || st.getMaxStackSize() != 64) l.add(n + " 物品"); if (sh.getItemModel(st) == gone) l.add(n + " 模型");
                if (!lang.has("item.yoyo-moto." + n) || !lang.has("tip.yoyo-moto." + n) || st.getHoverName().getString().charAt(0) < 0x2E80) l.add(n + " 中文"); } return l; });
        for (String lg : List.of("zh_tw", "en_us")) { String t = new String(MotoTest.class.getResourceAsStream("/assets/yoyo-moto/lang/" + lg + ".json").readAllBytes(), "UTF-8"); for (String n : NEW) if (!t.contains("\"item.yoyo-moto." + n + "\"") || !t.contains("\"tip.yoyo-moto." + n + "\"")) bad.add(n + " " + lg); }
        check("14 種新物品都有圖示、中英文名稱和說明，一疊 64 個", bad.isEmpty(), bad);
        tp(0.5, G, 2.5, 0); clientDo(() -> mc.player.getInventory().selected = 0);
        for (String n : NEW) { server(p -> { p.getInventory().clearContent(); p.getInventory().setItem(0, stack(n)); return null; }); ticks(14); shot("new-" + n); }
        clientDo(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        for (String n : List.of("steel_tube", "radiator")) { server(p -> { p.getInventory().setItem(0, stack(n)); return null; }); ticks(10); shot("new3-" + n); }
        clientDo(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        // 真的從手上丟出去
        for (int i = 0; i < NEW.length; i++) { String n = NEW[i]; server(p -> { p.getInventory().clearContent(); p.getInventory().setItem(0, stack(n)); return null; }); ticks(2); clientDo(() -> mc.player.drop(true)); ticks(2);
            int at = i; server(p -> { for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(12))) if (itemId(e.getItem()).equals("yoyo-moto:" + n)) { e.setNeverPickUp(); e.setDeltaMovement(0, 0, 0); e.teleportTo(-2.5 + at % 7, G, 5.5 + at / 7 * 1.5); } return null; }); }
        ticks(20); int down = server(p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(-8, G - 1, 0, 8, G + 3, 12)).size());
        check("14 種新物品都丟得到地上", down == 14, down); tp(0.5, G, 2.5, 0); cmd("tp @p 0.5 " + G + " 2.5 0 22"); ticks(5); shot("ground");
    }

    static void heldShots() throws Exception {
        fill(-8, G, 6, 8, G + 10, 6, Blocks.LIME_CONCRETE); fill(-8, G, -4, 8, G + 8, 5, Blocks.AIR);
        cmd("tp @p 0.5 " + G + " 3.5 0 0");
        for (net.minecraft.world.item.Item it : new net.minecraft.world.item.Item[]{ModItems.KEY, ModItems.MOTO}) {
            server(p -> { p.getInventory().clearContent(); p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(it)); return null; });
            clientDo(() -> { mc.player.getInventory().selected = 0; }); ticks(30);
            String n = it == ModItems.KEY ? "key" : "moto";
            shot("held-" + n + "-first");
            clientDo(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT)); ticks(5);
            shot("held-" + n + "-third");
            clientDo(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON)); ticks(5);
        }
    }

    static void gpu(boolean on) throws Exception { clientDo(() -> yoyo.moto.client.TestAccess.gpu(on)); }

    /** 新舊畫法在同一個遊戲裡輪流量，另外拍同角度的圖比外觀。 */
    static void fpsTest() throws Exception {
        fill(-14, G, -14, 14, G + 8, 14, Blocks.AIR);
        mountAt(0.5, G, 0.5, 0); giveSea(); giveLava(); dismount(); server(p -> { p.getInventory().clearContent(); return null; });
        check("用得到顯示卡畫法", client(() -> yoyo.moto.client.TestAccess.gpuUsable()), "");
        clientDo(() -> mc.options.hideGui = true);
        for (String t : new String[]{"day", "night"}) {
            cmd("time set " + (t.equals("day") ? "noon" : "midnight"));
            for (boolean g : new boolean[]{false, true}) { gpu(g); String n = t + (g ? "-gpu" : "-cpu"); view(-2.4, G + 0.5, 3.0, -140, 12, n + "-front"); view(2.4, G + 0.9, -2.6, 42, 16, n + "-rear"); }
        }
        cmd("time set noon"); ticks(20);
        clientDo(() -> { mc.options.framerateLimit().set(260); mc.getWindow().setFramerateLimit(260); });
        // 0 不畫車、1 只有影子、2 舊畫法、3 新畫法。每 12 格畫面換一種，連續輪很多輪，電腦忽快忽慢會平均分給每一種
        tp(0.5, G, -3.5, 0); ticks(40);
        double[] t = client(() -> yoyo.moto.client.TestAccess.startBench()) ? new double[4] : null;
        Thread.sleep(45000);
        double[][] q = client(() -> yoyo.moto.client.TestAccess.stopBench());
        for (int k = 0; k < 4; k++) t[k] = q[k][0];
        info("每格毫秒 沒車 / 只有影子 / 舊畫法 / 新畫法：" + f(t[0]) + " / " + f(t[1]) + " / " + f(t[2]) + " / " + f(t[3]) + "，每種 " + (int) q[0][1] + " 格");
        info("掉幀 舊 " + f((t[2] - t[0]) / t[2] * 100) + "%，新 " + f((t[3] - t[0]) / t[3] * 100) + "%，其中影子 " + f((t[1] - t[0]) / t[1] * 100) + "%");
        check("站著看車 FPS 掉不超過 5%", (t[3] - t[0]) / t[3] <= 0.05, f((t[3] - t[0]) / t[3] * 100) + "%");
        gpu(true); clientDo(() -> mc.options.hideGui = false);
    }

    static int lamps() throws Exception {
        return client(() -> { int n = 0; for (BlockPos p : BlockPos.betweenClosed(-20, G - 1, -20, 20, G + 8, 200)) if (mc.level.getBlockState(p).is(Blocks.LIGHT)) n++; return n; });
    }
    static int blockLight(double x, double y, double z) throws Exception { return client(() -> mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, BlockPos.containing(x, y, z))); }

    /** 遊戲內設定、喇叭、大燈。 */
    static void extraTest() throws Exception {
        fill(-20, G, -20, 20, G + 8, 200, Blocks.AIR);
        // 設定
        clientDo(() -> mc.setScreen(yoyo.moto.client.TestAccess.settings())); ticks(5); shot("settings");
        clientDo(() -> yoyo.moto.client.TestAccess.setAndSave(0, 9)); ticks(10);
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("modmenu")) {
            var open = Class.forName("com.terraformersmc.modmenu.ModMenu").getMethod("getConfigScreen", String.class, net.minecraft.client.gui.screens.Screen.class);
            String via = client(() -> { try { return String.valueOf(open.invoke(null, "yoyo-moto", null)); } catch (ReflectiveOperationException e) { return e.toString(); } });
            check("從 Mod Menu 打得開設定", via.contains("SettingsScreen"), via);
        }
        String file = java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("yoyo-moto.json5"));
        check("設定畫面改極速，馬上生效也寫進檔案", yoyo.moto.MotoConfig.local.v[0] == 9 && client(() -> yoyo.moto.MotoConfig.active.v[0]) == 9 && file.contains("\"極速\": 9.0"), "");
        mountAt(0.5, G, 0.5, 0); ride(60); double sp = client(() -> bike().phys.speed) * 20;
        check("極速真的變成 9", Math.abs(sp - 9) < 0.2, f(sp)); releaseKeys(); held.clear(); ticks(20);
        clientDo(() -> mc.setScreen(yoyo.moto.client.TestAccess.settings())); ticks(3); clientDo(() -> yoyo.moto.client.TestAccess.setAndSave(13, 2)); ticks(60);
        check("改配方模式會自動重新載入，其他設定不變", yoyo.moto.MotoConfig.local.recipeMode() == 2 && yoyo.moto.MotoConfig.local.v[0] == 9 && client(() -> yoyo.moto.MotoConfig.active.recipeMode()) == 2, "");
        clientDo(() -> mc.setScreen(yoyo.moto.client.TestAccess.settings())); ticks(3);
        clientDo(() -> { var d = new yoyo.moto.MotoConfig().v; yoyo.moto.client.TestAccess.setAndSave(0, d[0]); }); ticks(10);
        // 喇叭
        int h0 = client(yoyo.moto.client.TestAccess::hornPlayed);
        clientDo(() -> net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(yoyo.moto.client.TestAccess.horn().saveString()))); ticks(3);
        int h1 = client(yoyo.moto.client.TestAccess::hornPlayed);
        for (int i = 0; i < 20; i++) { clientDo(() -> net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(yoyo.moto.client.TestAccess.horn().saveString()))); ticks(1); }
        int h2 = client(yoyo.moto.client.TestAccess::hornPlayed);
        check("按一下叭一聲，狂按有間隔", h1 - h0 == 1 && h2 - h1 >= 2 && h2 - h1 <= 4, (h1 - h0) + " / " + (h2 - h1));
        dismount(); int h3 = client(yoyo.moto.client.TestAccess::hornPlayed);
        clientDo(() -> net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(yoyo.moto.client.TestAccess.horn().saveString()))); ticks(3);
        check("沒騎車按了沒聲音", client(yoyo.moto.client.TestAccess::hornPlayed) == h3, "");
        // 大燈
        mountAt(0.5, G, 0.5, 0); ticks(20);
        check("白天不開燈", lamps() == 0, lamps());
        cmd("time set midnight"); ticks(30);
        check("晚上前方 8 格變亮", blockLight(0.5, G + 1, 8.5) >= 13, blockLight(0.5, G + 1, 8.5));
        check("伺服器的世界沒有多方塊", server(p -> { for (BlockPos q : BlockPos.betweenClosed(-20, G, -20, 20, G + 6, 40)) if (p.serverLevel().getBlockState(q).is(Blocks.LIGHT)) return false; return true; }), "");
        clientDo(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)); ticks(5); shot("light-on");
        clientDo(() -> yoyo.moto.MotoConfig.local.v[14] = 0); ticks(20);
        check("關掉大燈就全暗", lamps() == 0 && blockLight(0.5, G + 1, 8.5) == 0, lamps() + " " + blockLight(0.5, G + 1, 8.5)); shot("light-off");
        clientDo(() -> { yoyo.moto.MotoConfig.local.v[14] = 1; mc.options.setCameraType(CameraType.FIRST_PERSON); }); ticks(10);
        fill(-3, G, 14, 3, G + 4, 14, Blocks.STONE); ticks(10);
        double[] on = {0}, off = {0};
        for (int i = 0; i < 3; i++) for (boolean lamp : new boolean[]{true, false}) {
            fill(-3, G, 14, 3, G + 4, 14, Blocks.AIR); mountAt(0.5, G, 0.5, 0); clientDo(() -> yoyo.moto.MotoConfig.local.v[14] = lamp ? 1 : 0);
            held.add(mc.options.keyUp); ticks(30); double ms = fps(4000); (lamp ? on : off)[0] += ms / 3;
            if (lamp) { int n = lamps(); if (n != 1) check("騎過去後面不留燈", false, n); }
            held.clear(); releaseKeys(); ticks(15);
        }
        check("一路騎過去，永遠只有一盞燈", true, "");
        info("夜騎每格毫秒 開燈 / 關燈：" + f(on[0]) + " / " + f(off[0]) + "，差 " + f((on[0] - off[0]) / on[0] * 100) + "%");
        clientDo(() -> yoyo.moto.MotoConfig.local.v[14] = 1); ticks(10);
        dismount(); ticks(10); check("下車後燈收掉", lamps() == 0, lamps());
        // 白天的隧道
        cmd("time set noon"); fill(-4, G, 0, 4, G + 5, 40, Blocks.STONE); fill(-2, G, 0, 2, G + 3, 40, Blocks.AIR); ticks(20);
        mountAt(0.5, G, 20.5, 0); ticks(20);
        check("白天在隧道裡會亮", lamps() == 1 && blockLight(0.5, G + 1, 28.5) >= 13, lamps() + " " + blockLight(0.5, G + 1, 28.5));
        dismount();
    }

    /** 把畫面塞滿，看有沒有字疊在一起。 */
    static void uiShots() throws Exception {
        fill(-20, G, -20, 20, G + 8, 40, Blocks.AIR);
        mountAt(0.5, G, 0.5, 0); ticks(8);
        for (int scale : new int[]{2, 3}) {
            clientDo(() -> { mc.options.guiScale().set(scale); mc.resizeDisplay(); });
            server(p -> { p.setAbsorptionAmount(0); p.getInventory().armor.replaceAll(x -> net.minecraft.world.item.ItemStack.EMPTY); return null; });
            ticks(80); shot("plain-" + scale);
            server(p -> {
                p.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(ModItems.CAN_FULL));
                p.getInventory().armor.set(2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE)); p.setAbsorptionAmount(20); return null; });
            ticks(5);
            clientDo(() -> { mc.player.getInventory().selected = 1; mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("msg.yoyo-moto.fuel_low"), true); });
            ticks(6); shot("busy-" + scale);
            clientDo(() -> { for (int k = 0; k < 8; k++) mc.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("<朋友> 這是一句很長的聊天訊息，用來看會不會跟機車的氮氣條和油量條疊在一起，數字是 " + k)); });
            ticks(5); shot("chat-" + scale);
            clientDo(() -> { mc.gui.getChat().clearMessages(false); mc.player.getInventory().selected = 0; mc.setScreen(yoyo.moto.client.TestAccess.settings()); }); ticks(5); shot("settings-" + scale);
            clientDo(() -> mc.setScreen(null)); ticks(5);
        }
        // 剛上車那一刻的提示
        dismount(); ticks(80); server(p -> { p.setAbsorptionAmount(0); return null; }); key(); ticks(4); if (client(MotoTest::bike) == null) { key(); } ticks(4); shot("mount");
        // 英文介面
        clientDo(() -> { mc.getLanguageManager().setSelected("en_us"); mc.options.languageCode = "en_us"; mc.reloadResourcePacks(); }); Thread.sleep(7000); ticks(20); shot("en");
        clientDo(() -> mc.setScreen(yoyo.moto.client.TestAccess.settings())); ticks(5); shot("en-settings");
    }

    /** 新手會看到的東西：合成表、配方書、物品說明、第一次拿到車的教學、沒油的提示。 */
    static void guideTest() throws Exception {
        clientDo(() -> { mc.options.guiScale().set(2); mc.resizeDisplay(); });
        boolean cr = RecipeMode.current().equals("create"); String m = cr ? "create/" : "vanilla/";
        List<String> order = new ArrayList<>();
        for (String x : ((cr ? "" : "*metal_sheet ") + "*steel_tube *painted_panel black_leather spring shock_absorber *gear spark_plug radiator engine_piston *cylinder *crankshaft *gearbox *ignition *crankcase *engine *muffler exhaust wheel frame *brake_disc *handlebar *front_fork *fuel_tank *headlight fairing *seat moto moto_key *fuel_can_empty fuel_can_full *sea_core lava_core").split(" ")) order.add(x.replace("*", m));
        for (int i = 0; i * 9 < order.size(); i++) { int n = i; clientDo(() -> mc.setScreen(new RecipeSheet(order.subList(n * 9, Math.min(order.size(), n * 9 + 9))))); ticks(4); shot("recipes-" + (cr ? "create-" : "") + i); }
        clientDo(() -> mc.setScreen(null));
        // 5x5 引擎是動力合成器的配方，Create 標成特殊配方，原版配方書本來就不收
        int all = server(p -> (int) srv().getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals("yoyo-moto") && !r.isSpecial()).count());
        int known = client(() -> (int) mc.level.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals("yoyo-moto") && mc.player.getRecipeBook().contains(r)).count());
        check("機車的配方一開始就在配方書裡", known == all && all == (cr ? 31 : 33), known + "/" + all);
        // 每個物品都有說明，不會太寬
        List<String> bad = client(() -> { List<String> l = new ArrayList<>(); for (var it : net.minecraft.core.registries.BuiltInRegistries.ITEM) { var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it);
            if (!id.getNamespace().equals("yoyo-moto") || it instanceof net.minecraft.world.item.BlockItem) continue;
            var t = new net.minecraft.world.item.ItemStack(it).getTooltipLines(mc.player, net.minecraft.world.item.TooltipFlag.NORMAL);
            if (t.size() < 2 || t.stream().anyMatch(x -> mc.font.width(x) > 200)) l.add(id.getPath()); } return l; });
        check("33 種物品都有說明", bad.isEmpty(), bad);
        // 第一次拿到車
        clientDo(() -> { mc.gui.getChat().clearMessages(false); mc.player.getInventory().selected = 0; });
        server(p -> { p.getInventory().clearContent(); p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(ModItems.MOTO)); p.getInventory().setItem(4, new net.minecraft.world.item.ItemStack(ModItems.SEA_CORE)); return null; }); ticks(5);
        clientDo(() -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND)); ticks(10); shot("first");
        fill(-6, G, -6, 6, G + 4, 6, Blocks.AIR); tp(0.5, G, 0.5, 0); key(); ticks(6); clientDo(() -> { mc.options.guiScale().set(3); mc.resizeDisplay(); }); ticks(4); shot("first-ride"); key(); ticks(5); clientDo(() -> { mc.options.guiScale().set(2); mc.resizeDisplay(); });
        check("/moto help 印得出教學", server(p -> srv().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "moto help")) == 1, "");
        // 沒油噴氮氣
        fill(-6, G, -6, 6, G + 4, 6, Blocks.AIR); tp(0.5, G, 0.5, 0); key(); setFuel(0); ticks(70); tapSpace(); ticks(3); shot("nofuel");
        // 開關
        clientDo(() -> mc.setScreen(yoyo.moto.client.TestAccess.settings())); ticks(4); shot("switch");
        clientDo(() -> yoyo.moto.client.TestAccess.setAndSave(13, 2)); ticks(60);
        String file = java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("yoyo-moto.json5"));
        check("關掉 Create 材料會存成「原版」", file.contains("\"配方模式\": \"原版\""), "");
        int k2 = 0, waited = 0; // 裝很多模組時重新載入比較久，等它好
        for (; waited < 40 && k2 != 33; waited++) { ticks(20); k2 = client(() -> (int) mc.level.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals("yoyo-moto") && mc.player.getRecipeBook().contains(r)).count()); }
        List<String> left = client(() -> mc.level.getRecipeManager().getRecipes().stream().map(r -> r.getId()).filter(r -> r.getNamespace().equals("yoyo-moto") && r.getPath().startsWith("create/")).map(Object::toString).toList());
        check("換模式後配方書跟著換", k2 == 33 && left.isEmpty(), k2 + " 個，等了 " + (waited + 3) + " 秒，殘留 " + left);
        // 物品說明的樣子
        clientDo(() -> mc.setScreen(new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.empty()) {
            @Override public void render(net.minecraft.client.gui.GuiGraphics g, int x, int y, float dt) {
                renderBackground(g); int at = 24;
                for (var it : List.of(ModItems.MOTO, ModItems.KEY, ModItems.CAN_FULL, ModItems.SEA_CORE, ModItems.LAVA_CORE)) { g.renderTooltip(font, new net.minecraft.world.item.ItemStack(it), 20, at); at += 60; }
            }
        })); ticks(4); shot("tips"); clientDo(() -> mc.setScreen(null));
        clientDo(() -> { mc.options.hideGui = false; });
    }
}
