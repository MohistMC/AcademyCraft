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
        switch (skill.getId()) {
            case "brain_course" -> data.addMaxCp(1000);
            case "brain_course_advanced" -> {
                data.addMaxCp(1000);
                data.addMaxOverload(100);
            }
            case "mind_course" -> data.addCpRegenRate(0.1f);
            default -> {}
        }
        int newLevel = data.computeEffectiveLevel();
        if (newLevel > data.getPlayerLevel()) {
            data.setPlayerLevel(newLevel);
        }
        data.syncTo(player);
    }
}
