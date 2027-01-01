package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mohistmc.academy.client.render.RayAppearance;
import com.mohistmc.academy.client.render.RayCompositeRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 熔毁光束实体 — 客户端渲染的绿色高能射线。
 */
public class MeltdownBeamEntity extends Entity implements ACEffect {

    private static final int MAX_LIFE = 20;

    private static final EntityDataAccessor<Float> START_X =
            SynchedEntityData.defineId(MeltdownBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Y =
            SynchedEntityData.defineId(MeltdownBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z =
            SynchedEntityData.defineId(MeltdownBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(MeltdownBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(MeltdownBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(MeltdownBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BEAM_LENGTH =
            SynchedEntityData.defineId(MeltdownBeamEntity.class, EntityDataSerializers.FLOAT);

    public MeltdownBeamEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void setBeam(Vec3 startPos, Vec3 direction, double length) {
        this.entityData.set(START_X, (float) startPos.x);
        this.entityData.set(START_Y, (float) startPos.y);
        this.entityData.set(START_Z, (float) startPos.z);
        this.entityData.set(DIR_X, (float) direction.x);
        this.entityData.set(DIR_Y, (float) direction.y);
        this.entityData.set(DIR_Z, (float) direction.z);
        this.entityData.set(BEAM_LENGTH, (float) length);
    }

    public Vec3 getStartPos() {
        return new Vec3(entityData.get(START_X), entityData.get(START_Y), entityData.get(START_Z));
    }

    public Vec3 getBeamDirection() {
        return new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z));
    }

    public double getBeamLength() {
        return entityData.get(BEAM_LENGTH);
    }

    public float getLifeProgress() {
        return Math.min((float) tickCount / MAX_LIFE, 1.0f);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(START_X, 0f);
        builder.define(START_Y, 0f);
        builder.define(START_Z, 0f);
        builder.define(DIR_X, 0f);
        builder.define(DIR_Y, 0f);
        builder.define(DIR_Z, 0f);
        builder.define(BEAM_LENGTH, 0f);
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && tickCount >= MAX_LIFE);
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            RayAppearance appearance = RayAppearance.of("mdray", 1.5f, 0.6f,
                    0.12f, 77, 255, 102, 217, 0.35f, 128, 255, 166, 128);
            EffectDrawers.register(MeltdownBeamEntity.class, (ent, ctx) -> {
                MeltdownBeamEntity entity = (MeltdownBeamEntity) ent;
                float progress = entity.getLifeProgress();
                float alpha = progress < 0.3f ? progress / 0.3f
                        : progress > 0.7f ? (1f - progress) / 0.3f : 1f;
                if (alpha <= 0.01f || entity.getBeamLength() <= 0) return;
                ctx.pose().pushPose();
                ctx.pose().translate(-entity.getX(), -entity.getY(), -entity.getZ());
                RayCompositeRenderer.draw(ctx.pose(), ctx.buffers(),
                        entity.getStartPos(), entity.getBeamDirection().normalize(),
                        entity.getBeamLength(), appearance.withTime(alpha, alpha));
                ctx.pose().popPose();
            });
        }
        public static void init() {}
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= MAX_LIFE) discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }
}
