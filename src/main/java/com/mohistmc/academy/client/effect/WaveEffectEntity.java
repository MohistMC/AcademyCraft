package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mohistmc.academy.utils.CubicCurve;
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

    /** 1.12.2 WaveEffect.alphaCurve: CubicCurve (0,0)(.2,1)(.5,1)(.8,1)(1,0) + clampd(0,1)。 */
    private static final CubicCurve ALPHA_CURVE = createAlphaCurve();

    /** 1.12.2 WaveEffect.sizeCurve: CubicCurve (0,.4)(.2,.8)(2.5,1.5)，输入 clampd(0,1.62)。 */
    private static final CubicCurve SIZE_CURVE = createSizeCurve();

    private static CubicCurve createAlphaCurve() {
        CubicCurve c = new CubicCurve();
        c.addPoint(0, 0);
        c.addPoint(0.2, 1);
        c.addPoint(0.5, 1);
        c.addPoint(0.8, 1);
        c.addPoint(1, 0);
        return c;
    }

    private static CubicCurve createSizeCurve() {
        CubicCurve c = new CubicCurve();
        c.addPoint(0, 0.4);
        c.addPoint(0.2, 0.8);
        c.addPoint(2.5, 1.5);
        return c;
    }

    public static float alphaCurve(double x) {
        return (float) Math.clamp(ALPHA_CURVE.valueAt(x), 0, 1);
    }

    public static float sizeCurve(double x) {
        return (float) SIZE_CURVE.valueAt(Math.clamp(x, 0, 1.62));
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
