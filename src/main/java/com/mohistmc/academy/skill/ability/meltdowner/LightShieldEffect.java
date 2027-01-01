package com.mohistmc.academy.skill.ability.meltdowner;

import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.MdShieldEntity;
import com.mohistmc.academy.network.MdParticleEmitter;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.PassiveSkillHandler;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 LightShield 1:1。
 * 开始消耗 overload=lerp(110,60)；每 tick consume(0, lerp(9,4))、exp+=1e-6；
 * 与盾碰撞（前方 ±60°、距离<8、invulnerableTime<=0）的实体每 tick 消耗
 * overload=lerp(5,3)/cp=lerp(50,30) 攻击 lerp(2,6)、exp+=0.001；最长 lerp(120,180)。
 * 受击吸收（ACTION_INTERVAL=18）：正面伤害先消耗 overload=lerp(50,30)/cp=lerp(5,3)
 * （旧 handleAttacked 参数顺序 quirk），扣除 min(damage, lerp(15,50))。
 * 结束：缓慢 II 100 tick，冷却 lerp(2*ticks, ticks)。
 */
@EventBusSubscriber(modid = AcademyCraft.MODID)
public class LightShieldEffect implements ChargingSkillEffect {

    public static final int ACTION_INTERVAL = 18;
    public static final int MAX_HOLD_TICKS = 72000;

    private static final Map<UUID, LSState> STATES = new HashMap<>();

    private static class LSState {
        float exp;
        float overloadKeep;
        int ticks;
        int lastAbsorb = -1;
        MdShieldEntity shield;
    }

    @Override
    public String getId() {
        return "light_shield";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_HOLD_TICKS;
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
        LSState state = new LSState();
        state.exp = data.getProficiency(getId());
        STATES.put(player.getUUID(), state);

        float overload = lerpf(110f, 60f, state.exp);
        data.consume(overload, 0);
        state.overloadKeep = data.getCurrentOverload();

        ServerLevel level = player.serverLevel();
        MdShieldEntity shield = new MdShieldEntity(AcademyEntities.MD_SHIELD.get(), level)
                .setup(player, MdShieldEntity.STYLE_MD, -1);
        level.addFreshEntity(shield);
        state.shield = shield;

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                AcademySounds.MD_SHIELD_STARTUP, SoundSource.AMBIENT, 0.5f, 1.0f);
        data.syncTo(player);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        LSState state = STATES.get(player.getUUID());
        if (state == null) return false;
        state.ticks = ticks;

        data.keepOverload(state.overloadKeep);
        float maxTime = lerpf(120f, 180f, state.exp);
        if (ticks > maxTime) {
            return false;
        }
        if (!data.consume(0, lerpf(9f, 4f, state.exp))) {
            return false;
        }
        data.addProficiency(getId(), 1e-6f);

        ServerLevel level = player.serverLevel();
        // 旧 WorldUtils.getEntities(player, 3, reachable && exclude player)
        for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(3),
                e -> e != player && e.isAlive() && e instanceof LivingEntity
                        && isEntityReachable(player, e))) {
            if (e.invulnerableTime <= 0
                    && data.consume(lerpf(5f, 3f, state.exp), lerpf(50f, 30f, state.exp))) {
                LivingEntity living = (LivingEntity) e;
                living.hurt(player.damageSources().playerAttack(player), lerpf(2f, 6f, state.exp));
                PassiveSkillHandler.markRadIntensify(player, living);
                data.addProficiency(getId(), 0.001f);
            }
        }

        // 1.12.2 LightShield.c_update：0.3/tick 围绕视线前 1 格 ±0.5 生成 MdParticle
        if (level.random.nextFloat() < 0.3f) {
            double s = 0.5;
            Vec3 mo = ElectromasterHelper.lookingPos(player, 1)
                    .add(RandUtils.ranged(-s, s), RandUtils.ranged(-s, s), RandUtils.ranged(-s, s));
            MdParticleEmitter.emit(level, mo.x, mo.y, mo.z,
                    List.of(new double[]{mo.x, mo.y, mo.z,
                            RandUtils.ranged(-.02, .02), RandUtils.ranged(-.01, .05), RandUtils.ranged(-.02, .02)}),
                    MdParticleEmitter.STYLE_DEFAULT);
        }

        // 循环音（旧 FollowEntitySound loop）
        if (ticks % 20 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    AcademySounds.MD_SHIELD_LOOP, SoundSource.AMBIENT, 0.5f, 1.0f);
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

    /** 旧 s_onEnd：缓慢 II + 冷却 getCooldown(ticks)。 */
    private void finish(ServerPlayer player, PlayerAbilityData data) {
        LSState state = STATES.remove(player.getUUID());
        if (state == null) return;
        if (state.shield != null) state.shield.discard();

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        if (!data.isDevMode()) {
            int t = Math.max(state.ticks, 1);
            data.setCooldown(getId(), (int) lerpf(2f * t, t, state.exp));
        }
        data.syncTo(player);
    }

    /** 旧 isEntityReachable：|yaw 差| % 360 < 60 且 distanceSq < 64。 */
    private static boolean isEntityReachable(ServerPlayer player, Entity e) {
        double dx = e.getX() - player.getX();
        double dz = e.getZ() - player.getZ();
        double yaw = -Math.toDegrees(Math.atan2(dx, dz));
        return Math.abs(yaw - player.getYRot()) % 360 < 60 && player.distanceToSqr(e) < 64;
    }

    /** 旧 LightShield.onPlayerAttacked + handleAttacked。 */
    @SubscribeEvent
    public static void onPlayerAttacked(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        LSState state = STATES.get(player.getUUID());
        if (state == null) return;

        float damage = event.getAmount();
        if (damage == 0 || (state.lastAbsorb != -1 && state.ticks - state.lastAbsorb <= ACTION_INTERVAL)) {
            return;
        }
        Entity source = event.getSource().getDirectEntity();
        boolean perform = source == null || isEntityReachable(player, source);
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);

        if (perform) {
            state.lastAbsorb = state.ticks;
            // 旧 quirk：consume(getAbsorbConsumption(), getAbsorbOverload()) 参数顺序照搬
            if (data.consume(lerpf(50f, 30f, state.exp), lerpf(5f, 3f, state.exp))) {
                float amt = lerpf(15f, 50f, state.exp);
                damage -= Math.min(damage, amt);
                data.syncTo(player);
            }
        }
        data.addProficiency("light_shield", 0.001f);
        if (damage <= 0) {
            event.setCanceled(true);
        } else {
            event.setAmount(damage);
        }
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }
}
