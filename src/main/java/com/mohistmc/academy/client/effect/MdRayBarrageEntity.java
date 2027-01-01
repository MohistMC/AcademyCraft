package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mohistmc.academy.client.render.RayAppearance;
import com.mohistmc.academy.client.render.RayCompositeRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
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

/**
 * 1.12.2 EntityMdRayBarrage 1:1 —— 从命中点向四周散射 25-30 条射线。
 * yaw 偏移 ±(50~60)°、pitch 偏移 ±(25~30)°，长度 15，life 50。
 */
public class MdRayBarrageEntity extends Entity implements ACEffect {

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

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && tickCount >= LIFE);
    }

    /** 旧 SubRay：构造时随机 yaw/pitch 偏移（用 seed 确定性复现）。 */
    private record SubRay(float yawOffset, float pitchOffset) {}

    private static SubRay[] buildSubRays(long seed) {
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

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            RayAppearance appearance = RayAppearance.of("mdray_small", 0.3f, 0.5f,
                    0.03f, 216, 248, 216, 230, 0.045f, 106, 242, 106, 50);
            EffectDrawers.register(MdRayBarrageEntity.class, (ent, ctx) -> {
                MdRayBarrageEntity entity = (MdRayBarrageEntity) ent;
                double timeSec = (entity.tickCount + ctx.pt()) * 0.05;
                float lifeS = LIFE * 0.05f;
                float alpha = 1f;
                if (timeSec > lifeS - 0.3f) {
                    alpha = Math.max(0, 1 - (float) ((timeSec + 0.3 - lifeS) / 0.3));
                }
                float length = timeSec < 0.1f ? (float) (timeSec / 0.1) * LENGTH : LENGTH;
                if (alpha <= 0.01f) return;
    
                Vec3 origin = entity.getOrigin();
                ctx.pose().pushPose();
                ctx.pose().translate(-entity.getX(), -entity.getY(), -entity.getZ());
                RayAppearance app = appearance.withTime(alpha, 1f);
                for (SubRay sr : buildSubRays(entity.getSeed())) {
                    float yawRad = (float) Math.toRadians(entity.getBaseYaw() + sr.yawOffset());
                    float pitchRad = (float) Math.toRadians(entity.getBasePitch() + sr.pitchOffset());
                    float cosPitch = Mth.cos(pitchRad);
                    Vec3 dir = new Vec3(
                            -Mth.sin(yawRad) * cosPitch,
                            -Mth.sin(pitchRad),
                            Mth.cos(yawRad) * cosPitch);
                    RayCompositeRenderer.draw(ctx.pose(), ctx.buffers(), origin, dir, length, app);
                }
                ctx.pose().popPose();
            });
        }
        public static void init() {}
    }

    // ==================== Renderer ====================

    public static class Renderer extends EntityRenderer<MdRayBarrageEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(MdRayBarrageEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            // 统一由 EffectRenderStage 在透明通道绘制
        }

        @Override
        public ResourceLocation getTextureLocation(MdRayBarrageEntity entity) {
            return MdRayEntity.Style.SMALL.texture();
        }
    }
}
