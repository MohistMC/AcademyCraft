package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.IFEnergyStorage;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.block.WindGenBase;
import com.mohistmc.academy.world.block.WindGenBaseSubBlock;
import com.mohistmc.academy.world.block.WindGenPillar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 风力发电机主塔 —— 对齐 1.12.2 TileWindGenMain：
 * 1 槽(仅接受 windgen_fan), 每 10 tick 判定结构完整性 + 15x15 无障碍, 每 20 tick 同步槽位。
 */
public class WindGenMainBlockEntity extends AcademyContainerBlockEntity implements IFEnergyStorage {

    public static final int MIN_PILLARS = 8;
    public static final int MAX_PILLARS = 40;

    /** Structural completeness (old TileWindGenMain.complete). */
    public boolean complete;
    /** Old TileWindGenMain.noObstacle. */
    public boolean noObstacle;
    /** Old TileWindGenMain.lastFrame / lastRotation (client fan animation). */
    public double lastFrame = -1;
    public double lastRotation;

    private int updateWait;
    private int updateWait2;

    public WindGenMainBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.WINDGEN_MAIN.get(), pos, state);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, WindGenMainBlockEntity be) {
        be.tick(level, pos);
    }

    private void tick(Level level, BlockPos pos) {
        if (++updateWait >= 10) {
            updateWait = 0;
            complete = isCompleteStructure();
            noObstacle = complete && isNoObstacle();
        }
        if (!level.isClientSide() && ++updateWait2 >= 20) {
            updateWait2 = 0;
            setChanged();
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public boolean isFanInstalled() {
        ItemStack stack = getItems().get(0);
        return stack.is(AcademyItems.WINDGEN_FAN.get());
    }

    /** Old getSpinSpeed: degree per second, 60 when structurally complete. */
    public double getSpinSpeed() {
        return complete ? 60.0 : 0.0;
    }

    /** Old TileWindGenMain.isCompleteStructure: scan down for base with >=8 pillars (<=40). */
    public boolean isCompleteStructure() {
        if (level == null) return false;
        int x = worldPosition.getX();
        int z = worldPosition.getZ();
        int pillars = 0;
        int state = 1;
        for (int y = worldPosition.getY() - 1; y >= level.getMinBuildHeight(); --y) {
            Block block = level.getBlockState(new BlockPos(x, y, z)).getBlock();
            if (state == 1) {
                if (block instanceof WindGenPillar) {
                    pillars++;
                    if (pillars > MAX_PILLARS) break;
                } else if (block instanceof WindGenBase || block instanceof WindGenBaseSubBlock) {
                    state = 2;
                    break;
                } else {
                    state = 3;
                    break;
                }
            }
        }
        return state == 2 && pillars >= MIN_PILLARS;
    }

    /** Old TileWindGenMain.isNoObstacle: 15x15 plane at dy=-1 (excluding center) must be AIR. */
    public boolean isNoObstacle() {
        if (level == null) return false;
        BlockPos origin = worldPosition;
        for (int i = -7; i <= 7; i++) {
            for (int j = -7; j <= 7; j++) {
                if (i == 0 && j == 0) continue;
                BlockPos p = origin.offset(i, -1, j);
                if (!level.getBlockState(p).isAir()) return false;
            }
        }
        return true;
    }

    // ==================== Side automation ====================

    private boolean slotFilter(int slot, ItemStack stack) {
        return slot == 0 && stack.is(AcademyItems.WINDGEN_FAN.get());
    }

    private final IItemHandler handler = new SidedItemHandler(this, new int[]{0}, true, true, this::slotFilter);

    public IItemHandler getHandlerForSide(Direction side) {
        return handler;
    }

    // ==================== IFEnergyStorage (delegates to base) ====================

    @Override
    public int getEnergyStored() {
        WindGenBaseBlockEntity base = findBase();
        return base != null ? base.getEnergyStored() : 0;
    }

    @Override
    public int getMaxEnergyStored() {
        WindGenBaseBlockEntity base = findBase();
        return base != null ? base.getMaxEnergyStored() : 0;
    }

    @Override
    public void setEnergy(int energy) {
        WindGenBaseBlockEntity base = findBase();
        if (base != null) {
            base.setEnergy(energy);
        }
    }

    public WindGenBaseBlockEntity findBase() {
        if (level == null) return null;
        BlockPos pos = getBlockPos();
        for (int i = 1; i < 200; i++) {
            BlockPos below = pos.below(i);
            BlockEntity be = level.getBlockEntity(below);
            if (be instanceof WindGenBaseBlockEntity base) {
                return base;
            }
            Block block = level.getBlockState(below).getBlock();
            if (!(block instanceof WindGenPillar) && !(block instanceof WindGenBase) && !(block instanceof WindGenBaseSubBlock)) {
                break;
            }
        }
        return null;
    }
}
