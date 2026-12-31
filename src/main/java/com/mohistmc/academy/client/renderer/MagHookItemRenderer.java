package com.mohistmc.academy.client.renderer;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * 1.12.2 ItemMagHook TEISRModel + BakedModelForTEISR:
 * 2D icon in GUI, maghook.obj 3D model in hands and on the ground.
 * In 1.21.1 ItemRenderer already applies the vanilla hand transform first
 * (mag_hook.json display is identity), so no extra 1.12.2 hand-space offset is added.
 */
public class MagHookItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation MODEL_OBJ =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "models/maghook.obj");
    private static final ResourceLocation MODEL_TEX =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/models/maghook.png");
    private static final ResourceLocation ICON =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/item/mag_hook.png");
    /** maghook.obj Y spans -60.37..16.02; center it around the origin before rotation. */
    private static final float CENTER_Y = 22.2f;
    /** Calibrated to the OBJ's 76.4-unit long axis for a ~0.32-block held hook. */
    private static final float FP_SCALE = 0.0042f;
    private static final float TP_SCALE = 0.0035f;
    private static final float GROUND_SCALE = 0.0030f;

    private ObjMesh mesh;

    public MagHookItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (ctx == ItemDisplayContext.GUI) {
            renderIcon(pose, buffers);
            return;
        }
        if (mesh == null) mesh = ObjMesh.load(MODEL_OBJ);
        if (mesh.isEmpty()) return;

        float scale = switch (ctx) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> FP_SCALE;
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> TP_SCALE;
            case GROUND -> GROUND_SCALE;
            default -> TP_SCALE;
        };
        pose.pushPose();
        // 1.12.2 BakedModelForTEISR: rotate(0, 90, 180) then TEISRModel scale(0.01).
        pose.mulPose(euler(0, 90, 180));
        pose.scale(scale, scale, scale);
        pose.translate(0, CENTER_Y, 0);
        VertexConsumer consumer = buffers.getBuffer(MagHookRenderType.opaqueTwoSided(MODEL_TEX));
        mesh.render(consumer, pose.last(), light, overlay);
        pose.popPose();
    }

    /** 1.12.2 mapModel(GUI, original): 2D inventory icon (textures/item/mag_hook.png). */
    private static void renderIcon(PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.text(ICON));
        Matrix4f m = pose.last().pose();
        consumer.addVertex(m, 0, 16, 0).setColor(255, 255, 255, 255).setUv(0, 1);
        consumer.addVertex(m, 16, 16, 0).setColor(255, 255, 255, 255).setUv(1, 1);
        consumer.addVertex(m, 16, 0, 0).setColor(255, 255, 255, 255).setUv(1, 0);
        consumer.addVertex(m, 0, 0, 0).setColor(255, 255, 255, 255).setUv(0, 0);
    }

    /** Exact reproduction of cn.lambdalib2.render.TransformUtils.rotateEuler (degrees). */
    private static Matrix4f euler(float xDeg, float yDeg, float zDeg) {
        double x = Math.toRadians(xDeg), y = Math.toRadians(yDeg), z = Math.toRadians(zDeg);
        double cx = Math.cos(x), sx = Math.sin(x);
        double cy = Math.cos(y), sy = Math.sin(y);
        double cz = Math.cos(z), sz = Math.sin(z);
        // LWJGL mXY is column X, row Y; Matrix4f.set takes row-major values.
        return new Matrix4f().set(
                (float) (cz * cx - sz * sy * sx), (float) (-cy * sz),
                (float) (cz * sx + sy * cx * sz), 0,
                (float) (cx * sz + cz * sy * sx), (float) (cz * cy),
                (float) (sz * sx - cz * sy * cx), 0,
                (float) (-cy * sx), (float) sy,
                (float) (cy * cx), 0,
                0, 0, 0, 1);
    }
}
