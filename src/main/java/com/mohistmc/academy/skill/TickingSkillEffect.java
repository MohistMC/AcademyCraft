package com.mohistmc.academy.skill;

import net.minecraft.server.level.ServerPlayer;

/**
 * 1.12.2 开关型持续上下文（如 Flashing）：按下技能键开/关，服务端逐 tick 驱动，
 * 中途可由其它数据包（如 FlashingPerformPacket）驱动子动作。
 * 与 ChargingSkillEffect（按住蓄力）互补。
 */
public interface TickingSkillEffect extends SkillEffect {

    /**
     * 激活上下文（旧 MSG_MADEALIVE SERVER）。返回 false 表示立即终止
     * （如 Flashing 起手 consume 失败），终止时仍会走 {@link #onSkillTerminate}。
     */
    boolean onSkillStart(ServerPlayer player, PlayerAbilityData data);

    /** 旧 MSG_TICK SERVER。返回 false 终止（旧 terminate()）。 */
    boolean onSkillTick(ServerPlayer player, PlayerAbilityData data, int ticks);

    /** 旧 MSG_TERMINATED SERVER（开关关闭/tick 失败/超时），通常在此 setCooldown。 */
    void onSkillTerminate(ServerPlayer player, PlayerAbilityData data);
}
