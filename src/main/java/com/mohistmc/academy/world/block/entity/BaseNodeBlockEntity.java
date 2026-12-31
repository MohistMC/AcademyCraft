package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.energy.api.block.IWirelessNode;
import com.mohistmc.academy.energy.impl.WirelessSystem;
import com.mohistmc.academy.world.block.NodeVisualBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 无线节点基类 —— 实现 IWirelessNode 接口以参与 IF 能源系统。
 * 对齐 1.12.2 TileNode：2 槽(0 充入 / 1 充出), 每 10 tick 向周围广播状态, placerName 作为所有者。
 *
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
    private String placerName = "";
    private int updateTicker;

    /** Client-visible render flags (old TileNode.enabled/chargingIn/chargingOut). */
    public boolean enabled = false;
    public boolean chargingIn = false;
    public boolean chargingOut = false;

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
        if (level instanceof ServerLevel serverLevel) {
            return WirelessSystem.getNetwork(serverLevel, this) != null;
        }
        if (getBlockState().getBlock() instanceof NodeVisualBlock visual) {
            return getBlockState().getValue(visual.connectedProperty());
        }
        return false;
    }

    /** Old 1.12.2 TileNode.update: every 10 ticks sync to nearby clients + rebuild blockstate. */
    public static void tick(Level level, BlockPos pos, BlockState state, BaseNodeBlockEntity be) {
        if (level.isClientSide()) return;
        if (++be.updateTicker >= 10) {
            be.updateTicker = 0;
            be.enabled = blockConnected(level, be);
            be.syncToClients();
            be.updateVisualState();
        }
        be.updateChargeIn();
        be.updateChargeOut();
    }

    private static boolean blockConnected(Level level, BaseNodeBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) {
            return WirelessSystem.getNetwork(serverLevel, be) != null;
        }
        return false;
    }

    /** Old TileNode: NetworkMessage.sendToAllAround(convert(this, 20), MSG_SYNC, ...). */
    private void syncToClients() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Old 1.12.2 TileNode.rebuildBlockState: energy 0..4 -> energy, network membership -> connected. */
    private void updateVisualState() {
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof NodeVisualBlock visual)) return;
        int pct = energyBucket(energy, maxEnergy);
        BlockState updated = state
                .setValue(visual.energyProperty(), pct)
                .setValue(visual.connectedProperty(), enabled);
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        }
    }

    /** Old TileNode.rebuildBlockState: pct = min(4, round(4 * energy / maxEnergy)). */
    public static int energyBucket(double energy, double maxEnergy) {
        return (int) Math.min(4, Math.round(4 * energy / maxEnergy));
    }

    private void updateChargeIn() {
        ItemStack stack = getItems().get(0);
        if (!EnergyItemHelper.isEnergyItem(stack)) {
            chargingIn = false;
            return;
        }
        double req = Math.min(getBandwidth(), getMaxEnergy() - energy);
        if (req <= 0) {
            chargingIn = false;
            return;
        }
        int pulled = EnergyItemHelper.extractEnergy(stack, (int) req, false);
        chargingIn = pulled != 0;
        setEnergy(energy + pulled);
    }

    private void updateChargeOut() {
        ItemStack stack = getItems().get(1);
        if (!EnergyItemHelper.isEnergyItem(stack)) {
            chargingOut = false;
            return;
        }
        double cur = Math.min(getBandwidth(), getEnergy());
        if (cur <= 0) {
            chargingOut = false;
            return;
        }
        int amount = (int) cur;
        int transferred = EnergyItemHelper.receiveEnergy(stack, amount, false);
        chargingOut = transferred != 0;
        setEnergy(energy - transferred);
    }

    // ==================== Side automation ====================

    private boolean slotFilter(int slot, ItemStack stack) {
        return slot == 0 || slot == 1 ? EnergyItemHelper.isEnergyItem(stack) : false;
    }

    private final IItemHandler handlerAll = new SidedItemHandler(this,
            new int[]{0, 1}, true, true, this::slotFilter);

    public IItemHandler getHandlerForSide(Direction side) {
        return handlerAll;
    }

    // ==================== IWirelessNode ====================

    @Override
    public double getMaxEnergy() { return maxEnergy; }

    @Override
    public double getEnergy() { return energy; }

    @Override
    public void setEnergy(double value) {
        this.energy = value;
        updateVisualState();
        setChanged();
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
    }
    public void setMaxEnergy(double maxEnergy) { this.maxEnergy = maxEnergy; setChanged(); }
    public void setBandwidth(double bandwidth) { this.bandwidth = bandwidth; setChanged(); }

    // ==================== Owner (1.12.2 placerName) ====================

    public void setPlacer(Player player) {
        this.placerName = player.getScoreboardName();
        setChanged();
    }

    public String getPlacerName() { return placerName; }

    /** 检查玩家是否为所有者 */
    public boolean isOwner(Player player) {
        return player != null && placerName != null && placerName.equals(player.getScoreboardName());
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("energy")) energy = tag.getDouble("energy");
        if (tag.contains("nodeName")) nodeName = tag.getString("nodeName");
        if (tag.contains("password")) password = tag.getString("password");
        if (tag.contains("placer")) placerName = tag.getString("placer");
        if (tag.contains("enabled")) enabled = tag.getBoolean("enabled");
        if (tag.contains("chargingIn")) chargingIn = tag.getBoolean("chargingIn");
        if (tag.contains("chargingOut")) chargingOut = tag.getBoolean("chargingOut");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putDouble("energy", energy);
        tag.putString("nodeName", nodeName);
        tag.putString("password", password);
        tag.putString("placer", placerName);
    }

    // ==================== 客户端同步 ====================

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.putBoolean("enabled", enabled);
        tag.putBoolean("chargingIn", chargingIn);
        tag.putBoolean("chargingOut", chargingOut);
        tag.putDouble("energy", energy);
        tag.putString("nodeName", nodeName);
        tag.putString("password", password);
        tag.putString("placer", placerName);
        return tag;
    }
}
