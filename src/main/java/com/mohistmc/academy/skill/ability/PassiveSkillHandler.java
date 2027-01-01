package com.mohistmc.academy.skill.ability;

import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.TPSkillHelper;
import com.mohistmc.academy.skill.ability.vecmanip.VecDeviationEffect;
import com.mohistmc.academy.skill.ability.vecmanip.VecReflectionEffect;
import com.mohistmc.academy.network.MdParticleEmitter;
import com.mohistmc.academy.network.VmEffectPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Server-side passive skill effects: radiation intensify, space crit and vector deviation. */
@EventBusSubscriber(modid = AcademyCraft.MODID)
public final class PassiveSkillHandler {

    private static final String RAD_MARK_TICK = "ac_md_marktick";
    private static final String RAD_MARK_RATE = "ac_md_markrate";
    private static final float[] CRIT_RATES = {1.3f, 1.6f, 2.6f};

    private PassiveSkillHandler() {}

    /** Called when a meltdowner beam hits a target: applies the beta radiation mark. */
    public static void markRadIntensify(ServerPlayer attacker, LivingEntity target) {
        PlayerAbilityData data = attacker.getData(AcademyAttachments.PLAYER_ABILITY);
        if (data.getCurrentAbility() == null || !"meltdowner".equals(data.getCurrentAbility().id())) return;
        if (!data.hasLearnedSkill("rad_intensify")) return;

        int tick = Math.max(60, target.getPersistentData().getInt(RAD_MARK_TICK));
        float rate = 1.4f + 0.4f * Math.clamp(data.getMaxCp() / 8000f, 0f, 1f);
        target.getPersistentData().putInt(RAD_MARK_TICK, tick);
        target.getPersistentData().putFloat(RAD_MARK_RATE, rate);
    }

    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (entity.level().isClientSide()) return;
        int tick = entity.getPersistentData().getInt(RAD_MARK_TICK);
        if (tick > 0) {
            entity.getPersistentData().putInt(RAD_MARK_TICK, tick - 1);
            // 1.12.2 MDDamageHelper.onUpdateClient：标记期间每 tick 0~3 个 MdParticle 环绕目标
            if (entity.level() instanceof ServerLevel level) {
                int times = RandUtils.rangei(0, 3);
                List<double[]> parts = new ArrayList<>(times);
                while (times-- > 0) {
                    double r = RandUtils.ranged(.6, .7) * entity.getBbWidth();
                    double theta = level.random.nextDouble() * Math.PI * 2;
                    double h = RandUtils.ranged(0, entity.getBbHeight());
                    Vec3 vel = new Vec3(level.random.nextDouble() * 2 - 1,
                            level.random.nextDouble() * 2 - 1,
                            level.random.nextDouble() * 2 - 1).normalize().scale(0.02);
                    parts.add(new double[]{
                            entity.getX() + r * Math.sin(theta), entity.getY() + h,
                            entity.getZ() + r * Math.cos(theta),
                            vel.x, vel.y, vel.z});
                }
                MdParticleEmitter.emit(level, entity.getX(), entity.getY(), entity.getZ(),
                        parts, MdParticleEmitter.STYLE_DEFAULT);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        float damage = event.getAmount();
        DamageSource source = event.getSource();

        // VecDeviation / VecReflection：1.12.2 各自上下文存活时才生效。
        if (victim instanceof ServerPlayer player && damage <= 9999) {
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            if (VecDeviationEffect.isActive(player) && data.hasLearnedSkill("vec_deviation")) {
                float prof = data.getProficiency("vec_deviation");
                float consumption = Math.min(data.getCurrentCp(), lerp(15f, 12f, prof));
                data.consume(0, consumption);
                data.addProficiency("vec_deviation", damage * 0.0006f);
                damage *= 1f - lerp(0.4f, 0.9f, prof);
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                        player, new VmEffectPacket(VmEffectPacket.KIND_SOUND,
                                player.getX(), player.getY(), player.getZ(),
                                0, 0, 0, VmEffectPacket.SND_VEC_DEVIATION));
                data.syncTo(player);
            }
            if (VecReflectionEffect.isActive(player) && data.hasLearnedSkill("vec_reflection")) {
                VecReflectionEffect.DamageReflection reflected =
                        VecReflectionEffect.handleDamage(player, source, damage);
                if (reflected.canceled()) {
                    event.setCanceled(true);
                    return;
                }
                damage = reflected.remaining();
            }
        }

        // Beta radiation intensify: marked targets take amplified damage.
        int markTick = victim.getPersistentData().getInt(RAD_MARK_TICK);
        if (markTick > 0) {
            damage *= victim.getPersistentData().getFloat(RAD_MARK_RATE);
        }

        // Dimension Folding Theorem / Space Fluctuation: teleporter critical hits.
        if (source.getEntity() instanceof ServerPlayer attacker) {
            damage = applyTeleporterCrit(attacker, damage);
        }

        event.setAmount(damage);
    }

    private static float applyTeleporterCrit(ServerPlayer attacker, float damage) {
        if (attacker.getPersistentData().getBoolean(TPSkillHelper.SKILL_ATTACK_FLAG)) {
            return damage;
        }
        PlayerAbilityData data = attacker.getData(AcademyAttachments.PLAYER_ABILITY);
        if (data.getCurrentAbility() == null || !"teleporter".equals(data.getCurrentAbility().id())) return damage;

        float dim = data.hasLearnedSkill("dim_folding_theorem") ? data.getProficiency("dim_folding_theorem") : -1f;
        float space = data.hasLearnedSkill("space_fluct") ? data.getProficiency("space_fluct") : -1f;
        if (dim < 0 && space < 0) return damage;

        for (int i = 0; i < CRIT_RATES.length; i++) {
            float prob = switch (i) {
                case 0 -> lerp(0.1f, 0.2f, dim) + lerp(0.18f, 0.25f, space);
                case 1 -> lerp(0.10f, 0.15f, space);
                default -> lerp(0.01f, 0.03f, space);
            };
            if (prob > 0 && attacker.getRandom().nextFloat() < prob) {
                attacker.sendSystemMessage(Component.translatable("ability.teleporter.crithit", CRIT_RATES[i]));
                data.addProficiency("dim_folding_theorem", (i + 1) * 0.005f);
                data.addProficiency("space_fluct", 0.0001f);
                return damage * CRIT_RATES[i];
            }
        }
        return damage;
    }

    private static float lerp(float a, float b, float proficiency) {
        if (proficiency < 0) return 0;
        return a + proficiency * (b - a);
    }
}
