package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.AcademyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 虚相位能量发生机 —— 消耗 PhaseLiquid 单元产生 IF 能量,实现 IWirelessGenerator 向无线能源网络供电。
 * @author Mgazul
 */
public class PhaseGenBlockEntity extends AcademyContainerBlockEntity implements IWirelessGenerator {

    private static final int PROCESS_TICKS = 40;       // 2秒处理一个单元
    private static final int ENERGY_PER_LIQUID = 200;  // 每个液相单元产生 200 IF
    private static final double MAX_BANDWIDTH = 30;
    private static final int MAX_STORAGE = 5000;
    /** 1.12.2 TilePhaseGen.TANK_SIZE / PER_UNIT. */
    public static final int TANK_SIZE = 8000;
    public static final int PER_UNIT = 1000;
    /** 1.12.2 ContainerPhaseGen.SLOT_OUTPUT, GUI position (42, 80): charges an IF energy unit. */
    public static final int ENERGY_OUTPUT_SLOT = 2;

    private int progress = 0;
    private float storedEnergy = 0;
    private int liquidAmount = 0;

    public PhaseGenBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.PHASE_GEN.get(), pos, state);
        setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
    }

    @Override
    public int getContainerSize() {
        return 3; // 0=输入(PhaseLiquid单元), 1=输出(空单元), 2=能量单元输出
    }

    // ==================== Tick Logic ====================

    public void tick() {
        if (level == null || level.isClientSide) return;

        // 1.12.2 TilePhaseGen: fill the phase-liquid tank from input units.
        ItemStack input = getItems().get(0);
        ItemStack output = getItems().get(1);
        if (!input.isEmpty() && input.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get())
                && liquidAmount + PER_UNIT <= TANK_SIZE) {
            boolean canOutput = output.isEmpty()
                    || (output.is(AcademyItems.MATTER_UNIT_NONE.get())
                    && output.getCount() < output.getMaxStackSize());
            if (canOutput) {
                liquidAmount += PER_UNIT;
                input.shrink(1);
                if (output.isEmpty()) {
                    getItems().set(1, new ItemStack(AcademyItems.MATTER_UNIT_NONE.get()));
                } else {
                    output.grow(1);
                }
                setChanged();
            }
        }

        // 1.12.2 TilePhaseGen: convert tank liquid into IF energy over PROCESS_TICKS.
        if (liquidAmount >= PER_UNIT && storedEnergy < MAX_STORAGE) {
            progress++;
            if (progress >= PROCESS_TICKS) {
                progress = 0;
                liquidAmount -= PER_UNIT;
                storedEnergy = Math.min(MAX_STORAGE, storedEnergy + ENERGY_PER_LIQUID);
                setChanged();
            }
        } else {
            progress = 0;
        }

        chargeEnergyUnit();
    }

    /** 1.12.2 TilePhaseGen.tryChargeStack(SLOT_OUTPUT). */
    private void chargeEnergyUnit() {
        if (storedEnergy <= 0) return;
        ItemStack energyUnit = getItems().get(ENERGY_OUTPUT_SLOT);
        int amount = (int) Math.min(storedEnergy, MAX_BANDWIDTH);
        int charged = EnergyItemHelper.receiveEnergy(energyUnit, amount, false);
        if (charged > 0) {
            storedEnergy -= charged;
            setChanged();
        }
    }

    // ==================== IWirelessGenerator ====================

    @Override
    public double getProvidedEnergy(double req) {
        double give = Math.min(req, storedEnergy);
        storedEnergy -= (float) give;
        if (give > 0) setChanged();
        return give;
    }

    @Override
    public double getBandwidth() {
        return MAX_BANDWIDTH;
    }

    // ==================== Accessors ====================

    public float getStoredEnergy() { return storedEnergy; }
    public int getMaxEnergy() { return MAX_STORAGE; }
    public int getLiquidAmount() { return liquidAmount; }
    public int getTankSize() { return TANK_SIZE; }
    public int getProgress() { return progress; }
    public int getProcessTicks() { return PROCESS_TICKS; }

    /** 是否正在工作中 */
    public boolean isWorking() {
        if (getItems().isEmpty()) return false;
        ItemStack input = getItems().get(0);
        return !input.isEmpty() && input.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get());
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("progress")) progress = tag.getInt("progress");
        if (tag.contains("storedEnergy")) storedEnergy = tag.getFloat("storedEnergy");
        if (tag.contains("liquidAmount")) liquidAmount = tag.getInt("liquidAmount");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("progress", progress);
        tag.putFloat("storedEnergy", storedEnergy);
        tag.putInt("liquidAmount", liquidAmount);
    }
}
