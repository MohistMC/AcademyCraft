package com.mohistmc.academy.world.entity;

import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.AcademySounds;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 1.12.2 EntityMagHook: thrown magnetic hook that sticks to the hit block face,
 * damages hit entities, returns as an item when the anchor block is broken or
 * when attacked by a player.
 */
public class MagHookProjectileEntity extends Entity {

    private static final EntityDataAccessor<Boolean> IS_HIT =
            SynchedEntityData.defineId(MagHookProjectileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> HIT_SIDE =
            SynchedEntityData.defineId(MagHookProjectileEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> HOOK_X =
            SynchedEntityData.defineId(MagHookProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOOK_Y =
            SynchedEntityData.defineId(MagHookProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOOK_Z =
            SynchedEntityData.defineId(MagHookProjectileEntity.class, EntityDataSerializers.INT);

    /** 1.12.2 Rigidbody.gravity = 0.05 and linearDrag = 1.0. */
    public static final double GRAVITY = 0.05;
    public static final double THROW_SPEED = 2.0;
    public static final float ENTITY_DAMAGE = 4.0f;
    public static final int DEFAULT_HIT_SIDE = 0; // DOWN

    private UUID owner;
    private boolean wasHit;

    public MagHookProjectileEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /** Spawns the hook from the player's eye along the look vector (old EntityMagHook(player)). */
    public void configure(Player player) {
        this.owner = player.getUUID();
        this.setPos(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
        Vec3 look = player.getLookAngle();
        this.setDeltaMovement(look.scale(THROW_SPEED));
        this.setYRot(player.getYRot());
        this.setXRot(player.getXRot());
        this.yRotO = player.getYRot();
        this.xRotO = player.getXRot();
    }

    public boolean isHit() {
        return entityData.get(IS_HIT);
    }

    public int getHitSide() {
        return entityData.get(HIT_SIDE) & 0xFF;
    }

    public BlockPos getHookPos() {
        return new BlockPos(entityData.get(HOOK_X), entityData.get(HOOK_Y), entityData.get(HOOK_Z));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(IS_HIT, false);
        builder.define(HIT_SIDE, (byte) DEFAULT_HIT_SIDE);
        builder.define(HOOK_X, 0);
        builder.define(HOOK_Y, 0);
        builder.define(HOOK_Z, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (IS_HIT.equals(key)) {
            boolean hit = isHit();
            if (hit && !wasHit) setStill();
            wasHit = hit;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            boolean hit = isHit();
            if (hit && !wasHit) setStill();
            wasHit = hit;
            if (hit) preRender();
            return;
        }

        if (isHit()) {
            preRender();
            // 1.12.2 realSetStill motion handler: drop the hook if the anchor block disappears.
            if (level().isEmptyBlock(getHookPos())) dropAsItem();
            return;
        }

        Vec3 from = position();
        Vec3 motion = getDeltaMovement();
        Vec3 to = from.add(motion);
        HitResult result = traceCollision(from, to, motion.length() + 0.25);
        if (result != null && result.getType() != HitResult.Type.MISS) {
            onCollide(result);
            if (isRemoved()) return;
        }

        // 1.12.2 Rigidbody.onUpdate: raytrace -> gravity -> linearDrag(1.0) -> move.
        setDeltaMovement(motion.x, motion.y - GRAVITY, motion.z);
        setPos(position().add(getDeltaMovement()));
    }

    /** Entity and block raytrace matching Rigidbody's from -> from+motion segment. */
    @Nullable
    private HitResult traceCollision(Vec3 from, Vec3 to, double entityMargin) {
        Player ownerPlayer = owner == null ? null : level().getPlayerByUUID(owner);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                level(), this, from, to,
                getBoundingBox().inflate(entityMargin),
                e -> !e.isSpectator() && e != ownerPlayer && e != this
                        && !(e instanceof MagHookProjectileEntity other && !other.isHit()),
                0.0f);
        BlockHitResult blockHit = traceNormalBlock(from, to, ownerPlayer, to.subtract(from));
        boolean hasEntity = entityHit != null;
        boolean hasBlock = blockHit != null && blockHit.getType() == HitResult.Type.BLOCK;
        if (hasEntity && hasBlock) {
            double entityDist = entityHit.getLocation().distanceToSqr(from);
            double blockDist = blockHit.getLocation().distanceToSqr(from);
            return entityDist <= blockDist ? entityHit : blockHit;
        }
        return hasEntity ? entityHit : (hasBlock ? blockHit : null);
    }

    /**
     * 1.12.2 Rigidbody.blockFil = BlockSelectors.filNormal: only full solid cube blocks
     * stop the hook, so thin/decorative blocks are skipped along the segment.
     */
    @Nullable
    private BlockHitResult traceNormalBlock(Vec3 from, Vec3 to, @Nullable Player ownerPlayer, Vec3 motion) {
        Vec3 start = from;
        Vec3 step = motion.lengthSqr() > 1e-8 ? motion.normalize().scale(0.02) : Vec3.ZERO;
        for (int i = 0; i < 8; i++) {
            BlockHitResult hit = level().clip(new ClipContext(
                    start, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, ownerPlayer));
            if (hit == null || hit.getType() != HitResult.Type.BLOCK) return null;
            if (isNormalBlock(hit.getBlockPos())) return hit;
            start = hit.getLocation().add(step);
            if (start.distanceToSqr(to) < 1e-6) break;
        }
        return null;
    }

    private boolean isNormalBlock(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (state.isAir() || !state.isSolid()) return false;
        return state.getCollisionShape(level(), pos).bounds().equals(new AABB(0, 0, 0, 1, 1, 1));
    }

    private void onCollide(HitResult result) {
        if (result.getType() == HitResult.Type.ENTITY) {
            Entity hit = ((EntityHitResult) result).getEntity();
            if (!(hit instanceof MagHookProjectileEntity)) {
                Player attacker = owner == null ? null : level().getPlayerByUUID(owner);
                hit.hurt(attacker != null ? hit.damageSources().playerAttack(attacker)
                        : hit.damageSources().magic(), ENTITY_DAMAGE);
            }
            dropAsItem();
            return;
        }
        if (result.getType() == HitResult.Type.BLOCK) {
            BlockHitResult block = (BlockHitResult) result;
            BlockPos pos = block.getBlockPos();
            entityData.set(IS_HIT, true);
            entityData.set(HIT_SIDE, (byte) block.getDirection().get3DDataValue());
            entityData.set(HOOK_X, pos.getX());
            entityData.set(HOOK_Y, pos.getY());
            entityData.set(HOOK_Z, pos.getZ());
            setStill();
        }
    }

    /** 1.12.2 EntityMagHook.realSetStill: stop motion, play land sound, snap to face. */
    private void setStill() {
        setDeltaMovement(Vec3.ZERO);
        this.noPhysics = true;
        level().playSound(null, getX(), getY(), getZ(), AcademySounds.ENTITY_SILBARN_LIGHT.value(),
                SoundSource.BLOCKS, 0.8f, 1.0f);
        preRender();
    }

    /** Aligns the open hook onto the anchored block face (old preRender()). */
    public void preRender() {
        if (!isHit()) return;
        Direction side = Direction.from3DDataValue(getHitSide());
        if (side == null) side = Direction.DOWN;
        switch (side) {
            case DOWN -> this.setXRot(-90);
            case UP -> this.setXRot(90);
            case NORTH -> { this.setYRot(0); this.setXRot(0); }
            case SOUTH -> { this.setYRot(180); this.setXRot(0); }
            case WEST -> { this.setYRot(-90); this.setXRot(0); }
            case EAST -> { this.setYRot(90); this.setXRot(0); }
        }
        Vec3 offset = new Vec3(side.getStepX(), side.getStepY(), side.getStepZ());
        BlockPos anchor = getHookPos();
        setPos(anchor.getX() + 0.5 + offset.x * 0.51,
                anchor.getY() + 0.5 + offset.y * 0.51,
                anchor.getZ() + 0.5 + offset.z * 0.51);
    }

    private void dropAsItem() {
        spawnAtLocation(AcademyItems.MAG_HOOK.get());
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isHit() && !level().isClientSide() && source.getEntity() instanceof Player) {
            dropAsItem();
        }
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return isHit();
    }

    @Override
    public boolean isPickable() {
        return isHit();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        boolean hit = tag.getBoolean("isHit");
        entityData.set(IS_HIT, hit);
        entityData.set(HIT_SIDE, (byte) tag.getInt("hitSide"));
        entityData.set(HOOK_X, tag.getInt("hookX"));
        entityData.set(HOOK_Y, tag.getInt("hookY"));
        entityData.set(HOOK_Z, tag.getInt("hookZ"));
        wasHit = hit;
        if (hit) {
            setDeltaMovement(Vec3.ZERO);
            preRender();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("isHit", isHit());
        tag.putInt("hitSide", getHitSide());
        BlockPos pos = getHookPos();
        tag.putInt("hookX", pos.getX());
        tag.putInt("hookY", pos.getY());
        tag.putInt("hookZ", pos.getZ());
    }
}
