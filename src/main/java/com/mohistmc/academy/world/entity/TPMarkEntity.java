package com.mohistmc.academy.world.entity;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.UUID;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Persistent teleport mark entity (old EntityMarker / EntityTPMarking). */
public class TPMarkEntity extends Entity {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/effects/glow_circle.png");

    private UUID owner;
    private double maxDistance = 30.0;

    public TPMarkEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static TPMarkEntity findMark(Level level, UUID owner) {
        AABB box = new AABB(-3e7, -3e7, -3e7, 3e7, 3e7, 3e7);
        for (TPMarkEntity e : level.getEntitiesOfClass(TPMarkEntity.class, box)) {
            if (owner.equals(e.getOwner())) return e;
        }
        return null;
    }

    public static TPMarkEntity place(ServerLevel level, EntityType<TPMarkEntity> type,
                                     ServerPlayer player, Vec3 pos, double maxDistance) {
        TPMarkEntity existing = findMark(level, player.getUUID());
        if (existing != null) existing.discard();
        TPMarkEntity mark = new TPMarkEntity(type, level);
        mark.owner = player.getUUID();
        mark.maxDistance = maxDistance;
        mark.setPos(pos.x, pos.y, pos.z);
        level.addFreshEntity(mark);
        return mark;
    }

    /** 客户端闪烁落点标记（仅本地预览，不写入存档/不同步）。 */
    public static TPMarkEntity createClientMark(Level level, EntityType<TPMarkEntity> type, Vec3 pos) {
        TPMarkEntity mark = new TPMarkEntity(type, level);
        mark.owner = new UUID(0L, 0L);
        mark.setPos(pos.x, pos.y, pos.z);
        return mark;
    }

    public UUID getOwner() {
        return owner;
    }

    public double getMaxDistance() {
        return maxDistance;
    }

    public void setMaxDistance(double distance) {
        this.maxDistance = distance;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (owner == null) discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
        maxDistance = tag.getDouble("max_distance");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("owner", owner);
        tag.putDouble("max_distance", maxDistance);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    public static class Renderer extends EntityRenderer<TPMarkEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(TPMarkEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            float pulse = 0.55f + 0.25f * (float) Math.sin((entity.tickCount + partialTick) * 0.12);
            RenderType renderType = RenderType.entityTranslucentEmissive(TEXTURE);
            VertexConsumer vc = buffer.getBuffer(renderType);
            Matrix4f matrix = poseStack.last().pose();
            poseStack.pushPose();
            poseStack.translate(0, 0.02, 0);
            float half = 0.8f;
            vc.addVertex(matrix, -half, 0, -half).setColor(0f, 0.9f, 1f, pulse)
                    .setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
            vc.addVertex(matrix, -half, 0, half).setColor(0f, 0.9f, 1f, pulse)
                    .setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
            vc.addVertex(matrix, half, 0, half).setColor(0f, 0.9f, 1f, pulse)
                    .setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
            vc.addVertex(matrix, half, 0, -half).setColor(0f, 0.9f, 1f, pulse)
                    .setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setUv2(0xF0, 0xF0).setNormal(0, 1, 0);
            poseStack.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(TPMarkEntity entity) {
            return TEXTURE;
        }
    }
}
