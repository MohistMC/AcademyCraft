package com.mohistmc.academy.client.block.entity.render;

import cn.lambdalib2.util.GameTimer;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.renderer.ObjMesh;
import com.mohistmc.academy.world.block.entity.WindGenMainBlockEntity;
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
 * 1.12.2 RenderWindGenMain：主塔满足 isFanInstalled() && noObstacle 时渲染扇叶，
 * 位置 (0, 0.5, 0.82)、绕 -Z 轴旋转 lastRotation，角速度 getSpinSpeed() = 60°/s。
 */
public class WindGenFanRender implements BlockEntityRenderer<WindGenMainBlockEntity> {

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "models/windgen_fan.obj");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/block/windgen_fan.png");
    private static final RenderType FAN_TYPE = RenderType.entityCutout(TEXTURE);

    private final ObjMesh fan;

    public WindGenFanRender(BlockEntityRendererProvider.Context ctx) {
        this.fan = ObjMesh.load(MODEL);
    }

    /** 旧 RenderWindGenMain：dt = lastFrame == -1 ? 0 : time - lastFrame; lastRotation += spinSpeed * dt。 */
    public static double advanceRotation(double lastRotation, double lastFrame, double time, double spinSpeed) {
        double dt = lastFrame == -1 ? 0 : time - lastFrame;
        return (lastRotation + spinSpeed * dt) % 360.0;
    }

    /** 与 blockstates/windgen_main.json 中 facing 对应的 y 旋转数值一致。 */
    public static float facingYaw(Direction facing) {
        return switch (facing) {
            case WEST -> -90f;
            case NORTH -> -180f;
            case EAST -> -270f;
            default -> 0f;
        };
    }

    @Override
    public void render(WindGenMainBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        if (!be.isFanInstalled() || !be.noObstacle || fan.isEmpty()) return;

        double time = GameTimer.getTime();
        be.lastRotation = advanceRotation(be.lastRotation, be.lastFrame, time, be.getSpinSpeed());
        be.lastFrame = time;

        Direction facing = be.getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)
                ? be.getBlockState().getValue(HorizontalDirectionalBlock.FACING)
                : Direction.NORTH;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(facingYaw(facing)));
        pose.translate(0, 0.5, 0.82);
        pose.mulPose(Axis.ZP.rotationDegrees((float) -be.lastRotation));
        fan.render(buffers.getBuffer(FAN_TYPE), pose.last(), packedLight, packedOverlay);
        pose.popPose();
    }
}
