package com.mohistmc.academy.client.entity;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.entity.CoinEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;

/** 1.12.2 RendererCoinThrowing: renders the coin item spinning relative to the thrower. */
public class CoinRenderer extends EntityRenderer<CoinEntity> {

    private static final ResourceLocation TEX_FRONT =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/item/coin_front.png");
    private static final float SCALE = 0.3f;

    public CoinRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CoinEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
        Player player = entity.getThrower();
        if (player == null) return;
        Minecraft mc = Minecraft.getInstance();
        boolean local = player == mc.player;
        if (entity.isReturning() || entity.getY() < player.getY()) return;

        double dt = System.currentTimeMillis() % 150;
        poseStack.pushPose();
        float yaw = local && mc.options.getCameraType() == CameraType.FIRST_PERSON
                ? player.getYRot() : player.yBodyRot;
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.translate(entity.isMainHand() ? -0.63 : 0.3, 0.85, 0.30);
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.translate(0.5, 0.5, 0);
        Vec3 axis = entity.getAxis();
        poseStack.mulPose(new Quaternionf().fromAxisAngleDeg(
                (float) axis.x, (float) axis.y, (float) axis.z,
                (float) (dt * 360.0 / 300.0)));
        poseStack.translate(-0.5, -0.5, 0);

        mc.getItemRenderer().renderStatic(
                new ItemStack(AcademyItems.COIN.get()),
                ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY,
                poseStack, buffer, entity.level(), 0);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(CoinEntity entity) {
        return TEX_FRONT;
    }
}
