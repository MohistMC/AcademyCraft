package com.mohistmc.academy.skill;

import net.minecraft.server.level.ServerPlayer;

public interface ChargingSkillEffect extends SkillEffect {

    void onChargingStart(ServerPlayer player, PlayerAbilityData data);

    boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks);

    void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks);

    void onChargingAbort(ServerPlayer player, PlayerAbilityData data);

    int getMinChargeTicks();

    /** 允许技能按熟练度动态调整最短蓄力（如 PlasmaCannon chargeTime lerp(60,30)）。 */
    default int getMinChargeTicks(PlayerAbilityData data) {
        return getMinChargeTicks();
    }

    int getMaxChargeTicks();

    /** 是否在客户端显示蓄力进度条（旧版持续按住型技能无进度条）。 */
    default boolean showChargingHud() {
        return true;
    }
}
