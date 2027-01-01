package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.skill.AbilityCategory;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.item.BaseFactor;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Old DevelopActionLevel: choose a category or raise player ability level. */
public final class DevelopActionLevel implements IDevelopAction {

    @Override
    public String id() {
        return "level";
    }

    @Override
    public int getStimulations(PlayerAbilityData data, DevMachineType type) {
        return 5 * (data.getPlayerLevel() + 1);
    }

    @Override
    public boolean validate(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        int cost = type.cps * getStimulations(data, type);
        return data.getPlayerLevel() < 5
                && DevelopManager.getAvailableEnergy(player, type, devPos) >= cost;
    }

    @Override
    public void onLearned(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        if (!data.hasAbility()) {
            AbilityCategory chosen = findFactorCategory(player);
            if (chosen == null) {
                var all = new ArrayList<>(AbilityCategory.all());
                chosen = all.get(player.getRandom().nextInt(all.size()));
            } else {
                consumeFactor(player);
            }
            data.setCurrentAbility(chosen);
            data.recalcMaxValue();
            data.queueLevelAchievements(1);
        } else {
            data.setPlayerLevel(data.getPlayerLevel() + 1);
            data.setAddMaxCp(0f);
            data.setAddMaxOverload(0f);
            data.recalcMaxValue();
            data.queueLevelAchievements(data.getPlayerLevel());
        }
        data.syncTo(player);
    }

    private static AbilityCategory findFactorCategory(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof BaseFactor factor && factor.getCategory() != null) {
                return factor.getCategory();
            }
        }
        return null;
    }

    private static void consumeFactor(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof BaseFactor factor && factor.getCategory() != null) {
                stack.shrink(1);
                return;
            }
        }
    }
}
