package com.mohistmc.academy.world.block;

import com.mohistmc.academy.advancement.AcademyAchievements;
import com.mohistmc.academy.world.AcademyFluids;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.block.entity.PhaseLiquidBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class PhaseFluidBlock extends LiquidBlock implements EntityBlock {
    public PhaseFluidBlock() {
        super(AcademyFluids.PHASE_LIQUID.get(),
                BlockBehaviour.Properties
                        .of()
                        .replaceable()
                        .noCollission()
                        .strength(100.0F)
                        .noLootTable()
                        .lightLevel((blockState -> 0)));
    }

    /** 1.12.2 BlockImagPhase.onInteract：手持 matter_unit 右键相位液方块，将手持单元转为相位液单元（不破坏方块）。 */
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(AcademyItems.MATTER_UNIT_NONE.get())) {
            if (!level.isClientSide) {
                ItemStack filled = new ItemStack(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get(), stack.getCount());
                filled.applyComponents(stack.getComponents());
                player.setItemInHand(hand, filled);
                AcademyAchievements.trigger((ServerPlayer) player, "getting_phase");
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos p_153215_, BlockState p_153216_) {
        return new PhaseLiquidBlockEntity(p_153215_, p_153216_);
    }

    public RenderShape getRenderShape(BlockState p_49232_) {
        return RenderShape.INVISIBLE;
    }

    public boolean triggerEvent(BlockState p_49226_, Level p_49227_, BlockPos p_49228_, int p_49229_, int p_49230_) {
        super.triggerEvent(p_49226_, p_49227_, p_49228_, p_49229_, p_49230_);
        BlockEntity blockentity = p_49227_.getBlockEntity(p_49228_);
        return blockentity == null ? false : blockentity.triggerEvent(p_49229_, p_49230_);
    }

    @Nullable
    public MenuProvider getMenuProvider(BlockState p_49234_, Level p_49235_, BlockPos p_49236_) {
        BlockEntity blockentity = p_49235_.getBlockEntity(p_49236_);
        return blockentity instanceof MenuProvider ? (MenuProvider) blockentity : null;
    }

    @Nullable
    protected static <E extends BlockEntity, A extends BlockEntity> BlockEntityTicker<A> createTickerHelper(BlockEntityType<A> p_152133_, BlockEntityType<E> p_152134_, BlockEntityTicker<? super E> p_152135_) {
        return p_152134_ == p_152133_ ? (BlockEntityTicker<A>) p_152135_ : null;
    }
}
