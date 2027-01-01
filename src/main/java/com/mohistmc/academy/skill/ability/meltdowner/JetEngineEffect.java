package com.mohistmc.academy.skill.ability.meltdowner;

import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.MdShieldEntity;
import com.mohistmc.academy.client.effect.RippleMarkEntity;
import com.mohistmc.academy.network.JetEngineFlightPacket;
import com.mohistmc.academy.network.MdParticleEmitter;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.PassiveSkillHandler;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.world.AcademyEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 JetEngine 1:1。
 * 按住：绿色涟漪标记跟随注视点（12 格）；每 tick 仅检查 CP 是否足够（不消耗）。
 * 松手：消耗 overload=lerp(170,140) / cp=lerp(60,50)（旧 consume 参数顺序）→
 * 触发：8 tick 内从起点直线飞向注视点（每 tick 位移 lerp），途中每 tick
 * 从上一位置 trace 实体命中 lerp(7,20)；DiamondShield 特效跟随；经验 0.004；
 * 冷却 lerp(60,30)。消耗失败 → 直接终止。
 */
public class JetEngineEffect implements ChargingSkillEffect {

    public static final int TIME = 8;
    public static final double MARK_RANGE = 12;

    private static final Map<UUID, JEState> STATES = new HashMap<>();
    private static final Map<UUID, JEFlight> FLIGHTS = new HashMap<>();

    private static class JEState {
        float exp;
        RippleMarkEntity mark;
    }

    private static class JEFlight {
        float exp;
        Vec3 start;
        Vec3 target;
        Vec3 velocity;
        int ticks;
        MdShieldEntity shield;
    }

    @Override
    public String getId() {
        return "jet_engine";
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
        return (int) lerpf(60, 30, proficiency);
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        JEState state = new JEState();
        state.exp = data.getProficiency(getId());
        STATES.put(player.getUUID(), state);

        ServerLevel level = player.serverLevel();
        // 旧 EntityRippleMark color (51,255,51,179)
        RippleMarkEntity mark = new RippleMarkEntity(AcademyEntities.RIPPLE_MARK.get(), level);
        mark.setPos(player.getX(), player.getY(), player.getZ());
        mark.setColor((179 << 24) | (51 << 16) | (255 << 8) | 51);
        mark.setLife(72000);
        level.addFreshEntity(mark);
        state.mark = mark;
        updateMark(player, state);
        data.syncTo(player);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        JEState state = STATES.get(player.getUUID());
        if (state == null) return false;
        // 旧 s_onTick：CP 不足则终止（无消耗）
        if (data.getCurrentCp() < lerpf(60f, 50f, state.exp)) {
            return false;
        }
        updateMark(player, state);
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        JEState state = STATES.remove(player.getUUID());
        if (state == null) return;
        if (state.mark != null) state.mark.discard();

        float exp = state.exp;
        // 旧 MSG_MARK_END：consume(consumption=lerp(170,140), overload=lerp(60,50)) 参数顺序照搬
        if (!data.consume(lerpf(170f, 140f, exp), lerpf(60f, 50f, exp))) {
            data.syncTo(player);
            return;
        }

        // 旧 s_onEnd：经验与冷却在触发时结算
        data.addProficiency(getId(), 0.004f);
        if (!data.isDevMode()) {
            data.setCooldown(getId(), (int) lerpf(60, 30, exp));
        }

        // 旧 MSG_TRIGGER：目标 = 注视点（12 格）
        Vec3 target = ElectromasterHelper.lookingPos(player, MARK_RANGE);
        startFlight(player, data, exp, target);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        JEState state = STATES.remove(player.getUUID());
        if (state != null && state.mark != null) {
            state.mark.discard();
        }
        data.syncTo(player);
    }

    private void updateMark(ServerPlayer player, JEState state) {
        if (state.mark == null) return;
        Vec3 dest = ElectromasterHelper.lookingPos(player, MARK_RANGE);
        state.mark.setPos(dest.x, dest.y, dest.z);
    }

