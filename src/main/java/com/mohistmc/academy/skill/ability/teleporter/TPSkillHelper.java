package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 1.12.2 TPSkillHelper 1:1：空间掌握暴击系统。
 * 攻击时按 空间掌握(exp) 判定概率，概率来源 dim_folding_theorem / space_fluct 熟练度；
 * 命中后 damage × rates[level]，聊天提示 + 向施法者客户端发包生成暴击粒子，
 * 并向两个被动技能累积熟练度（旧 addSkillExp(dimFolding, (i+1)*0.005) / addSkillExp(spaceFluct, 0.0001)）。
 */
public final class TPSkillHelper {

    private static final String TPC_ID = "ac_tpcount";
    /** 防止 PassiveSkillHandler 的通用暴击事件与技能暴击重复结算。 */
    public static final String SKILL_ATTACK_FLAG = "ac_tp_skill_attack";

    /** 旧 rates[]：三档暴击倍率。 */
    public static final float[] RATES = {1.3f, 1.6f, 2.6f};

    private TPSkillHelper() {
    }

    /** 旧 incrTPCount：player.getEntityData().setInteger("ac_tpcount", +1)。 */
    public static void incrTPCount(ServerPlayer player) {
        var tag = player.getPersistentData();
        tag.putInt(TPC_ID, tag.getInt(TPC_ID) + 1);
    }

    /**
     * 旧 TPSkillHelper.attack：普通（含护甲）攻击。
     */
    public static void critAttack(ServerPlayer player, PlayerAbilityData data,
                                  Entity target, float damage) {
        critAttack(player, data, target, damage, false);
    }

    /**
     * 旧 TPSkillHelper.attackIgnoreArmor：无护甲攻击。
     */
    public static void critAttackIgnoreArmor(ServerPlayer player, PlayerAbilityData data,
                                             Entity target, float damage) {
        critAttack(player, data, target, damage, true);
    }

    private static void critAttack(ServerPlayer player, PlayerAbilityData data,
                                   Entity target, float damage, boolean ignoreArmor) {
        for (int i = 0; i < 3; ++i) {
            if (player.getRandom().nextFloat() < prob(data, i)) {
                damage *= RATES[i];
                player.sendSystemMessage(Component.translatable("ability.teleporter.crithit", RATES[i]));
                data.addProficiency("dim_folding_theorem", (i + 1) * 0.005f);
                data.addProficiency("space_fluct", 0.0001f);

                // 旧 NetworkMessage "fire" -> 客户端 TPCritHitEvent -> CriticalHitEffect 粒子
                PacketDistributor.sendToPlayer(player,
                        new TpEffectPacket(TpEffectPacket.TYPE_CRIT_PARTICLES,
                                target.getX(), target.getY(), target.getZ(), 0, 0, 0,
                                target.getBbWidth(), target.getBbHeight()));
                break;
            }
        }
        var persistent = player.getPersistentData();
        persistent.putBoolean(SKILL_ATTACK_FLAG, true);
        try {
            applyDamage(player, target, damage, ignoreArmor);
        } finally {
            persistent.remove(SKILL_ATTACK_FLAG);
        }
    }

    /** 旧 tryLerp：l == -1（未学习）时返回 0。 */
    private static float tryLerp(float a, float b, float l) {
        if (l == -1) return 0;
        return a + l * (b - a);
    }

    private static float prob(PlayerAbilityData data, int level) {
        float dimFoldingExp = data.hasLearnedSkill("dim_folding_theorem")
                ? data.getProficiency("dim_folding_theorem") : -1;
        float spaceFluctExp = data.hasLearnedSkill("space_fluct")
                ? data.getProficiency("space_fluct") : -1;
        return switch (level) {
            case 0 -> tryLerp(0.1f, 0.2f, dimFoldingExp) + tryLerp(0.18f, 0.25f, spaceFluctExp);
            case 1 -> tryLerp(0.10f, 0.15f, spaceFluctExp);
            case 2 -> tryLerp(0.01f, 0.03f, spaceFluctExp);
            default -> throw new IllegalArgumentException();
        };
    }

    /**
     * 旧 ctx.attack（SkillDamageSource）/ attackIgnoreArmor（setDamageBypassesArmor）。
     * 1.21 无直连的"绕过护甲"伤害源，按 MC 护甲公式反推补偿伤害（上限 0.8 免伤补偿）。
     */
    private static void applyDamage(ServerPlayer player, Entity target, float damage, boolean ignoreArmor) {
        if (!(target instanceof LivingEntity living) || damage <= 0) return;
        float finalDamage = damage;
        if (ignoreArmor) {
            float armor = living.getArmorValue();
            float toughness = (float) living.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            float reduction = Math.min(20f, Math.max(armor / 5f, armor - damage / (2f + toughness * 0.25f))) / 25f;
            float factor = 1f - Math.min(reduction, 0.8f);
            if (factor > 0.01f) finalDamage = damage / factor;
        }
        living.invulnerableTime = -1;
        living.hurt(player.damageSources().playerAttack(player), finalDamage);
    }
}
