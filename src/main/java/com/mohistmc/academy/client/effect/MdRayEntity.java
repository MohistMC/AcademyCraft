package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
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

/**
 * 1.12.2 EntityRayBase + RendererRayComposite 1:1（服务端实体化）。
 * 覆盖 EntityMdRaySmall / EntityMineRay{Basic,Expert,Luck} / EntityBarrageRayPre / EntityMDRay。
 * 渲染：glow billboard（按风格纹理）+ 内外双色带（billboard 近似旧无纹理圆柱）。
 */
public class MdRayEntity extends Entity {

    private static final EntityDataAccessor<Float> START_X =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Y =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LENGTH =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STYLE =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(MdRayEntity.class, EntityDataSerializers.INT);

    public static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/white.png");

    /** 旧 blendInTime=200ms。 */
    private static final float BLEND_IN_SEC = 0.2f;
    /** 旧 widthShrinkTime=300ms。 */
    private static final float WIDTH_SHRINK_SEC = 0.3f;

    /** 各风格参数（旧 RendererRayComposite 子类配置）。 */
    public enum Style {
        /** EntityMdRaySmall：glow mdray_small .3/.5；in .03 (216,248,216,230)；out .045 (106,242,106,50) */
        SMALL("mdray_small", 0.3f, 0.5f, 0.03f, 216, 248, 216, 230, 0.045f, 106, 242, 106, 50, 400),
        /** EntityMineRayBasic：与 small 相同渲染 */
        BASIC("mdray_small", 0.3f, 0.5f, 0.03f, 216, 248, 216, 230, 0.045f, 106, 242, 106, 50, 400),
        /** EntityMineRayExpert：glow mdray_expert .5/.5；in .045 (216,248,216,180)；out .056 */
        EXPERT("mdray_expert", 0.5f, 0.5f, 0.045f, 216, 248, 216, 180, 0.056f, 106, 242, 106, 50, 400),
        /** EntityMineRayLuck：glow mdray_luck .45/.6；in .04 (241,229,247,230)；out .05 (205,166,232,50) */
        LUCK("mdray_luck", 0.45f, 0.6f, 0.04f, 241, 229, 247, 230, 0.05f, 205, 166, 232, 50, 400),
        /** EntityBarrageRayPre：glow .4/.5；in .045；out .052 */
        PRERAY("mdray_small", 0.4f, 0.5f, 0.045f, 216, 248, 216, 230, 0.052f, 106, 242, 106, 50, 400),
        /** EntityMDRay：glow mdray 1.5/.8；in .17；out .22，blendOut 700ms */
        MD("mdray", 1.5f, 0.8f, 0.17f, 216, 248, 216, 230, 0.22f, 106, 242, 106, 50, 700);

        final String texName;
        final float glowWidth, glowAlpha;
        final float inWidth, outWidth;
        final float inR, inG, inB, inA, outR, outG, outB, outA;
        final float blendOutSec;

        Style(String texName, float gw, float ga, float iw, int ir, int ig, int ib, int ia,
              float ow, int orr, int og, int ob, int oa, int blendOutMs) {
            this.texName = texName;
            this.glowWidth = gw;
            this.glowAlpha = ga;
            this.inWidth = iw;
            this.inR = ir / 255f;
            this.inG = ig / 255f;
            this.inB = ib / 255f;
            this.inA = ia / 255f;
            this.outWidth = ow;
            this.outR = orr / 255f;
            this.outG = og / 255f;
            this.outB = ob / 255f;
            this.outA = oa / 255f;
            this.blendOutSec = blendOutMs / 1000f;
        }

