package com.mohistmc.academy.client.effect;

import cn.lambdalib2.util.GameTimer;
import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mohistmc.academy.client.render.EffectRenderStage;
import com.mohistmc.academy.client.render.PlasmaBodyShader;
import com.mojang.blaze3d.systems.RenderSystem;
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
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2 PlasmaBodyEffect / PlasmaBodyRenderer 1:1：
 * 4 大球（size 1~1.5、中心 ±1.5、amp 1.4~2）+ 4~6 小球（size .1~.3、中心 ±3、
 * amp×2.5），TrigPar(speed .5~.7、dphase 0~2π) 正弦环绕；alpha 按
 * moveTowards(alpha, terminated?0:1, dt*(terminated?1:.3)) 渐变，着色器使用 alpha²。
 */
public class PlasmaBodyEffectEntity extends Entity implements ACEffect {

    private record TrigPar(float amp, float speed, float dphase) {
        float phase(float time) {
            return speed * time - dphase;
        }
    }

    private record BallInst(float size, Vector3f center, TrigPar hmove, TrigPar vmove) {
    }

    private final List<BallInst> balls = new ArrayList<>();
    private double initTime = GameTimer.getTime();
    private float alpha;
    private boolean terminated;

    public PlasmaBodyEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        for (int i = 0; i < 4; i++) {
            balls.add(new BallInst(RandUtils.rangef(1, 1.5f),
                    new Vector3f(RandUtils.rangef(-1.5f, 1.5f), RandUtils.rangef(-1.5f, 1.5f),
                            RandUtils.rangef(-1.5f, 1.5f)),
                    nextTrigPar(1.0f), nextTrigPar(1.0f)));
        }
        for (int i = 0, n = RandUtils.rangei(4, 6); i < n; i++) {
            balls.add(new BallInst(RandUtils.rangef(0.1f, 0.3f),
                    new Vector3f(RandUtils.rangef(-3f, 3f), RandUtils.rangef(-3f, 3f),
                            RandUtils.rangef(-3f, 3f)),
                    nextTrigPar(2.5f), nextTrigPar(2.5f)));
        }
    }

    private static TrigPar nextTrigPar(float size) {
        return new TrigPar(RandUtils.rangef(1.4f, 2f) * size,
                RandUtils.rangef(0.5f, 0.7f),
                RandUtils.rangef(0, (float) (Math.PI * 2)));
    }

    public void setTerminated(boolean terminated) {
        this.terminated = terminated;
    }

    public boolean isTerminated() {
        return terminated;
    }

    public float getAlpha() {
        return alpha;
    }

    public List<BallInst> getBalls() {
        return balls;
    }

    public float deltaTime() {
        return (float) (GameTimer.getTime() - initTime);
    }

    @Override
    public void tick() {
        super.tick();
        double now = GameTimer.getTime();
        float dt = (float) (now - initTime);
        float desired = terminated ? 0 : 1;
        float delta = desired - alpha;
        alpha += Math.min(Math.abs(delta), dt * (terminated ? 1f : 0.3f)) * Math.signum(delta);
        initTime = now;
        if (terminated && Math.abs(alpha) <= 1e-3f) discard();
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

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved();
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(PlasmaBodyEffectEntity.class, (ent, ctx) ->
                    Renderer.draw((PlasmaBodyEffectEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<PlasmaBodyEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(PlasmaBodyEffectEntity entity, EffectDrawCtx ctx) {
            float dt = entity.deltaTime();
            float alpha = entity.alpha * entity.alpha;
            if (alpha <= 1e-4f) return;

            Matrix4f camRot = EffectRenderStage.cameraRotation();
            float[] camBalls = new float[64];
            int count = Math.min(16, entity.balls.size());
            for (int i = 0; i < count; i++) {
                BallInst b = entity.balls.get(i);
                float dx = b.hmove().amp() * (float) Math.sin(b.hmove().phase(dt));
                float dy = b.vmove().amp() * (float) Math.sin(b.vmove().phase(dt));
                float dz = b.hmove().amp() * (float) Math.cos(b.hmove().phase(dt));
                Vector3f local = new Vector3f(
                        (float) entity.getX() + b.center().x + dx - (float) ctx.cam().x,
                        (float) entity.getY() + b.center().y + dy - (float) ctx.cam().y,
                        (float) entity.getZ() + b.center().z + dz - (float) ctx.cam().z);
                local.mulPosition(camRot);
                int k = i * 4;
                camBalls[k] = local.x;
                camBalls[k + 1] = local.y;
                camBalls[k + 2] = -local.z;
                camBalls[k + 3] = b.size();
            }

            var shader = PlasmaBodyShader.shader();
            shader.getUniform("AcModelView").set(RenderSystem.getModelViewMatrix());
            shader.getUniform("AcProj").set(RenderSystem.getProjectionMatrix());
            shader.getUniform("balls[0]").set(camBalls);
            shader.getUniform("ballCount").set(count);
            shader.getUniform("alpha").set(alpha);

            VertexConsumer vc = ctx.buffers().getBuffer(PlasmaBodyShader.renderType());
            Matrix4f matrix = ctx.pose().last().pose();
            float half = 11.0f;
            vc.addVertex(matrix, -half, -half, 0);
            vc.addVertex(matrix, -half, half, 0);
            vc.addVertex(matrix, half, half, 0);
            vc.addVertex(matrix, half, -half, 0);
        }

        @Override
        public void render(PlasmaBodyEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(PlasmaBodyEffectEntity entity) {
            return ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/effects/glow_circle.png");
        }
    }
}
