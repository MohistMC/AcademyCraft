package com.mohistmc.academy.world.entity;

import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.utils.Rigidbody;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 MagManipEntityBlock + EntityBlock + LambdaLib2 Rigidbody(accurateCollision=true)。
 *
 * <p>每 tick 先用上一 tick 的 motion 执行 8 角点碰撞盒射线（实体 AABB 外扩 0.3、
 * 逐格 DDA + 体素形状裁剪）；命中非拥有者实体时按 1.12.2 CollideHandler 造成伤害且
 * 不销毁；命中方块时 1:1 复刻 EntityBlock 落位（原位→命中面方向→8 个对角格→沿命中面
 * 走 10 步）并销毁。随后按 ActMoveTo / ActNothing 计算新 motion 并直接叠加位置，
 * 保持旧版 EntityAdvanced.onUpdate → EntityBlock.onUpdate → MagManipEntityBlock.onUpdate 顺序。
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
    private double motionX, motionY, motionZ;
    private int syncCounter = 0;
    private static final int MAXTICK = 5;

    private final float yawSpeed = 1.0f + (float) (Math.random() * 2.0);
    private final float pitchSpeed = 1.0f + (float) (Math.random() * 2.0);

    /** 1.12.2 EntityBlock ctor: new Rigidbody(); rb.accurateCollision = true; */
    private final Rigidbody rigidbody = new Rigidbody() {
        {
            accurateCollision = true;
        }

        @Override
        protected void onCollide(HitResult result) {
            handleCollision(result);
        }
    };

    private ElectroArcEntity surround;
    private float yaw, pitch;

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
        this.motionX = velocity.x;
        this.motionY = velocity.y;
        this.motionZ = velocity.z;
        // 1.12.2 VecUtils.setMotion 直接写入 motionX/Y/Z（Rigidbody 下一 tick 立即读取）
        setDeltaMovement(velocity);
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

    /** 1.12.2 Rigidbody CollideEvent 派发：EntityBlock 处理方块落位，MagManipEntityBlock 处理实体伤害。 */
    private void handleCollision(HitResult result) {
        if (level().isClientSide() || result == null || result.getType() == HitResult.Type.MISS) {
            return;
        }
        if (result instanceof EntityHitResult entityHit) {
            Entity target = entityHit.getEntity();
            if (owner != null && owner.equals(target.getUUID())) {
                return;
            }
            Player player = getOwner();
            if (player != null) {
                ElectromasterHelper.attack(player, target, damage);
            }
        } else if (result instanceof BlockHitResult blockHit && placeWhenCollide) {
            placeBlockNear(blockHit);
            discardWithSurround();
        }
    }

    /** 1.12.2 EntityBlock.onFirstUpdate CollideHandler 落位优先级 1:1。 */
    private void placeBlockNear(BlockHitResult hit) {
        BlockState carried = getCarriedState();
        if (carried.isAir()) return;
        BlockPos origin = hit.getBlockPos();
        Direction side = hit.getDirection();
        Player player = getOwner();

        boolean isPlace = false;
        BlockPos placePos = null;
        if (canReplace(origin)) {
            isPlace = true;
            placePos = origin;
        } else if (canReplace(origin.relative(side))) {
            isPlace = true;
            placePos = origin.relative(side);
        } else {
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x != 0 && y != 0 && z != 0 && !isPlace) {
                            BlockPos cand = origin.offset(x, y, z);
                            if (canReplace(cand)) {
                                isPlace = true;
                                placePos = cand;
                            }
                        }
                    }
                }
            }
        }

        if (isPlace) {
            if (player == null || level().mayInteract(player, placePos)) {
                level().setBlockAndUpdate(placePos, carried);
            }
        } else {
            int tx = origin.getX(), ty = origin.getY(), tz = origin.getZ();
            int iter = 10;
            while (iter-- > 0) {
                BlockPos cand = new BlockPos(tx, ty, tz);
                if (!canReplace(cand)) {
                    tx += side.getStepX();
                    ty += side.getStepY();
                    tz += side.getStepZ();
                } else {
                    if (player == null || level().mayInteract(player, cand)) {
                        level().setBlockAndUpdate(cand, carried);
                    }
                    break;
                }
            }
        }
    }

    private boolean canReplace(BlockPos pos) {
        return level().isInWorldBounds(pos) && level().getBlockState(pos).canBeReplaced();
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

        // 1.12.2 MagManipEntityBlock.onFirstUpdate: rb.entitySel = entity -> entity != player2
        rigidbody.entitySel = e -> owner == null || !owner.equals(e.getUUID());
        // 1.12.2 EntityAdvanced.onUpdate -> EntityX.update -> Rigidbody.onUpdate
        rigidbody.onUpdate(this, level());
        setDeltaMovement(motionX, motionY, motionZ);

        if (++syncCounter > MAXTICK) {
            syncCounter = 0;
        }

        yaw += yawSpeed;
        pitch += pitchSpeed;
        // 1.12.2 MagManipEntityBlock.onUpdate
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
                    motionX = mo.x;
                    motionY = mo.y;
                    motionZ = mo.z;
                }
            }
            case ACT_NOTHING -> motionY -= 0.04;
            default -> {
            }
        }

        // Old MagManipEntityBlock.onUpdate ends with pos += motion (using the newly computed motion)
        setPos(getX() + motionX, getY() + motionY, getZ() + motionZ);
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
