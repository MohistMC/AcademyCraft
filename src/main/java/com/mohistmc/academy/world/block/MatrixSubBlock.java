package com.mohistmc.academy.world.block;

import com.mohistmc.academy.world.AcademyBlocks;
import com.mohistmc.academy.world.block.entity.MatrixSubBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class MatrixSubBlock extends BaseEntityBlock {
    public static final MapCodec<MatrixSubBlock> CODEC = simpleCodec(MatrixSubBlock::new);

    public MatrixSubBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MatrixSubBlock> codec() {
        return CODEC;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos origin = Matrix.findOrigin(level, pos);
        if (origin == null) return InteractionResult.PASS;
        return level.getBlockState(origin).useWithoutItem(level, player, hitResult);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos neighbor, boolean p_60514_) {
        if ((block instanceof MatrixSubBlock || block instanceof Matrix) && level.getBlockState(neighbor).getBlock() instanceof AirBlock) {
            if (level.getBlockState(pos).is(AcademyBlocks.MATRIX_SUB.get())) {
                level.destroyBlock(pos, false);
            }
        }
        super.neighborChanged(state, level, pos, block, neighbor, p_60514_);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos p_153215_, BlockState p_153216_) {
        return new MatrixSubBlockEntity(p_153215_, p_153216_);
    }
}
