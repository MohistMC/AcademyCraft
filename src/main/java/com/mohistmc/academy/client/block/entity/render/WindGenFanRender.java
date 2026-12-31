package com.mohistmc.academy.client.block.entity.render;

import com.mohistmc.academy.world.AcademyBlocks;
import com.mohistmc.academy.world.block.WindGenFan;
import com.mohistmc.academy.world.block.WindGenMain;
import com.mohistmc.academy.world.block.entity.WindGenMainBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.12.2 RenderWindGenMain：主塔满足 isFanInstalled() && noObstacle 时渲染扇叶，
 * 转速 getSpinSpeed() = complete ? 60°/s : 0。
 */
public class WindGenFanRender implements BlockEntityRenderer<WindGenMainBlockEntity> {

    public WindGenFanRender(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(WindGenMainBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        if (!be.isFanInstalled() || !be.noObstacle) return;

        Direction facing = be.getBlockState().hasProperty(WindGenMain.FACING)
                ? be.getBlockState().getValue(WindGenMain.FACING)
                : Direction.NORTH;
        BlockState fanState = AcademyBlocks.WINDGEN_FAN.get().defaultBlockState().setValue(WindGenFan.FACING, facing);

        double gameTime = be.getLevel() != null ? be.getLevel().getGameTime() + partialTick : 0;
        float angle = (float) (gameTime * be.getSpinSpeed() / 20.0);

        pose.pushPose();
        pose.translate(facing.getStepX(), 0.0, facing.getStepZ());
        if (facing.getAxis() == Direction.Axis.X) {
            pose.rotateAround(Axis.XN.rotationDegrees(angle), 0.5f, 0.5f, 0.5f);
        } else {
            pose.rotateAround(Axis.ZP.rotationDegrees(angle), 0.5f, 0.5f, 0.5f);
        }

        BakedModel bakedModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(fanState);
        RandomSource random = RandomSource.create();
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            quads.addAll(bakedModel.getQuads(fanState, direction, random));
        }
        quads.addAll(bakedModel.getQuads(fanState, null, random));

        var consumer = buffers.getBuffer(RenderType.cutout());
        for (BakedQuad quad : quads) {
            consumer.putBulkData(pose.last(), quad, 1.0f, 1.0f, 1.0f, 1.0f, packedLight, packedOverlay);
        }
        pose.popPose();
    }
}
