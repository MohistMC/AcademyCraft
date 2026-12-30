package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.skill.AbilityCategory;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.block.entity.DevAdvancedBlockEntity;
import com.mohistmc.academy.world.item.BaseFactor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Old DevelopActionReset: switch ability category with coil and factor on advanced dev machine. */
public final class DevelopActionReset implements IDevelopAction {

    @Override
    public String id() {
        return "reset";
    }

    @Override
    public int getStimulations(PlayerAbilityData data, DevMachineType type) {
        return data.getPlayerLevel() * 10;
    }

    @Override
    public boolean validate(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        if (data.getPlayerLevel() < 3 || type != DevMachineType.ADVANCED || devPos == null) return false;
        if (!data.hasAbility()) return false;
        DevAdvancedBlockEntity dev = getDev(player, devPos);
        if (dev == null || !dev.isReadyForReset()) return false;
        ItemStack factorStack = dev.getItems().get(1);
        return factorStack.getItem() instanceof BaseFactor factor
                && factor.getCategory() != null
                && factor.getCategory() != data.getCurrentAbility();
    }

    @Override
    public void onLearned(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        DevAdvancedBlockEntity dev = getDev(player, devPos);
        if (dev == null) return;
        ItemStack factorStack = dev.getItems().get(1);
        if (!(factorStack.getItem() instanceof BaseFactor factor) || factor.getCategory() == null) return;

        AbilityCategory newAbility = factor.getCategory();
        int newLevel = Math.max(1, data.getPlayerLevel() - 1);
        dev.getItems().get(0).shrink(1);
        dev.getItems().get(1).shrink(1);
        dev.setChanged();

        data.reset();
        data.setCurrentAbility(newAbility);
        data.setPlayerLevel(newLevel);
        data.syncTo(player);
    }

    private static DevAdvancedBlockEntity getDev(ServerPlayer player, BlockPos pos) {
        BlockEntity be = player.level().getBlockEntity(pos);
        return be instanceof DevAdvancedBlockEntity dev ? dev : null;
    }
}
