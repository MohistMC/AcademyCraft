package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.ability.PassiveSkillHandler;
import com.mohistmc.academy.world.AcademyEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * 1.12.2 EntityMdBall 1:1 —— 跟随施法者的能量球。
 * 服务端 tick：跟随 spawner、life 倒计时；life-2 时执行命中回调（electron_bomb）。
 * 客户端渲染：glow + 核心 5 帧纹理，alpha/尺寸按旧 getAlpha/getSize 曲线。
 */
public class MdBallEntity extends Entity implements ACEffect {

    private static final EntityDataAccessor<Integer> SPAWNER_ID =
            SynchedEntityData.defineId(MdBallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SUB_X =
            SynchedEntityData.defineId(MdBallEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SUB_Y =
            SynchedEntityData.defineId(MdBallEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SUB_Z =
            SynchedEntityData.defineId(MdBallEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(MdBallEntity.class, EntityDataSerializers.INT);

    private static final int MAX_TEXTURES = 5;
    private static final float RANGE_FROM = 0.8f, RANGE_TO = 1.3f;

    private final Random rand = new Random();

    /** 命中伤害；0 表示无命中回调（scatter_bomb / electron_missile 的展示球）。 */
    private float hitDamage;
    private int lifeLeft;

    public MdBallEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /** 旧构造：计算跟随偏移（yaw ±81°、距离 0.8~1.3、高度 -1.2~0.2）。 */
    public MdBallEntity setup(ServerPlayer spawner, int life) {
        float theta = -spawner.getYRot() / 180f * Mth.PI
                + rand.nextFloat(-Mth.PI * 0.45f, Mth.PI * 0.45f);
        float range = rand.nextFloat(RANGE_FROM, RANGE_TO);
        entityData.set(SUB_X, Mth.sin(theta) * range);
        entityData.set(SUB_Z, Mth.cos(theta) * range);
        entityData.set(SUB_Y, rand.nextFloat(-1.2f, 0.2f));
        entityData.set(SPAWNER_ID, spawner.getId());
        entityData.set(DATA_LIFE, life);
        lifeLeft = life;
        updatePosition(spawner);
        return this;
    }

    public MdBallEntity setHitDamage(float damage) {
        this.hitDamage = damage;
        return this;
    }

    private void updatePosition(Entity spawner) {
        setPos(spawner.getX() + entityData.get(SUB_X),
                spawner.getY() + entityData.get(SUB_Y),
                spawner.getZ() + entityData.get(SUB_Z));
    }

    // ==================== Server tick ====================

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel) {
            if (!(level().getEntity(entityData.get(SPAWNER_ID)) instanceof ServerPlayer spawner)
                    || !spawner.isAlive()) {
                discard();
                return;
            }
            updatePosition(spawner);
            // 旧 executeAfter(callback, life - 2)
            if (hitDamage > 0 && lifeLeft == 2) {
                performHit(serverLevel, spawner);
            }
            // 旧 executeAfter(setDead, life)
            if (--lifeLeft <= 0) {
                discard();
            }
        }
    }

    /** 旧 ElectronBomb 回调：从球体+施法者眼高 trace 至注视点(15)，命中攻击。 */
    private void performHit(ServerLevel level, ServerPlayer spawner) {
        Vec3 from = new Vec3(getX(), getY() + spawner.getEyeHeight(), getZ());
        Vec3 dest = spawner.getEyePosition().add(spawner.getLookAngle().scale(15));

        // 旧 Raytrace.perform：方块步进 + 实体 bbox clip，排除施法者与 MdBall
        EntityHitResult entityHit = null;
        double entityDist = 16;
        for (Entity e : level.getEntities(spawner, spawner.getBoundingBox().inflate(16),
                e2 -> e2 != spawner && e2.isAlive() && e2.isPickable()
                        && e2.getType() != getType())) {
            var clip = e.getBoundingBox().inflate(0.1).clip(from, dest);
            if (clip.isPresent()) {
                double d = from.distanceTo(clip.get());
                if (d < entityDist) {
                    entityDist = d;
                    entityHit = new EntityHitResult(e, clip.get());
                }
            }
        }
        double blockDist = 16;
        for (Vec3 p = from; from.distanceTo(p) <= from.distanceTo(dest); p = p.add(
                dest.subtract(from).normalize().scale(0.1))) {
            BlockPos bp = BlockPos.containing(p);
            BlockState state = level.getBlockState(bp);
            if (!state.isAir() && !state.getCollisionShape(level, bp).isEmpty()) {
                blockDist = from.distanceTo(p);
                break;
            }
        }

        if (entityHit != null && entityDist <= blockDist && entityHit.getEntity() instanceof LivingEntity living) {
            living.hurt(spawner.damageSources().playerAttack(spawner), hitDamage);
            PassiveSkillHandler.markRadIntensify(spawner, living);
        }
        // 旧 MSG_EFFECT 客户端：球→注视点的 MdRaySmall（viewOptimize=false）
        spawnRay(level, from, dest, 14);
    }

    public static void spawnRay(ServerLevel level, Vec3 from, Vec3 to, int life) {
        Vec3 delta = to.subtract(from);
        MdRayEntity ray = new MdRayEntity(AcademyEntities.MD_RAY.get(), level);
        ray.setPos(from.x, from.y, from.z);
        ray.configure(from, delta.normalize(), delta.length(), MdRayEntity.Style.SMALL, life);
        level.addFreshEntity(ray);
    }

    // ==================== Client render helpers ====================

    public int getSpawnerId() { return entityData.get(SPAWNER_ID); }
    public int getLife() { return entityData.get(DATA_LIFE); }

    /** 旧 updateRenderTick 的偏移抖动：0.03/0.04 幅度正弦环绕。 */
    public Vec3 getRenderOffset(double timeSec) {
        float phase = (float) (timeSec / 0.3f);
        return new Vec3(
                0.03 * Mth.sin(phase),
                0.04 * Mth.cos(phase * 1.4f + Mth.PI / 3.5f),
                0.03 * Mth.cos(phase));
    }

    /** 旧 getAlpha：淡入 0.3s → 0.6 常态 → burst 增亮 → 淡出 0.15s。 */
    public float getAlpha(double timeSec) {
        float lifeS = getLife() * 0.05f;
        float dt = (float) timeSec;
        final float blendTime = 0.15f;
        final float burstTime = 0.4f;
        if (dt > lifeS - blendTime)
            return Math.max(0, Mth.lerp((dt - (lifeS - blendTime)) / blendTime, 1f, 0f));
        if (dt > lifeS - burstTime)
            return Mth.lerp((dt - (lifeS - burstTime)) / (burstTime - blendTime), 0.6f, 1.0f);
        if (dt < 0.3f)
            return Mth.lerp(dt / 0.3f, 0f, 0.6f);
        return 0.6f;
    }

    /** 旧 getSize：末 300ms 膨胀 1→1.5，末 100ms 收缩到 0。 */
    public float getSize(double timeSec) {
        int lifeMS = getLife() * 50;
        double dt = timeSec * 1000;
        if (dt > lifeMS - 100)
            return Math.max(0, Mth.lerp((float) ((dt - (lifeMS - 100)) / 100), 1.5f, 0f));
        if (dt > lifeMS - 300)
            return Mth.lerp((float) ((dt - (lifeMS - 300)) / 200), 1f, 1.5f);
        return 1f;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPAWNER_ID, 0);
        builder.define(SUB_X, 0f);
        builder.define(SUB_Y, 0f);
        builder.define(SUB_Z, 0f);
        builder.define(DATA_LIFE, 50);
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

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && tickCount >= getLife());
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(MdBallEntity.class, (ent, ctx) ->
                    Renderer.draw((MdBallEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<MdBallEntity> {

        private static final ResourceLocation GLOW =
                ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/effects/mdball/glow.png");

        private static final ResourceLocation[] textures = new ResourceLocation[MAX_TEXTURES];

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
            for (int i = 0; i < MAX_TEXTURES; i++) {
                textures[i] = ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID,
                        "textures/effects/mdball/" + i + ".png");
            }
        }

        public static void draw(MdBallEntity entity, EffectDrawCtx ctx) {
            double timeSec = (entity.tickCount + ctx.pt()) * 0.05;
            float alpha = entity.getAlpha(timeSec);
            float size = entity.getSize(timeSec);
            if (alpha <= 0.01f || size <= 0.01f) return;

            // 旧 alphaWiggle：随机加速度 [0,1] 抖动
            float alphaWiggle = 0.5f + 0.5f * new Random(entity.getId() ^ entity.tickCount).nextFloat();
            int texID = entity.tickCount % MAX_TEXTURES;

            Vec3 offset = entity.getRenderOffset(timeSec);

            ctx.pose().pushPose();
            ctx.pose().translate(offset.x, offset.y, offset.z);
            // EffectRenderStage 已左乘相机旋转矩阵，局部 billboard 直接绘制
            Matrix4f matrix = ctx.pose().last().pose();

            RenderType type = RenderType.entityTranslucentEmissive(GLOW);

            // Glow
            drawSprite(matrix, ctx.buffers().getBuffer(type), 0.7f * size,
                    alpha * (0.3f + alphaWiggle * 0.7f), GLOW);
            // Core（不同纹理需要独立 RenderType buffer）
            ResourceLocation coreTex = textures[texID];
            drawSprite(matrix, ctx.buffers().getBuffer(RenderType.entityTranslucentEmissive(coreTex)),
                    0.5f * size, alpha * (0.8f + 0.2f * alphaWiggle), coreTex);

            ctx.pose().popPose();
        }

        private static void drawSprite(Matrix4f matrix, VertexConsumer vc, float half, float alpha,
                                ResourceLocation tex) {
            // 使用逐顶点 setUv；纹理切换通过切换 RenderType 实现——简化为共用 buffer 时需分两次
            addQuad(matrix, vc, half, alpha);
        }

        private static void addQuad(Matrix4f matrix, VertexConsumer vc, float half, float alpha) {
            vc.addVertex(matrix, -half, -half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, -half, half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, half, half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, half, -half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
        }


        @Override
        public void render(MdBallEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }
        @Override
        public ResourceLocation getTextureLocation(MdBallEntity entity) {
            return GLOW;
        }
    }
}
