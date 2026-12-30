package com.mohistmc.academy.skill.ability;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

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
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        float damage = event.getAmount();
        DamageSource source = event.getSource();

        // Vector deviation: passive damage reduction while CP is available.
        if (victim instanceof ServerPlayer player) {
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            if (data.getCurrentAbility() != null && "vecmanip".equals(data.getCurrentAbility().id())
                    && data.hasLearnedSkill("vec_deviation") && damage <= 9999) {
                float prof = data.getProficiency("vec_deviation");
                float cost = 15f - 3f * prof;
                if (data.getCurrentCp() >= cost) {
                    data.setCurrentCp(data.getCurrentCp() - cost);
                    data.addProficiency("vec_deviation", damage * 0.0006f);
                    player.playSound(AcademySounds.VM_VEC_DEVIATION.value(), 0.5f, 1.0f);
                    damage *= 1f - lerp(0.4f, 0.9f, prof);
                    stopNearbyProjectiles(player);
                    data.syncTo(player);
                }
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

    private static void stopNearbyProjectiles(ServerPlayer player) {
        AABB box = new AABB(player.position(), player.position()).inflate(5.0);
        for (Entity entity : player.level().getEntitiesOfClass(Projectile.class, box)) {
            entity.setDeltaMovement(0, 0, 0);
        }
    }

    private static float lerp(float a, float b, float proficiency) {
        if (proficiency < 0) return 0;
        return a + proficiency * (b - a);
    }
}
