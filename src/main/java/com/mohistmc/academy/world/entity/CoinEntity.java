package com.mohistmc.academy.world.entity;

import com.mohistmc.academy.world.AcademyItems;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 EntityCoinThrowing: server-authoritative coin toss synced to clients.
 * Throw progress is a synched field so the client QTE reads the exact same value.
 */
public class CoinEntity extends Entity {

    public static final double INITVEL = CoinThrowPhysics.INITVEL;
    public static final double GRAVITY = CoinThrowPhysics.GRAVITY;
    public static final int MAXLIFE = CoinThrowPhysics.MAXLIFE;
    public static final double Y_OFFSET = 0.6;
    /** 1.12.2 config "headsOrTails" default = false. */
    public static boolean PLAY_HEADS_OR_TAILS = false;

    private static final EntityDataAccessor<String> THROWER_UUID =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Byte> HAND =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> INIT_HT =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MAX_HT =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PROGRESS =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> IS_RETURNING =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> AXIS_X =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AXIS_Y =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AXIS_Z =
            SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.FLOAT);

    private static final Map<UUID, CoinEntity> coins = new HashMap<>();

    private float rotationY = 0;
    private float rotationX = 0;
    private float rotationZ = 0;
    private boolean loadedFromDisk = false;

    public CoinEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.noCulling = true;
        Vec3 axis = new Vec3(0.1 + random.nextDouble(), random.nextDouble(), random.nextDouble());
        entityData.set(AXIS_X, (float) axis.x);
        entityData.set(AXIS_Y, (float) axis.y);
        entityData.set(AXIS_Z, (float) axis.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(THROWER_UUID, "");
        builder.define(HAND, (byte) 0);
        builder.define(INIT_HT, 0.0F);
        builder.define(MAX_HT, 0.0F);
        builder.define(PROGRESS, 0.0F);
        builder.define(IS_RETURNING, false);
        builder.define(AXIS_X, 1.0F);
        builder.define(AXIS_Y, 0.0F);
        builder.define(AXIS_Z, 0.0F);
    }

    /** Configured on the server before spawning; initializes physics and the player coin map. */
    public void setThrower(Player player, InteractionHand hand) {
        entityData.set(THROWER_UUID, player.getUUID().toString());
        entityData.set(HAND, (byte) (hand == InteractionHand.OFF_HAND ? 1 : 0));
        entityData.set(INIT_HT, (float) player.getY());
        entityData.set(MAX_HT, (float) player.getY());
        entityData.set(PROGRESS, 0.0F);
        setPos(player.getX(), player.getY(), player.getZ());
        this.setDeltaMovement(0, player.getDeltaMovement().y + INITVEL, 0);
        coins.put(player.getUUID(), this);
    }

    public Player getThrower() {
        String uuidStr = this.entityData.get(THROWER_UUID);
        if (uuidStr.isEmpty()) return null;
        try {
            return level().getPlayerByUUID(UUID.fromString(uuidStr));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isMainHand() {
        return this.entityData.get(HAND) == 0;
    }

    public Vec3 getAxis() {
        return new Vec3(entityData.get(AXIS_X), entityData.get(AXIS_Y), entityData.get(AXIS_Z));
    }

    /** 0 -> 0.5 while rising, 0.5 -> 1.0 while falling (old getProgress()). */
    public double getProgress() {
        if (level().isClientSide()) return entityData.get(PROGRESS);
        return CoinThrowPhysics.progress(getDeltaMovement().y, getY(),
                entityData.get(MAX_HT), entityData.get(INIT_HT));
    }

    public static boolean hasPlayerCoinInAir(Player player) {
        CoinEntity coin = coins.get(player.getUUID());
        return coin != null && coin.isAlive() && !coin.isReturning()
                && coin.tickCount <= MAXLIFE + 20;
    }

    public static CoinEntity getPlayerCoin(Player player) {
        CoinEntity coin = coins.get(player.getUUID());
        return coin != null && coin.isAlive() ? coin : null;
    }

    /** Clears a stale coin mapping so right-click can never get permanently stuck. */
    public static void clearStaleCoin(Player player) {
        CoinEntity coin = coins.get(player.getUUID());
        if (coin != null && (!coin.isAlive() || coin.isRemoved() || coin.tickCount > MAXLIFE + 20)) {
            coins.remove(player.getUUID(), coin);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (loadedFromDisk) return;

        float spin = 20.0F + (tickCount % 10);
        rotationY += spin;
        rotationX += spin * 0.7F;
        rotationZ += spin * 0.3F;
        if (rotationY >= 360.0F) rotationY -= 360.0F;
        if (rotationX >= 360.0F) rotationX -= 360.0F;
        if (rotationZ >= 360.0F) rotationZ -= 360.0F;

        // Client only animates the spin; physics, progress and return are server-authoritative.
        if (level().isClientSide()) return;

        Player thrower = getThrower();
        if (thrower == null || thrower.level() != level()) {
            discard();
            return;
        }
        if (isReturning()) {
            discard();
            return;
        }

        // 1.12.2 KeepPosition + Rigidbody(gravity=0.06, linearDrag=1.0).
        setPos(thrower.getX(), getY(), thrower.getZ());
        double motionY = getDeltaMovement().y - GRAVITY;
        setDeltaMovement(0, motionY, 0);
        setPos(getX(), getY() + motionY, getZ());
        entityData.set(MAX_HT, (float) Math.max(entityData.get(MAX_HT), getY()));
        entityData.set(PROGRESS, (float) getProgress());

        if ((getY() < thrower.getY() && motionY < 0) || tickCount > MAXLIFE) {
            finishThrowing();
        }
    }

    /** Returns the coin to the original hand (old finishThrowing + finishItem). */
    public void finishThrowing() {
        if (level().isClientSide() || isReturning()) return;
        setIsReturning(true);
        Player thrower = getThrower();
        if (thrower != null) {
            if (PLAY_HEADS_OR_TAILS) {
                thrower.displayClientMessage(
                        Component.translatable("gui.academy.heads_or_tails." + level().random.nextInt(2)),
                        false);
            }
            if (!thrower.isCreative()) finishItem(thrower);
            coins.remove(thrower.getUUID(), this);
        }
        discard();
    }

    private void finishItem(Player player) {
        InteractionHand hand = isMainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack equipped = player.getItemInHand(hand);
        ItemStack coin = new ItemStack(AcademyItems.COIN.get());
        if (equipped.isEmpty()) {
            player.setItemInHand(hand, coin);
        } else if (equipped.is(AcademyItems.COIN) && equipped.getCount() < equipped.getMaxStackSize()) {
            equipped.grow(1);
        } else {
            level().addFreshEntity(new ItemEntity(level(), player.getX(),
                    player.getY() + Y_OFFSET, player.getZ(), coin));
        }
    }

    public float getRotationY() { return rotationY; }
    public float getRotationX() { return rotationX; }
    public float getRotationZ() { return rotationZ; }
    public boolean isReturning() { return this.entityData.get(IS_RETURNING); }
    public void setIsReturning(boolean returning) { this.entityData.set(IS_RETURNING, returning); }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        loadedFromDisk = true;
        level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(),
                new ItemStack(AcademyItems.COIN.get())));
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putString("ThrowerUUID", this.entityData.get(THROWER_UUID));
        compound.putBoolean("IsMainHand", isMainHand());
        compound.putFloat("InitHt", entityData.get(INIT_HT));
        compound.putFloat("MaxHt", entityData.get(MAX_HT));
        compound.putFloat("Progress", entityData.get(PROGRESS));
    }

    @Override
    public void remove(RemovalReason reason) {
        Player thrower = getThrower();
        if (thrower != null) coins.remove(thrower.getUUID(), this);
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
