package com.mohistmc.academy.skill.ability.meltdowner;

import com.mohistmc.academy.client.effect.MdBallEntity;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.SkillEffect;
import com.mohistmc.academy.world.AcademyEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ElectronBomb 1:1。
 * 消耗 overload=lerp(18,11) / cp=lerp(30,70)；生成 MdBall（exp>0.8 时 life=5 否则 20），
 * life-2 时从球体+眼高 trace 至注视点(15) 攻击 getDamage=lerp(6,12)；经验 0.005；冷却 lerp(20,10)。
 */
public class ElectronBombEffect implements SkillEffect {

    public static final int LIFE = 20;
    public static final int LIFE_IMPROVED = 5;
    public static final double DISTANCE = 15;

    @Override
    public String getId() {
        return "electron_bomb";
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        float overload = lerpf(18f, 11f, exp);
        float cp = lerpf(30f, 70f, exp);
        if (!data.consume(overload, cp)) return;

        ServerLevel level = player.serverLevel();
        MdBallEntity ball = new MdBallEntity(AcademyEntities.MD_BALL.get(), level)
                .setup(player, exp > 0.8f ? LIFE_IMPROVED : LIFE)
                .setHitDamage(lerpf(6f, 12f, exp));
        level.addFreshEntity(ball);

        data.addProficiency(getId(), 0.005f);
        data.setCooldown(getId(), (int) lerpf(20, 10, exp));
        data.syncTo(player);
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(20, 10, proficiency);
    }
}
