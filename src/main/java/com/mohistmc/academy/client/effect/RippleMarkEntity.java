package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/**
 * 波纹标记实体 —— 地面上的脉冲波纹标记。
 */
public class RippleMarkEntity extends Entity implements ACEffect {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/effects/ripple.png");

    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(RippleMarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(RippleMarkEntity.class, EntityDataSerializers.INT);

    public RippleMarkEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void setLife(int life) {
        this.entityData.set(DATA_LIFE, life);
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public void setColor(int color) {
        this.entityData.set(DATA_COLOR, color);
    }

    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_LIFE, 60);
        builder.define(DATA_COLOR, 0xCCCCCCCC);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= getLife()) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    // ==================== Renderer ====================

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && tickCount >= getLife());
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(RippleMarkEntity.class, (ent, ctx) ->
                    Renderer.draw((RippleMarkEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<RippleMarkEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        /** 1.12.2 RippleMarkRender：CYCLE 3.6s、三层错时水平波纹、逐层上浮并淡入淡出。 */
        private static final double CYCLE = 3.6;
        private static final double[] TIME_OFFSETS = {0, -1.2, -2.4};
        private static final float BIN = 1.6f;
        private static final float BOUT = 1.6f;

        private static float alphaCurve(double mod) {
            if (mod < BIN) return (float) mod / BIN;
            if (mod > CYCLE - BOUT) return (float) (1 - (mod - (CYCLE - BOUT)) / BOUT);
            return 1.0f;
        }

        private static float sizeCurve(double mod) {
            return 1.9f + (1.4f - 1.9f) * (float) (mod / CYCLE);
        }

        public static void draw(RippleMarkEntity entity, EffectDrawCtx ctx) {
            double dt = (entity.tickCount + ctx.pt()) * 0.05;
            int color = entity.getColor();
            float r = ((color >> 16) & 0xFF) / 255f;
            float g = ((color >> 8) & 0xFF) / 255f;
            float b = (color & 0xFF) / 255f;
            float baseAlpha = ((color >> 24) & 0xFF) / 255f;

            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.rippleMark(TEXTURE));
            for (double offset : TIME_OFFSETS) {
                double mod = (dt - offset) % CYCLE;
                if (mod < 0) mod += CYCLE;
                float alpha = alphaCurve(mod) * baseAlpha;
                if (alpha <= 0.005f) continue;
                float size = sizeCurve(mod);
                float y = (float) (mod * 0.3);

                ctx.pose().pushPose();
                ctx.pose().translate(0, y, 0);
                ctx.pose().scale(size, 1, size);
                Matrix4f matrix = ctx.pose().last().pose();
                // 1.12.2 RippleMarkRender 水平 quad：y=0，UV (0,0)(0,1)(1,1)(1,0)
                vc.addVertex(matrix, -0.5f, 0, -0.5f).setColor(r, g, b, alpha)
                        .setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, -0.5f, 0, 0.5f).setColor(r, g, b, alpha)
                        .setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, 0.5f, 0, 0.5f).setColor(r, g, b, alpha)
                        .setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, 0.5f, 0, -0.5f).setColor(r, g, b, alpha)
                        .setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                ctx.pose().popPose();
            }
        }


        @Override
        public void render(RippleMarkEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }
        @Override
        public ResourceLocation getTextureLocation(RippleMarkEntity entity) {
            return TEXTURE;
        }
    }
}
