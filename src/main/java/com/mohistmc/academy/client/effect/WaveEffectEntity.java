package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2 WaveEffect 1:1：15 tick 生命周期，rings 个独立光环
 * （life rand(8,12)、offset idx*1.5±.3、size*(0.8..1.2)、timeOffset idx*2+(-1..1)），
 * alphaCurve(0,0)(.2,1)(.5,1)(.8,1)(1,0)、sizeCurve(0,.4)(.2,.8)(2.5,1.5)、
 * 朝向 -yaw/pitch、zOffset=tick/40、关闭深度测试。
 */
public class WaveEffectEntity extends Entity implements ACEffect {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/glow_circle.png");

    private final List<Ring> rings = new ArrayList<>();
    private final int life = 15;
    private float renderYaw;
    private float renderPitch;

    public WaveEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public record Ring(int life, double offset, double size, int timeOffset) {
    }

    public void setData(int ringCount, double size) {
        RandomSource rng = level().random;
        rings.clear();
        for (int i = 0; i < ringCount; i++) {
            rings.add(new Ring(8 + rng.nextInt(5),
                    i * 1.5 + (rng.nextDouble() - 0.5) * 0.6,
                    size * (0.8 + rng.nextDouble() * 0.4),
                    i * 2 + rng.nextInt(3) - 1));
        }
    }

    public void setOrientation(float yaw, float pitch) {
        this.renderYaw = yaw;
        this.renderPitch = pitch;
    }

    public List<Ring> getRings() {
        return rings;
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= life) discard();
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

    /** 旧 alphaCurve CubicCurve 分段线性近似：(0,0)(.2,1)(.5,1)(.8,1)(1,0)。 */
    public static float alphaCurve(double x) {
        if (x <= 0 || x >= 1) return 0;
        if (x < 0.2) return (float) (x / 0.2);
        if (x < 0.8) return 1f;
        return (float) ((1 - x) / 0.2);
    }

    /** 旧 sizeCurve CubicCurve 分段线性近似（0→.4, .2→.8, 1.62→1.5）。 */
    public static float sizeCurve(double x) {
        double c = Math.max(0, Math.min(1.62, x));
        if (c < 0.2) return (float) (0.4 + c * 2.0);
        return (float) (0.8 + (c - 0.2) / 1.42 * 0.7);
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && tickCount >= life);
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(WaveEffectEntity.class, (ent, ctx) ->
                    Renderer.draw((WaveEffectEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<WaveEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(WaveEffectEntity entity, EffectDrawCtx ctx) {
            double t = entity.tickCount + ctx.pt();
            float maxAlpha = alphaCurve(t / entity.life);
            if (maxAlpha <= 0) return;

            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.wave(TEXTURE));
            ctx.pose().pushPose();
            ctx.pose().mulPose(Axis.YP.rotationDegrees(-entity.renderYaw));
            ctx.pose().mulPose(Axis.XP.rotationDegrees(entity.renderPitch));
            ctx.pose().translate(0, 0, t / 40.0);
            Matrix4f matrix = ctx.pose().last().pose();
            float scale = sizeCurve(t / 20.0);

            for (Ring ring : entity.rings) {
                float alpha = Math.min(maxAlpha, alphaCurve((t - ring.timeOffset) / ring.life)) * 0.7f;
                if (alpha <= 0.005f) continue;
                int a = (int) (alpha * 255);
                float half = (float) (ring.size * scale * 0.5);
                vc.addVertex(matrix, -half, -half, (float) ring.offset).setUv(0, 1).setColor(255, 255, 255, a);
                vc.addVertex(matrix, -half, half, (float) ring.offset).setUv(0, 0).setColor(255, 255, 255, a);
                vc.addVertex(matrix, half, half, (float) ring.offset).setUv(1, 0).setColor(255, 255, 255, a);
                vc.addVertex(matrix, half, -half, (float) ring.offset).setUv(1, 1).setColor(255, 255, 255, a);
            }

            ctx.pose().popPose();
        }


        @Override
        public void render(WaveEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }
        @Override
        public ResourceLocation getTextureLocation(WaveEffectEntity entity) {
            return TEXTURE;
        }
    }
}
