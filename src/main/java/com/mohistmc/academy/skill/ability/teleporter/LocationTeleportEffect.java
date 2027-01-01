package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.SkillEffect;
import net.minecraft.server.level.ServerPlayer;

/**
 * 1.12.2 LocationTeleport 1:1。
 * 旧 activate 仅在按键时打开 GUI（loctele_new），传送/收藏由 GUI 经
 * LTNetDelegate（等价物 {@link com.mohistmc.academy.network.LocTeleportActionPacket}）完成，
 * 快捷键不直接执行任何逻辑。
 */
public class LocationTeleportEffect implements SkillEffect {

    @Override
    public String getId() {
        return "location_teleport";
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 旧版按键只打开 GUI；实际传送走 LocTeleportActionPacket（add/remove/perform）
    }
}
