package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 FleshRipping 1:1。
 * 按住蓄力：每 tick 校验 canConsume(cp lerp(130,270))，不满足终止（无冷却）；
 * 客户端实时标记目标（命中=红色威胁标记，无=灰色禁用标记）。
 * 松手执行：命中目标 -> consumeForced(ol lerp(60,50), cp lerp(130,270))，
 * attackIgnoreArmor dmg lerp(5,12)，5% 反胃 100t，冷却 lerp(90,40)，exp .005；
 * 广播血花粒子（4-6 个）+ tp.guts 音效。未命中 -> 终止（无奖励无冷却）。
 */
public class FleshRippingEffect implements ChargingSkillEffect {

    private static final float DISGUST_PROB = 0.05f;

    @Override
    public String getId() {
        return "flesh_ripping";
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
        return 0; // 冷却在命中执行后手动设置
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        // 旧 s_tick：无法支付则终止
        float consumption = getConsumption(data.getProficiency(getId()));
        return data.isDevMode() || data.getCurrentCp() >= consumption;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        execute(player, data);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    /** 旧 s_end。 */
    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        AttackTarget target = getAttackTarget(player, exp);

        if (target.target == null || !data.isDevMode() && data.getCurrentCp() < getConsumption(exp)) {
            // 旧 target == null -> MSG_ABORT 终止；CP 不足终止；均无奖励无冷却
            return;
        }

        data.consumeForced(getOverload(exp), getConsumption(exp));
        TPSkillHelper.critAttackIgnoreArmor(player, data, target.target, getDamage(exp));
        if (player.getRandom().nextDouble() < DISGUST_PROB) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        }
        data.setCooldown(getId(), (int) lerpf(90f, 40f, exp));
        data.addProficiency(getId(), 0.005f);

        // 旧 c_endEffect：血花 + tp.guts 音效；width<0 标记目标是玩家，客户端补 1.6 高度修正
        Entity e = target.target;
        double width = e instanceof Player ? -e.getBbWidth() : e.getBbWidth();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new TpEffectPacket(
                TpEffectPacket.TYPE_BLOOD_SPLASH,
                e.getX(), e.getY(), e.getZ(), 0, 0, 0,
                width, e.getBbHeight()));
        data.syncTo(player);
    }

    private float getDamage(float exp) {
        return lerpf(5f, 12f, exp);
    }

    private float getConsumption(float exp) {
        return lerpf(130f, 270f, exp);
    }

    private float getOverload(float exp) {
        return lerpf(60f, 50f, exp);
    }

    /**
     * 旧 getAttackTarget：联合射线（living + 方块）。保留旧 quirk：
     * 方块命中时 target = null、dest = 命中点（灰标记）。
     */
    public static AttackTarget getAttackTarget(ServerPlayer player, float exp) {
        return getAttackTarget(player.serverLevel(), player, exp);
    }

    /** 客户端/服务端共用目标判定（旧 FRContext.getAttackTarget）。 */
    public static AttackTarget getAttackTarget(Level level, Player player, float exp) {
        double range = lerpf(6f, 14f, exp);
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));

        HitResult trace = TpTrace.traceCombined(level, player, from, to,
                e -> e instanceof LivingEntity living && living.isAlive());
        Entity target = null;
        Vec3 dest;
        if (trace instanceof EntityHitResult entityHit) {
            target = entityHit.getEntity();
            dest = entityHit.getLocation();
        } else if (trace.getType() != HitResult.Type.MISS) {
            dest = trace.getLocation();
        } else {
            dest = player.position().add(player.getLookAngle().scale(range));
        }
        return new AttackTarget(dest, target);
    }

    public record AttackTarget(Vec3 dest, Entity target) {
    }

}
