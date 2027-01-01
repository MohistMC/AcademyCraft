package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
 * 1.12.2 TornadoEffect/TornadoRenderer 1:1 结构：
 * divide=40 环（density 概率生成，35% 双环）、20 边形柱面带、tornado_ring 纹理、
 * alpha*0.7、关闭深度写入与剔除；风场摆动与旋转使用 1:1 移植的 ImprovedNoise。
 * wingIndex>=0 时附加 1.12.2 StormWingEffectRender 的 -70° 倾角与 4 龙卷局部变换。
 */
public class TornadoVisualEntity extends Entity implements ACEffect {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/tornado_ring.png");

    private static final double[][] WING_OFFSETS = {
            {-0.1, -0.3, 0.1}, {0.1, -0.3, 0.1}, {-0.1, -0.5, -0.1}, {0.1, -0.5, -0.1}
    };
    private static final double[][] WING_ROTS = {
            {45, 45}, {-45, -45}, {-45, 45}, {45, -45}
    };

    public record Ring(double y, double width, double phase, double sizeScale) {
    }

    private final List<Ring> rings = new ArrayList<>();
    private double ht = 12, sz = 8, dscale = 1;
    private float alpha = 1f;
    private double timeOffset;
    private int wingIndex = -1;
    private float wingYaw;
    private float wingPitch;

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

    public void setWing(int index, float yaw, float pitch) {
        this.wingIndex = index;
        this.wingYaw = yaw;
        this.wingPitch = pitch;
    }

    /** 旧 TornadoEffect.time() = GameTimer.getTime * 4.0 - timeOffset。 */
    public double time(double pt) {
        return (tickCount + pt) * 0.2 - timeOffset;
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

    @Override
    public boolean effectExpired(double now) {
        return isRemoved();
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(TornadoVisualEntity.class, (ent, ctx) ->
                    Renderer.draw((TornadoVisualEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<TornadoVisualEntity> {

        private static final int DIV = 20;
        private static final double U_STEP = 1.0 / DIV;
        private static final double PI2 = Math.PI * 2;

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(TornadoVisualEntity entity, EffectDrawCtx ctx) {
            if (entity.alpha <= 0.005f) return;
            double t = entity.time(ctx.pt());
            ctx.pose().pushPose();
            if (entity.wingIndex >= 0 && entity.wingIndex < WING_OFFSETS.length) {
                // 旧 StormWingEffectRender：glRotated(-yaw,0,1,0) -> pitch*0.2 -> -70° -> (0,.2,-.5)
                ctx.pose().mulPose(Axis.YP.rotationDegrees(-entity.wingYaw));
                ctx.pose().mulPose(Axis.XP.rotationDegrees(entity.wingPitch * 0.2f));
                ctx.pose().mulPose(Axis.XP.rotationDegrees(-70f));
                ctx.pose().translate(0, 0.2, -0.5);
                double[] off = WING_OFFSETS[entity.wingIndex];
                double[] rot = WING_ROTS[entity.wingIndex];
                ctx.pose().translate(off[0], off[1], off[2]);
                ctx.pose().mulPose(Axis.YP.rotationDegrees((float) rot[0]));
                ctx.pose().mulPose(Axis.ZP.rotationDegrees((float) rot[1]));
            }
            Matrix4f matrix = ctx.pose().last().pose();
            int a = (int) (entity.alpha * 0.7f * 255);
            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.tornado(TEXTURE, false));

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
                    vc.addVertex(matrix, x0, (float) y0, z0).setUv(u0, 0).setColor(255, 255, 255, a);
                    vc.addVertex(matrix, x0, (float) y1, z0).setUv(u0, 1).setColor(255, 255, 255, a);
                    vc.addVertex(matrix, x1, (float) y1, z1).setUv(u1, 1).setColor(255, 255, 255, a);
                    vc.addVertex(matrix, x1, (float) y0, z1).setUv(u1, 0).setColor(255, 255, 255, a);
                }
            }
            ctx.pose().popPose();
        }

        @Override
        public void render(TornadoVisualEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(TornadoVisualEntity entity) {
            return TEXTURE;
        }
    }
}
