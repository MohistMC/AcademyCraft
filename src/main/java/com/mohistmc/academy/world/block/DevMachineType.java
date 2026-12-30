package com.mohistmc.academy.world.block;

import net.minecraft.network.chat.Component;

/** Developer machine specs aligned with 1.12.2 DeveloperType values. */
public enum DevMachineType {
    //                       maxLevel, syncRate%, cps, tps, energy, displayNameKey
    PORTABLE(2, 30, 750, 25, 10000, "gui.academy.dev_type.portable"),
    NORMAL(3, 60, 700, 20, 50000, "gui.academy.dev_type.normal"),
    ADVANCED(Integer.MAX_VALUE, 100, 600, 15, 200000, "gui.academy.dev_type.advanced");

    public final int maxLevel;
    public final int syncRate;
    public final int cps;
    public final int tps;
    public final int energy;
    public final String displayNameKey;

    DevMachineType(int maxLevel, int syncRate, int cps, int tps, int energy, String displayNameKey) {
        this.maxLevel = maxLevel;
        this.syncRate = syncRate;
        this.cps = cps;
        this.tps = tps;
        this.energy = energy;
        this.displayNameKey = displayNameKey;
    }

    /** Old 1.12.2 Skill.getLearningStims(). */
    public static int getStimulations(int skillLevel) {
        return (int) (3 + skillLevel * skillLevel * 0.5f);
    }

    /** Old 1.12.2 learning cost: stims(level) * DeveloperType.cps. */
    public int getLearnCost(int skillLevel) {
        return getStimulations(skillLevel) * cps;
    }

    public int applySyncRate(int baseCost) {
        return baseCost * 100 / syncRate;
    }

    public Component displayName() {
        return Component.translatable(displayNameKey);
    }

    public static DevMachineType fromOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= values().length) {
            return NORMAL;
        }
        return values()[ordinal];
    }
}
