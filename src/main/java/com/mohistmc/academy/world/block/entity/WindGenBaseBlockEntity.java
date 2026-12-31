package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.capability.IFEnergyStorage;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.AcademyBlocks;
import com.mohistmc.academy.world.block.WindGenBase;
import com.mohistmc.academy.world.block.WindGenMain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * 风力发电机基座 —— 对齐 1.12.2 TileWindGenBase：
 * 1 槽能源物品, 储能 20000, 带宽 MK3=300, 发电 = lerp(0.5,1,clamp((mainY-70)/90))*15,
 * 每 10 tick 扫描塔结构(BASE_ONLY / NO_TOP / COMPLETE / COMPLETE_NOT_WORKING)。
 */
public class WindGenBaseBlockEntity extends AcademyContainerBlockEntity
        implements IFEnergyStorage, IWirelessGenerator {

    public static final int MIN_PILLARS = 8;
    public static final int MAX_PILLARS = 40;
    public static final double MAX_GENERATION_SPEED = 15.0;
    public static final double MAX_STORAGE = 20000;
    public static final double BANDWIDTH = 300;

    public enum Completeness {
        BASE_ONLY, NO_TOP, COMPLETE, COMPLETE_NOT_WORKING
    }

    private double storedEnergy = 0.0;
    private Completeness completeness = Completeness.BASE_ONLY;
    @Nullable
    private BlockPos mainPos;
    private int scanTicker;
    private int syncTicker;

    public WindGenBaseBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.WINDGEN_BASE.get(), pos, state);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, WindGenBaseBlockEntity be) {
        if (level.isClientSide()) return;

        double required = MAX_STORAGE - be.storedEnergy;
        be.storedEnergy += be.getGeneration(required);
        if (be.storedEnergy > MAX_STORAGE) be.storedEnergy = MAX_STORAGE;

        if (++be.scanTicker >= 10) {
            be.scanTicker = 0;
            be.updateMainTile(level, pos);
        }

        be.updateChargeOut();

        if (++be.syncTicker >= 20) {
            be.syncTicker = 0;
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    /** Old TileWindGenBase.updateMainTile. */
    private void updateMainTile(Level level, BlockPos pos) {
        int pillars = 0;
        BlockPos foundMain = null;
        Completeness comp = Completeness.BASE_ONLY;
        boolean finished = false;

        int top = level.getMaxBuildHeight();
        for (int y = pos.getY() + 2; y < top; y++) {
            BlockPos p = new BlockPos(pos.getX(), y, pos.getZ());
            BlockState st = level.getBlockState(p);
            if (st.is(AcademyBlocks.WINDGEN_PILLAR.get())) {
                pillars++;
                if (pillars > MAX_PILLARS) {
                    comp = Completeness.NO_TOP;
                    finished = true;
                    break;
                }
            } else if (st.getBlock() instanceof WindGenMain) {
                BlockEntity be = level.getBlockEntity(p);
                if (be instanceof WindGenMainBlockEntity && pillars >= MIN_PILLARS) {
                    foundMain = p;
                    comp = Completeness.COMPLETE;
                } else {
                    comp = Completeness.NO_TOP;
                }
                finished = true;
                break;
            } else {
                comp = pillars < MIN_PILLARS ? Completeness.BASE_ONLY : Completeness.NO_TOP;
                finished = true;
                break;
            }
        }
        if (!finished) {
            comp = pillars < MIN_PILLARS ? Completeness.BASE_ONLY : Completeness.NO_TOP;
        }

        this.mainPos = foundMain;
        if (this.completeness != comp) {
            this.completeness = comp;
            BlockState state = getBlockState();
            if (state.getBlock() instanceof WindGenBase && state.hasProperty(WindGenBase.ENABLE)) {
                level.setBlock(worldPosition, state.setValue(WindGenBase.ENABLE, comp == Completeness.COMPLETE), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Old TileWindGenBase.getSimulatedGeneration. */
    public double getSimulatedGeneration() {
        return shouldGenerate() && mainPos != null ? simulatedGenerationForHeight(mainPos.getY()) : 0.0;
    }

    /** Old: lerp(0.5, 1, clamp01((mainY - 70) / 90)) * 15. */
    public static double simulatedGenerationForHeight(int mainY) {
        double heightFactor = lerp(0.5, 1.0, clampd(0.0, 1.0, (mainY - 70.0) / 90.0));
        return heightFactor * MAX_GENERATION_SPEED;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double clampd(double min, double max, double v) {
        return Math.max(min, Math.min(max, v));
    }

    private boolean shouldGenerate() {
        if (completeness != Completeness.COMPLETE || mainPos == null) return false;
        if (level == null) return false;
        BlockEntity be = level.getBlockEntity(mainPos);
        if (!(be instanceof WindGenMainBlockEntity main)) return false;
        return main.noObstacle && main.isFanInstalled();
    }

    public double getGeneration(double required) {
        return Math.min(required, getSimulatedGeneration());
    }

    /** Old TileGeneratorBase.tryChargeStack. */
    private void updateChargeOut() {
        ItemStack stack = getItems().get(0);
        if (!EnergyItemHelper.isEnergyItem(stack)) return;
        double cangive = Math.min(storedEnergy, getBandwidth());
        int amount = (int) cangive;
        if (amount <= 0) return;
        int accepted = EnergyItemHelper.receiveEnergy(stack, amount, false);
        if (accepted > 0) {
            storedEnergy -= accepted;
            setChanged();
        }
    }

    public boolean isComplete() {
        return completeness == Completeness.COMPLETE;
    }

    /** Old TileWindGenBase.getCompleteness: COMPLETE degrades to COMPLETE_NOT_WORKING. */
    public Completeness getCompleteness() {
        if (level != null && level.isClientSide()) {
            return completeness;
        }
        if (completeness == Completeness.COMPLETE) {
            return shouldGenerate() ? Completeness.COMPLETE : Completeness.COMPLETE_NOT_WORKING;
        }
        return completeness;
    }

    // ==================== Side automation ====================

    private boolean slotFilter(int slot, ItemStack stack) {
        return EnergyItemHelper.isEnergyItem(stack);
    }

    private final IItemHandler handler = new SidedItemHandler(this, new int[]{0}, true, true, this::slotFilter);

    public IItemHandler getHandlerForSide(Direction side) {
        return handler;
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

    // ==================== IFEnergyStorage ====================

    @Override
    public int getEnergyStored() {
        return (int) storedEnergy;
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) MAX_STORAGE;
    }

    @Override
    public void setEnergy(int energy) {
        this.storedEnergy = Math.min(MAX_STORAGE, Math.max(0, energy));
        setChanged();
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("energy")) storedEnergy = tag.getDouble("energy");
        if (tag.contains("completeness")) {
            int ordinal = tag.getInt("completeness");
            Completeness[] values = Completeness.values();
            completeness = ordinal >= 0 && ordinal < values.length ? values[ordinal] : Completeness.BASE_ONLY;
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putDouble("energy", storedEnergy);
        tag.putInt("completeness", getCompleteness().ordinal());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.putDouble("energy", storedEnergy);
        tag.putInt("completeness", getCompleteness().ordinal());
        return tag;
    }
}
