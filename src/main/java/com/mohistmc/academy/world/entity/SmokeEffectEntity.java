package com.mohistmc.academy.world.entity;

import cn.lambdalib2.util.GameTimer;
import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 1.12.2 SmokeEffect / SmokeEffectRenderer 1:1：大地震荡扬起的 4 帧图集烟雾，
 * 面向相机、alpha 按 GameTimer 时间淡入淡出、4 秒后回收。
 */
public class SmokeEffectEntity extends Entity implements ACEffect {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/smokes.png");
    private static final double MAX_DELTA_TIME = 4.0;

    private final double initTime = GameTimer.getTime();
    private final float lifeModifier = 0.5f + RandUtils.nextFloat() * 0.2f;
    private final float rotSpeed = 0.3f * (RandUtils.nextFloat() + 3);
    private final int frame = RandUtils.nextInt(4);
    private float rotation;
    private float size = 1.0f;
    private double motionX, motionY, motionZ;

    public SmokeEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static SmokeEffectEntity create(Level level, EntityType<SmokeEffectEntity> type,
                                           Vec3 pos, Vec3 vel) {
        SmokeEffectEntity e = new SmokeEffectEntity(type, level);
        e.setPos(pos.x, pos.y, pos.z);
        e.motionX = vel.x;
        e.motionY = vel.y;
        e.motionZ = vel.z;
        return e;
    }

    public double deltaTime() {
        return GameTimer.getTime() - initTime;
    }

    public float getRotation() {
        return rotation;
    }

    public float getSize() {
        return size;
    }

    public int getFrame() {
        return frame;
    }

    /** 1.12.2 SmokeEffect.alpha：dt = deltaTime / lifeModifier，0.3 淡入 / 1.5 保持 / 0.5 淡出。 */
    public float getAlpha() {
        double dt = deltaTime() / lifeModifier;
        if (dt <= 0.3) return (float) (dt / 0.3);
        if (dt <= 1.5) return 1.0f;
        if (dt <= 2) return (float) (1 - (dt - 1.5) / 0.5);
        return 0.0f;
    }

    @Override
    public void tick() {
        super.tick();
        rotation += rotSpeed;
        setPos(getX() + motionX, getY() + motionY, getZ() + motionZ);
        if (deltaTime() >= MAX_DELTA_TIME) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || deltaTime() >= MAX_DELTA_TIME;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(SmokeEffectEntity.class, (ent, ctx) ->
                    Renderer.draw((SmokeEffectEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<SmokeEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(SmokeEffectEntity eff, EffectDrawCtx ctx) {
            float alpha = eff.getAlpha();
            if (alpha <= 0.005f) return;

            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.smoke(TEXTURE));
            double u = (eff.getFrame() % 2) / 2.0;
            double v = (eff.getFrame() / 2) / 2.0;

            Vec3 delta = ctx.cam().subtract(eff.position());
            double h = Math.hypot(delta.x, delta.z);
            float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            float pitch = (float) Math.toDegrees(Math.atan2(-delta.y, h));

            ctx.pose().pushPose();
            ctx.pose().mulPose(new Quaternionf()
                    .rotationY((float) Math.toRadians(-yaw + 180)));
            ctx.pose().mulPose(new Quaternionf()
                    .rotationX((float) Math.toRadians(-pitch)));
            ctx.pose().scale(eff.getSize(), eff.getSize(), 1);
            Matrix4f matrix = ctx.pose().last().pose();

            vc.addVertex(matrix, -1, -1, 0).setColor(1, 1, 1, alpha).setUv((float) u, (float) v);
            vc.addVertex(matrix, -1, 1, 0).setColor(1, 1, 1, alpha).setUv((float) u, (float) (v + 0.5));
            vc.addVertex(matrix, 1, 1, 0).setColor(1, 1, 1, alpha).setUv((float) (u + 0.5), (float) (v + 0.5));
            vc.addVertex(matrix, 1, -1, 0).setColor(1, 1, 1, alpha).setUv((float) (u + 0.5), (float) v);
            ctx.pose().popPose();
        }

        @Override
        public void render(SmokeEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(SmokeEffectEntity entity) {
            return TEXTURE;
        }
    }
}
