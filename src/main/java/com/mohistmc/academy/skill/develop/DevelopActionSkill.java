package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import com.mohistmc.academy.world.block.DevMachineType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Old DevelopActionSkill: learn a specific skill through stimulation progress. */
public final class DevelopActionSkill implements IDevelopAction {

    private final String skillId;

    public DevelopActionSkill(String skillId) {
        this.skillId = skillId;
    }

    @Override
    public String id() {
        return "skill";
    }

    public String getSkillId() {
        return skillId;
    }

    @Override
    public int getStimulations(PlayerAbilityData data, DevMachineType type) {
        Skill skill = SkillRegistry.getSkill(skillId);
        return skill == null ? 3 : DevMachineType.getStimulations(skill.getLevel());
    }

    @Override
    public boolean validate(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        Skill skill = SkillRegistry.getSkill(data.getCurrentAbility(), skillId);
        if (skill == null) return false;
        if (skill.getLevel() > type.maxLevel) return false;
        if (!data.canLearnSkill(skill)) return false;
        int needed = type.getLearnCost(skill.getLevel());
        return DevelopManager.getAvailableEnergy(player, type, devPos) >= needed;
    }

    @Override
    public void onLearned(ServerPlayer player, PlayerAbilityData data, DevMachineType type, BlockPos devPos) {
        Skill skill = SkillRegistry.getSkill(data.getCurrentAbility(), skillId);
        if (skill == null) return;
        data.learnSkill(skill.getId());
        if (skill.getId().equals("mind_course")) {
            data.addCpRegenRate(0.2f);
        }
        int newLevel = data.computeEffectiveLevel();
        if (newLevel > data.getPlayerLevel()) {
            data.setPlayerLevel(newLevel);
            data.setAddMaxCp(0f);
            data.setAddMaxOverload(0f);
            data.queueLevelAchievements(newLevel);
        }
        data.recalcMaxValue();
        data.syncTo(player);
    }
}
