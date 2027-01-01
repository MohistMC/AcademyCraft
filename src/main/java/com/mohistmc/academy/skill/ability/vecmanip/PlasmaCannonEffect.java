package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.TpTrace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 PlasmaCannon 1:1：蓄力 chargeTime=lerpf(60,30)，每 tick consume(0,lerp(18,25))，
 * 锁过载下限 lerp(500,400)；释放后 plasma 球从玩家上方 15 格按 1 格/tick 飞向视线 100 格处，
 * 每 5 tick 同步位置，240 tick/距目标<1.5/撞方块时爆炸（半径 lerp(12,15)、伤害 lerp(80,150)）。
 */
public class PlasmaCannonEffect implements ChargingSkillEffect {

    public static final int STATE_CHARGING = 0;
    public static final int STATE_GO = 1;
    public static final double MOVING_SPEED = 1.0;

    private static final Map<UUID, CannonState> CANNONS = new HashMap<>();

    private static class CannonState {
        ServerPlayer player;
        PlayerAbilityData data;
        int state = STATE_CHARGING;
        int localTicker = 0;
        int syncTicker = 0;
        double exp;
        float overloadKeep;
        Vec3 chargePosition;
        Vec3 destination;
    }

    @Override
    public String getId() {
        return "plasma_cannon";
    }

    @Override
    public int getMinChargeTicks() {
        return 60;
    }

    @Override
    public int getMinChargeTicks(PlayerAbilityData data) {
        return (int) lerpf(60f, 30f, data.getProficiency(getId()));
    }

    @Override
    public int getMaxChargeTicks() {
        return 200;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        CannonState state = new CannonState();
        state.player = player;
        state.data = data;
        state.exp = exp;
        state.chargePosition = player.position().add(0, 15, 0);
        data.consume(lerpf(500f, 400f, exp), 0);
        state.overloadKeep = data.getCurrentOverload();
        CANNONS.put(player.getUUID(), state);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_PLASMA_START, state.chargePosition.x, state.chargePosition.y,
                state.chargePosition.z, 0, 0, 0, 0));
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        CannonState state = CANNONS.get(player.getUUID());
        if (state == null) return false;
        int chargeTime = (int) lerpf(60f, 30f, (float) state.exp);
        if (state.state == STATE_CHARGING && ticks < chargeTime) {
            if (!data.consume(0, lerpf(18f, 25f, (float) state.exp))) {
                terminate(player);
                return false;
            }
        }
        if (state.state == STATE_CHARGING && ticks == chargeTime) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                    VmEffectPacket.KIND_SOUND, player.getX(), player.getY(), player.getZ(),
                    0, 0, 0, VmEffectPacket.SND_PLASMA_CANNON_T));
        }
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        CannonState state = CANNONS.get(player.getUUID());
        if (state == null || state.state != STATE_CHARGING) return;
        int chargeTime = (int) lerpf(60f, 30f, (float) state.exp);
        if (ticks < chargeTime) {
            terminate(player);
            return;
        }
        data.addProficiency(getId(), 0.008f);
        state.exp = data.getProficiency(getId());
        state.destination = getLookingPos(player, 100);
        state.state = STATE_GO;
        state.localTicker = 0;
        data.setCooldown(getId(), getCooldownTicks((float) state.exp));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_PLASMA_GO, state.destination.x, state.destination.y,
                state.destination.z, 0, 0, 0, 0));
        data.syncTo(player);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        terminate(player);
    }

    /** 死亡/退出时清理未完成的等离子炮（由 SkillEventHandler 调用）。 */
    public static void abort(UUID playerId) {
        CANNONS.remove(playerId);
    }

    private static void terminate(ServerPlayer player) {
        if (CANNONS.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                    VmEffectPacket.KIND_PLASMA_END, 0, 0, 0, 0, 0, 0, 0));
        }
    }

    private static Vec3 getLookingPos(ServerPlayer player, double range) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        HitResult hit = TpTrace.traceCombined(player.level(), player, from, to,
                e -> e instanceof LivingEntity living && living.isAlive());
        return hit == null || hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
    }

    private static void tryMove(CannonState state) {
        Vec3 raw = state.destination.subtract(state.chargePosition);
        if (raw.length() < 1) return;
        state.chargePosition = state.chargePosition.add(raw.normalize().scale(MOVING_SPEED));
    }

    private static void tickCannon(ServerPlayer player, CannonState state) {
        PlayerAbilityData data = state.data;
        if (data.getCurrentOverload() < state.overloadKeep) data.keepOverload(state.overloadKeep);
        state.localTicker++;

        if (state.state == STATE_CHARGING) {
            int chargeTime = (int) lerpf(60f, 30f, (float) state.exp);
            if (state.localTicker < chargeTime) {
                if (!data.consume(0, lerpf(18f, 25f, (float) state.exp))) terminate(player);
            }
            return;
        }
        if (state.state != STATE_GO) return;

        Vec3 lastPos = state.chargePosition;
        tryMove(state);
        BlockHitResult hit = player.level().clip(new ClipContext(lastPos, state.chargePosition,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS
                || state.localTicker >= 240
                || state.chargePosition.distanceTo(state.destination) < 1.5) {
            explode(player, state);
            return;
        }
        if (state.syncTicker == 0) {
            state.syncTicker = 5;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                    VmEffectPacket.KIND_PLASMA_SYNC, state.chargePosition.x, state.chargePosition.y,
                    state.chargePosition.z, 0, 0, 0, 0));
        } else {
            state.syncTicker--;
        }
    }

    private static void explode(ServerPlayer player, CannonState state) {
        Vec3 dest = state.destination;
        float exp = (float) state.exp;
        AABB area = new AABB(dest, dest).inflate(10);
        List<LivingEntity> victims = new ArrayList<>(player.level().getEntitiesOfClass(
                LivingEntity.class, area, e -> e.isAlive()));
        for (LivingEntity victim : victims) {
            victim.hurt(player.damageSources().playerAttack(player), lerpf(80f, 150f, exp));
            victim.invulnerableTime = -1;
        }
        float radius = lerpf(12f, 15f, exp);
        player.level().explode(player, dest.x, dest.y, dest.z, radius, false,
                Level.ExplosionInteraction.BLOCK);
        terminate(player);
    }

    /** 服务端逐 tick 推进 GO 状态（旧 MSG_TICK SERVER）。 */
    @EventBusSubscriber(modid = AcademyCraft.MODID)
    private static class CannonTicker {
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (CANNONS.isEmpty()) return;
            for (var entry : List.copyOf(CANNONS.entrySet())) {
                ServerPlayer player = entry.getValue().player;
                if (!player.isAlive() || player.level() == null) {
                    CANNONS.remove(entry.getKey());
                } else {
                    tickCannon(player, entry.getValue());
                }
            }
        }
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(1000f, 600f, proficiency);
    }
}
