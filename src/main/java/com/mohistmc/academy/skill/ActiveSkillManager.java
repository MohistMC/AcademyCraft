package com.mohistmc.academy.skill;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 开关型持续技能（TickingSkillEffect）的服务端活动状态表，
 * 对应 SkillChargingManager（蓄力型）的角色。
 */
public class ActiveSkillManager {

    public static class ActiveState {
        public final int slotIndex;
        public final String skillId;
        public int ticks;

        public ActiveState(int slotIndex, String skillId) {
            this.slotIndex = slotIndex;
            this.skillId = skillId;
        }
    }

    private static final Map<UUID, ActiveState> STATES = new HashMap<>();

    public static void start(UUID playerId, int slotIndex, String skillId) {
        STATES.put(playerId, new ActiveState(slotIndex, skillId));
    }

    public static ActiveState getState(UUID playerId) {
        return STATES.get(playerId);
    }

    public static void stop(UUID playerId) {
        STATES.remove(playerId);
    }

    public static boolean isActive(UUID playerId) {
        return STATES.containsKey(playerId);
    }
}
