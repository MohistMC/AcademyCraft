package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;

import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 1.12.2 EntityMdShield / EntityDiamondShield 1:1（服务端跟随实体）。
 * 位置 = 施法者位置 + look*1 + (0,1.1,0)，yaw=headYaw、pitch=pitch。
 * 渲染：公告牌纹理（mdshield / diamond_shield），自转 + 缩放淡入。
 */
public class MdShieldEntity extends Entity implements ACEffect {

    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(MdShieldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_STYLE =
            SynchedEntityData.defineId(MdShieldEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(MdShieldEntity.class, EntityDataSerializers.INT);

    public static final int STYLE_MD = 0;
    public static final int STYLE_DIAMOND = 1;

    private static final float SIZE = 1.8f;

    public MdShieldEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public MdShieldEntity setup(ServerPlayer owner, int style, int life) {
        entityData.set(DATA_OWNER, owner.getId());
        entityData.set(DATA_STYLE, (byte) style);
        entityData.set(DATA_LIFE, life);
        updatePosition(owner);
        return this;
    }

    private void updatePosition(ServerPlayer owner) {
        Vec3 pos = owner.position()
                .add(owner.getLookAngle().scale(1))
                .add(0, 1.1, 0);
        setPos(pos.x, pos.y, pos.z);
        setYRot(owner.yHeadRot);
        setXRot(owner.getXRot());
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel) {
            if (!(level().getEntity(entityData.get(DATA_OWNER)) instanceof ServerPlayer owner)
                    || !owner.isAlive()) {
                discard();
                return;
            }
            updatePosition(owner);
            int life = entityData.get(DATA_LIFE);
            if (life > 0 && --life <= 0) {
                discard();
                return;
            }
            entityData.set(DATA_LIFE, life);
        }
    }

    public int getStyle() {
        return entityData.get(DATA_STYLE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, 0);
        builder.define(DATA_STYLE, (byte) STYLE_MD);
        builder.define(DATA_LIFE, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    // ==================== Renderer ====================

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && entityData.get(DATA_LIFE) <= 0);
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(MdShieldEntity.class, (ent, ctx) ->
                    Renderer.draw((MdShieldEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<MdShieldEntity> {

        private static final ResourceLocation TEX_MD = ResourceLocation.fromNamespaceAndPath(
                "academy", "textures/effects/mdshield.png");
        private static final ResourceLocation TEX_DIAMOND = ResourceLocation.fromNamespaceAndPath(
                "academy", "textures/effects/diamond_shield.png");

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        /** 1.12.2 RenderDiamondShield 的四棱锥顶点与 UV。 */
        private static final float[][] DIAMOND_VERTS = {
                {-1, 0, 0}, {0, -1, 0}, {1, 0, 0}, {0, 1, 0}, {0, 0, 1}
        };
        private static final float[][] DIAMOND_UVS = {
                {0, 0}, {1, 1}, {0, 0}, {1, 1}, {0, 1}
        };
        private static final int[] DIAMOND_TRIS = {
                0, 1, 4, 1, 2, 4, 2, 3, 4, 3, 0, 4
        };

        private static void drawDiamond(MdShieldEntity entity, EffectDrawCtx ctx) {
            ctx.pose().pushPose();
            ctx.pose().mulPose(new Quaternionf().rotationY(
                    (float) Math.toRadians(-entity.getYRot())));
            ctx.pose().mulPose(new Quaternionf().rotationX(
                    (float) Math.toRadians(entity.getXRot())));
            ctx.pose().scale(1.5f, 1.5f, 1.5f);
            Matrix4f matrix = ctx.pose().last().pose();
            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.diamondShield(TEX_DIAMOND));
            for (int i : DIAMOND_TRIS) {
                vc.addVertex(matrix, DIAMOND_VERTS[i][0], DIAMOND_VERTS[i][1], DIAMOND_VERTS[i][2])
                        .setColor(1f, 1f, 1f, 1f)
                        .setUv(DIAMOND_UVS[i][0], DIAMOND_UVS[i][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            }
            ctx.pose().popPose();
        }

        public static void draw(MdShieldEntity entity, EffectDrawCtx ctx) {
            if (entity.getStyle() == STYLE_DIAMOND) {
                drawDiamond(entity, ctx);
                return;
            }
            // 旧 RenderMdShield：自转速度 lerp(0.8,2, ticks/30)，缩放 lerp(0.2,1, ticks/15)，alpha ticks/6
            float ticks = entity.tickCount + ctx.pt();
            float speedT = Math.min(ticks / 30f, 1f);
            float rotationSpeed = Mth.lerp(speedT, 0.8f, 2f);
            // 1.12.2 RenderMdShield: rotation += rotationSpeed * dt（dt 为秒）
            float rotation = rotationSpeed * ticks * 0.05f;
            rotation %= 360f;
            float size = SIZE * Mth.lerp(Math.min(ticks / 15f, 1f), 0.2f, 1f);
            float alpha = Math.min(ticks / 6f, 1f);
            if (alpha <= 0.01f) return;

            ResourceLocation tex = entity.getStyle() == STYLE_DIAMOND ? TEX_DIAMOND : TEX_MD;

            ctx.pose().pushPose();
            // 旧：rotate(-yawHead) → rotate(pitch) → rotate(rotation, Z)；公告牌中心即实体位置
            ctx.pose().mulPose(new Quaternionf().rotationY(
                    (float) Math.toRadians(-entity.getYRot())));
            ctx.pose().mulPose(new Quaternionf().rotationX(
                    (float) Math.toRadians(entity.getXRot())));
            ctx.pose().mulPose(new Quaternionf().rotationZ(
                    (float) Math.toRadians(rotation)));
            ctx.pose().scale(size, size, 1);

            Matrix4f matrix = ctx.pose().last().pose();
            VertexConsumer vc = ctx.buffers().getBuffer(RenderType.entityTranslucentEmissive(tex));
            float half = 0.5f;
            vc.addVertex(matrix, -half, -half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, -half, half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, half, half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);
            vc.addVertex(matrix, half, -half, 0).setColor(1f, 1f, 1f, alpha)
                    .setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 0, 1);

            ctx.pose().popPose();
        }


        @Override
        public void render(MdShieldEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }
        @Override
        public ResourceLocation getTextureLocation(MdShieldEntity entity) {
            return entity.getStyle() == STYLE_DIAMOND ? TEX_DIAMOND : TEX_MD;
        }
    }
}
