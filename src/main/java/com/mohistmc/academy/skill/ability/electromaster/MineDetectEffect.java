package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.network.MineDetectPacket;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.SkillEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 MineDetect：cp = lerp(1500,1000), overload = lerp(200,180)，致盲 100 tick；
 * range = lerp(15,30)（显示距离上限 28），exp>0.5 且等级>=4 时显示挖掘等级颜色；
 * 扫描与高亮渲染由执行者客户端本地完成（上限 8400 格）；经验 0.008；冷却 (int)lerp(900,400)。
 */
public class MineDetectEffect implements SkillEffect {

    private static final int BLIND_TIME = 100;

    @Override
    public String getId() {
        return "mine_detect";
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        float cp = lerpf(1500, 1000, exp);
        float overload = lerpf(200, 180, exp);
        if (!data.consume(overload, cp)) return;

        float rangeF = lerpf(15, 30, exp);
        boolean advanced = exp > 0.5f && data.getPlayerLevel() >= 4;

        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TIME));

        if (!data.isDevMode()) {
            data.addProficiency(getId(), 0.008f);
            data.setCooldown(getId(), (int) lerpf(900, 400, exp));
        }

        // 1.12.2 MSG_EFFECT：仅执行者的客户端本地扫描渲染（HandlerEntity 行为）
        PacketDistributor.sendToPlayer(player, new MineDetectPacket(Math.min(rangeF, 28), advanced));
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(900, 400, proficiency);
    }
}
