package com.mohistmc.academy.skill.ability.meltdowner;

import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.client.effect.MdBallEntity;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.network.MdParticleEmitter;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.PassiveSkillHandler;
import com.mohistmc.academy.world.AcademyEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ElectronMissile 1:1。
 * 开始消耗 overload=200（每 tick keepOverload）；每 tick consume(0, lerp(12,5))；
 * 时间上限 lerp(80,200)；%10==0 且球<5 生成 MdBall；%8==0：5~13 格内最近活体，
 * 消耗 overload=lerp(9,4)/cp=lerp(60,25) 后随机一球飞向其眼部（MdRaySmall 特效）、
 * invulnerableTime=-1、攻击 lerp(10,18)、经验 0.001。
 * 结束冷却 700（旧 clampi(700,400,exp) 反参 quirk，恒为 700），剩余球销毁。
 */
public class ElectronMissileEffect implements ChargingSkillEffect {

    public static final int OVERLOAD_KEEP = 200;
    public static final int MAX_HOLD = 5;
    public static final int BALL_PERIOD = 10;
    public static final int ATTACK_PERIOD = 8;

    private static final Map<UUID, EMState> STATES = new HashMap<>();

    private static class EMState {
        float exp;
        float overloadKeep;
        final List<MdBallEntity> active = new ArrayList<>();
    }

    @Override
    public String getId() {
        return "electron_missile";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return 72000;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return 700;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        EMState state = new EMState();
        state.exp = data.getProficiency(getId());
        STATES.put(player.getUUID(), state);

        data.consume(OVERLOAD_KEEP, 0);
        state.overloadKeep = data.getCurrentOverload();
        data.syncTo(player);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        EMState state = STATES.get(player.getUUID());
        if (state == null) return false;

        data.keepOverload(state.overloadKeep);
        if (!data.consume(0, lerpf(12f, 5f, state.exp))) {
            return false;
        }

        int timeLimit = (int) lerpf(80f, 200f, state.exp);
        if (ticks > timeLimit) {
            return false;
        }

        ServerLevel level = player.serverLevel();
        // 1.12.2 ElectronMissile.c_updateEffect：每 tick 1~3 个周身 MdParticle
        MdParticleEmitter.surround(player, RandUtils.rangei(1, 3),
                0.5, 1, -1.2, 0, 0.02, 0.01, 0.05, true);
        if (ticks % BALL_PERIOD == 0 && state.active.size() < MAX_HOLD) {
            MdBallEntity ball = new MdBallEntity(AcademyEntities.MD_BALL.get(), level)
                    .setup(player, 2333333);
            level.addFreshEntity(ball);
            state.active.add(ball);
        }
        if (ticks != 0 && ticks % ATTACK_PERIOD == 0) {
            float range = lerpf(5f, 13f, state.exp);
            List<LivingEntity> list = new ArrayList<>();
            for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(range),
                    e -> e != player && e.isAlive() && e instanceof LivingEntity)) {
                list.add((LivingEntity) e);
            }
            if (!state.active.isEmpty() && !list.isEmpty()
                    && data.consume(lerpf(9f, 4f, state.exp), lerpf(60f, 25f, state.exp))) {
                LivingEntity result = null;
                double min = Double.MAX_VALUE;
                for (LivingEntity e : list) {
                    double dist = e.distanceToSqr(player);
                    if (dist < min) {
                        min = dist;
                        result = e;
                    }
                }
                // 旧：随机取一球销毁（index = 1 + nextInt(size) 迭代 → 等效随机）
                MdBallEntity ball = state.active.remove(level.random.nextInt(state.active.size()));
                Vec3 from = ball.position();
                Vec3 to = result.position().add(0, result.getEyeHeight(), 0);
                Vec3 delta = to.subtract(from);
                MdRayEntity ray = new MdRayEntity(AcademyEntities.MD_RAY.get(), level);
                ray.setPos(from.x, from.y, from.z);
                ray.configure(from, delta.normalize(), delta.length(), MdRayEntity.Style.SMALL, 14);
                level.addFreshEntity(ray);

                result.invulnerableTime = -1;
                result.hurt(player.damageSources().playerAttack(player), lerpf(10f, 18f, state.exp));
                PassiveSkillHandler.markRadIntensify(player, result);
                data.addProficiency(getId(), 0.001f);
                ball.discard();
            }
        }
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        finish(player, data);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        finish(player, data);
    }

    /** 旧 s_onEnd：销毁剩余球 + 冷却 700。 */
    private void finish(ServerPlayer player, PlayerAbilityData data) {
        EMState state = STATES.remove(player.getUUID());
        if (state == null) return;
        for (MdBallEntity ball : state.active) {
            ball.discard();
        }
        state.active.clear();
        if (!data.isDevMode()) {
            data.setCooldown(getId(), 700);
        }
        data.syncTo(player);
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }
}
