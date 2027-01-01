package com.mohistmc.academy.entity;

import cn.lambdalib2.util.ViewOptimize;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mohistmc.academy.client.renderer.RailgunBeamRenderer;
import com.mohistmc.academy.client.render.RayAppearance;
import com.mohistmc.academy.client.render.RayCompositeRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RailgunBeamEntity extends Entity implements ACEffect, ViewOptimize.IAssociatePlayer {

    private static final int MAX_LIFE = 50;

    /** Client-side arc render data. Cached by RailgunBeamRenderer. */
    public Object arcData;

    private static final EntityDataAccessor<Float> START_X =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Y =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BEAM_LENGTH =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(RailgunBeamEntity.class, EntityDataSerializers.INT);

    public RailgunBeamEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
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

    public void followOwner(Player owner) {
        this.entityData.set(DATA_OWNER, owner.getId());
    }

    @Override
    public Player getPlayer() {
        int id = this.entityData.get(DATA_OWNER);
        if (id <= 0 || level() == null) return null;
        return level().getEntity(id) instanceof Player p ? p : null;
    }

    @Override
    public HumanoidArm getArm() {
        return HumanoidArm.RIGHT;
    }

    public Vec3 getStartPos() {
        return new Vec3(
                this.entityData.get(START_X),
                this.entityData.get(START_Y),
                this.entityData.get(START_Z)
        );
    }

    public Vec3 getBeamDirection() {
        return new Vec3(
                this.entityData.get(DIR_X),
                this.entityData.get(DIR_Y),
                this.entityData.get(DIR_Z)
        );
    }

    public double getBeamLength() {
        return this.entityData.get(BEAM_LENGTH);
    }

    public float getLifeProgress() {
        return Math.min((float) this.tickCount / MAX_LIFE, 1.0f);
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && tickCount >= MAX_LIFE);
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(RailgunBeamEntity.class,
                    (ent, ctx) -> RailgunBeamRenderer.draw((RailgunBeamEntity) ent, ctx),
                    DrawerRegistration::drawRay);
        }
        public static void init() {}

        private static void drawRay(Entity ent, EffectDrawCtx ctx) {
            RayAppearance appearance = RayAppearance.of("railgun", 1.1f, 1.0f,
                            0.09f, 241, 240, 222, 200,
                            0.13f, 236, 170, 93, 60)
                    .withFixes(-0.3, 0.3, 0.98, 1.1f);
            RailgunBeamEntity entity = (RailgunBeamEntity) ent;
            double timeSec = (entity.tickCount + ctx.pt()) * 0.05;
            float lifeSec = MAX_LIFE * 0.05f;
            float alpha = timeSec > lifeSec - 1.0 ? Math.max(0f, (float) (1 - (timeSec + 1.0 - lifeSec) / 1.0)) : 1f;
            float widthFactor = timeSec > lifeSec - 0.8 ? Math.max(0f, (float) (1 - (timeSec + 0.8 - lifeSec) / 0.8)) : 1f;
            float length = timeSec < 0.15f ? (float) (timeSec / 0.15) * (float) entity.getBeamLength()
                    : (float) entity.getBeamLength();
            if (alpha <= 0.01f || widthFactor <= 0.01f || length <= 0.01f) return;

            RayAppearance appearanceNow = appearance.withTime(alpha, widthFactor);
            Player owner = entity.getPlayer();
            if (owner != null && ViewOptimize.isFirstPerson(entity)) {
                Vec3 vo = ViewOptimize.worldFixVector(entity, entity.getYRot());
                appearanceNow = appearanceNow.withViewOffset(true, vo, new Vec3(0, 1, -0.5));
            }

            ctx.pose().pushPose();
            ctx.pose().translate(-entity.getX(), -entity.getY(), -entity.getZ());
            RayCompositeRenderer.draw(ctx.pose(), ctx.buffers(),
                    entity.getStartPos(), entity.getBeamDirection().normalize(), length,
                    appearanceNow);
            ctx.pose().popPose();
        }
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
        builder.define(DATA_OWNER, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount >= MAX_LIFE) {
            this.discard();
        }
    }
}
