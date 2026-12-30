package com.mohistmc.academy.client.renderer;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.item.DeveloperPortable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** 1.12.2 ItemDeveloper TEISRModel: renders developer_portable.obj in world & hands. */
public class DeveloperPortableRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation MODEL_OBJ =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "models/developer_portable.obj");
    private static final ResourceLocation MODEL_TEX =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/models/developer_portable.png");
    private static final ResourceLocation ICON_EMPTY =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/item/developer_portable_empty.png");
    private static final ResourceLocation ICON_HALF =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/item/developer_portable_half.png");
    private static final ResourceLocation ICON_FULL =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/item/developer_portable_full.png");

    private ObjMesh mesh;

    public DeveloperPortableRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (ctx == ItemDisplayContext.GUI) {
            renderIcon(stack, pose, buffers);
            return;
        }
        if (mesh == null) mesh = ObjMesh.load(MODEL_OBJ);
        if (mesh.isEmpty()) return;

        pose.pushPose();
        switch (ctx) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.scale(0.3f, 0.3f, 0.3f);
                pose.translate(0.34f, -0.1f, -0.1f);
            }
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.scale(0.2f, 0.2f, 0.2f);
            }
            case GROUND -> {
                pose.scale(0.15f, 0.15f, 0.15f);
                pose.translate(0, 0.1f, 0);
            }
            default -> {
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.scale(0.2f, 0.2f, 0.2f);
            }
        }
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(MODEL_TEX));
        mesh.render(consumer, pose.last(), light, overlay);
        pose.popPose();
    }

    /** 2D inventory icon with energy level (old items/developer_portable_*). */
    private static void renderIcon(ItemStack stack, PoseStack pose, MultiBufferSource buffers) {
        float ratio = 1f;
        if (stack.getItem() instanceof DeveloperPortable portable && portable.getMaxEnergyStored(stack) > 0) {
            ratio = portable.getEnergyStored(stack) / (float) portable.getMaxEnergyStored(stack);
        }
        ResourceLocation icon = ratio < 0.01f ? ICON_EMPTY : ratio < 0.99f ? ICON_HALF : ICON_FULL;
        VertexConsumer consumer = buffers.getBuffer(RenderType.text(icon));
        Matrix4f m = pose.last().pose();
        consumer.addVertex(m, 0, 16, 0).setColor(255, 255, 255, 255).setUv(0, 1);
        consumer.addVertex(m, 16, 16, 0).setColor(255, 255, 255, 255).setUv(1, 1);
        consumer.addVertex(m, 16, 0, 0).setColor(255, 255, 255, 255).setUv(1, 0);
        consumer.addVertex(m, 0, 0, 0).setColor(255, 255, 255, 255).setUv(0, 0);
    }
}
