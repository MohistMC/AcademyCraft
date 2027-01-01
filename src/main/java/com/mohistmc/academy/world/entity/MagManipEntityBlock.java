package com.mohistmc.academy.world.entity;

import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.world.AcademyEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 MagManipEntityBlock：被磁力操控的方块实体。
 * ActMoveTo：朝目标点以 0.2 * min(distSq/4,1) 速度移动（旧版用 distSq 与 4 比较）；
 * ActNothing：每 tick motionY -= 0.04；
 * 碰撞实体造成伤害并销毁（旧版 CollideEvent 攻击），落地时把携带的方块放回世界并销毁。
 */
public class MagManipEntityBlock extends Entity {

    public static final int ACT_NOTHING = 0;
    public static final int ACT_MOVE_TO = 1;

    private static final EntityDataAccessor<BlockState> DATA_BLOCK_STATE =
            SynchedEntityData.defineId(MagManipEntityBlock.class, EntityDataSerializers.BLOCK_STATE);

    private UUID owner;
    private float damage = 10.0f;
    private boolean placeWhenCollide = true;

    private int actionType = ACT_NOTHING;
    private float tx, ty, tz;
    private float motionX, motionY, motionZ;
    private int syncCounter = 0;

    private final float yawSpeed = 1.0f + (float) (Math.random() * 2.0);
    private final float pitchSpeed = 1.0f + (float) (Math.random() * 2.0);

    private ElectroArcEntity surround;

