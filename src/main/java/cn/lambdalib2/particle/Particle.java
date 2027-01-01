package cn.lambdalib2.particle;

import cn.lambdalib2.util.Color;
import cn.lambdalib2.util.entityx.MotionHandler;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2 LambdaLib2 Particle：客户端非持久精灵粒子实体。
 * 保留 size / color / texture / fadeInTime / fadeAfter / hasLight /
 * needRigidbody / ignoreFrustumCheck / MotionHandler 与 getParticleLife 语义。
 */
public class Particle extends Entity implements ACEffect {

    public float size = 0.5f;
    public final Color color = new Color();
    public ResourceLocation texture;
    public int fadeInTime = 0;
    public boolean hasLight = false;
    public boolean needRigidbody = false;
    public boolean ignoreFrustumCheck = false;
    public double linearDrag = 0.98;
    public double gravity = 0.0;

    private int fadeAfterStart = -1;
    private int fadeAfterTime = 20;
    private final List<MotionHandler<Particle>> handlers = new ArrayList<>();

    public Particle(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void setPosition(double x, double y, double z) {
        setPos(x, y, z);
        xOld = x;
        yOld = y;
        zOld = z;
    }

    public void setVelocity(double vx, double vy, double vz) {
        super.setDeltaMovement(vx, vy, vz);
    }

    public void fadeAfter(int startTick, int fadeTick) {
        this.fadeAfterStart = startTick;
        this.fadeAfterTime = Math.max(1, fadeTick);
    }

    public void addMotionHandler(MotionHandler<Particle> handler) {
        handler.setTarget(this);
        handlers.add(handler);
        handler.start();
    }

    /** 1.12.2 getParticleLife：粒子已存活的毫秒数。 */
    public long getParticleLife() {
        return (long) tickCount * 50L;
    }

    public float getAlpha() {
        float alpha = color.af();
        if (fadeInTime > 0 && tickCount < fadeInTime) {
            alpha *= (float) tickCount / fadeInTime;
        }
        if (fadeAfterStart >= 0 && tickCount > fadeAfterStart) {
            alpha *= Math.max(0f, 1f - (float) (tickCount - fadeAfterStart) / fadeAfterTime);
        }
        return Math.max(0f, Math.min(1f, alpha));
    }

    @Override
    public void tick() {
        super.tick();
        for (MotionHandler<Particle> handler : handlers) {
            if (handler.isActive()) {
                handler.onUpdate();
            }
        }
        if (needRigidbody) {
            setPos(getX() + getDeltaMovement().x, getY() + getDeltaMovement().y, getZ() + getDeltaMovement().z);
            setDeltaMovement(getDeltaMovement().x * linearDrag,
                    (getDeltaMovement().y - gravity) * linearDrag,
                    getDeltaMovement().z * linearDrag);
        }
        if (effectExpired(0)) {
            discard();
        }
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (fadeAfterStart >= 0 && tickCount >= fadeAfterStart + fadeAfterTime);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return ignoreFrustumCheck || dist < 4096.0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(Particle.class, (ent, ctx) ->
                    Renderer.draw((Particle) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<Particle> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(Particle particle, EffectDrawCtx ctx) {
            if (particle.texture == null) return;
            float alpha = particle.getAlpha();
            if (alpha <= 0.005f) return;

            RenderType type = particle.hasLight
                    ? RenderType.entityTranslucent(particle.texture)
                    : RenderType.entityTranslucentEmissive(particle.texture);
            VertexConsumer vc = ctx.buffers().getBuffer(type);
            Matrix4f matrix = ctx.pose().last().pose();
            float half = particle.size * 0.5f;
            float r = particle.color.rf();
            float g = particle.color.gf();
            float b = particle.color.bf();

            vc.addVertex(matrix, -half, -half, 0)
                    .setColor(r, g, b, alpha).setUv(0, 1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, -half, half, 0)
                    .setColor(r, g, b, alpha).setUv(0, 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, half, half, 0)
                    .setColor(r, g, b, alpha).setUv(1, 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, half, -half, 0)
                    .setColor(r, g, b, alpha).setUv(1, 1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
        }

        @Override
        public void render(Particle entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(Particle entity) {
            return entity.texture;
        }
    }
}
