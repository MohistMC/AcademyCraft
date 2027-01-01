package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 MagMovement：持续按住型。
 * 起手 consume(overload = lerp(60,30), 0) 并锁住过载；目标为 25 格内命中的金属方块或金属实体；
 * 按住期间每 tick 消耗 cp = lerp(15,8)，将玩家速度以 ACCEL=0.08 朝目标归一化方向（距离/1.0）调整；
 * 结束时 fallDistance=0，经验 max(0.005, 0.0011*移动距离)。无冷却。
 */
public class MagMovementEffect implements ChargingSkillEffect {

    private static final double ACCEL = 0.08;
    private static final double VELOCITY = 1.0;
    private static final double MAX_DISTANCE = 25.0;
    private static final int MAX_TICKS = 72000;

    private static final Map<UUID, MoveState> STATES = new HashMap<>();

    private static final class MoveState {
        float exp;
        float cp;
        float overload;
        double sx, sy, sz;
        double mox, moy, moz;
        Target target;
        ElectroArcEntity arc;
    }

    private static abstract class Target {
        double x, y, z;

        abstract void tick();

        abstract boolean alive();
    }

    private static final class PointTarget extends Target {
        PointTarget(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        void tick() {
        }

        @Override
        boolean alive() {
            return true;
        }
    }

    private static final class EntityTarget extends Target {
        final Entity entity;

        EntityTarget(Entity entity) {
            this.entity = entity;
            tick();
        }

        @Override
        void tick() {
            x = entity.getX();
            y = entity.getY() + entity.getEyeHeight();
            z = entity.getZ();
        }

        @Override
        boolean alive() {
            return entity.isAlive() && !entity.isRemoved();
        }
    }

    @Override
    public String getId() {
        return "mag_movement";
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
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        MoveState state = new MoveState();
        state.exp = exp;
        state.cp = lerpf(15, 8, exp);
        state.overload = lerpf(60, 30, exp);
        state.sx = player.getX();
        state.sy = player.getY();
        state.sz = player.getZ();
        state.mox = player.getDeltaMovement().x;
        state.moy = player.getDeltaMovement().y;
        state.moz = player.getDeltaMovement().z;

        data.consume(state.overload, 0);
        state.overload = data.getCurrentOverload();

        ElectromasterHelper.TraceHit hit = ElectromasterHelper.traceLiving(player, MAX_DISTANCE);
        if (hit != null) {
            state.target = toTarget(player.serverLevel(), state, hit);
        }
        STATES.put(player.getUUID(), state);

        if (state.target != null) {
            ServerLevel level = player.serverLevel();
            ElectroArcEntity arc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
            Vec3 eye = player.getEyePosition();
            arc.setPos(eye.x, eye.y, eye.z);
            arc.setOwner(player);
            arc.setBeamPattern(ArcPatterns.Pattern.THIN_CONTINUOUS).setLengthFixed(false).setBeam(1.0)
                    .setLife(MAX_TICKS + 10).setWiggle(1.0f, 0.1f, 0.6f);
            level.addFreshEntity(arc);
            state.arc = arc;
            updateArc(player, state);
            AcademySounds.playSound(player, AcademySounds.EM_MOVE_LOOP, 0.5f, 1.0f);
        }
    }

    private Target toTarget(ServerLevel level, MoveState state, ElectromasterHelper.TraceHit hit) {
        if (hit.isBlock()) {
            BlockState bs = level.getBlockState(hit.blockPos());
            if (state.exp < 0.6f && !ElectromasterHelper.isMetalBlock(bs)) {
                return null;
            }
            if (!ElectromasterHelper.isWeakMetalBlock(bs) && !ElectromasterHelper.isMetalBlock(bs)) {
                return null;
            }
            return new PointTarget(hit.hitPos().x, hit.hitPos().y, hit.hitPos().z);
        }
        if (hit.entity() != null && ElectromasterHelper.isEntityMetallic(hit.entity())) {
            return new EntityTarget(hit.entity());
        }
        return null;
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        MoveState state = STATES.get(player.getUUID());
        if (state == null) return false;

        data.keepOverload(state.overload);

        if (state.target != null) {
            state.target.tick();
            applyMotion(player, state);
            updateArc(player, state);
            if (ticks % 20 == 0) {
                AcademySounds.playSound(player, AcademySounds.EM_MOVE_LOOP, 0.5f, 1.0f);
            }
        }

        if ((state.target != null && !state.target.alive()) || !data.consume(0, state.cp)) {
            return false;
        }
        return true;
    }

    private void applyMotion(ServerPlayer player, MoveState state) {
        double dx = state.target.x - player.getX();
        double dy = state.target.y - player.getY();
        double dz = state.target.z - player.getZ();

        Vec3 current = player.getDeltaMovement();
        double lastMo = current.lengthSqr();
        if (Math.abs((state.mox * state.mox + state.moy * state.moy + state.moz * state.moz) - lastMo) > 0.5) {
            state.mox = current.x;
            state.moy = current.y;
            state.moz = current.z;
        }

        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 1e-7) return;

        double mod = dist / VELOCITY;
        dx /= mod;
        dy /= mod;
        dz /= mod;

        state.mox = tryAdjust(state.mox, dx);
        state.moy = tryAdjust(state.moy, dy);
        state.moz = tryAdjust(state.moz, dz);
        player.setDeltaMovement(state.mox, state.moy, state.moz);
        player.hurtMarked = true;
    }

    private static double tryAdjust(double from, double to) {
        double d = to - from;
        if (Math.abs(d) < ACCEL) return to;
        return d > 0 ? from + ACCEL : from - ACCEL;
    }

    private void updateArc(ServerPlayer player, MoveState state) {
        if (state.arc == null || !state.arc.isAlive() || state.target == null) return;
        Vec3 eye = player.getEyePosition();
        Vec3 delta = new Vec3(state.target.x, state.target.y, state.target.z).subtract(eye);
        double len = delta.length();
        if (len < 0.01) return;
        state.arc.setPos(eye.x, eye.y, eye.z);
        state.arc.setBeam(len);
        float yaw = (float) (Math.atan2(-delta.x, delta.z) * 180.0 / Math.PI);
        float pitch = (float) (-Math.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z)) * 180.0 / Math.PI);
        state.arc.setBeamRotation(yaw, pitch);
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        finish(player, data);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        finish(player, data);
    }

    private void finish(ServerPlayer player, PlayerAbilityData data) {
        MoveState state = STATES.remove(player.getUUID());
        if (state == null) return;

        if (state.arc != null) state.arc.discard();

        double traveled = Math.sqrt(
                Math.pow(player.getX() - state.sx, 2)
                        + Math.pow(player.getY() - state.sy, 2)
                        + Math.pow(player.getZ() - state.sz, 2));
        if (!data.isDevMode()) {
            data.addProficiency(getId(), (float) Math.max(0.005f, 0.0011f * (float) traveled));
        }
        player.fallDistance = 0.0f;
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return 0;
    }
}
