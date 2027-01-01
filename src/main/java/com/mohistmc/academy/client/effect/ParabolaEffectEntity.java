package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 1.12.2 ParabolaEffect/ParabolaRenderer 1:1（第一人称相机空间抛物线预览）：
 * 实体逐 tick 跟随玩家位置作为局部原点；100 顶点、99 段、dt=0.02、speed*=0.98、
 * vy-=1.9*dt、h=0.02、alpha=0.7*(1-idx*0.03)，不可执行时变红（canPerform=false）。
 */
public class ParabolaEffectEntity extends Entity implements ACEffect {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/glow_line.png");

    private int chargeTicks;
    private boolean canPerform = true;

    public ParabolaEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void setState(int chargeTicks, boolean canPerform) {
        this.chargeTicks = chargeTicks;
        this.canPerform = canPerform;
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && level() == player.level()) {
            // 旧 ParabolaEffect.onUpdate：setPosition(player.posX, player.posY, player.posZ)
            setPos(player.getX(), player.getY(), player.getZ());
            xOld = getX();
            yOld = getY();
            zOld = getZ();
        }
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
            EffectDrawers.register(ParabolaEffectEntity.class, (ent, ctx) ->
                    Renderer.draw((ParabolaEffectEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<ParabolaEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(ParabolaEffectEntity entity, EffectDrawCtx ctx) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || !mc.options.getCameraType().isFirstPerson()) return;

            double prog = Math.max(0, Math.min(1, entity.chargeTicks / 20.0));
            double speedMag = Math.sin(Mth.lerp(0.4f, 1.0f, (float) prog)) * 2.5;

            Vec3 lookFix = player.getLookAngle();
            // 旧 lookRot = (lookFix.x, 0, lookFix.z).rotateYaw(90).normalize() * -0.08；
            // 1.12.2 Vec3d.rotateYaw 以弧度计参，故此处按 90 弧度 1:1 复现
            double c = Math.cos(90.0);
            double s = Math.sin(90.0);
            Vec3 lookRot = new Vec3(lookFix.x * c + lookFix.z * s, 0,
                    lookFix.z * c - lookFix.x * s).normalize().scale(-0.08);
            lookRot = lookRot.add(0, 1.56, 0);
            Vec3 pos = lookRot.subtract(lookFix.scale(0.12));
            Vec3 speed = lookFix.scale(speedMag);

            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.parabola(TEXTURE));
            Matrix4f matrix = ctx.pose().last().pose();
            float h = 0.02f;
            int r = entity.canPerform ? 255 : 255;
            int g = entity.canPerform ? 255 : 51;
            int b = entity.canPerform ? 255 : 51;

            Vec3 prev = pos;
            for (int idx = 1; idx < 100; idx++) {
                speed = speed.scale(0.98);
                pos = pos.add(speed.scale(0.02));
                speed = new Vec3(speed.x, speed.y - 0.02 * 1.9, speed.z);
                float alpha = (float) (0.7 * (1 - idx * 0.03));
                if (alpha <= 0) break;
                int a = (int) (alpha * 255);
                vc.addVertex(matrix, (float) prev.x, (float) (prev.y + h), (float) prev.z)
                        .setUv(0, 0).setColor(r, g, b, a);
                vc.addVertex(matrix, (float) prev.x, (float) (prev.y - h), (float) prev.z)
                        .setUv(0, 1).setColor(r, g, b, a);
                vc.addVertex(matrix, (float) pos.x, (float) (pos.y - h), (float) pos.z)
                        .setUv(1, 1).setColor(r, g, b, a);
                vc.addVertex(matrix, (float) pos.x, (float) (pos.y + h), (float) pos.z)
                        .setUv(1, 0).setColor(r, g, b, a);
                prev = pos;
            }
        }

        @Override
        public void render(ParabolaEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(ParabolaEffectEntity entity) {
            return TEXTURE;
        }
    }
}
