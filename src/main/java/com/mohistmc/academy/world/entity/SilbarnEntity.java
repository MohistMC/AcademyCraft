package com.mohistmc.academy.world.entity;

import cn.lambdalib2.util.GameTimer;
import com.mohistmc.academy.client.effect.SpriteEffectEntity;
import com.mohistmc.academy.client.renderer.ObjMesh;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.Map;
import java.util.WeakHashMap;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 1.12.2 EntitySilbarn 1:1 —— 投掷弹体（RayBarrage 标记 / Silbarn 物品）。
 * 旧 Rigidbody linearDrag=0.8（每 tick 衰减）、50 tick 后重力 0.12；
 * 碰撞方块/实体 → hit=true，音效（撞 Silbarn=heavy 否则 light），18-27 碎片，10 tick 后消失。
 */
public class SilbarnEntity extends Entity {

    private static final EntityDataAccessor<Byte> HIT_SYNC =
            SynchedEntityData.defineId(SilbarnEntity.class, EntityDataSerializers.BYTE);

    private static final float LINEAR_DRAG = 0.8f;
    private static final float GRAVITY = 0.12f;
    private static final int GRAVITY_DELAY = 50;
    private static final int DIE_DELAY = 10;

    private boolean hit;
    private int dieCountdown = -1;

    public SilbarnEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** 便捷构造：从施法者眼高以 look 方向投出。 */
    public static SilbarnEntity throwFrom(ServerLevel level, ServerPlayer player) {
        SilbarnEntity entity = new SilbarnEntity(AcademyEntities.SILBARN.get(), level);
        entity.setPos(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
        Vec3 look = player.getLookAngle();
        entity.setDeltaMovement(look.x, look.y, look.z);
        entity.setYRot(player.yHeadRot);
        return entity;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (hit) {
                entityData.set(HIT_SYNC, (byte) 1);
                if (dieCountdown > 0 && --dieCountdown == 0) {
                    discard();
                }
                return;
            }

            // 碰撞检测：旧 CollideEvent（实体 + 方块）
            Vec3 motion = getDeltaMovement();
            HitResult result = ProjectileUtil.getHitResultOnMoveVector(this,
                    e -> e != this && e.isAlive() && e.canBeHitByProjectile());
            if (result.getType() != HitResult.Type.MISS || level.getBlockState(blockPosition()).isSolid()) {
                onHit(level, result);
                return;
            }

            // 旧 Rigidbody：linearDrag 衰减 + 延迟重力
            setDeltaMovement(motion.scale(1 - LINEAR_DRAG).add(0, tickCount >= GRAVITY_DELAY ? -GRAVITY : 0, 0));
            Vec3 newPos = position().add(getDeltaMovement());
            setPos(newPos.x, newPos.y, newPos.z);
        }
    }

    private void onHit(ServerLevel level, HitResult result) {
        boolean heavy = result instanceof EntityHitResult entityHit
                && entityHit.getEntity() instanceof SilbarnEntity;
        triggerHit(heavy);
    }

    /** 碎裂（旧 CollideEvent 处理 + RayBarrage post CollideEvent：entityHit=self → heavy 音效）。 */
    public void triggerHit() {
        triggerHit(true);
    }

    private void triggerHit(boolean heavy) {        if (hit || !(level() instanceof ServerLevel level)) return;
        hit = true;
        entityData.set(HIT_SYNC, (byte) 1);
        dieCountdown = DIE_DELAY;

        // 旧：撞 Silbarn = heavy，否则 light
        level.playSound(null, getX(), getY(), getZ(),
                heavy ? AcademySounds.ENTITY_SILBARN_HEAVY.value() : AcademySounds.ENTITY_SILBARN_LIGHT.value(),
                SoundSource.AMBIENT, 0.5f, 1.0f);

        // 旧 spawnEffects：18-27 个碎片（速度 0.08~0.18，vy+0.2，带自转）
        int n = 18 + level.random.nextInt(10);
        for (int i = 0; i < n; i++) {
            double vel = 0.08 + level.random.nextDouble() * 0.1;
            double vsq = vel * vel;
            double vx = level.random.nextDouble() * vel;
            double vy = level.random.nextDouble() * Math.sqrt(Math.max(0, vsq - vx * vx));
            double vz = Math.sqrt(Math.max(0, vsq - vx * vx - vy * vy));
            vx *= level.random.nextBoolean() ? 1 : -1;
            vy *= level.random.nextBoolean() ? 1 : -1;
            vz *= level.random.nextBoolean() ? 1 : -1;
            vy += 0.2;
            SpriteEffectEntity frag = new SpriteEffectEntity(AcademyEntities.SPRITE_EFFECT.get(), level);
            frag.setPos(getX(), getY(), getZ());
            frag.setTexture("silbarn_frag.png").setSize(0.1f).setColor(255, 255, 255, 255)
                    .setLife(30).setMotion(vx, vy, vz).setGravity(0.03f);
            level.addFreshEntity(frag);
        }
        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 3, 0.1, 0.1, 0.1, 0.01);
    }

    public boolean isHit() {
        return hit || entityData.get(HIT_SYNC) != 0;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isRemoved() && !hit;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HIT_SYNC, (byte) 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    // ==================== Renderer ====================

    /** 1.12.2 RenderSibarn 1:1：ObjLegacyRender("silbarn") + 0.03 deg/ms 随机轴自转。 */
    public static class Renderer extends EntityRenderer<SilbarnEntity> {

        private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(
                "academy", "textures/effects/silbarn_model.png");
        private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
                "academy", "models/silbarn.obj");

        private final ObjMesh model;
        private final Map<SilbarnEntity, Spin> spins = new WeakHashMap<>();

        private record Spin(double createTime, Vector3f axis) {}

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
            this.model = ObjMesh.load(MODEL);
        }

        @Override
        public void render(SilbarnEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            if (!entity.isHit() && !model.isEmpty()) {
                Spin spin = spins.computeIfAbsent(entity, e -> {
                    Vector3f axis = new Vector3f(e.level().random.nextInt(),
                            e.level().random.nextInt(), e.level().random.nextInt());
                    if (axis.lengthSquared() < 1e-6f) axis.set(0, 1, 0);
                    return new Spin(GameTimer.getTime(), axis.normalize());
                });
                double degrees = 0.03 * (long) ((GameTimer.getTime() - spin.createTime()) * 1000.0);
                poseStack.pushPose();
                poseStack.scale(0.05f, 0.05f, 0.05f);
                poseStack.mulPose(new Quaternionf().fromAxisAngleRad(
                        spin.axis(), (float) Math.toRadians(degrees)));
                poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
                poseStack.mulPose(Axis.XP.rotationDegrees(90f));
                VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(TEX));
                model.render(vc, poseStack.last(), packedLight, OverlayTexture.NO_OVERLAY);
                poseStack.popPose();
            }
            super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(SilbarnEntity entity) {
            return TEX;
        }
    }
}
