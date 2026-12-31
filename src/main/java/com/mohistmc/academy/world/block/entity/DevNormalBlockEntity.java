package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.IFEnergyStorage;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.block.IDevStructure;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DevNormalBlockEntity extends BlockEntity implements IFEnergyStorage, IDevStructure, IWirelessReceiver {
    public static final int MAX_ENERGY = 50000;
    private static final double MAX_BANDWIDTH = 50;
    private int energy = 0;
    private UUID structureId;

    public DevNormalBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.DEV_NORMAL.get(), pos, state);
    }

    @Override
    public UUID getStructureId() {
        return structureId;
    }

    @Override
    public void setStructureId(UUID structureId) {
        this.structureId = structureId;
        setChanged();
    }

    @Override
    public int getEnergyStored() {
        return energy;
    }

    @Override
    public int getMaxEnergyStored() {
        return MAX_ENERGY;
    }

    @Override
    public void setEnergy(int energy) {
        this.energy = Math.clamp(energy, 0, MAX_ENERGY);
        setChanged();
    }

    // ==================== IWirelessReceiver (1.12.2 TileDeveloper extends TileReceiverBase) ====================

    @Override
    public double getRequiredEnergy() {
        return MAX_ENERGY - energy > 0 ? 100 : 0;
    }

    @Override
    public double injectEnergy(double amt) {
        double accepted = Math.min(amt, MAX_ENERGY - energy);
        energy += (int) accepted;
        setChanged();
        return amt - accepted;
    }

    @Override
    public double pullEnergy(double amt) {
        return 0;
    }

    @Override
    public double getBandwidth() {
        return MAX_BANDWIDTH;
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("energy")) {
            this.energy = tag.getInt("energy");
        }
        if (tag.contains("structureId")) {
            this.structureId = UUID.fromString(tag.getString("structureId"));
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("energy", energy);
        if (structureId != null) {
            tag.putString("structureId", structureId.toString());
        }
    }
}
