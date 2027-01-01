package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ActiveSkillManager;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.TickingSkillEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 VecDeviation 1:1（开关型持续上下文）：
 * 起手锁过载下限 lerp(80,50)；每 tick 通用消耗 ol lerp(.5,.2)/cp lerp(5,2.5)
 * 及服务端主消耗 consume(0,lerp(13,5))；5 格内按 EntityAffection 停止抛射体/实体速度，
 * 大火球改为按原爆炸威力爆炸并销毁；伤害减免见 PassiveSkillHandler。
 */
public class VecDeviationEffect implements TickingSkillEffect {

    private static final Map<UUID, Set<Entity>> VISITED = new HashMap<>();
    private static final Map<UUID, Float> OVERLOAD_KEEP = new HashMap<>();

    @Override
    public String getId() {
        return "vec_deviation";
    }

    @Override
    public boolean onSkillStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        data.consume(lerpf(80f, 50f, exp), 0);
        OVERLOAD_KEEP.put(player.getUUID(), data.getCurrentOverload());
        VISITED.put(player.getUUID(), new HashSet<>());
        PacketDistributor.sendToPlayer(player, new VmEffectPacket(
                VmEffectPacket.KIND_WAVE_UI, 0, 0, 0, 0, 0, 0, 1));
        return true;
    }

    @Override
    public boolean onSkillTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        float exp = data.getProficiency(getId());
        Float keep = OVERLOAD_KEEP.get(player.getUUID());
        if (keep != null && data.getCurrentOverload() < keep) data.keepOverload(keep);
        data.consume(lerpf(0.5f, 0.2f, exp), lerpf(5f, 2.5f, exp));
        if (!data.consume(0, lerpf(13f, 5f, exp))) return false;

        Set<Entity> visited = VISITED.computeIfAbsent(player.getUUID(), k -> new HashSet<>());
        AABB area = new AABB(player.position(), player.position()).inflate(5);
        List<Entity> entities = player.level().getEntities(player, area, e -> true);
        for (Entity entity : entities) {
            if (!visited.add(entity) || EntityAffection.isMarked(entity)) continue;
            if (EntityAffection.getAffectInfo(entity) instanceof EntityAffection.Affected affected) {
                float difficulty = affected.difficulty();
                data.consumeForced(0, lerpf(15f, 12f, exp));
                if (entity instanceof LargeFireball large) {
                    CompoundTag tag = new CompoundTag();
                    large.addAdditionalSaveData(tag);
                    int power = tag.getInt("ExplosionPower");
                    entity.discard();
                    boolean griefing = player.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
                    player.level().explode(null, entity.getX(), entity.getY(), entity.getZ(),
                            power, true, griefing ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
                } else if (entity instanceof SmallFireball) {
                    entity.discard();
                } else {
                    if (entity instanceof AbstractArrow arrow) arrow.setBaseDamage(0);
                    entity.setDeltaMovement(Vec3.ZERO);
                    EntityAffection.mark(entity);
                }
                data.addProficiency(getId(), 0.001f * difficulty);
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                        VmEffectPacket.KIND_WAVE, entity.getX(), entity.getEyeY(), entity.getZ(),
                        player.getYRot(), player.getXRot(), 0.6, 1));
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                        VmEffectPacket.KIND_SOUND, entity.getX(), entity.getEyeY(), entity.getZ(),
                        0, 0, 0, VmEffectPacket.SND_VEC_DEVIATION));
            }
        }
        data.syncTo(player);
        return true;
    }

    @Override
    public void onSkillTerminate(ServerPlayer player, PlayerAbilityData data) {
        VISITED.remove(player.getUUID());
        OVERLOAD_KEEP.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new VmEffectPacket(
                VmEffectPacket.KIND_WAVE_UI, 0, 0, 0, 0, 0, 0, 0));
        data.syncTo(player);
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    /** 供 PassiveSkillHandler 判断上下文是否存活。 */
    public static boolean isActive(ServerPlayer player) {
        ActiveSkillManager.ActiveState state = ActiveSkillManager.getState(player.getUUID());
        return state != null && "vec_deviation".equals(state.skillId);
    }
}
