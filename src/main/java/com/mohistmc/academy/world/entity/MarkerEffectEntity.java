package com.mohistmc.academy.world.entity;

import cn.lambdalib2.util.Color;
import cn.lambdalib2.util.GameTimer;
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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 1.12.2 EntityMarker / RenderMarker 1:1：客户端 8 角×3 轴角标线框。
 * RenderMarker 在 pass 1 绘制，颜色由 setter 指定、ignoreDepth 可穿透深度，
 * 绑定实体时逐 tick 跟随目标，并沿 Y 轴以 0.05*sin(absTime/400) 轻微浮动。
 */
public class MarkerEffectEntity extends Entity implements ACEffect {

    private static final double[][] MUL_ARRAY = {
            {0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1},
            {0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}
    };
    private static final double[] ROT_ARRAY = {0, -90, -180, -270, 0, -90, -180, -270};

    private Entity target;
    private Color color = new Color(255, 255, 255, 255);
    private boolean ignoreDepth;
    private boolean firstUpdated;
    private float markWidth = 0.5f;
    private float markHeight = 0.5f;

    public MarkerEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static MarkerEffectEntity createClientMarker(Level level, EntityType<MarkerEffectEntity> type,
                                                        Vec3 pos, Color color, float width, float height,
                                                        boolean ignoreDepth) {
        MarkerEffectEntity marker = new MarkerEffectEntity(type, level);
        marker.color = color.copy();
        marker.ignoreDepth = ignoreDepth;
        marker.setPos(pos.x, pos.y, pos.z);
        marker.setMarkSize(width, height);
        return marker;
    }

    /** 旧 new EntityMarker(Entity)：跟随目标实体，尺寸 0.5×0.5。 */
    public static MarkerEffectEntity createTargetMarker(Level level, EntityType<MarkerEffectEntity> type,
                                                        Entity target, Color color, boolean ignoreDepth) {
        MarkerEffectEntity marker = new MarkerEffectEntity(type, level);
        marker.target = target;
        marker.color = color.copy();
        marker.ignoreDepth = ignoreDepth;
        marker.setPos(target.getX(), target.getY(), target.getZ());
        marker.setMarkSize(0.5f, 0.5f);
        return marker;
    }

    public void setTarget(Entity target) {
        this.target = target;
    }

    public Entity getTarget() {
        return target;
    }

    public void setColor(Color color) {
        this.color = color.copy();
    }

    public Color getColor() {
        return color;
    }

    public void setIgnoreDepth(boolean ignoreDepth) {
        this.ignoreDepth = ignoreDepth;
    }

    public boolean isIgnoreDepth() {
        return ignoreDepth;
    }

    public void setMarkSize(float width, float height) {
        this.markWidth = width;
        this.markHeight = height;
    }

    public float getMarkWidth() {
        return markWidth;
    }

    public float getMarkHeight() {
        return markHeight;
    }

    @Override
    public void tick() {
        super.tick();
        firstUpdated = true;
        if (target != null) {
            if (target.isRemoved()) {
                discard();
            } else {
                setPos(target.getX(), target.getY(), target.getZ());
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved();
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
            EffectDrawers.register(MarkerEffectEntity.class, (ent, ctx) ->
                    Renderer.draw((MarkerEffectEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<MarkerEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(MarkerEffectEntity marker, EffectDrawCtx ctx) {
            if (!marker.firstUpdated) return;

            Entity targ = marker.target;
            float width = targ != null ? targ.getBbWidth() : marker.getMarkWidth();
            float height = targ != null ? targ.getBbHeight() : marker.getMarkHeight();

            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.markerLine(marker.ignoreDepth));
            Matrix4f matrix = ctx.pose().last().pose();
            double bob = 0.05 * Math.sin(GameTimer.getAbsTime() / 400.0);
            float ox = (float) (-width / 2);
            float oy = (float) bob;
            float oz = (float) (-width / 2);
            float r = marker.color.rf(), g = marker.color.gf(), b = marker.color.bf(), a = marker.color.af();
            float len = (float) (0.2 * width);

            for (int i = 0; i < 8; ++i) {
                boolean rev = i < 4;
                float sx = (float) (width * MUL_ARRAY[i][0]);
                float sy = (float) (height * MUL_ARRAY[i][1]);
                float sz = (float) (width * MUL_ARRAY[i][2]);
                Quaternionf rot = new Quaternionf().rotationY((float) Math.toRadians(ROT_ARRAY[i]));
                Vector3f vy = new Vector3f(0, rev ? len : -len, 0).rotate(rot);
                Vector3f vx = new Vector3f(len, 0, 0).rotate(rot);
                Vector3f vz = new Vector3f(0, 0, len).rotate(rot);

                line(vc, matrix, ox + sx, oy + sy, oz + sz,
                        ox + sx + vy.x, oy + sy + vy.y, oz + sz + vy.z, r, g, b, a);
                line(vc, matrix, ox + sx, oy + sy, oz + sz,
                        ox + sx + vx.x, oy + sy + vx.y, oz + sz + vx.z, r, g, b, a);
                line(vc, matrix, ox + sx, oy + sy, oz + sz,
                        ox + sx + vz.x, oy + sy + vz.y, oz + sz + vz.z, r, g, b, a);
            }
        }

        private static void line(VertexConsumer vc, Matrix4f matrix,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 float r, float g, float b, float a) {
            vc.addVertex(matrix, x0, y0, z0).setColor(r, g, b, a);
            vc.addVertex(matrix, x1, y1, z1).setColor(r, g, b, a);
        }

        @Override
        public void render(MarkerEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(MarkerEffectEntity entity) {
            return null;
        }
    }
}
