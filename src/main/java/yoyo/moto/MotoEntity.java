package yoyo.moto;

import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import yoyo.moto.core.Fuel;
import yoyo.moto.core.MotoPhysics;
import yoyo.moto.core.Nitro;
import yoyo.moto.core.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class MotoEntity extends Entity {
    public static final float WIDTH = 0.9f, HEIGHT = 1.2f, RIDDEN_HEIGHT = (float) MotoPhysics.RIDDEN_HEIGHT, PARKED_WIDTH = 1.7f;

    private static final EntityDataAccessor<Boolean> PARKED = SynchedEntityData.defineId(MotoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> PARK_YAW = SynchedEntityData.defineId(MotoEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(MotoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SEA = SynchedEntityData.defineId(MotoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LAVA = SynchedEntityData.defineId(MotoEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(MotoEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BOOST = SynchedEntityData.defineId(MotoEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID owner;
    /** 騎的人的客戶端和伺服器各自計時。 */
    public final Nitro nitro = new Nitro();
    /** 客戶端畫面用的狀態，伺服器不會碰。 */
    public Object clientData;
    public boolean wideCulling;
    public static Consumer<MotoEntity> clientTick = e -> { };

    /** 物理狀態，只有真正在開車的那一端（騎的人的客戶端）會用到。 */
    public final MotoPhysics phys = new MotoPhysics();

    // 看別人騎或停著時的位置內插
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw;

    public MotoEntity(EntityType<? extends MotoEntity> type, Level level) {
        super(type, level);
        blocksBuilding = false;
    }

    @Override protected void defineSynchedData() {
        entityData.define(PARKED, false);
        entityData.define(PARK_YAW, 0f);
        entityData.define(COLOR, 14);
        entityData.define(SEA, false);
        entityData.define(LAVA, false);
        entityData.define(BOOST, false);
        entityData.define(FUEL, 1f);
    }

    public void setup(Player p, MotoState.Data d) {
        owner = p.getUUID();
        moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        apply(d);
    }

    /** 把世界存檔裡的顏色和升級套到這台實體上。 */
    public void apply(MotoState.Data d) {
        entityData.set(COLOR, d.color);
        entityData.set(SEA, d.sea);
        entityData.set(LAVA, d.lava);
        entityData.set(FUEL, (float) d.fuel);
    }

    public UUID owner() { return owner; }
    /** 油量 0 到 1；關閉燃油時永遠是滿的。 */
    public float fuel() { return MotoConfig.active.fuelOn() ? entityData.get(FUEL) : 1; }
    public int color() { return entityData.get(COLOR); }
    public boolean hasSea() { return entityData.get(SEA); }
    public boolean hasLava() { return entityData.get(LAVA); }
    public boolean isBoosting() { return level().isClientSide && isControlledByLocalInstance() ? nitro.active() : entityData.get(BOOST); }
    public boolean isParked() { return entityData.get(PARKED); }

    private AABB riddenBox(double x, double y, double z) {
        double r = WIDTH / 2;
        return new AABB(x - r, y, z - r, x + r, y + RIDDEN_HEIGHT, z + r);
    }

    /** 叫出來的位置放不放得下人和車。 */
    public boolean fits() { return level().noCollision(this, riddenBox(getX(), getY(), getZ()).deflate(1e-3)); }

    public void vanish() {
        ejectPassengers();
        discard();
    }

    /** 世界存檔裡登記的不是我，就代表我是舊的那台，消失。 */
    public void discardIfStale() {
        if (level().isClientSide || isRemoved()) return;
        MotoState.Data d = MotoState.get(level().getServer()).peek(owner);
        if (d == null || !getUUID().equals(d.active)) vanish();
        else apply(d);
    }

    /** 我的那筆存檔資料，只能在伺服器用。 */
    private MotoState.Data data() {
        MotoState s = MotoState.get(level().getServer());
        s.setDirty();
        return s.peek(owner);
    }

    private long hornAt;
    void serverHorn(ServerPlayer p) {
        // 少算兩刻，網路時快時慢才不會吃掉正常的按法
        if (level().getGameTime() - hornAt < Moto.HORN_TICKS - 2) return;
        hornAt = level().getGameTime();
        Moto.fx(Moto.FX_HORN, this, p);
    }

    void serverNitro() {
        MotoConfig c = MotoConfig.local;
        MotoState.Data d = data();
        if (d == null || c.fuelOn() && d.fuel <= 0 || !nitro.start(c.nitroTicks(), c.cooldownTicks(), 10)) return;
        Moto.fx(Moto.FX_NITRO, this, getControllingPassenger() instanceof ServerPlayer p ? p : null);
        if (c.fuelOn()) d.fuel = Fuel.afterNitro(d.fuel, c.nitroFuel(), c.fuelRange());
    }

    /** 上一刻伺服器看到的位置，用來算實際騎了多遠。 */
    private Vec3 fuelFrom;
    private void burnFuel() {
        Vec3 now = position();
        if (isVehicle() && fuelFrom != null && MotoConfig.local.fuelOn() && !now.equals(fuelFrom)) {
            MotoState.Data d = data();
            if (d != null) {
                d.fuel = Fuel.afterMove(d.fuel, now.distanceTo(fuelFrom), MotoConfig.local.fuelRange());
                entityData.set(FUEL, (float) d.fuel);
            }
        }
        fuelFrom = isVehicle() ? now : null;
    }

    // ---------------------------------------------------------------- 每一刻

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount % 20 == 1) {
            discardIfStale();
            if (isRemoved()) return;
        }
        if (isVehicle()) {
            if (isControlledByLocalInstance()) {
                lerpSteps = 0;
                syncPacketPositionCodec(getX(), getY(), getZ());
                drive(getControllingPassenger());
            } else lerpTick();
        } else if (level().isClientSide) {
            lerpTick();
        } else if (!isParked()) settle();
        nitro.tick();
        if (!level().isClientSide) burnFuel();
        if (level() instanceof ServerLevel l) {
            pave(l);
            if (hasLava() && getFirstPassenger() instanceof ServerPlayer p) { Moto.SAFE_FIRE.put(p.getUUID(), 200); p.clearFire(); }
        }
        if (!level().isClientSide) entityData.set(BOOST, nitro.active() && isVehicle());
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide) clientTick.accept(this);
        clearFire();
        fallDistance = 0;
    }

    private BlockPos pavedAt;
    /** 有核心、有人騎的時候鋪冰或鋪岩漿路。換格子就鋪，停著也每 5 刻續一次時間。 */
    private void pave(ServerLevel l) {
        if (!isVehicle() || !hasSea() && !hasLava()) { pavedAt = null; return; }
        if (blockPosition().equals(pavedAt) && tickCount % 5 != 0) return;
        pavedAt = blockPosition();
        Paver.pave(l, this, MotoConfig.local.radius(nitro.active()), MotoConfig.local.restoreTicks());
    }

    /** 這種液體的表面能不能當成地面。往下掉的瀑布不算，不然穿過瀑布會被拉到頂上。 */
    private boolean rideable(FluidState f) { return rideable(f, false); }
    boolean rideable(FluidState f, boolean falling) {
        return (hasSea() && f.is(FluidTags.WATER) || hasLava() && f.is(FluidTags.LAVA)) && !(!falling && f.hasProperty(FlowingFluid.FALLING) && f.getValue(FlowingFluid.FALLING));
    }

    /** 水或已經鋪好的路面，用來找車該浮在哪個高度。 */
    private boolean supports(BlockPos p) {
        BlockState s = level().getBlockState(p);
        return s.getBlock() instanceof PavingBlock || rideable(s.getFluidState());
    }

    private void lerpTick() {
        if (lerpSteps > 0) {
            double k = 1.0 / lerpSteps;
            setPos(getX() + (lerpX - getX()) * k, getY() + (lerpY - getY()) * k, getZ() + (lerpZ - getZ()) * k);
            setYRot(getYRot() + (float) (Mth.wrapDegrees(lerpYaw - getYRot()) * k));
            lerpSteps--;
        } else if (isParked()) setYRot(entityData.get(PARK_YAW));
    }

    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        lerpX = x; lerpY = y; lerpZ = z;
        lerpYaw = isParked() ? entityData.get(PARK_YAW) : yaw; // 封包裡的角度會被四捨五入，停好的車用精確值
        lerpSteps = Math.max(steps, 3);
    }

    /** 沒人騎時由伺服器負責：先落地，再永遠定住。 */
    private void settle() {
        phys.speed = 0;
        phys.step(terrain, getYRot(), 0);
        if (onGround() || phys.onLiquid || getY() < level().getMinBuildHeight() - 40) {
            entityData.set(PARK_YAW, getYRot());
            entityData.set(PARKED, true);
        }
    }

    // ---------------------------------------------------------------- 騎乘

    private void drive(LivingEntity rider) {
        MotoConfig cfg = MotoConfig.active;
        double drag = isInWater() && !hasSea() || isInLava() && !hasLava() ? 0.35 : 1;
        setYRot(getYRot() + phys.control(Math.signum(rider.zza), Math.signum(rider.xxa), Fuel.topSpeed(cfg.maxSpeed(), fuel() <= 0), nitro.active() ? cfg.nitroMult() : 1, drag));
        phys.step(terrain, getYRot(), cfg.climb());
    }

    /** 把 Minecraft 的世界轉成物理看得懂的樣子。 */
    private final Terrain terrain = new Terrain() {
        @Override public double x() { return getX(); }
        @Override public double y() { return getY(); }
        @Override public double z() { return getZ(); }
        @Override public boolean onGround() { return MotoEntity.this.onGround(); }
        @Override public double topOf(double x, double y, double z) {
            AABB box = riddenBox(x, y, z).deflate(1e-3);
            double top = Double.NEGATIVE_INFINITY;
            for (VoxelShape shape : level().getBlockCollisions(MotoEntity.this, box))
                for (AABB a : shape.toAabbs())
                    if (a.intersects(box)) top = Math.max(top, a.maxY);
            if (hasSea() || hasLava()) for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ)))
                if (rideable(level().getFluidState(p))) top = Math.max(top, p.getY() + 1);
            return top;
        }
        @Override public boolean free(double x, double y0, double z, double y1) {
            return level().noCollision(MotoEntity.this, riddenBox(x, y0, z).setMaxY(y1).deflate(1e-3));
        }
        @Override public double liquidSurface(double x, double y0, double y1, double z) {
            if (!hasSea() && !hasLava()) return Double.NEGATIVE_INFINITY;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(Mth.floor(x), 0, Mth.floor(z));
            for (int y = Mth.floor(Math.max(y0, y1)), end = Mth.floor(Math.min(y0, y1)); y >= end; y--) {
                if (!supports(p.setY(y))) continue;
                while (supports(p.setY(y + 1))) y++; // 已經泡在水裡，找到水面
                return y + 1;
            }
            return Double.NEGATIVE_INFINITY;
        }
        @Override public void move(double dx, double dy, double dz, double nx, double nz) {
            Vec3 want = new Vec3(dx, dy, dz);
            if (nx != 0 || nz != 0) {
                Vec3 c = collideBoundingBox(MotoEntity.this, want, getBoundingBox().move(nx, 0, nz).deflate(0.15, 0, 0.15), level(), List.of());
                want = new Vec3(c.x, dy, c.z);
            }
            MotoEntity.this.move(MoverType.SELF, want);
        }
    };

    // ---------------------------------------------------------------- 上下車

    @Override public InteractionResult interact(Player p, InteractionHand hand) {
        if (p.isSecondaryUseActive()) return InteractionResult.PASS;
        if (p.getItemInHand(hand).is(ModItems.KEY)) return InteractionResult.PASS; // 交給鑰匙自己處理
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!p.getUUID().equals(owner)) {
            p.displayClientMessage(Component.translatable("msg.yoyo-moto.not_yours"), true);
            return InteractionResult.CONSUME;
        }
        if (p.getItemInHand(hand).is(ModItems.CAN_FULL)) return refuel(p, hand);
        if (p.getItemInHand(hand).is(ModItems.SEA_CORE)) {
            MotoState.Data d = data();
            if (d == null) return InteractionResult.CONSUME;
            p.displayClientMessage(Component.translatable(d.sea ? "msg.yoyo-moto.sea_already" : "msg.yoyo-moto.sea_done"), true);
            if (!d.sea) {
                d.sea = true;
                apply(d);
                if (!p.getAbilities().instabuild) p.getItemInHand(hand).shrink(1);
                level().playSound(null, this, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1, 1.2f);
            }
            return InteractionResult.CONSUME;
        }
        if (p.getItemInHand(hand).is(ModItems.LAVA_CORE)) {
            MotoState.Data d = data();
            if (d == null) return InteractionResult.CONSUME;
            p.displayClientMessage(Component.translatable(!d.sea ? "msg.yoyo-moto.lava_needs_sea" : d.lava ? "msg.yoyo-moto.lava_already" : "msg.yoyo-moto.lava_done"), true);
            if (d.sea && !d.lava) {
                d.lava = true;
                apply(d);
                if (!p.getAbilities().instabuild) p.getItemInHand(hand).shrink(1);
                level().playSound(null, this, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1, 0.8f);
            }
            return InteractionResult.CONSUME;
        }
        if (p.getItemInHand(hand).getItem() instanceof DyeItem dye) {
            MotoState.Data d = data();
            if (d != null && d.color != dye.getDyeColor().getId()) {
                d.color = dye.getDyeColor().getId();
                apply(d);
                if (!p.getAbilities().instabuild) p.getItemInHand(hand).shrink(1);
                level().playSound(null, this, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 1);
            }
            return InteractionResult.CONSUME;
        }
        return p.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    private InteractionResult refuel(Player p, InteractionHand hand) {
        MotoState.Data d = data();
        if (d == null) return InteractionResult.CONSUME;
        if (!MotoConfig.local.fuelOn() || d.fuel >= 0.9995) {
            p.displayClientMessage(Component.translatable("msg.yoyo-moto.fuel_full"), true);
            return InteractionResult.CONSUME;
        }
        d.fuel = 1;
        apply(d);
        p.displayClientMessage(Component.translatable("msg.yoyo-moto.refueled"), true);
        if (!p.getAbilities().instabuild) {
            p.getItemInHand(hand).shrink(1);
            ItemStack empty = new ItemStack(ModItems.CAN_EMPTY);
            if (p.getItemInHand(hand).isEmpty()) p.setItemInHand(hand, empty);
            else if (!p.getInventory().add(empty)) p.drop(empty, false);
        }
        return InteractionResult.CONSUME;
    }

    @Override protected boolean canAddPassenger(Entity e) { return !isVehicle() && e instanceof Player && e.getUUID().equals(owner); }

    @Override protected void addPassenger(Entity e) {
        super.addPassenger(e);
        phys.reset(getY());
        if (!level().isClientSide) entityData.set(PARKED, false);
        refreshDimensions();
    }

    @Override protected void removePassenger(Entity e) {
        super.removePassenger(e);
        phys.reset(getY());
        setOnGround(false);
        refreshDimensions();
        if (!level().isClientSide && e instanceof ServerPlayer p && level().noCollision(this, getBoundingBox().move(0, -0.2, 0)))
            Moto.SAFE_FALL.put(p.getUUID(), 20);
    }

    @Override public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof LivingEntity l ? l : null; }

    @Override public double getPassengersRidingOffset() { return 0.6; } // 玩家自己會再低 0.35

    @Override protected void positionRider(Entity e, MoveFunction f) {
        if (!hasPassenger(e)) return;
        double rad = Math.toRadians(getYRot()), back = -0.25;
        f.accept(e, getX() - Math.sin(rad) * back, getY() + getPassengersRidingOffset() + e.getMyRidingOffset(), getZ() + Math.cos(rad) * back);
        e.fallDistance = 0;
        if (e instanceof Player p && p.isLocalPlayer()) {
            e.setYRot(e.getYRot() + phys.turn);
            e.setYHeadRot(e.getYHeadRot() + phys.turn);
        }
        clampRider(e);
    }

    private void clampRider(Entity e) {
        e.setYBodyRot(getYRot());
        float off = Mth.wrapDegrees(e.getYRot() - getYRot()), c = Mth.clamp(off, -120, 120);
        e.yRotO += c - off;
        e.setYRot(e.getYRot() + c - off);
        e.setYHeadRot(e.getYRot());
    }
    @Override public void onPassengerTurned(Entity e) { clampRider(e); }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        double rad = Math.toRadians(getYRot()), sx = Math.cos(rad), sz = Math.sin(rad);
        for (double side : new double[]{0.95, -0.95, 0}) {
            Vec3 at = new Vec3(getX() + sx * side, getY(), getZ() + sz * side);
            for (Pose pose : e.getDismountPoses())
                if (level().noCollision(e, e.getLocalBoundsForPose(pose).move(at).deflate(1e-3))) {
                    e.setPose(pose);
                    return at;
                }
        }
        return position();
    }

    // ---------------------------------------------------------------- 大小：停著時點選範圍大一點，騎著時把人的高度也算進去

    @Override public EntityDimensions getDimensions(Pose pose) {
        if (isVehicle()) return EntityDimensions.fixed(WIDTH, RIDDEN_HEIGHT);
        return EntityDimensions.fixed(isParked() ? PARKED_WIDTH : WIDTH, HEIGHT);
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> k) {
        super.onSyncedDataUpdated(k);
        if (PARKED.equals(k)) refreshDimensions();
    }

    // ---------------------------------------------------------------- 什麼都傷不到、推不動

    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override public boolean isInvulnerableTo(DamageSource s) { return true; }
    @Override public void kill() { }
    @Override protected void onBelowWorld() { }
    @Override public boolean ignoreExplosion() { return true; }
    @Override public PushReaction getPistonPushReaction() { return PushReaction.IGNORE; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public void push(Entity e) { }
    @Override public void push(double x, double y, double z) { }
    @Override public void onAboveBubbleCol(boolean down) { }
    @Override public void onInsideBubbleColumn(boolean down) { }
    @Override public boolean skipAttackInteraction(Entity e) { return true; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean startRiding(Entity e, boolean force) { return false; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(wideCulling ? 24 : 1.5); }
    @Override public boolean isPickable() { return !isRemoved(); }

    // 花草、蜘蛛網、靈魂沙都不減速，也不踩壞耕地
    @Override public void makeStuckInBlock(BlockState s, Vec3 m) { }
    @Override protected float getBlockSpeedFactor() { return 1; }
    @Override public boolean isSteppingCarefully() { return true; }
    @Override protected void checkFallDamage(double y, boolean g, BlockState s, BlockPos p) { fallDistance = 0; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected MovementEmission getMovementEmission() { return MovementEmission.NONE; }

    @Override protected void addAdditionalSaveData(CompoundTag t) {
        if (owner != null) t.putUUID("Owner", owner);
        t.putBoolean("Parked", isParked());
        t.putInt("Color", color());
        t.putBoolean("Sea", hasSea());
        t.putBoolean("Lava", hasLava());
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) {
        if (t.hasUUID("Owner")) owner = t.getUUID("Owner");
        entityData.set(PARK_YAW, getYRot());
        entityData.set(PARKED, t.getBoolean("Parked"));
        entityData.set(COLOR, t.getInt("Color"));
        entityData.set(SEA, t.getBoolean("Sea"));
        entityData.set(LAVA, t.getBoolean("Lava"));
    }
}
