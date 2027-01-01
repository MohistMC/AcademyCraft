package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.advancement.AcademyAchievements;
import com.mohistmc.academy.event.TransformCategoryEvent;
import com.mohistmc.academy.skill.AbilityCategory;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.item.BaseFactor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Old DevelopActionReset (1.12.2):
 * requires level >= 3, ADVANCED developer, main-hand magnetic_coil and a factor of another category
 * anywhere in the player's main inventory; consumes both, switches category and decrements level,
 * firing a cancelable TransformCategoryEvent.
 */
public final class DevelopActionReset implements IDevelopAction {

    public static final String ID = "reset";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int getStimulations(PlayerAbilityData data, DevMachineType type) {
        return data.getPlayerLevel() * 10;
    }

    public static boolean canReset(ServerPlayer player, PlayerAbilityData data, DevMachineType type) {
        if (data.getPlayerLevel() < 3 || type != DevMachineType.ADVANCED) return false;
        if (!data.hasAbility()) return false;
        ItemStack equip = player.getMainHandItem();
        if (equip.isEmpty() || !equip.is(AcademyItems.MAGNETIC_COIL.get())) return false;
        return !findFactor(player, data.getCurrentAbility()).isEmpty();
    }

    /** Old getFactor: any induction factor in main inventory whose category differs from current. */
    public static ItemStack findFactor(ServerPlayer player, AbilityCategory current) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty() || !(stack.getItem() instanceof BaseFactor factor)) continue;
            if (factor.getCategory() != null && factor.getCategory() != current) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean validate(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        return canReset(player, data, type);
    }

    @Override
    public void onLearned(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        ItemStack factor = findFactor(player, data.getCurrentAbility());
        if (factor.isEmpty() || !(factor.getItem() instanceof BaseFactor factorItem)) {
            throw new IllegalStateException("Induction factor lost during development");
        }
        AbilityCategory newCategory = factorItem.getCategory();
        int prevLevel = data.getPlayerLevel() - 1;

        TransformCategoryEvent event = new TransformCategoryEvent(player, newCategory, prevLevel);
        if (!NeoForge.EVENT_BUS.post(event).isCanceled()) {
            data.reset();
            data.setCurrentAbility(newCategory);
            data.setPlayerLevel(prevLevel);
            data.recalcMaxValue();

            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            clearStack(player, factor);
            data.syncTo(player);
            AcademyAchievements.trigger(player, "convert_category");
        }
    }

    private static void clearStack(ServerPlayer player, ItemStack target) {
        var items = player.getInventory().items;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) == target) {
                items.set(i, ItemStack.EMPTY);
                return;
            }
        }
    }
}
