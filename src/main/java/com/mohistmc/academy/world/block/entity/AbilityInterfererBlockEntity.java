package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.block.AbilityInterferer;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Ability Interferer block entity (1.12.2 TileAbilityInterferer).
 * 实现 IWirelessReceiver：储能上限 10000，带宽 MK1=50；白名单 SortedSet；每 20 tick 广播同步。
 */
public class AbilityInterfererBlockEntity extends AcademyContainerBlockEntity implements IWirelessReceiver {

    public static final double MAX_ENERGY = 10000;
    public static final double BANDWIDTH = 50;
    public static final double MIN_RANGE = 10.0;
    public static final double MAX_RANGE = 100.0;
    public static final int SLOT_BATTERY = 0;
    private static final int SYNC_TICKS = 20;
    private static final int OP_TICKS = 10;

    private boolean enabled = false;
    private double range = MIN_RANGE;
    private String placer = null;
    /** Old TileAbilityInterferer.whitelist: SortedSet<String>. */
    private final Set<String> whitelist = new TreeSet<>();
    private double energy = 0;
    private int tickCounter = 0;
    private int syncCounter = 0;

    public AbilityInterfererBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.ABILITY_INTERFERER.get(), pos, state);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; setChanged(); }
    public double getRange() { return range; }
    public double getEnergy() { return energy; }
    public String getPlacer() { return placer; }
    public Set<String> getWhitelist() { return whitelist; }

    /** Old TileAbilityInterferer.setPlacer: only once, and adds placer to whitelist. */
    public void setPlacer(Player player) {
        if (placer == null) {
            placer = player.getScoreboardName();
            whitelist.add(placer);
            setChanged();
        }
    }

    /** Old canControl: distanceSq < 64 && placer.forall(_ == player.getName). */
    public boolean canControl(Player player) {
        return player.distanceToSqr(getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ()) < 64
                && (placer == null || placer.equals(player.getScoreboardName()));
    }

    public void applyConfig(boolean enabled, double range, Set<String> whitelist) {
        this.enabled = enabled;
        this.range = Math.max(MIN_RANGE, Math.min(MAX_RANGE, range));
        this.whitelist.clear();
        this.whitelist.addAll(whitelist);
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, AbilityInterfererBlockEntity be) {
        if (level.isClientSide()) return;

        if (++be.syncCounter >= SYNC_TICKS) {
            be.syncCounter = 0;
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }

        // Old update(): pull from battery slot with bandwidth MK1 = 50.
        var battery = be.getItems().get(SLOT_BATTERY);
        if (EnergyItemHelper.isEnergyItem(battery)) {
            double want = Math.min(MAX_ENERGY - be.energy, BANDWIDTH);
            int amount = (int) want;
            if (amount > 0) {
                int pulled = EnergyItemHelper.extractEnergy(battery, amount, false);
                if (pulled > 0) {
                    be.energy = Math.min(MAX_ENERGY, be.energy + pulled);
                    be.setChanged();
                }
            }
        }

        if (++be.tickCounter < OP_TICKS) return;
        be.tickCounter = 0;

        if (!be.enabled) return;
        // Old cost(): subtract range^2 first, must remain > 0, otherwise zero energy & disable.
        be.energy -= be.range * be.range;
        if (!(be.energy > 0)) {
            be.energy = 0;
            be.enabled = false;
            be.setChanged();
            be.updateEnabledState(level, pos, state, false);
            return;
        }
        be.setChanged();

        double r = be.range;
        double cx = pos.getX() + 0.5, cy = pos.getY() + 0.5, cz = pos.getZ() + 0.5;
        for (Player player : level.players()) {
            if (player.isCreative() || player.isSpectator()) continue;
            if (be.whitelist.contains(player.getScoreboardName())) continue;
            if (Math.abs(player.getX() - cx) > r || Math.abs(player.getY() - cy) > r
                    || Math.abs(player.getZ() - cz) > r) continue;
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            data.setInterfered(12);
            if (player instanceof ServerPlayer sp) data.syncTo(sp);
        }
    }

    /** Mirrors old getActualState -> PROP_ON blockstate. */
    public void updateEnabledState(Level level, BlockPos pos, BlockState state, boolean on) {
        if (state.hasProperty(AbilityInterferer.STATUS) && state.getValue(AbilityInterferer.STATUS) != (on ? 1 : 0)) {
            level.setBlock(pos, state.setValue(AbilityInterferer.STATUS, on ? 1 : 0), Block.UPDATE_CLIENTS);
        }
    }

    // ==================== IWirelessReceiver ====================

    @Override
    public double getRequiredEnergy() {
        return MAX_ENERGY - energy;
    }

    @Override
    public double injectEnergy(double amt) {
        double give = Math.min(amt, MAX_ENERGY - energy);
        if (give < 0) give = 0;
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
        return BANDWIDTH;
    }

    // ==================== Side automation ====================

    private boolean slotFilter(int slot, ItemStack stack) {
        return slot == SLOT_BATTERY && EnergyItemHelper.isEnergyItem(stack);
    }

    private final IItemHandler handler = new SidedItemHandler(this, new int[]{SLOT_BATTERY}, true, false, this::slotFilter);

    public IItemHandler getHandlerForSide(Direction side) {
        return handler;
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("enabled_", enabled);
        tag.putDouble("range_", range);
        tag.putDouble("energy", energy);
        if (placer != null) tag.putString("placer", placer);
        ListTag list = new ListTag();
        for (String name : whitelist) list.add(StringTag.valueOf(name));
        tag.put("whitelist_", list);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        enabled = tag.getBoolean("enabled_");
        range = Math.max(MIN_RANGE, Math.min(MAX_RANGE, tag.getDouble("range_")));
        energy = tag.getDouble("energy");
        placer = tag.contains("placer") ? tag.getString("placer") : null;
        whitelist.clear();
        if (tag.contains("whitelist_")) {
            ListTag list = tag.getList("whitelist_", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) whitelist.add(list.getString(i));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("enabled_", enabled);
        tag.putDouble("range_", range);
        tag.putDouble("energy", energy);
        if (placer != null) tag.putString("placer", placer);
        ListTag list = new ListTag();
        for (String name : whitelist) list.add(StringTag.valueOf(name));
        tag.put("whitelist_", list);
        return tag;
    }
}
