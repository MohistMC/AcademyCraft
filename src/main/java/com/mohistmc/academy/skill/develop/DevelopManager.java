package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.capability.IFEnergyStorage;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.item.DeveloperPortable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Drives per-tick development progress and energy consumption (old DevelopData). */
public final class DevelopManager {

    private DevelopManager() {}

    public static int getAvailableEnergy(Player player, DevMachineType type, BlockPos devPos) {
        if (type == DevMachineType.PORTABLE) {
            ItemStack held = player.getMainHandItem();
            return held.getItem() instanceof DeveloperPortable ? EnergyItemHelper.getEnergy(held) : 0;
        }
        if (devPos == null) return 0;
        BlockEntity be = player.level().getBlockEntity(devPos);
        return be instanceof IFEnergyStorage storage ? storage.getEnergyStored() : 0;
    }

    public static boolean consumeEnergy(ServerPlayer player, DevMachineType type, BlockPos devPos, int amount) {
        if (type == DevMachineType.PORTABLE) {
            ItemStack held = player.getMainHandItem();
            if (!(held.getItem() instanceof DeveloperPortable)) return false;
            if (EnergyItemHelper.getEnergy(held) < amount) return false;
            EnergyItemHelper.extractEnergy(held, amount, false);
            player.inventoryMenu.broadcastChanges();
            return true;
        }
        if (devPos == null) return false;
        BlockEntity be = player.level().getBlockEntity(devPos);
        if (!(be instanceof IFEnergyStorage storage) || storage.getEnergyStored() < amount) return false;
        storage.extractEnergy(amount, false);
        return true;
    }

    public static boolean startDevelop(ServerPlayer player, IDevelopAction action, DevMachineType type, BlockPos devPos) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (data.getDevelopProgress() != null && data.getDevelopProgress().state == DevelopProgress.DevState.DEVELOPING) {
            return false;
        }
        if (!action.validate(player, data, type, devPos)) return false;
        int maxStim = action.getStimulations(data, type);
        data.setDevelopProgress(new DevelopProgress(action.id(), argOf(action), type, devPos, maxStim));
        data.syncTo(player);
        return true;
    }

    public static void tick(ServerPlayer player) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        DevelopProgress progress = data.getDevelopProgress();
        if (progress == null || progress.state != DevelopProgress.DevState.DEVELOPING) return;

        IDevelopAction action = fromKey(progress.actionKey, progress.actionArg);
        if (action == null) {
            progress.reset(true);
            data.syncTo(player);
            return;
        }

        int perTickCost = progress.devType.cps / progress.devType.tps;
        if (!consumeEnergy(player, progress.devType, progress.devPos, perTickCost)) {
            progress.reset(true);
            player.sendSystemMessage(Component.translatable("chat.academy.dev.process_failed"));
            data.syncTo(player);
            return;
        }

        if (++progress.tickThisStim >= progress.devType.tps) {
            progress.tickThisStim = 0;
            progress.stim++;
        }

        if (progress.stim >= progress.maxStim) {
            if (action.validate(player, data, progress.devType, progress.devPos)) {
                action.onLearned(player, data, progress.devType, progress.devPos);
                progress.reset(false);
                data.syncTo(player);
            } else {
                progress.reset(true);
                player.sendSystemMessage(Component.translatable("chat.academy.dev.process_failed"));
                data.syncTo(player);
            }
            return;
        }

        if (--progress.tickSync <= 0) {
            progress.tickSync = 5;
            data.syncTo(player);
        }
    }

    private static String argOf(IDevelopAction action) {
        return action instanceof DevelopActionSkill skillAction ? skillAction.getSkillId() : "";
    }

    public static IDevelopAction fromKey(String key, String arg) {
        if (key == null) return null;
        return switch (key) {
            case "skill" -> arg == null ? null : new DevelopActionSkill(arg);
            case "level" -> new DevelopActionLevel();
            case "reset" -> new DevelopActionReset();
            default -> null;
        };
    }
}
