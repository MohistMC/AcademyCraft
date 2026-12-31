package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.capability.IFEnergyStorage;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.world.AcademyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 太阳能发电机 —— 1.12.2 TileSolarGen extends TileGeneratorBase("solar_generator", 1, 1000, LATENCY_MK2=100)：
 * 白天 [0,12500] 且 pos.up() 可见天空才发电，晴天 3 IF/t、雨天 0.6 IF/t；每 tick 用 min(能量, 带宽) 给槽 0 充能。
 *
 * @author Mgazul
 */
public class SolarGenBlockEntity extends AcademyContainerBlockEntity
        implements IFEnergyStorage, IWirelessGenerator {

    public static final double MAX_STORAGE = 1000;
    /** 1.12.2 IFConstants.LATENCY_MK2. */
    public static final double BANDWIDTH = 100;
    public static final double STRONG_RATE = 3.0;
    public static final double WEAK_RATE = 0.6;

    private double storedEnergy = 0;
    private int updateTicker = 20;

    public SolarGenBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.SOLAR_GEN.get(), pos, state);
        setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;

        // 1.12.2 TileGeneratorBase.update: generate into buffer every tick.
        double required = MAX_STORAGE - storedEnergy;
        storedEnergy += getGeneration(required);
        if (storedEnergy > MAX_STORAGE) storedEnergy = MAX_STORAGE;

        // 1.12.2 TileSolarGen.update: tryChargeStack(SLOT_BATTERY) every tick regardless of daytime.
        ItemStack battery = getItems().getFirst();
        if (!battery.isEmpty() && EnergyItemHelper.isEnergyItem(battery)) {
            double cangive = Math.min(storedEnergy, getBandwidth());
            if (cangive > 0) {
                int ret = EnergyItemHelper.receiveEnergy(battery, (int) cangive, false);
                storedEnergy -= ret;
            }
        }

        if (--updateTicker <= 0) {
            updateTicker = 20;
            setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    /** 1.12.2 TileSolarGen.getGeneration(required). */
    public double getGeneration(double required) {
        double brightLev = canGenerate() ? 1.0 : 0.0;
        if (level != null && level.isRaining()) brightLev *= 0.2;
        return Math.min(required, brightLev * 3.0);
    }

    /** 1.12.2 TileSolarGen.canGenerate(): daytime [0,12500] and canSeeSky(pos.up()). */
    public boolean canGenerate() {
        if (level == null) return false;
        long time = level.getDayTime() % 24000;
        return time >= 0 && time <= 12500 && level.canSeeSky(worldPosition.above());
    }

    // ==================== IFEnergyStorage ====================

    @Override
    public int getEnergyStored() { return (int) storedEnergy; }

    @Override
    public int getMaxEnergyStored() { return (int) MAX_STORAGE; }

    @Override
    public void setEnergy(int energy) {
        this.storedEnergy = Math.min(MAX_STORAGE, Math.max(0, energy));
        setChanged();
    }

    public double getStoredEnergy() { return storedEnergy; }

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

    // ==================== Items ====================

    private final IItemHandler handler = new SidedItemHandler(this, new int[]{0}, true, true, null);

    public IItemHandler getHandlerForSide(Direction side) {
        return handler;
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("storedEnergy")) {
            this.storedEnergy = tag.getDouble("storedEnergy");
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putDouble("storedEnergy", storedEnergy);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.putDouble("storedEnergy", storedEnergy);
        return tag;
    }

    // ==================== Solar State ====================

    public double getGenerationRate() {
        return switch (getStatus()) {
            case STRONG -> STRONG_RATE;
            case WEAK -> WEAK_RATE;
            case STOPPED -> 0.0;
        };
    }

    /** 1.12.2 TileSolarGen.SolarStatus enum order: STOPPED, WEAK, STRONG (atlas row index order). */
    public enum SolarStatus { STOPPED, WEAK, STRONG }

    public SolarStatus getStatus() {
        if (level == null) return SolarStatus.STOPPED;
        if (canGenerate()) {
            return level.isRaining() ? SolarStatus.WEAK : SolarStatus.STRONG;
        }
        return SolarStatus.STOPPED;
    }
}
