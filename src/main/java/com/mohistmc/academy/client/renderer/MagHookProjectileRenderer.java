package com.mohistmc.academy.client.renderer;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.entity.MagHookProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** 1.12.2 RendererMagHook: closed hook in flight, open hook when anchored. */
public class MagHookProjectileRenderer extends EntityRenderer<MagHookProjectileEntity> {

    private static final ResourceLocation MODEL_CLOSED =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "models/maghook.obj");
    private static final ResourceLocation MODEL_OPEN =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "models/maghook_open.obj");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/models/maghook.png");
    private static final float SCALE = 0.0054f;

    private ObjMesh closed;
    private ObjMesh open;

    public MagHookProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MagHookProjectileEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
        if (closed == null) closed = ObjMesh.load(MODEL_CLOSED);
        if (open == null) open = ObjMesh.load(MODEL_OPEN);
        boolean hit = entity.isHit();
        ObjMesh mesh = hit ? open : closed;
        if (mesh.isEmpty()) return;
        if (hit) entity.preRender();

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot() + 90));
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getXRot() - 90));
        poseStack.scale(SCALE, SCALE, SCALE);
        VertexConsumer consumer = buffer.getBuffer(MagHookRenderType.opaqueTwoSided(TEXTURE));
        mesh.render(consumer, poseStack.last(), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MagHookProjectileEntity entity) {
        return TEXTURE;
    }
}
