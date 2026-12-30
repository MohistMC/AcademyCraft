package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.block.DevMachineType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Development action aligning with 1.12.2 IDevelopAction. */
public interface IDevelopAction {

    String id();

    /** Number of stimulations required (old getStimulations). */
    int getStimulations(PlayerAbilityData data, DevMachineType type);

    /** Re-validation performed when development completes (old validate). */
    boolean validate(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos);

    /** Applied once development succeeds (old onLearned). */
    void onLearned(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos);
}
