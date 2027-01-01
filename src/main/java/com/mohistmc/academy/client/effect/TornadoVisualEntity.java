package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2 TornadoEffect/TornadoRenderer 1:1 结构近似：
 * divide=40 环（density 概率生成，35% 双环）、20 边形柱面带、tornado_ring 纹理、
 * alpha*0.7、关闭深度写入与剔除；风场摆动与旋转使用 1:1 移植的 ImprovedNoise。
 */
public class TornadoVisualEntity extends Entity {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/tornado_ring.png");

    public record Ring(double y, double width, double phase, double sizeScale) {
    }

    private final List<Ring> rings = new ArrayList<>();
    private double ht = 12, sz = 8, dscale = 1;
    private float alpha = 1f;
    private double timeOffset;

    public TornadoVisualEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(double ht, double sz, double density, double dscale) {
        this.ht = ht;
        this.sz = sz;
        this.dscale = dscale;
        this.alpha = 1f;
        RandomSource rng = level().random;
        this.timeOffset = rng.nextDouble() * 20;
        rings.clear();
        double stdstep = ht / 40.0;
        double accum = 0;
        while (accum < ht) {
            accum += stdstep * (1.0 + rng.nextGaussian() * 0.2);
            if (rng.nextDouble() < density) {
                rings.add(new Ring(accum, stdstep * (1.8 + rng.nextDouble() * 0.4),
                        rng.nextDouble() * 360, 0.9 + rng.nextDouble() * 0.3));
                if (rng.nextDouble() < 0.35) {
                    rings.add(new Ring(accum, stdstep * (1.8 + rng.nextDouble() * 0.4),
                            rng.nextDouble() * 360, 1.2 + rng.nextDouble() * 0.5));
                }
            }
        }
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    public double time() {
        return (tickCount + level().random.nextFloat()) * 0.05 * 4.0 - timeOffset;
    }

    @Override
    public void tick() {
        super.tick();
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

    public static class Renderer extends EntityRenderer<TornadoVisualEntity> {

        private static final int DIV = 20;
        private static final double U_STEP = 1.0 / DIV;
        private static final double PI2 = Math.PI * 2;

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(TornadoVisualEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            if (entity.alpha <= 0.005f) return;
            double t = (entity.tickCount + partialTick) * 0.2 - entity.timeOffset;
            Matrix4f matrix = poseStack.last().pose();

            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, TEXTURE);
            RenderSystem.setShaderColor(1f, 1f, 1f, entity.alpha * 0.7f);

            BufferBuilder bb = Tesselator.getInstance().begin(
                    VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

            for (Ring ring : entity.rings) {
                double ny = ring.y / entity.ht;
                double nt = t * 0.1;
                double amp = (0.3 + Math.pow(ny * 2, 1.4)) * entity.sz * entity.dscale;
                double sway = ImprovedNoise.noise(ny, nt) * amp;
                double swayZ = ImprovedNoise.noise(ny, nt, 1) * amp;
                double radius = ((0.5 + 0.3 * ImprovedNoise.noise(ny, 0.2 * t))
                        + 0.5 * Math.pow(1.5 * ny, 2) + ImprovedNoise.noise(ny)) * entity.sz * ring.sizeScale;
                double rot = 0.1 * (1 + 0.5 * ny) * t + ring.phase;
                double y0 = ring.y + ring.width / 2, y1 = ring.y - ring.width / 2;

                for (int i = 0; i < DIV; i++) {
                    double a0 = i / (double) DIV * PI2;
                    double a1 = (i + 1) / (double) DIV * PI2;
                    float x0 = (float) (Math.sin(a0) * radius + sway);
                    float z0 = (float) (Math.cos(a0) * radius + swayZ);
                    float x1 = (float) (Math.sin(a1) * radius + sway);
                    float z1 = (float) (Math.cos(a1) * radius + swayZ);
                    float u0 = (float) (U_STEP * i - rot);
                    float u1 = u0 + (float) U_STEP;
                    bb.addVertex(matrix, x0, (float) y0, z0).setUv(u0, 0);
                    bb.addVertex(matrix, x0, (float) y1, z0).setUv(u0, 1);
                    bb.addVertex(matrix, x1, (float) y1, z1).setUv(u1, 1);
                    bb.addVertex(matrix, x1, (float) y0, z1).setUv(u1, 0);
                }
            }
            BufferUploader.drawWithShader(bb.buildOrThrow());
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
        }

        @Override
        public ResourceLocation getTextureLocation(TornadoVisualEntity entity) {
            return TEXTURE;
        }
    }
}
