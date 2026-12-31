package com.mohistmc.academy.world.item;

import com.mohistmc.academy.world.AcademyBlocks;
import com.mohistmc.academy.world.AcademyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MatterUnitPhaseLiquid extends AcademyItem {
    public MatterUnitPhaseLiquid() {
        super(new Properties().stacksTo(16));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        if (!level.mayInteract(player, clickedPos)) {
            return InteractionResult.PASS;
        }
        BlockPos placePos = level.getBlockState(clickedPos).canBeReplaced()
                ? clickedPos
                : clickedPos.relative(context.getClickedFace());
        BlockState placeState = level.getBlockState(placePos);
        if (!placeState.isAir() && !placeState.canBeReplaced()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(placePos, AcademyBlocks.PHASE_LIQUID.get().defaultBlockState(), 3);
            level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!player.isCreative()) {
                ItemStack remaining = context.getItemInHand().copy();
                remaining.shrink(1);
                player.setItemInHand(context.getHand(), remaining.isEmpty() ? ItemStack.EMPTY : remaining);
                ItemStack emptyStack = new ItemStack(AcademyItems.MATTER_UNIT_NONE.get());
                if (!player.addItem(emptyStack)) {
                    player.drop(emptyStack, false);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player);
        if (hitResult.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hitResult.getBlockPos();
            if (!level.mayInteract(player, pos)) {
                return InteractionResultHolder.pass(stack);
            }
            BlockPos placePos = level.getBlockState(pos).canBeReplaced()
                    ? pos
                    : pos.relative(hitResult.getDirection());
            BlockState placeState = level.getBlockState(placePos);
            if (placeState.isAir() || placeState.canBeReplaced()) {
                if (!level.isClientSide) {
                    level.setBlock(placePos, AcademyBlocks.PHASE_LIQUID.get().defaultBlockState(), 3);
                    level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (!player.isCreative()) {
                        stack.shrink(1);
                        ItemStack emptyStack = new ItemStack(AcademyItems.MATTER_UNIT_NONE.get());
                        if (!player.addItem(emptyStack)) {
                            player.drop(emptyStack, false);
                        }
                    }
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    private BlockHitResult getPlayerPOVHitResult(Level level, Player player) {
        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 viewVec = player.getViewVector(1.0F);
        double reach = player.blockInteractionRange();
        Vec3 endPos = eyePos.add(viewVec.x * reach, viewVec.y * reach, viewVec.z * reach);

        return level.clip(new ClipContext(
                eyePos, endPos,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
    }
}
