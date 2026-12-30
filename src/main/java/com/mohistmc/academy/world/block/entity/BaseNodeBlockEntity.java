package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.energy.api.block.IWirelessNode;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;

/**
 * 无线节点基类 —— 实现 IWirelessNode 接口以参与 IF 能源系统。
 * @author Mgazul
 */
public abstract class BaseNodeBlockEntity extends AcademyContainerBlockEntity implements IWirelessNode {

    private static final double DEFAULT_MAX_ENERGY = 5000;
    private static final double DEFAULT_BANDWIDTH = 50;

    private double energy = 0;
    private double maxEnergy = DEFAULT_MAX_ENERGY;
    private double bandwidth = DEFAULT_BANDWIDTH;
    private String nodeName = "Unnamed";
    private String password = "";
    private UUID ownerUUID = null;

    public BaseNodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int getContainerSize() {
        return 2;
    }

    /** 子类实现 — 返回节点等级对应的信号范围（IWirelessNode 接口） */
    @Override
    public abstract double getRange();

    /** 是否已连接到矩阵网络 */
    public boolean isConnected() {
        return false;
    }

    /** Old 1.12.2 TileNode.updateChargeIn / updateChargeOut: charge energy items in slots 0/1. */
    public static void tick(Level level, BlockPos pos, BlockState state, BaseNodeBlockEntity be) {
        if (level.isClientSide()) return;
        be.updateChargeIn();
        be.updateChargeOut();
    }

    private void updateChargeIn() {
        ItemStack stack = getItems().get(0);
        if (!EnergyItemHelper.isEnergyItem(stack)) return;
        double req = Math.min(getBandwidth(), getMaxEnergy() - energy);
        if (req <= 0) return;
        int pulled = EnergyItemHelper.extractEnergy(stack, (int) Math.ceil(req), false);
        if (pulled > 0) setEnergy(energy + pulled);
    }

    private void updateChargeOut() {
        ItemStack stack = getItems().get(1);
        if (!EnergyItemHelper.isEnergyItem(stack)) return;
        double cur = Math.min(getBandwidth(), energy);
        if (cur <= 0) return;
        int transferred = EnergyItemHelper.receiveEnergy(stack, (int) Math.floor(cur), false);
        if (transferred > 0) setEnergy(energy - transferred);
    }

    // ==================== IWirelessNode ====================

    @Override
    public double getMaxEnergy() { return maxEnergy; }

    @Override
    public double getEnergy() { return energy; }

    @Override
    public void setEnergy(double value) {
        this.energy = Math.max(0, Math.min(value, maxEnergy));
        setChanged();
        // 节流同步到客户端，最多每秒刷新一次
        if (level != null && !level.isClientSide() && level.getGameTime() % 20 == 0) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public double getBandwidth() { return bandwidth; }

    @Override
    public int getCapacity() {
        // 子类可覆盖以提供不同的负载容量
        return 10;
    }

    @Override
    public String getNodeName() { return nodeName; }

    @Override
    public String getPassword() { return password; }

    // ==================== Setters ====================

    public void setNodeName(String name) {
        this.nodeName = name;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
    public void setPassword(String password) {
        this.password = password;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
    public void setMaxEnergy(double maxEnergy) { this.maxEnergy = maxEnergy; setChanged(); }
    public void setBandwidth(double bandwidth) { this.bandwidth = bandwidth; setChanged(); }

    // ==================== Owner ====================

    public UUID getOwnerUUID() { return ownerUUID; }
    public void setOwnerUUID(UUID uuid) { this.ownerUUID = uuid; setChanged(); }

    /** 检查玩家是否为所有者 */
    public boolean isOwner(Player player) {
        return ownerUUID == null || player.getUUID().equals(ownerUUID);
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("node_energy")) energy = tag.getDouble("node_energy");
        if (tag.contains("node_maxEnergy")) maxEnergy = tag.getDouble("node_maxEnergy");
        if (tag.contains("node_bandwidth")) bandwidth = tag.getDouble("node_bandwidth");
        if (tag.contains("node_name")) nodeName = tag.getString("node_name");
        if (tag.contains("node_pass")) password = tag.getString("node_pass");
        if (tag.contains("ownerUUID")) ownerUUID = UUID.fromString(tag.getString("ownerUUID"));
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putDouble("node_energy", energy);
        tag.putDouble("node_maxEnergy", maxEnergy);
        tag.putDouble("node_bandwidth", bandwidth);
        tag.putString("node_name", nodeName);
        tag.putString("node_pass", password);
        if (ownerUUID != null) tag.putString("ownerUUID", ownerUUID.toString());
    }

    // ==================== 客户端同步 ====================

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        saveAdditional(tag, provider);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
