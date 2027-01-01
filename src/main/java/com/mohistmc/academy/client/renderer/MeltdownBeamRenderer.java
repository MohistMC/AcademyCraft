package com.mohistmc.academy.client.renderer;

import com.mohistmc.academy.client.effect.MeltdownBeamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** 熔毁光束在 EffectRenderStage 透明通道统一绘制。 */
public class MeltdownBeamRenderer extends EntityRenderer<MeltdownBeamEntity> {

    private static final ResourceLocation BEAM_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("academy", "textures/effects/mdray/tile.png");

    public MeltdownBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MeltdownBeamEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
    }

    @Override
    public ResourceLocation getTextureLocation(MeltdownBeamEntity entity) {
        return BEAM_TEXTURE;
    }
}
