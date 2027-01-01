package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.TpTrace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 DirectedShock 1:1：蓄力窗口 (6,50)，200 tick 容忍上限；
 * 纯活体射线 3 格，命中攻击 ol lerp(18,12)/cp lerp(50,100)、dmg lerp(7,15)，
 * 击退（exp>=.25，保留旧 motionZ=delta.y*-0.7 quirk），cd lerp(60,20)、exp .0035/.0010。
 */
public class DirShockEffect implements ChargingSkillEffect {

    public static final int MIN_TICKS = 6;
    public static final int MAX_ACCEPTED_TICKS = 50;
    public static final int MAX_TOLERANT_TICKS = 200;
    public static final double RANGE = 3.0;

    @Override
    public String getId() {
        return "dir_shock";
    }

    @Override
    public int getMinChargeTicks() {
        return MIN_TICKS;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_TOLERANT_TICKS;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        return ticks <= MAX_TOLERANT_TICKS;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        if (ticks <= MIN_TICKS || ticks >= MAX_ACCEPTED_TICKS) return;

        float exp = data.getProficiency(getId());
        if (!data.consume(lerpf(18f, 12f, exp), lerpf(50f, 100f, exp))) return;

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_SOUND, player.getX(), player.getY(), player.getZ(),
                0, 0, 0, VmEffectPacket.SND_DIRECTED_SHOCK));

        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        EntityHitResult hit = TpTrace.traceEntitiesOnly(player.level(), player, from, to,
                e -> e instanceof LivingEntity living && living.isAlive());

        if (hit != null) {
            Entity target = hit.getEntity();
            target.hurt(player.damageSources().playerAttack(player), lerpf(7f, 15f, exp));
            knockback(player, target, exp);
            Vec3 delta = target.position().subtract(player.position()).normalize().scale(0.24);
            target.setDeltaMovement(target.getDeltaMovement().add(delta));
            target.hurtMarked = true;
            data.setCooldown(getId(), getCooldownTicks(exp));
            data.addProficiency(getId(), 0.0035f);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                    VmEffectPacket.KIND_WAVE, target.getX(), target.getEyeY(), target.getZ(),
                    player.getYRot(), player.getXRot(), 1.0, 1));
            // 旧 DirectedShockContext.c_perform：ACSounds.playClient(player, directed_shock, AMBIENT, 0.5f)
            PacketDistributor.sendToPlayer(player, new VmEffectPacket(
                    VmEffectPacket.KIND_SOUND, player.getX(), player.getEyeY(), player.getZ(),
                    0, 0, 0, VmEffectPacket.SND_DIRECTED_SHOCK));
        } else {
            data.addProficiency(getId(), 0.0010f);
        }
        data.syncTo(player);
    }

    /** 旧 knockback：保留 motionZ = delta.y * -0.7 的 quirk。 */
    public static void knockback(Entity player, Entity target, float exp) {
        if (exp < 0.25f) return;
        Vec3 delta = player.getEyePosition().subtract(target.getEyePosition()).normalize();
        delta = new Vec3(delta.x, delta.y - 0.6, delta.z).normalize();
        target.setPos(target.getX(), target.getY() + 0.1, target.getZ());
        target.setDeltaMovement(delta.x * -0.7, delta.y * -0.7, delta.y * -0.7);
        target.hurtMarked = true;
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(60f, 20f, proficiency);
    }
}
