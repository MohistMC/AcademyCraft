package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.AcademyFluids;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.block.PhaseGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 虚相位能量发生机 —— 1.12.2 TilePhaseGen extends TileGeneratorBase("phase_gen", 3, 6000, LATENCY_MK1=50)：
 * 每 tick 最多消耗 100mB 液体、按 0.5 IF/mB 发电（1000mB -> 500 IF，发电速率上限 50 IF/t）；
 * 槽 0 相位单元入、槽 1 空单元出、槽 2 能量物品输出；8000mB 液体罐（仅相位液）。
 *
 * @author Mgazul
 */
public class PhaseGenBlockEntity extends AcademyContainerBlockEntity implements IWirelessGenerator, IFluidHandler {

    public static final double MAX_STORAGE = 6000;
    /** 1.12.2 IFConstants.LATENCY_MK1. */
    public static final double BANDWIDTH = 50;
    public static final int CONSUME_PER_TICK = 100;
    public static final double GEN_PER_MB = 0.5;
    public static final int TANK_SIZE = 8000;
    public static final int PER_UNIT = 1000;
    public static final int LIQUID_IN_SLOT = 0;
    public static final int LIQUID_OUT_SLOT = 1;
    public static final int ENERGY_OUTPUT_SLOT = 2;
    public static final int SYNC_TICKS = 10;

    private double storedEnergy = 0;
    private int liquidAmount = 0;
    private int syncCooldown = SYNC_TICKS;

    public PhaseGenBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.PHASE_GEN.get(), pos, state);
        setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    // ==================== Tick ====================

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;

        // 1.12.2 TileGeneratorBase.update.
        double required = MAX_STORAGE - storedEnergy;
        storedEnergy += getGeneration(required);
        if (storedEnergy > MAX_STORAGE) storedEnergy = MAX_STORAGE;

        // 1.12.2 TilePhaseGen: sink phase unit into tank (old check: tankSize - liquidAmount > PER_UNIT).
        ItemStack stack = getItems().get(LIQUID_IN_SLOT);
        if (!stack.isEmpty() && stack.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get())
                && isOutputSlotAvailable()
                && (TANK_SIZE - liquidAmount > PER_UNIT)) {
            liquidAmount += PER_UNIT;
            stack.shrink(1);
            if (stack.isEmpty()) getItems().set(LIQUID_IN_SLOT, ItemStack.EMPTY);
            ItemStack output = getItems().get(LIQUID_OUT_SLOT);
            if (!output.isEmpty()) {
                output.grow(1);
            } else {
                getItems().set(LIQUID_OUT_SLOT, new ItemStack(AcademyItems.MATTER_UNIT_NONE.get()));
            }
            setChanged();
        }

        // 1.12.2 TilePhaseGen: charge the energy item in SLOT_OUTPUT via tryChargeStack.
        ItemStack energyItem = getItems().get(ENERGY_OUTPUT_SLOT);
        if (!energyItem.isEmpty() && EnergyItemHelper.isEnergyItem(energyItem)) {
                double cangive = Math.min(storedEnergy, getBandwidth());
            if (cangive > 0) {
                int received = EnergyItemHelper.receiveEnergy(energyItem, (int) cangive, false);
                storedEnergy -= received;
                if (received > 0) setChanged();
            }
        }

        updateWorkingState(level, pos, state);
        if (--syncCooldown <= 0) {
            syncCooldown = SYNC_TICKS;
            setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    /** 1.12.2 TilePhaseGen.getGeneration(required): maxDrain = min(100, required / 0.5) mB -> * 0.5 IF. */
    public double getGeneration(double required) {
        int maxDrain = (int) Math.min(CONSUME_PER_TICK, required / GEN_PER_MB);
        int drained = Math.min(maxDrain, liquidAmount);
        if (drained <= 0) return 0;
        liquidAmount -= drained;
        return drained * GEN_PER_MB;
    }

    private boolean isOutputSlotAvailable() {
        ItemStack output = getItems().get(LIQUID_OUT_SLOT);
        return output.isEmpty()
                || (output.is(AcademyItems.MATTER_UNIT_NONE.get()) && output.getCount() < output.getMaxStackSize());
    }

    /** Old TESR animation: idle=0, working frames 1..4. */
    private void updateWorkingState(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof PhaseGen)) return;
        int working = liquidAmount > 0 && storedEnergy < MAX_STORAGE
                ? 1 + (int) ((level.getGameTime() / 4) % 4)
                : 0;
        if (state.getValue(PhaseGen.WORKING) != working) {
            level.setBlock(pos, state.setValue(PhaseGen.WORKING, working), Block.UPDATE_CLIENTS);
        }
    }

    // ==================== IWirelessGenerator ====================

    @Override
    public double getProvidedEnergy(double req) {
        double give = Math.min(req, storedEnergy);
        storedEnergy -= give;
        if (give > 0) setChanged();
        return give;
    }

    @Override
    public double getBandwidth() {
        return BANDWIDTH;
    }

    // ==================== Accessors ====================

    public double getStoredEnergy() { return storedEnergy; }
    public int getMaxEnergy() { return (int) MAX_STORAGE; }
    public int getLiquidAmount() { return liquidAmount; }
    public int getTankSize() { return TANK_SIZE; }
    public int getProgress() { return 0; }
    public int getProcessTicks() { return 0; }

    /** 1.12.2 TilePhaseGen: generator is "working" while tank has liquid. */
    public boolean isWorking() {
        return liquidAmount > 0;
    }

    // ==================== Items ====================

    private final IItemHandler handler = new SidedItemHandler(this, new int[]{0, 1, 2}, true, true, null);

    public IItemHandler getHandlerForSide(Direction side) {
        return handler;
    }

    // ==================== IFluidHandler (old tank: only fluidImagProj) ====================

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return liquidAmount > 0
                ? new FluidStack(AcademyFluids.PHASE_LIQUID.get(), liquidAmount)
                : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return TANK_SIZE;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is(AcademyFluids.PHASE_LIQUID.get());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.is(AcademyFluids.PHASE_LIQUID.get())) return 0;
        int filled = Math.min(resource.getAmount(), TANK_SIZE - liquidAmount);
        if (filled > 0 && action.execute()) {
            liquidAmount += filled;
            setChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.is(AcademyFluids.PHASE_LIQUID.get())) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, liquidAmount);
        if (drained <= 0) return FluidStack.EMPTY;
        if (action.execute()) {
            liquidAmount -= drained;
            setChanged();
        }
        return new FluidStack(AcademyFluids.PHASE_LIQUID.get(), drained);
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("storedEnergy")) storedEnergy = tag.getDouble("storedEnergy");
        if (tag.contains("liquidAmount")) liquidAmount = tag.getInt("liquidAmount");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putDouble("storedEnergy", storedEnergy);
        tag.putInt("liquidAmount", liquidAmount);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.putDouble("storedEnergy", storedEnergy);
        tag.putInt("liquidAmount", liquidAmount);
        return tag;
    }
}
