package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ActiveSkillManager;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.TickingSkillEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 StormWing 1:1（开关型持续上下文，chargeTime lerp(70,30) 后进入 ACTIVE）：
 * ACTIVE 期间允许飞行、WASD 按 ACCEL 0.16 加速至 speed=(exp<.45?.7:1.2)*lerp(2,3,exp)，
 * 无方向键悬停（motionY+=0.078 / 近地 0.1）、fallDistance=0；
 * 每 tick consume(ol lerp(10,7), cp lerp(40,25))、exp .00005；exp<.15 随机破坏 40 块弱方块；
 * exp==1 进入 ACTIVE 时震开 6 格内实体；终止恢复 allowFlying、cd lerp(30,10)。
 */
public class StormWingEffect implements TickingSkillEffect {

    public static final double ACCEL = 0.16;
    public static final int STATE_CHARGE = 0;
    public static final int STATE_ACTIVE = 1;

    private static final Map<UUID, Vec3> DIRECTIONS = new HashMap<>();
    private static final Map<UUID, Boolean> PREV_FLYING = new HashMap<>();
    private static final Map<UUID, Integer> STATES = new HashMap<>();
    private static final Map<UUID, Integer> STATE_TICKS = new HashMap<>();

    @Override
    public String getId() {
        return "storm_wing";
    }

    @Override
    public boolean onSkillStart(ServerPlayer player, PlayerAbilityData data) {
        PREV_FLYING.put(player.getUUID(), player.getAbilities().mayfly);
        player.getAbilities().mayfly = true;
        player.onUpdateAbilities();
        STATES.put(player.getUUID(), STATE_CHARGE);
        STATE_TICKS.put(player.getUUID(), 0);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_STORM_WING, player.getX(), player.getY(), player.getZ(),
                0, 0, 0, 1));
        return true;
    }

    /** 旧 StormWing.MSG_UPDSTATE：客户端 WASD 方向变化同步。 */
    public static void setDirection(UUID uuid, boolean applying,
                                    double dx, double dy, double dz, PlayerAbilityData data) {
        if (applying) {
            DIRECTIONS.put(uuid, new Vec3(dx, dy, dz));
        } else {
            DIRECTIONS.remove(uuid);
        }
    }

    @Override
    public boolean onSkillTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        UUID uuid = player.getUUID();
        float exp = (float) data.getProficiency(getId());
        int chargeTime = (int) lerpf(70f, 30f, exp);
        int state = STATES.getOrDefault(uuid, STATE_CHARGE);
        int stateTick = STATE_TICKS.getOrDefault(uuid, 0) + 1;
        STATE_TICKS.put(uuid, stateTick);

        if (state == STATE_CHARGE && stateTick > chargeTime) {
            state = STATE_ACTIVE;
            STATES.put(uuid, state);
            STATE_TICKS.put(uuid, 0);
            if (exp == 1.0f) {
                AABB area = new AABB(player.position(), player.position()).inflate(6);
                List<Entity> entities = player.level().getEntities(player, area, e -> true);
                for (Entity ent : entities) {
                    double modifier = 0.9 + player.level().random.nextDouble() * 0.3;
                    Vec3 delta = ent.getEyePosition().subtract(player.position()).scale(modifier);
                    Vec3 move = delta.normalize().scale(0.5 + player.level().random.nextDouble() * 0.5);
                    ent.setDeltaMovement(move);
                    ent.hurtMarked = true;
                }
            }
        }

        player.fallDistance = 0;

        if (state == STATE_ACTIVE) {
            if (!data.consume(lerpf(10f, 7f, exp), lerpf(40f, 25f, exp))) return false;
            data.addProficiency(getId(), 0.00005f);

            Vec3 dir = DIRECTIONS.get(uuid);
            if (dir != null) {
                double speed = (exp < 0.45f ? 0.7 : 1.2) * lerpf(2f, 3f, exp);
                Vec3 expected = dir.normalize().scale(speed);
                Vec3 cur = player.getDeltaMovement();
                if (player.getVehicle() != null) player.stopRiding();
                player.setDeltaMovement(move(cur.x, expected.x, ACCEL),
                        move(cur.y, expected.y, ACCEL), move(cur.z, expected.z, ACCEL));
                player.hurtMarked = true;
            } else {
                Vec3 from = player.position().add(0, 0.5, 0);
                Vec3 to = player.position().add(0, -0.3, 0);
                HitResult hit = player.level().clip(new ClipContext(from, to,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                double vy = player.getDeltaMovement().y;
                player.setDeltaMovement(player.getDeltaMovement().x,
                        hit.getType() == HitResult.Type.MISS ? vy + 0.078 : 0.1,
                        player.getDeltaMovement().z);
                player.hurtMarked = true;
            }

            if (exp < 0.15f) {
                for (int i = 0; i < 40; i++) {
                    BlockPos bp = new BlockPos(
                            (int) (player.getX() + (player.level().random.nextDouble() * 20 - 10)),
                            (int) (player.getY() + (player.level().random.nextDouble() * 20 - 10)),
                            (int) (player.getZ() + (player.level().random.nextDouble() * 20 - 10)));
                    BlockState bs = player.level().getBlockState(bp);
                    if (bs.isAir()) continue;
                    if (bs.getDestroySpeed(player.level(), bp) < 0
                            || bs.getDestroySpeed(player.level(), bp) > 0.3f) continue;
                    if (!NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(
                            player.level(), bp, bs, player)).isCanceled()) {
                        player.level().destroyBlock(bp, false);
                    }
                }
            }
        }
        data.syncTo(player);
        return true;
    }

    private static double move(double from, double to, double limit) {
        double delta = to - from;
        return from + Math.min(Math.abs(delta), limit) * Math.signum(delta);
    }

    @Override
    public void onSkillTerminate(ServerPlayer player, PlayerAbilityData data) {
        UUID uuid = player.getUUID();
        DIRECTIONS.remove(uuid);
        STATES.remove(uuid);
        STATE_TICKS.remove(uuid);
        Boolean prev = PREV_FLYING.remove(uuid);
        if (prev != null) {
            player.getAbilities().mayfly = prev;
            if (!prev && !player.getAbilities().flying) player.onUpdateAbilities();
        }
        data.setCooldown(getId(), getCooldownTicks(data.getProficiency(getId())));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_STORM_WING, player.getX(), player.getY(), player.getZ(),
                0, 0, 0, 0));
        data.syncTo(player);
    }

    public static boolean isActive(ServerPlayer player) {
        ActiveSkillManager.ActiveState state = ActiveSkillManager.getState(player.getUUID());
        return state != null && "storm_wing".equals(state.skillId);
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(30f, 10f, proficiency);
    }
}