    public MagManipEntityBlock(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(UUID owner, BlockState state, float damage) {
        this.owner = owner;
        this.entityData.set(DATA_BLOCK_STATE, state);
        this.damage = damage;
    }

    public BlockState getCarriedState() {
        return this.entityData.get(DATA_BLOCK_STATE);
    }

    public void setMoveTo(double x, double y, double z) {
        this.actionType = ACT_MOVE_TO;
        this.tx = (float) x;
        this.ty = (float) y;
        this.tz = (float) z;
    }

    public void stopMoveTo() {
        this.actionType = ACT_NOTHING;
    }

    public void setPlaceOnCollide(boolean value) {
        this.placeWhenCollide = value;
    }

    /** Old s_perform: entity.actionType = ActNothing; placeWhenCollide = true; setMotion(velocity). */
    public void launch(Vec3 velocity) {
        this.actionType = ACT_NOTHING;
        this.placeWhenCollide = true;
        this.motionX = (float) velocity.x;
        this.motionY = (float) velocity.y;
        this.motionZ = (float) velocity.z;
    }

    public float getYawSpeed() {
        return yawSpeed;
    }

    public float getPitchSpeed() {
        return pitchSpeed;
    }

    public Player getOwner() {
        if (owner == null) return null;
        return level().getPlayerByUUID(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BLOCK_STATE, Blocks.AIR.defaultBlockState());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }

        if (surround == null && level() instanceof ServerLevel serverLevel) {
            ElectroArcEntity arc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), serverLevel);
            arc.setPos(getX(), getY(), getZ());
            arc.followEntity(this);
            arc.setSurroundType(ArcPatterns.SurroundType.THIN).setSurround(0.78, 2.34).setLife(233333);
            serverLevel.addFreshEntity(arc);
            surround = arc;
        }
        if (surround != null && surround.isAlive()) {
            surround.setPos(getX(), getY(), getZ());
        }

        // Old MagManipEntityBlock.onUpdate
        switch (actionType) {
            case ACT_MOVE_TO -> {
                double distSq = distanceToSqr(tx, ty, tz);
                double dx = tx - getX();
                double dy = ty - getY();
                double dz = tz - getZ();
                if (dx == 0 && dy == 0 && dz == 0) {
                    motionX = motionY = motionZ = 0;
                } else {
                    Vec3 delta = new Vec3(dx, dy, dz).normalize();
                    double factor = distSq < 4.0 ? distSq / 4.0 : 1.0;
                    Vec3 mo = delta.scale(0.2).scale(factor);
                    motionX = (float) mo.x;
                    motionY = (float) mo.y;
                    motionZ = (float) mo.z;
                }
            }
            case ACT_NOTHING -> motionY -= 0.04f;
            default -> {
            }
        }

        double nx = getX() + motionX;
        double ny = getY() + motionY;
        double nz = getZ() + motionZ;

        // Entity collision damage (Rigidbody collide handler)
        AABB box = new AABB(nx - 0.5, ny - 0.5, nz - 0.5, nx + 0.5, ny + 0.5, nz + 0.5);
        for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (owner != null && owner.equals(living.getUUID())) continue;
            Player p = getOwner();
            if (p != null) {
                living.hurt(p.damageSources().playerAttack(p), damage);
            } else {
                living.hurt(level().damageSources().magic(), damage);
            }
            discardWithSurround();
            return;
        }

        // Block collision (EntityBlock collide handler)
        BlockPos collidePos = BlockPos.containing(nx, ny, nz);
        BlockState collideState = level().getBlockState(collidePos);
        if (!collideState.isAir() && !collideState.canBeReplaced()
                && !collideState.getCollisionShape(level(), collidePos).isEmpty()) {
            if (placeWhenCollide) {
                placeBlockNear(collidePos);
            }
            discardWithSurround();
            return;
        }

        // EntityBlock.onUpdate increments motion fields via direct position add
        setPos(nx, ny, nz);
    }

    private void placeBlockNear(BlockPos origin) {
        BlockState carried = getCarriedState();
        if (carried.isAir()) return;
        BlockPos target = origin;
        if (!level().getBlockState(target).canBeReplaced()) {
            if (level().getBlockState(target.above()).canBeReplaced()) {
                target = target.above();
            } else {
                BlockPos found = null;
                for (Direction d : Direction.values()) {
                    BlockPos cand = origin.relative(d);
                    if (level().getBlockState(cand).canBeReplaced()) {
                        found = cand;
                        break;
                    }
                }
                if (found == null) {
                    outer:
                    for (int x = -1; x <= 1; x++) {
                        for (int y = -1; y <= 1; y++) {
                            for (int z = -1; z <= 1; z++) {
                                if (x == 0 || y == 0 || z == 0) {
                                    BlockPos cand = origin.offset(x, y, z);
                                    if (level().getBlockState(cand).canBeReplaced()) {
                                        found = cand;
                                        break outer;
                                    }
                                }
                            }
                        }
                    }
                }
                if (found == null) return;
                target = found;
            }
        }
        level().setBlockAndUpdate(target, carried);
    }

    public void discardWithSurround() {
        if (surround != null) {
            surround.discard();
            surround = null;
        }
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (surround != null) {
            surround.discard();
            surround = null;
        }
        super.remove(reason);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
        damage = tag.getFloat("damage");
        placeWhenCollide = tag.getBoolean("place_when_collide");
        if (tag.contains("block")) {
            entityData.set(DATA_BLOCK_STATE, NbtUtils.readBlockState(
                    level().holderLookup(Registries.BLOCK), tag.getCompound("block")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("owner", owner);
        tag.putFloat("damage", damage);
        tag.putBoolean("place_when_collide", placeWhenCollide);
        tag.put("block", NbtUtils.writeBlockState(getCarriedState()));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    public static class Renderer extends EntityRenderer<MagManipEntityBlock> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(MagManipEntityBlock entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            poseStack.pushPose();
            float spinY = (entity.tickCount + partialTick) * entity.getYawSpeed();
            float spinP = (entity.tickCount + partialTick) * entity.getPitchSpeed();
            poseStack.mulPose(Axis.YP.rotationDegrees(spinY));
            poseStack.mulPose(Axis.XP.rotationDegrees(spinP));
            poseStack.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    entity.getCarriedState(), poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(MagManipEntityBlock entity) {
            return ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png");
        }
    }
}
