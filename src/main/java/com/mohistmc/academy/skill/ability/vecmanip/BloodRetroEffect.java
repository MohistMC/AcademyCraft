package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.TpTrace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 BloodRetrograde 1:1：按住蓄力（30 tick 自动释放），纯活体射线 2 格；
 * 命中消耗 ol lerp(55,40)/cp lerp(280,350)、dmg lerp(30,60)、cd lerp(90,40)、exp .002，
 * 客户端生成 6~10 血花 + 9 角度血液飞溅 + vecmanip.blood_retro 音效。
 * 旧本地 walkSpeed lerp(.1,.007,t/20) 属客户端能力修改，1.21 服务端移动校验下未做。
 */
public class BloodRetroEffect implements ChargingSkillEffect {

    public static final int AUTO_RELEASE_TICKS = 30;
    public static final double RANGE = 2.0;

    @Override
    public String getId() {
        return "blood_retro";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return AUTO_RELEASE_TICKS;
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
        return ticks <= AUTO_RELEASE_TICKS;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        float exp = data.getProficiency(getId());
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        EntityHitResult hit = TpTrace.traceEntitiesOnly(player.level(), player, from, to,
                e -> e instanceof LivingEntity living && living.isAlive());
        if (hit == null) return;

        if (!data.consume(lerpf(55f, 40f, exp), lerpf(280f, 350f, exp))) return;
        LivingEntity target = (LivingEntity) hit.getEntity();
        target.hurt(player.damageSources().playerAttack(player), lerpf(30f, 60f, exp));
        target.hurtMarked = true;

        data.addProficiency(getId(), 0.002f);
        data.setCooldown(getId(), getCooldownTicks(exp));

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_BLOOD_SPLASH, target.getX(), target.getY(), target.getZ(),
                0, 0, target.getBbHeight(), 6 + player.level().random.nextInt(4)));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_SOUND, target.getX(), target.getY(), target.getZ(),
                0, 0, 0, VmEffectPacket.SND_BLOOD_RETRO));
        data.syncTo(player);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(90f, 40f, proficiency);
    }
}
