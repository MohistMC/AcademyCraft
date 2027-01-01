package com.mohistmc.academy.client.block.entity.render;

import cn.lambdalib2.util.GameTimer;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.renderer.ObjMesh;
import com.mohistmc.academy.world.block.entity.MatrixBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/**
 * 1.12.2 RenderMatrix.drawShields 1:1：装齐 3 块约束板且核心等级 > 0 时，
 * 绘制 3 片绕 Y 轴匀速旋转并正弦上下浮动的护盾（g Shield 分组）。
 * 基座 Main/Core 由 matrix_base.obj 静态模型绘制，避免与动态护盾重叠。
 */
public class MatrixShieldRender implements BlockEntityRenderer<MatrixBlockEntity> {

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "models/matrix.obj");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/block/matrix.png");
    private static final RenderType RENDER_TYPE = RenderType.entitySolid(TEXTURE);

    private final ObjMesh model;

    public MatrixShieldRender(BlockEntityRendererProvider.Context ctx) {
        this.model = ObjMesh.load(MODEL);
    }

    /** 旧 RenderMatrix.drawShields：plateCount == 3 && coreLevel > 0 时 3 片，否则 0。 */
    public static int shieldCount(int plateCount, int coreLevel) {
        return plateCount == 3 && coreLevel > 0 ? 3 : 0;
    }

    /** 旧 RenderMatrix.drawShields：phase = (time * 50) % 360, dtheta = 360 / plateCount。 */
    public static double shieldAngle(double timeSeconds, int plate, int plateCount) {
        double dtheta = 360.0 / plateCount;
        double phase = (timeSeconds * 50.0) % 360;
        return phase + dtheta * plate;
    }

    /** 旧 RenderMatrix.drawShields：floatHeight = 0.1, htPhaseOff = 40.0。 */
    public static double shieldFloatHeight(double timeSeconds, int plate) {
        return 0.1 * Math.sin(timeSeconds * 1.111 + 40.0 * plate);
    }

    /** 与 blockstates/matrix.json 中 facing 对应的 y 旋转数值一致。 */
    public static float facingYaw(Direction facing) {
        return switch (facing) {
            case EAST -> 90f;
            case SOUTH -> 180f;
            case WEST -> 270f;
            default -> 0f;
        };
    }

    @Override
    public void render(MatrixBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        int plateCount = shieldCount(be.getPlateCount(), be.getCoreLevel());
        if (plateCount == 0 || model.isEmpty()) return;

        Direction facing = be.getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)
                ? be.getBlockState().getValue(HorizontalDirectionalBlock.FACING)
                : Direction.NORTH;
        double time = GameTimer.getTime();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(facingYaw(facing)));
        for (int i = 0; i < plateCount; i++) {
            pose.pushPose();
            pose.translate(0, shieldFloatHeight(time, i), 0);
            pose.mulPose(Axis.YP.rotationDegrees((float) shieldAngle(time, i, plateCount)));
            model.renderPart(buffers.getBuffer(RENDER_TYPE), pose.last(), packedLight, packedOverlay, "Shield");
            pose.popPose();
        }
        pose.popPose();
    }
}
