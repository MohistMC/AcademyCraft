package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.IFEnergyStorage;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.energy.IFConstants;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.network.OpenDevGuiPacket;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.block.IDevStructure;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * 能力开发机方块实体基类 —— 对齐 1.12.2 TileDeveloper：
 * 2 槽内部库存(无界面)、储能 50000/200000、带宽 MK2=100/MK3=300、占用者(user)互斥、
 * 每 20 tick 同步 user 到周围客户端。
 */
public abstract class DevMachineBlockEntity extends AcademyContainerBlockEntity
        implements IFEnergyStorage, IWirelessReceiver, IDevStructure {

    private static final int SYNC_TICKS = 20;

    protected final DevMachineType machineType;
    protected double energy = 0;
    private String userName = null;
    private UUID structureId;
    private int syncTicker;

    protected DevMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, DevMachineType machineType) {
        super(type, pos, state);
        this.machineType = machineType;
        setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
    }

    @Override
    public int getContainerSize() {
        return 2;
    }

    public DevMachineType getMachineType() {
        return machineType;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, DevMachineBlockEntity be) {
        if (level.isClientSide()) return;
        if (++be.syncTicker >= SYNC_TICKS) {
            be.syncTicker = 0;
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    // ==================== User occupancy (1.12.2 TileDeveloper.user) ====================

    @Nullable
    public String getUserName() {
        return userName;
    }

    public boolean isUser(Player player) {
        return player != null && userName != null && userName.equals(player.getScoreboardName());
    }

    /** Old TileDeveloper.use: replaces current user, then opens the developer GUI. */
    public boolean use(ServerPlayer player) {
        if (userName != null) {
            userName = null;
        }
        userName = player.getScoreboardName();
        setChanged();
        PacketDistributor.sendToPlayer(player, new OpenDevGuiPacket(
                machineType.ordinal(), getEnergyStored(), getMaxEnergyStored(), Optional.of(worldPosition)));
        return true;
    }

    /** Old TileDeveloper.unuse(player): only clears when that player is the current user. */
    public void unuse(Player player) {
        if (player != null && userName != null && userName.equals(player.getScoreboardName())) {
            userName = null;
            setChanged();
        }
    }

    // ==================== Side automation ====================

    private final IItemHandler handler = new SidedItemHandler(this, new int[]{0, 1}, true, true, null);

    public IItemHandler getHandlerForSide(Direction side) {
        return handler;
    }

    // ==================== IDevStructure ====================

    @Override
    public UUID getStructureId() {
        return structureId;
    }

    @Override
    public void setStructureId(UUID structureId) {
        this.structureId = structureId;
        setChanged();
    }

    // ==================== IFEnergyStorage ====================

    @Override
    public int getEnergyStored() {
        return (int) energy;
    }

    @Override
    public int getMaxEnergyStored() {
        return machineType.energy;
    }

    @Override
    public void setEnergy(int energy) {
        this.energy = Math.max(0, Math.min(machineType.energy, energy));
        setChanged();
    }

    // ==================== IWirelessReceiver (1.12.2 TileReceiverBase) ====================

    @Override
    public double getRequiredEnergy() {
        return machineType.energy - energy;
    }

    @Override
    public double injectEnergy(double amt) {
        double give = Math.max(0, Math.min(amt, machineType.energy - energy));
        energy += give;
        if (give > 0) setChanged();
        return amt - give;
    }

    @Override
    public double pullEnergy(double amt) {
        double a = Math.min(amt, energy);
        energy -= a;
        if (a > 0) setChanged();
        return a;
    }

    @Override
    public double getBandwidth() {
        return bandwidthFor(machineType);
    }

    /** 1.12.2 DeveloperType: NORMAL uses MK2 (100), ADVANCED uses MK3 (300). */
    public static double bandwidthFor(DevMachineType type) {
        return switch (type) {
            case NORMAL -> IFConstants.LATENCY_MK2;
            case ADVANCED -> IFConstants.LATENCY_MK3;
            default -> IFConstants.LATENCY_MK1;
        };
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("energy")) energy = tag.getDouble("energy");
        if (tag.contains("structureId")) structureId = UUID.fromString(tag.getString("structureId"));
        if (tag.contains("user")) userName = tag.getString("user");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putDouble("energy", energy);
        if (structureId != null) tag.putString("structureId", structureId.toString());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.putDouble("energy", energy);
        if (userName != null) tag.putString("user", userName);
        return tag;
    }
}
