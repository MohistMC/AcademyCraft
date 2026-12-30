package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.block.AbilityInterferer;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Ability Interferer block entity (old TileAbilityInterferer). */
public class AbilityInterfererBlockEntity extends AcademyContainerBlockEntity {

    public static final int MAX_ENERGY = 10000;
    public static final int MIN_RANGE = 10;
    public static final int MAX_RANGE = 100;
    public static final int SLOT_BATTERY = 0;

    private boolean enabled = false;
    private int range = MIN_RANGE;
    private String placer = null;
    /** Insertion-ordered whitelist (1.12.2 TileAbilityInterferer preserves list order). */
    private final Set<String> whitelist = new LinkedHashSet<>();
    private int energy = 0;
    private int tickCounter = 0;

    public AbilityInterfererBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.ABILITY_INTERFERER.get(), pos, state);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; setChanged(); }
    public int getRange() { return range; }
    public int getEnergy() { return energy; }
    public String getPlacer() { return placer; }
    public Set<String> getWhitelist() { return whitelist; }

    public void setPlacer(Player player) {
        if (placer == null) {
            placer = player.getName().getString();
            whitelist.add(placer);
            setChanged();
        }
    }

    public boolean canControl(Player player) {
        return player.getName().getString().equals(placer)
                && player.distanceToSqr(getBlockPos().getX() + 0.5, getBlockPos().getY() + 0.5,
                        getBlockPos().getZ() + 0.5) < 64;
    }

    public void applyConfig(boolean enabled, int range, Set<String> whitelist) {
        this.enabled = enabled;
        this.range = Math.clamp(range, MIN_RANGE, MAX_RANGE);
        this.whitelist.clear();
        this.whitelist.addAll(whitelist);
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, AbilityInterfererBlockEntity be) {
        if (level.isClientSide()) return;
        be.tickCounter++;

        var battery = be.getItems().get(SLOT_BATTERY);
        if (EnergyItemHelper.isEnergyItem(battery)) {
            int gain = Math.min(100, MAX_ENERGY - be.energy);
            if (gain > 0) {
                int pulled = EnergyItemHelper.extractEnergy(battery, gain, false);
                be.energy += pulled;
                if (pulled > 0) be.setChanged();
            }
        }

        if (be.tickCounter % 10 != 0 || !be.enabled) return;
        be.tickCounter = 0;

        int cost = be.range * be.range;
        if (be.energy < cost) {
            be.energy = 0;
            be.enabled = false;
            level.setBlockAndUpdate(pos, state.setValue(AbilityInterferer.STATUS, 0));
            be.setChanged();
            return;
        }
        be.energy -= cost;
        be.setChanged();

        double r = be.range;
        BlockPos center = be.getBlockPos();
        for (Player player : level.players()) {
            if (player.isCreative() || be.whitelist.contains(player.getName().getString())) continue;
            if (player.distanceToSqr(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5) > r * r) continue;
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            data.setInterfered(12);
            if (player instanceof ServerPlayer sp) data.syncTo(sp);
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("enabled", enabled);
        tag.putInt("range", range);
        tag.putInt("energy", energy);
        if (placer != null) tag.putString("placer", placer);
        ListTag list = new ListTag();
        for (String name : whitelist) list.add(StringTag.valueOf(name));
        tag.put("whitelist", list);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        enabled = tag.getBoolean("enabled");
        range = Math.clamp(tag.getInt("range"), MIN_RANGE, MAX_RANGE);
        energy = tag.getInt("energy");
        placer = tag.contains("placer") ? tag.getString("placer") : null;
        whitelist.clear();
        if (tag.contains("whitelist")) {
            ListTag list = tag.getList("whitelist", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) whitelist.add(list.getString(i));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("enabled", enabled);
        tag.putInt("range", range);
        tag.putInt("energy", energy);
        if (placer != null) tag.putString("placer", placer);
        ListTag list = new ListTag();
        for (String name : whitelist) list.add(StringTag.valueOf(name));
        tag.put("whitelist", list);
        return tag;
    }
}
