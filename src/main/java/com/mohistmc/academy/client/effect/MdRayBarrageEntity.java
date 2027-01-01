package com.mohistmc.academy.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 1.12.2 EntityMdRayBarrage 1:1 —— 从命中点向四周散射 25-30 条射线。
 * yaw 偏移 ±(50~60)°、pitch 偏移 ±(25~30)°，长度 15，life 50。
 */
public class MdRayBarrageEntity extends Entity {

    private static final EntityDataAccessor<Float> ORIGIN_X =
            SynchedEntityData.defineId(MdRayBarrageEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ORIGIN_Y =
            SynchedEntityData.defineId(MdRayBarrageEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ORIGIN_Z =
            SynchedEntityData.defineId(MdRayBarrageEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(MdRayBarrageEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH =
            SynchedEntityData.defineId(MdRayBarrageEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> DATA_SEED =
            SynchedEntityData.defineId(MdRayBarrageEntity.class, EntityDataSerializers.LONG);

    private static final int LIFE = 50;
    private static final float LENGTH = 15.0f;

    public MdRayBarrageEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public MdRayBarrageEntity setup(Vec3 origin, float yaw, float pitch, long seed) {
        entityData.set(ORIGIN_X, (float) origin.x);
        entityData.set(ORIGIN_Y, (float) origin.y);
        entityData.set(ORIGIN_Z, (float) origin.z);
        entityData.set(DATA_YAW, yaw);
        entityData.set(DATA_PITCH, pitch);
        entityData.set(DATA_SEED, seed);
        return this;
    }

    public Vec3 getOrigin() {
        return new Vec3(entityData.get(ORIGIN_X), entityData.get(ORIGIN_Y), entityData.get(ORIGIN_Z));
    }

    public float getBaseYaw() {
        return entityData.get(DATA_YAW);
    }

    public float getBasePitch() {
        return entityData.get(DATA_PITCH);
    }

    public long getSeed() {
        return entityData.get(DATA_SEED);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= LIFE) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ORIGIN_X, 0f);
        builder.define(ORIGIN_Y, 0f);
        builder.define(ORIGIN_Z, 0f);
        builder.define(DATA_YAW, 0f);
        builder.define(DATA_PITCH, 0f);
        builder.define(DATA_SEED, 0L);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    // ==================== Renderer ====================

    public static class Renderer extends EntityRenderer<MdRayBarrageEntity> {

        /** 旧 SubRay：构造时随机 yaw/pitch 偏移（用 seed 确定性复现）。 */
        private record SubRay(float yawOffset, float pitchOffset) {}

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        private SubRay[] buildSubRays(long seed) {
            RandomSource rand = RandomSource.create(seed);
            int max = Mth.randomBetweenInclusive(rand, 25, 30);
            float rangeYaw = 50f + rand.nextFloat() * 10f;
            SubRay[] rays = new SubRay[max];
            for (int i = 0; i < max; i++) {
                rays[i] = new SubRay(
                        (rand.nextFloat() * 2 - 1) * rangeYaw,
                        (rand.nextFloat() * 2 - 1) * rangeYaw / 2);
            }
            return rays;
        }

        @Override
        public void render(MdRayBarrageEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            double timeSec = (entity.tickCount + partialTick) * 0.05;
            float lifeS = LIFE * 0.05f;
            // 旧默认 blendIn 100ms / blendOut 300ms
            float alpha = 1f;
            if (timeSec > lifeS - 0.3f) alpha = Math.max(0, 1 - (float) ((timeSec + 0.3 - lifeS) / 0.3));
            float length = timeSec < 0.1f ? (float) (timeSec / 0.1) * LENGTH : LENGTH;
            if (alpha <= 0.01f) return;

            Vec3 origin = entity.getOrigin();
            poseStack.pushPose();
            poseStack.translate(origin.x - entity.getX(), origin.y - entity.getY(), origin.z - entity.getZ());
            Matrix4f matrix = poseStack.last().pose();

            Vec3 cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            RenderType textured = RenderType.entityTranslucentEmissive(MdRayEntity.Style.SMALL.texture());
            RenderType plain = RenderType.entityTranslucentEmissive(MdRayEntity.WHITE);

            for (SubRay sr : buildSubRays(entity.getSeed())) {
                float yawRad = (float) Math.toRadians(entity.getBaseYaw() + sr.yawOffset());
                float pitchRad = (float) Math.toRadians(entity.getBasePitch() + sr.pitchOffset());
                float cosPitch = Mth.cos(pitchRad);
                Vec3 dir = new Vec3(
                        -Mth.sin(yawRad) * cosPitch,
                        -Mth.sin(pitchRad),
                        Mth.cos(yawRad) * cosPitch);
                Vec3 toCamera = cameraPos.subtract(origin).normalize();
                Vec3 right = dir.cross(toCamera).normalize();
                if (right.lengthSqr() < 1e-6) right = dir.cross(new Vec3(0, 1, 0)).normalize();

                // 旧 SmallMdRayRender 参数
                drawBand(matrix, buffer.getBuffer(textured), dir, length, right,
                        0.3f, 1f, 1f, 1f, 0.5f * alpha, true);
                drawBand(matrix, buffer.getBuffer(plain), dir, length, right,
                        0.03f, 216 / 255f, 248 / 255f, 216 / 255f, 230 / 255f * alpha, false);
                drawBand(matrix, buffer.getBuffer(plain), dir, length, right,
                        0.045f, 106 / 255f, 242 / 255f, 106 / 255f, 50 / 255f * alpha, false);
            }

            poseStack.popPose();
            super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
        }

        private void drawBand(Matrix4f matrix, VertexConsumer vc, Vec3 dir, float length, Vec3 right,
                              float width, float r, float g, float b, float a, boolean textured) {
            int segments = Math.max(2, (int) (length / 0.5));
            float bx = (float) (right.x * width), by = (float) (right.y * width), bz = (float) (right.z * width);
            for (int i = 0; i < segments; i++) {
                float t0 = (float) i / segments, t1 = (float) (i + 1) / segments;
                float s0 = (float) (dir.x * length * t0), s1 = (float) (dir.y * length * t0), s2 = (float) (dir.z * length * t0);
                float e0 = (float) (dir.x * length * t1), e1 = (float) (dir.y * length * t1), e2 = (float) (dir.z * length * t1);
                vc.addVertex(matrix, s0 + bx, s1 + by, s2 + bz).setColor(r, g, b, a)
                        .setUv(t0, textured ? 0 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, s0 - bx, s1 - by, s2 - bz).setColor(r, g, b, a)
                        .setUv(t0, textured ? 1 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, e0 - bx, e1 - by, e2 - bz).setColor(r, g, b, a)
                        .setUv(t1, textured ? 1 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, e0 + bx, e1 + by, e2 + bz).setColor(r, g, b, a)
                        .setUv(t1, textured ? 0 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
            }
        }

        @Override
        public ResourceLocation getTextureLocation(MdRayBarrageEntity entity) {
            return MdRayEntity.Style.SMALL.texture();
        }
    }
}
