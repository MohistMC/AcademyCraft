package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 VecAccel 1:1：蓄力 20 tick，松手沿 (yaw, pitch-10) 发射初速 sin(lerp(.4,1,t/20))*2.5。
 * 熟练度 <=0.5 时要求脚下 2 格内有方块；消耗 ol lerp(30,15)/cp lerp(120,80)、cd lerp(80,50)、exp .002。
 */
public class VecAccelEffect implements ChargingSkillEffect {

    public static final int MAX_CHARGE = 20;
    public static final double MAX_VELOCITY = 2.5;

    @Override
    public String getId() {
        return "vec_accel";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_CHARGE;
    }

    @Override
    public boolean showChargingHud() {
        return true; // 仅用于同步蓄力 tick 给客户端抛物线预览；ChargingHudOverlay 对此技能隐藏
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        return ticks <= MAX_CHARGE;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        float exp = data.getProficiency(getId());
        if (exp <= 0.5f && !checkGround(player)) return;

        float cp = lerpf(120f, 80f, exp);
        float overload = lerpf(30f, 15f, exp);
        if (!data.consume(overload, cp)) return;

        double prog = Math.max(0, Math.min(1, Math.min(ticks, MAX_CHARGE) / (double) MAX_CHARGE));
        double speed = Math.sin(lerpf(0.4f, 1.0f, (float) prog)) * MAX_VELOCITY;
        Vec3 dir = initSpeed(player, speed);

        if (player.getVehicle() != null) player.stopRiding();
        player.setDeltaMovement(dir);
        player.hurtMarked = true;
        player.fallDistance = 0;

        data.addProficiency(getId(), 0.002f);
        data.setCooldown(getId(), getCooldownTicks(exp));

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_SOUND, player.getX(), player.getY(), player.getZ(),
                0, 0, 0, VmEffectPacket.SND_VEC_ACCEL));
        data.syncTo(player);
    }

    /** 旧 initSpeed：EntityLook(yaw, pitch-10).toVec3 * speed。 */
    public static Vec3 initSpeed(ServerPlayer player, double speed) {
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        float pitch = (player.getXRot() - 10f) * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch),
                Mth.cos(yaw) * Mth.cos(pitch)).scale(speed);
    }

    /** 旧 checkGround：脚下 2 格纯方块射线命中。 */
    public static boolean checkGround(ServerPlayer player) {
        Vec3 from = player.position();
        Vec3 to = from.add(0, -2, 0);
        BlockHitResult hit = player.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return false;
        BlockPos bp = hit.getBlockPos();
        BlockState state = player.level().getBlockState(bp);
        return !state.isAir();
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(80f, 50f, proficiency);
    }
}
