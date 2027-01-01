package com.mohistmc.academy.skill.ability.meltdowner;

import com.mohistmc.academy.client.effect.MdBallEntity;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.PassiveSkillHandler;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.world.AcademyEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ScatterBomb 1:1。
 * 开始消耗 overload=lerp(80,60)（每 tick keepOverload）；每 tick consume(0, lerp(3,6))；
 * tick>=20 且 %10==0 生成 MdBall；tick==200 自伤 6 并终止。
 * 松手/终止：每个球向随机方向（exp>0.5 且有活体时优先锁定 5 格内目标眼部）raytrace，
 * 命中攻击 lerp(5,9)；生成 MdRaySmall 特效；经验 0.001*球数。
 */
public class ScatterBombEffect implements ChargingSkillEffect {

    public static final int MAX_TICKS = 200;
    public static final int BALL_START = 20;
    public static final int BALL_MOD = 10;
    public static final int SELF_DAMAGE_TICK = 200;
    public static final int RAY_RANGE = 15;

    private static final Map<UUID, SBState> STATES = new HashMap<>();

    private static class SBState {
        float exp;
        float overloadKeep;
        final List<MdBallEntity> balls = new ArrayList<>();
        int ticks;
    }

    @Override
    public String getId() {
        return "scatter_bomb";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_TICKS;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return 0;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        SBState state = new SBState();
        state.exp = data.getProficiency(getId());
        STATES.put(player.getUUID(), state);

        float overload = lerpf(80f, 60f, state.exp);
        data.consume(overload, 0);
        state.overloadKeep = data.getCurrentOverload();
        data.syncTo(player);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        SBState state = STATES.get(player.getUUID());
        if (state == null) return false;
        state.ticks = ticks;

        data.keepOverload(state.overloadKeep);
        if (ticks <= 80) {
            if (ticks >= BALL_START && ticks % BALL_MOD == 0) {
                ServerLevel level = player.serverLevel();
                MdBallEntity ball = new MdBallEntity(AcademyEntities.MD_BALL.get(), level)
                        .setup(player, 2333333);
                level.addFreshEntity(ball);
                state.balls.add(ball);
            }
            if (!data.consume(0, lerpf(3f, 6f, state.exp))) {
                return false;
            }
        }
        if (ticks == SELF_DAMAGE_TICK) {
            // 旧 DamageSource.causePlayerDamage(player)：玩家攻击源自伤 6
            player.hurt(player.damageSources().playerAttack(player), 6f);
            return false;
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

    /** 旧 s_onEnd：逐球散射。 */
    private void finish(ServerPlayer player, PlayerAbilityData data) {
        SBState state = STATES.remove(player.getUUID());
        if (state == null) return;
        ServerLevel level = player.serverLevel();

        int autoCount = state.exp > 0.5f ? (int) (state.balls.size() * state.exp) : 0;
        List<LivingEntity> autoTarget = new ArrayList<>();
        if (state.exp > 0.5f) {
            for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(5),
                    e -> e instanceof LivingEntity living && living.isAlive() && e != player)) {
                autoTarget.add((LivingEntity) e);
            }
        }

        float damage = lerpf(5f, 9f, state.exp);
        for (MdBallEntity ball : state.balls) {
            Vec3 dest = newDest(player, level);
            if (autoCount > 0 && !autoTarget.isEmpty()) {
                LivingEntity target = autoTarget.get(level.random.nextInt(autoTarget.size()));
                dest = target.position().add(0, target.getEyeHeight(), 0);
                autoCount--;
            }

            Vec3 from = new Vec3(ball.getX(), ball.getY() + ball.getEyeHeight(), ball.getZ());
            // 旧 Raytrace.perform：实体 bbox clip，排除施法者
            EntityHitResult hit = traceEntity(level, player, from, dest);
            if (hit != null && hit.getEntity() instanceof LivingEntity living) {
                living.invulnerableTime = -1;
                living.hurt(player.damageSources().playerAttack(player), damage);
                PassiveSkillHandler.markRadIntensify(player, living);
            }
            // 旧 SBNetDelegate.MSG_EFFECT：MdRaySmall（viewOptimize=false）
            Vec3 delta = dest.subtract(from);
            MdRayEntity ray = new MdRayEntity(AcademyEntities.MD_RAY.get(), level);
            ray.setPos(from.x, from.y, from.z);
            ray.configure(from, delta.normalize(), delta.length(), MdRayEntity.Style.SMALL, 14);
            level.addFreshEntity(ray);
            ball.discard();
        }
        data.addProficiency(getId(), 0.001f * state.balls.size());
        data.syncTo(player);
    }

    /** 旧 newDest：lookingPos(15) + 随机 pitch/yaw ±12.5° 的 look*15。 */
    private Vec3 newDest(ServerPlayer player, ServerLevel level) {
        Vec3 begin = ElectromasterHelper.lookingPos(player, RAY_RANGE);
        float pitchOff = (level.random.nextFloat() - 0.5f) * 25f;
        float yawOff = (level.random.nextFloat() - 0.5f) * 25f;
        float yawRad = (float) Math.toRadians(player.getYRot() + yawOff);
        float pitchRad = (float) Math.toRadians(player.getXRot() + pitchOff);
        float cosPitch = (float) Math.cos(pitchRad);
        Vec3 look = new Vec3(-Math.sin(yawRad) * cosPitch, -Math.sin(pitchRad), Math.cos(yawRad) * cosPitch);
        return begin.add(look.scale(RAY_RANGE));
    }

    private EntityHitResult traceEntity(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        EntityHitResult best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(RAY_RANGE + 2),
                e -> e != player && e.isAlive() && e.isPickable())) {
            var clip = e.getBoundingBox().inflate(0.1).clip(from, to);
            if (clip.isPresent()) {
                double d = from.distanceTo(clip.get());
                if (d < bestDist) {
                    bestDist = d;
                    best = new EntityHitResult(e, clip.get());
                }
            }
        }
        return best;
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }
}
