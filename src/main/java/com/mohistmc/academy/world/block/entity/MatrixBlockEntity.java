package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.energy.api.block.IWirelessMatrix;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.AcademyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 无线矩阵方块实体 —— 无线能源网络的核心,实现 IWirelessMatrix 接口以参与 IF 能源系统。
 * 对齐 1.12.2 TileMatrix：4 槽容器(0-2 约束板, 3 矩阵核心), 每槽上限 1。
 *
 * @author Mgazul
 */
public class MatrixBlockEntity extends AcademyContainerBlockEntity implements IWirelessMatrix {

    public static final int PLATE_SLOTS = 3;
    public static final int SLOT_CORE = 3;
    public static final int SIZE = 4;

    private String ssid = "";
    private String password = "";
    private String placerName = "";
    private boolean initialized = false;
    private int updateTicker;

    public MatrixBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.MATRIX.get(), pos, state);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    // ==================== 1.12.2 TileMatrix logic ====================

    public int getPlateCount() {
        int count = 0;
        for (int i = 0; i < PLATE_SLOTS; i++) {
            if (!getItems().get(i).isEmpty()) count++;
        }
        return count;
    }

    /** Old: getStackInSlot(3).getItemDamage() + 1, 0 when no core. */
    public int getCoreLevel() {
        ItemStack core = getItems().get(SLOT_CORE);
        if (core.is(AcademyItems.MAT_CORE_0.get())) return 1;
        if (core.is(AcademyItems.MAT_CORE_1.get())) return 2;
        if (core.is(AcademyItems.MAT_CORE_2.get())) return 3;
        return 0;
    }

    public boolean isWorking() {
        return getCoreLevel() > 0 && getPlateCount() == PLATE_SLOTS;
    }

    @Override
    public int getCapacity() {
        return isWorking() ? capacityForLevel(getCoreLevel()) : 0;
    }

    @Override
    public double getBandwidth() {
        return isWorking() ? bandwidthForLevel(getCoreLevel()) : 0;
    }

    @Override
    public double getRange() {
        return isWorking() ? rangeForLevel(getCoreLevel()) : 0;
    }

    /** Old TileMatrix.getCapacity: 8L (L = core level 1..3). */
    public static int capacityForLevel(int level) {
        return 8 * level;
    }

    /** Old TileMatrix.getBandwidth: 60L^2. */
    public static double bandwidthForLevel(int level) {
        return level * level * 60.0;
    }

    /** Old TileMatrix.getRange: 24*sqrt(L). */
    public static double rangeForLevel(int level) {
        return 24.0 * Math.sqrt(level);
    }

    // ==================== 自定义属性 ====================

    public String getSSID() { return ssid; }
    public void setSSID(String ssid) { this.ssid = ssid; setChanged(); }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; setChanged(); }

    // ==================== Owner (1.12.2 uses placer name string) ====================

    public void setPlacer(Player player) {
        this.placerName = player.getScoreboardName();
        setChanged();
    }

    public String getPlacerName() { return placerName; }

    public boolean isOwner(Player player) {
        return player != null && placerName != null && placerName.equals(player.getScoreboardName());
    }

    // ==================== Initialization ====================

    public boolean isInitialized() { return initialized; }
    public void setInitialized(boolean init) { this.initialized = init; setChanged(); }

    /** 1.12.2 TileMatrix.update: 每 15 tick 调用一次 sync()，向周围广播 plateCount 与 placerName。 */
    public void serverTick() {
        if (++updateTicker >= 15) {
            updateTicker = 0;
            sync();
        }
    }

    /** 1.12.2 TileMatrix.sync: 将 plateCount 与 placerName 同步给附近客户端。 */
    public void sync() {
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    // ==================== Side automation ====================

    private boolean slotFilter(int slot, ItemStack stack) {
        if (slot >= 0 && slot < PLATE_SLOTS) return stack.is(AcademyItems.CONSTRAINT_PLATE.get());
        if (slot == SLOT_CORE) {
            return stack.is(AcademyItems.MAT_CORE_0.get())
                    || stack.is(AcademyItems.MAT_CORE_1.get())
                    || stack.is(AcademyItems.MAT_CORE_2.get());
        }
        return false;
    }

    private final IItemHandler handlerAll = new SidedItemHandler(this,
            new int[]{0, 1, 2, SLOT_CORE}, true, true, this::slotFilter, 1);

    public IItemHandler getHandlerForSide(Direction side) {
        return handlerAll;
    }

    // ==================== NBT ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("ssid")) ssid = tag.getString("ssid");
        if (tag.contains("password")) password = tag.getString("password");
        if (tag.contains("placer")) placerName = tag.getString("placer");
        if (tag.contains("initialized")) initialized = tag.getBoolean("initialized");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putString("ssid", ssid);
        tag.putString("password", password);
        tag.putString("placer", placerName);
        tag.putBoolean("initialized", initialized);
    }

    /** Syncs network SSID/password/init state/placer to the client GUI. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.putString("ssid", ssid);
        tag.putString("password", password);
        tag.putString("placer", placerName);
        tag.putBoolean("initialized", initialized);
        return tag;
    }
}
