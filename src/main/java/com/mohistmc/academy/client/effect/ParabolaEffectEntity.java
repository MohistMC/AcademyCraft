package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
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
 * 100 段、dt=0.02、speed*=0.98、vy-=1.9*dt、h=0.02、alpha=0.7*(1-idx*0.03)，
 * 不可执行时变红（canPerform=false）。
 */
public class ParabolaEffectEntity extends Entity {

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

    public static class Renderer extends EntityRenderer<ParabolaEffectEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(ParabolaEffectEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || !mc.options.getCameraType().isFirstPerson()) return;

            double prog = Math.max(0, Math.min(1, entity.chargeTicks / 20.0));
            double speedMag = Math.sin(Mth.lerp(0.4f, 1.0f, (float) prog)) * 2.5;

            Vec3 lookFix = player.getLookAngle();
            Vec3 lookRot = new Vec3(-lookFix.z, 0, lookFix.x).normalize().scale(-0.08);
            lookRot = lookRot.add(0, 1.56, 0);
            Vec3 pos = lookRot.subtract(lookFix.scale(0.12));
            Vec3 speed = lookFix.scale(speedMag);

            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, TEXTURE);
            Matrix4f matrix = poseStack.last().pose();
            float h = 0.02f;
            Vec3 prev = pos;

            for (int idx = 1; idx < 100; idx++) {
                speed = speed.scale(0.98);
                pos = pos.add(speed.scale(0.02));
                speed = new Vec3(speed.x, speed.y - 0.02 * 1.9, speed.z);
                float alpha = (float) (0.7 * (1 - idx * 0.03));
                if (alpha <= 0) break;
                float r = entity.canPerform ? 1f : 1f;
                float g = entity.canPerform ? 1f : 0.2f;
                float b = entity.canPerform ? 1f : 0.2f;
                RenderSystem.setShaderColor(r, g, b, alpha);
                BufferBuilder bb = Tesselator.getInstance().begin(
                        VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
                bb.addVertex(matrix, (float) prev.x, (float) (prev.y + h), (float) prev.z).setUv(0, 0);
                bb.addVertex(matrix, (float) prev.x, (float) (prev.y - h), (float) prev.z).setUv(0, 1);
                bb.addVertex(matrix, (float) pos.x, (float) (pos.y - h), (float) pos.z).setUv(1, 1);
                bb.addVertex(matrix, (float) pos.x, (float) (pos.y + h), (float) pos.z).setUv(1, 0);
                BufferUploader.drawWithShader(bb.buildOrThrow());
                prev = pos;
            }

            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.enableDepthTest();
        }

        @Override
        public ResourceLocation getTextureLocation(ParabolaEffectEntity entity) {
            return TEXTURE;
        }
    }
}
