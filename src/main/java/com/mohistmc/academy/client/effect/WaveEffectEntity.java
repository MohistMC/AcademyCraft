package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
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
public class WaveEffectEntity extends Entity {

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

    /** 旧 alphaCurve CubicCurve 分段线性近似。 */
    public static float alphaCurve(double x) {
        if (x <= 0 || x >= 1) return 0;
        if (x < 0.2) return (float) (x / 0.2);
        return 1f;
    }

    /** 旧 sizeCurve CubicCurve 分段线性近似（0→.4, .2→.8, 1.62→1.5）。 */
    public static float sizeCurve(double x) {
        double c = Math.max(0, Math.min(1.62, x));
        if (c < 0.2) return (float) (0.4 + c * 2.0);
        return (float) (0.8 + (c - 0.2) / 1.42 * 0.7);
    }

    public static class Renderer extends EntityRenderer<WaveEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(WaveEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            double t = entity.tickCount + partialTick;
            float maxAlpha = alphaCurve(t / entity.life);
            if (maxAlpha <= 0) return;

            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, TEXTURE);

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-entity.renderYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(entity.renderPitch));
            poseStack.translate(0, 0, t / 40.0);
            Matrix4f matrix = poseStack.last().pose();
            float scale = sizeCurve(t / 20.0);

            for (Ring ring : entity.rings) {
                float alpha = Math.min(maxAlpha, alphaCurve((t - ring.timeOffset) / ring.life)) * 0.7f;
                if (alpha <= 0.005f) continue;
                RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
                float half = (float) (ring.size * scale * 0.5);
                BufferBuilder bb = Tesselator.getInstance().begin(
                        VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
                bb.addVertex(matrix, -half, -half, (float) ring.offset).setUv(0, 1);
                bb.addVertex(matrix, -half, half, (float) ring.offset).setUv(0, 0);
                bb.addVertex(matrix, half, half, (float) ring.offset).setUv(1, 0);
                bb.addVertex(matrix, half, -half, (float) ring.offset).setUv(1, 1);
                BufferUploader.drawWithShader(bb.buildOrThrow());
            }

            poseStack.popPose();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.enableDepthTest();
        }

        @Override
        public ResourceLocation getTextureLocation(WaveEffectEntity entity) {
            return TEXTURE;
        }
    }
}
