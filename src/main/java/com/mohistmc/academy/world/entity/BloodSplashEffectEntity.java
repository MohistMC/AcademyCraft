package com.mohistmc.academy.world.entity;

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

/**
 * 1.12.2 EntityBloodSplash / SplashRenderer 1:1：
 * 10 帧 blood_splash 序列（每 tick 一帧），红色调制 (213,29,29,200)，
 * 尺寸随机 0.8~1.3，关闭深度写入（glDepthMask(false)），在透明通道绘制。
 */
public class BloodSplashEffectEntity extends Entity implements ACEffect {

    private static final ResourceLocation[] SPLASH = new ResourceLocation[10];
    private static final float TINT_R = 213 / 255f;
    private static final float TINT_G = 29 / 255f;
    private static final float TINT_B = 29 / 255f;
    private static final float TINT_A = 200 / 255f;

    static {
        for (int i = 0; i < SPLASH.length; i++) {
            SPLASH[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/blood_splash/" + i + ".png");
        }
    }

    private int frame;
    private float splashSize;

    public BloodSplashEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.splashSize = RandUtils.rangef(0.8f, 1.3f);
    }

    public static BloodSplashEffectEntity create(Level level, EntityType<BloodSplashEffectEntity> type, Vec3 pos) {
        BloodSplashEffectEntity e = new BloodSplashEffectEntity(type, level);
        e.setPos(pos.x, pos.y, pos.z);
        return e;
    }

    public float getSplashSize() {
        return splashSize;
    }

    public int getFrame() {
        return frame;
    }

    @Override
    public void tick() {
        if (++frame == SPLASH.length) {
            discard();
        }
        super.tick();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || frame >= SPLASH.length;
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
            EffectDrawers.register(BloodSplashEffectEntity.class, (ent, ctx) ->
                    Renderer.draw((BloodSplashEffectEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<BloodSplashEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(BloodSplashEffectEntity entity, EffectDrawCtx ctx) {
            int idx = Math.min(Math.max(entity.frame, 0), SPLASH.length - 1);
            if (entity.frame >= SPLASH.length) return;
            float half = entity.getSplashSize() * 0.5f;
            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.bloodSplash(SPLASH[idx]));
            Matrix4f matrix = ctx.pose().last().pose();
            vc.addVertex(matrix, -half, -half, 0)
                    .setColor(TINT_R, TINT_G, TINT_B, TINT_A).setUv(0, 1);
            vc.addVertex(matrix, -half, half, 0)
                    .setColor(TINT_R, TINT_G, TINT_B, TINT_A).setUv(0, 0);
            vc.addVertex(matrix, half, half, 0)
                    .setColor(TINT_R, TINT_G, TINT_B, TINT_A).setUv(1, 0);
            vc.addVertex(matrix, half, -half, 0)
                    .setColor(TINT_R, TINT_G, TINT_B, TINT_A).setUv(1, 1);
        }

        @Override
        public void render(BloodSplashEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(BloodSplashEffectEntity entity) {
            return SPLASH[0];
        }
    }
}