        public ResourceLocation texture() {
            return ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID,
                    "textures/effects/" + texName + "/tile.png");
        }
    }

    public MdRayEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public MdRayEntity configure(Vec3 start, Vec3 dir, double length, Style style, int life) {
        entityData.set(START_X, (float) start.x);
        entityData.set(START_Y, (float) start.y);
        entityData.set(START_Z, (float) start.z);
        entityData.set(DIR_X, (float) dir.x);
        entityData.set(DIR_Y, (float) dir.y);
        entityData.set(DIR_Z, (float) dir.z);
        entityData.set(DATA_LENGTH, (float) length);
        entityData.set(DATA_LIFE, life);
        entityData.set(DATA_STYLE, style.ordinal());
        return this;
    }

    /** MineRay 风格：跟随施法者视线（旧 updatePos 每 tick）。 */
    public MdRayEntity followOwner(ServerPlayer owner) {
        entityData.set(DATA_OWNER, owner.getId());
        return this;
    }

    public Vec3 getStartPos() {
        return new Vec3(entityData.get(START_X), entityData.get(START_Y), entityData.get(START_Z));
    }

    public Vec3 getDir() {
        return new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z));
    }

    public double getLength() {
        return entityData.get(DATA_LENGTH);
    }

    public int getLife() {
        return entityData.get(DATA_LIFE);
    }

    public Style getStyle() {
        return Style.values()[Mth.clamp(entityData.get(DATA_STYLE), 0, Style.values().length - 1)];
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel) {
            if (entityData.get(DATA_OWNER) != 0) {
                if (level().getEntity(entityData.get(DATA_OWNER)) instanceof ServerPlayer owner
                        && owner.isAlive()) {
                    // 旧 updatePos：basic 眼高 / expert、luck 1.55 → lookingPos(15)
                    double headY = getStyle() == Style.BASIC
                            ? owner.getY() + owner.getEyeHeight()
                            : owner.getY() + 1.55;
                    Vec3 start = new Vec3(owner.getX(), headY, owner.getZ());
                    Vec3 end = owner.getEyePosition().add(owner.getLookAngle().scale(15));
                    Vec3 delta = end.subtract(start);
                    entityData.set(START_X, (float) start.x);
                    entityData.set(START_Y, (float) start.y);
                    entityData.set(START_Z, (float) start.z);
                    entityData.set(DIR_X, (float) (delta.x / delta.length()));
                    entityData.set(DIR_Y, (float) (delta.y / delta.length()));
                    entityData.set(DIR_Z, (float) (delta.z / delta.length()));
                    entityData.set(DATA_LENGTH, (float) delta.length());
                } else {
                    discard();
                    return;
                }
            }
            if (tickCount >= getLife()) {
                discard();
            }
        }
    }

    // ==================== Client render helpers ====================

    /** 旧 EntityRayBase.getAlpha：末 blendOut 淡出。 */
    public float getAlpha(double timeSec, Style style) {
        float lifeS = getLife() * 0.05f;
        float blendOut = style.blendOutSec;
        if (timeSec > lifeS - blendOut) {
            return Math.max(0, 1 - (float) ((timeSec + blendOut - lifeS) / blendOut));
        }
        return 1f;
    }

    /** 旧 EntityRayBase.getWidth：末 widthShrink 收缩。 */
    public float getWidthFactor(double timeSec) {
        float lifeS = getLife() * 0.05f;
        if (timeSec > lifeS - WIDTH_SHRINK_SEC) {
            return Math.max(0, 1 - (float) ((timeSec + WIDTH_SHRINK_SEC - lifeS) / WIDTH_SHRINK_SEC));
        }
        return 1f;
    }

    /** 旧 EntityRayBase.getLength：blendIn 前线性伸出。 */
    public float getVisibleLength(double timeSec, Style style) {
        float factor = timeSec < BLEND_IN_SEC ? (float) (timeSec / BLEND_IN_SEC) : 1f;
        return (float) (getLength() * factor);
    }

    public double renderTimeSec(float partialTick) {
        return (tickCount + partialTick) * 0.05;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(START_X, 0f);
        builder.define(START_Y, 0f);
        builder.define(START_Z, 0f);
        builder.define(DIR_X, 0f);
        builder.define(DIR_Y, 1f);
        builder.define(DIR_Z, 0f);
        builder.define(DATA_LENGTH, 0f);
        builder.define(DATA_LIFE, 14);
        builder.define(DATA_STYLE, 0);
        builder.define(DATA_OWNER, 0);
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

    public static class Renderer extends EntityRenderer<MdRayEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(MdRayEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            Style style = entity.getStyle();
            double timeSec = entity.renderTimeSec(partialTick);
            float alpha = entity.getAlpha(timeSec, style);
            float widthFactor = entity.getWidthFactor(timeSec);
            float length = entity.getVisibleLength(timeSec, style);
            if (alpha <= 0.01f || widthFactor <= 0.01f || length <= 0.01f) return;

            Vec3 start = entity.getStartPos();
            Vec3 dir = entity.getDir().normalize();

            poseStack.pushPose();
            poseStack.translate(start.x - entity.getX(), start.y - entity.getY(), start.z - entity.getZ());
            Matrix4f matrix = poseStack.last().pose();

            Vec3 cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 toCamera = cameraPos.subtract(start).normalize();
            Vec3 right = dir.cross(toCamera).normalize();
            if (right.lengthSqr() < 1e-6) {
                right = dir.cross(new Vec3(0, 1, 0)).normalize();
                if (right.lengthSqr() < 1e-6) {
                    right = dir.cross(new Vec3(1, 0, 0)).normalize();
                }
            }

            RenderType textured = RenderType.entityTranslucentEmissive(style.texture());
            // glow
            drawBand(matrix, buffer.getBuffer(textured), dir, length, right,
                    style.glowWidth * widthFactor, 1f, 1f, 1f, style.glowAlpha * alpha, true);
            RenderType plain = RenderType.entityTranslucentEmissive(WHITE);
            // inner band
            drawBand(matrix, buffer.getBuffer(plain), dir, length, right,
                    style.inWidth * widthFactor, style.inR, style.inG, style.inB, style.inA * alpha, false);
            // outer band
            drawBand(matrix, buffer.getBuffer(plain), dir, length, right,
                    style.outWidth * widthFactor, style.outR, style.outG, style.outB, style.outA * alpha, false);

            poseStack.popPose();
            super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
        }

        private void drawBand(Matrix4f matrix, VertexConsumer vc, Vec3 dir, double length, Vec3 right,
                              float width, float r, float g, float b, float a, boolean textured) {
            int segments = Math.max(2, (int) (length / 0.5));
            float bx = (float) (right.x * width), by = (float) (right.y * width), bz = (float) (right.z * width);
            for (int i = 0; i < segments; i++) {
                float t0 = (float) i / segments, t1 = (float) (i + 1) / segments;
                float s0 = (float) (dir.x * length * t0), s1 = (float) (dir.y * length * t0), s2 = (float) (dir.z * length * t0);
                float e0 = (float) (dir.x * length * t1), e1 = (float) (dir.y * length * t1), e2 = (float) (dir.z * length * t1);
                vc.addVertex(matrix, s0 + bx, s1 + by, s2 + bz).setColor(r, g, b, a)
                        .setUv(t0, textured ? 0 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, s0 - bx, s1 - by, s2 - bz).setColor(r, g, b, a)
                        .setUv(t0, textured ? 1 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, e0 - bx, e1 - by, e2 - bz).setColor(r, g, b, a)
                        .setUv(t1, textured ? 1 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
                vc.addVertex(matrix, e0 + bx, e1 + by, e2 + bz).setColor(r, g, b, a)
                        .setUv(t1, textured ? 0 : 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
            }
        }

        @Override
        public ResourceLocation getTextureLocation(MdRayEntity entity) {
            return entity.getStyle().texture();
        }
    }
}