    /** 旧 s_triggerStart / s_triggerTick：8 tick 位移 + 途中实体伤害。 */
    private void startFlight(ServerPlayer player, PlayerAbilityData data, float exp, Vec3 target) {
        ServerLevel level = player.serverLevel();

        JEFlight flight = new JEFlight();
        flight.exp = exp;
        flight.start = player.position();
        flight.target = target;
        flight.velocity = target.subtract(flight.start).scale(1.0 / TIME);
        FLIGHTS.put(player.getUUID(), flight);

        // 旧 EntityDiamondShield 跟随
        MdShieldEntity shield = new MdShieldEntity(AcademyEntities.MD_SHIELD.get(), level)
                .setup(player, MdShieldEntity.STYLE_DIAMOND, TIME + 5);
        level.addFreshEntity(shield);
        flight.shield = shield;

        // 旧 isLocal → capabilities.setPlayerWalkSpeed(0.07f)（触发期间），结束恢复 0.1f
        PacketDistributor.sendToPlayer(player, new JetEngineFlightPacket(true));
        player.hurtMarked = true;
        data.syncTo(player);
    }

    /** 每 tick 由 ServerListener 调用：推进飞行并结算沿途伤害。 */
    public static void tickFlights(ServerLevel level) {
        for (Map.Entry<UUID, JEFlight> entry : new HashMap<>(FLIGHTS).entrySet()) {
            JEFlight flight = entry.getValue();
            if (level.getEntity(entry.getKey()) instanceof ServerPlayer player && player.isAlive()) {
                // 旧 c_triggerTick：位置 lerp(start, target, ticks/TIME)（服务端执行保证同步）
                Vec3 pos = flight.start.add(flight.target.subtract(flight.start)
                        .scale((double) (flight.ticks + 1) / TIME));
                Vec3 oldPos = player.position();
                player.moveTo(pos.x, pos.y, pos.z);
                player.hurtMarked = true;
                player.fallDistance = 0;

                // 1.12.2 JetEngine.c_tUpdateEffect：飞行中每 tick 11 个 MdParticle
                List<double[]> parts = new ArrayList<>(11);
                for (int i = 0; i <= 10; i++) {
                    parts.add(new double[]{
                            player.getX() + RandUtils.ranged(-.3, .3),
                            player.getY() + RandUtils.ranged(-.3, .3),
                            player.getZ() + RandUtils.ranged(-.3, .3),
                            RandUtils.ranged(-.02, .02),
                            RandUtils.ranged(-.02, .02),
                            RandUtils.ranged(-.02, .02)});
                }
                MdParticleEmitter.emit(level, player.getX(), player.getY(), player.getZ(),
                        parts, MdParticleEmitter.STYLE_DEFAULT);

                // 旧 s_triggerTick：lastTickPos→pos 途中的活体受 lerp(7,20) 伤害
                Vec3 delta = pos.subtract(oldPos);
                for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(0.5),
                        e2 -> e2 != player && e2.isAlive() && e2 instanceof LivingEntity)) {
                    double t = 0;
                    if (delta.lengthSqr() > 1e-6) {
                        Vec3 rel = e.position().subtract(oldPos);
                        t = rel.dot(delta) / delta.lengthSqr();
                        t = Math.max(0, Math.min(1, t));
                    }
                    Vec3 closest = oldPos.add(delta.scale(t));
                    if (e.getBoundingBox().inflate(0.3).distanceToSqr(closest) < 1.0) {
                        LivingEntity living = (LivingEntity) e;
                        living.hurt(player.damageSources().playerAttack(player),
                                lerpf(7f, 20f, flight.exp));
                        PassiveSkillHandler.markRadIntensify(player, living);
                    }
                }

                flight.ticks++;
                if (flight.ticks >= TIME) {
                    endFlight(player, flight);
                }
            } else {
                FLIGHTS.remove(entry.getKey());
                if (flight.shield != null) flight.shield.discard();
                if (level.getEntity(entry.getKey()) instanceof ServerPlayer offline) {
                    PacketDistributor.sendToPlayer(offline, new JetEngineFlightPacket(false));
                }
            }
        }
    }

    private static void endFlight(ServerPlayer player, JEFlight flight) {
        FLIGHTS.remove(player.getUUID());
        if (flight.shield != null) flight.shield.discard();
        PacketDistributor.sendToPlayer(player, new JetEngineFlightPacket(false));
    }

    /** 推进所有进行中的飞行（旧 MSG_TICK 服务端触发逻辑）。 */
    @EventBusSubscriber(modid = AcademyCraft.MODID)
    private static class FlightTicker {
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            for (var level : event.getServer().getAllLevels()) {
                if (level instanceof ServerLevel serverLevel && !FLIGHTS.isEmpty()) {
                    tickFlights(serverLevel);
                }
            }
        }
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }
}
