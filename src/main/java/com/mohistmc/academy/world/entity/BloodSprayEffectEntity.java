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
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 1.12.2 BloodSprayEffect / BloodSprayRenderer 1:1：血之逆流命中方块表面后
 * 附着的静态血花喷溅；按面方向定位、旋转，并按 grnd/wall 3 帧随机挑一帧。
 */
public class BloodSprayEffectEntity extends Entity implements ACEffect {

    private static final ResourceLocation[] TEX_GRND = new ResourceLocation[3];
    private static final ResourceLocation[] TEX_WALL = new ResourceLocation[3];
    private static final int MAX_TICKS = 1200;

    /** 与旧 EnumFacing.values() / 1.21 Direction.get3DDataValue() 顺序一致。 */
    private static final double[][] FACING = {
            {0, -1, 0}, {0, 1, 0},
            {0, 0, -1}, {0, 0, 1},
            {-1, 0, 0}, {1, 0, 0}
    };

    static {
        for (int i = 0; i < 3; i++) {
            TEX_GRND[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/blood_spray/grnd/" + i + ".png");
            TEX_WALL[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/blood_spray/wall/" + i + ".png");
        }
    }

    private BlockPos originPos = BlockPos.ZERO;
    private int side;
    private final int textureID = RandUtils.rangei(0, 10);
    private float size = 1.0f;
    private final float rotation = RandUtils.rangef(0f, 360f);
    private final double planeOffsetX = RandUtils.RNG.nextGaussian() * 0.15;
    private final double planeOffsetY = RandUtils.RNG.nextGaussian() * 0.15;
    private float rotationYaw;
    private float rotationPitch;

    public BloodSprayEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /** 按旧构造器计算面方向、包围盒中心偏移与尺寸。 */
    public BloodSprayEffectEntity configure(BlockPos originPos, int side) {
        this.originPos = originPos.immutable();
        this.side = side;
        this.size = RandUtils.rangef(1.1f, 1.4f) * (side == 0 || side == 1 ? 1.0f : 0.8f);

        double[] dir = FACING[Math.floorMod(side, FACING.length)];
        this.rotationYaw = (float) Math.toDegrees(Math.atan2(-dir[0], dir[2]));
        this.rotationPitch = (float) Math.toDegrees(Math.atan2(dir[1], Math.hypot(dir[0], dir[2])));

        AABB bounds = level().getBlockState(originPos).getShape(level(), originPos).bounds();
        double dx = bounds.maxX - bounds.minX;
        double dy = bounds.maxY - bounds.minY;
        double dz = bounds.maxZ - bounds.minZ;
        double xm = (bounds.minX + bounds.maxX) / 2;
        double ym = (bounds.minY + bounds.maxY) / 2;
        double zm = (bounds.minZ + bounds.maxZ) / 2;
        setPos(originPos.getX() + xm + dir[0] * 0.51 * dx,
                originPos.getY() + ym + dir[1] * 0.51 * dy,
                originPos.getZ() + zm + dir[2] * 0.51 * dz);
        return this;
    }

    public static BloodSprayEffectEntity create(Level level, EntityType<BloodSprayEffectEntity> type,
                                                BlockPos pos, int side) {
        return new BloodSprayEffectEntity(type, level).configure(pos, side);
    }

    /** 旧 BloodSprayRenderer.isWall：dir == UP || dir == DOWN 时取 wall 序列。 */
    public boolean isWall() {
        return side == 0 || side == 1;
    }

    public ResourceLocation getTexture() {
        ResourceLocation[] list = isWall() ? TEX_WALL : TEX_GRND;
        return list[Math.floorMod(textureID, list.length)];
    }

    public float getSpraySize() {
        return size;
    }

    public float getRotation() {
        return rotation;
    }

    public float getRotationYaw() {
        return rotationYaw;
    }

    public float getRotationPitch() {
        return rotationPitch;
    }

    public double getPlaneOffsetX() {
        return planeOffsetX;
    }

    public double getPlaneOffsetY() {
        return planeOffsetY;
    }

    public BlockPos getOriginPos() {
        return originPos;
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > MAX_TICKS || level().getBlockState(originPos).isAir()) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || tickCount > MAX_TICKS
                || (level() != null && level().getBlockState(originPos).isAir());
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
            EffectDrawers.register(BloodSprayEffectEntity.class, (ent, ctx) ->
                    Renderer.draw((BloodSprayEffectEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<BloodSprayEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(BloodSprayEffectEntity eff, EffectDrawCtx ctx) {
            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.bloodSpray(eff.getTexture()));
            Matrix4f matrix = ctx.pose().last().pose();
            float half = 0.5f;

            ctx.pose().pushPose();
            ctx.pose().mulPose(new Quaternionf()
                    .rotationY((float) Math.toRadians(-eff.getRotationYaw())));
            ctx.pose().mulPose(new Quaternionf()
                    .rotationX((float) Math.toRadians(-eff.getRotationPitch())));
            ctx.pose().translate((float) eff.getPlaneOffsetX(), (float) eff.getPlaneOffsetY(), 0);
            ctx.pose().scale(eff.getSpraySize(), eff.getSpraySize(), eff.getSpraySize());
            ctx.pose().mulPose(new Quaternionf()
                    .rotationZ((float) Math.toRadians(eff.getRotation())));
            matrix = ctx.pose().last().pose();

            vc.addVertex(matrix, -half, -half, 0).setColor(1, 1, 1, 1).setUv(0, 1);
            vc.addVertex(matrix, -half, half, 0).setColor(1, 1, 1, 1).setUv(0, 0);
            vc.addVertex(matrix, half, half, 0).setColor(1, 1, 1, 1).setUv(1, 0);
            vc.addVertex(matrix, half, -half, 0).setColor(1, 1, 1, 1).setUv(1, 1);
            ctx.pose().popPose();
        }

        @Override
        public void render(BloodSprayEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(BloodSprayEffectEntity entity) {
            return entity.getTexture();
        }
    }
}
