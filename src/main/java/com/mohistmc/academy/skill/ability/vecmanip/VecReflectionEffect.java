package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.ActiveSkillManager;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.TickingSkillEffect;
import com.mohistmc.academy.skill.ability.teleporter.TpTrace;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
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
 * 1.12.2 VecReflection 1:1（开关型持续上下文）：
 * 起手锁过载 lerp(350,250)，每 tick consume(0,lerp(15,11))；
 * 4 格内按 EntityAffection 反射抛射体速度/重建火球（消耗 difficulty*lerp(300,160) CP），
 * 受伤反射见 {@link #handleDamage}，光束反射判定见 RailgunEffect/MeltdownerEffect 的 isReflector。
 */
public class VecReflectionEffect implements TickingSkillEffect {

    private static final Map<UUID, Set<Entity>> VISITED = new HashMap<>();
    private static final Map<UUID, Float> OVERLOAD_KEEP = new HashMap<>();
    private static boolean reflecting = false;

    @Override
    public String getId() {
        return "vec_reflection";
    }

    @Override
    public boolean onSkillStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        data.consume(lerpf(350f, 250f, exp), 0);
        OVERLOAD_KEEP.put(player.getUUID(), data.getCurrentOverload());
        VISITED.put(player.getUUID(), new HashSet<>());
        PacketDistributor.sendToPlayer(player, new VmEffectPacket(
                VmEffectPacket.KIND_WAVE_UI, 0, 0, 0, 0, 0, 0, 3));
        return true;
    }

    @Override
    public boolean onSkillTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        float exp = data.getProficiency(getId());
        Float keep = OVERLOAD_KEEP.get(player.getUUID());
        if (keep != null && data.getCurrentOverload() < keep) data.keepOverload(keep);

        Set<Entity> visited = VISITED.computeIfAbsent(player.getUUID(), k -> new HashSet<>());
        AABB area = new AABB(player.position(), player.position()).inflate(4);
        List<Entity> entities = player.level().getEntities(player, area, e -> true);
        for (Entity entity : entities) {
            if (!visited.add(entity) || EntityAffection.isMarked(entity)) continue;
            if (EntityAffection.getAffectInfo(entity) instanceof EntityAffection.Affected affected) {
                float difficulty = affected.difficulty();
                if (!data.consume(0, difficulty * lerpf(300f, 160f, (float) exp))) continue;
                if (entity instanceof Fireball fireball) {
                    createNewFireball(player, fireball);
                } else {
                    reflect(player, entity);
                    EntityAffection.mark(entity);
                }
                data.addProficiency(getId(), 0.0008f * difficulty);
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                        VmEffectPacket.KIND_WAVE, entity.getX(), entity.getEyeY(), entity.getZ(),
                        player.getYRot(), player.getXRot(), 1.1, 2));
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                        VmEffectPacket.KIND_SOUND, entity.getX(), entity.getEyeY(), entity.getZ(),
                        0, 0, 0, VmEffectPacket.SND_VEC_REFLECTION));
            }
        }

        if (!data.consume(0, lerpf(15f, 11f, (float) exp))) return false;
        data.syncTo(player);
        return true;
    }

    @Override
    public void onSkillTerminate(ServerPlayer player, PlayerAbilityData data) {
        VISITED.remove(player.getUUID());
        OVERLOAD_KEEP.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new VmEffectPacket(
                VmEffectPacket.KIND_WAVE_UI, 0, 0, 0, 0, 0, 0, 2));
        data.syncTo(player);
    }

    /** 旧 VecReflectionContext.reflect：保持原速度大小，方向改为指向视线 20 格处。 */
    public static void reflect(ServerPlayer player, Entity entity) {
        Vec3 lookPos = getLookingPos(player, 20);
        double speed = entity.getDeltaMovement().length();
        Vec3 vel = lookPos.subtract(entity.getEyePosition()).normalize().scale(speed);
        entity.setDeltaMovement(vel);
        entity.hurtMarked = true;
    }

    private static void createNewFireball(ServerPlayer player, Fireball source) {
        source.discard();
        Level level = source.level();
        Vec3 speed = source.getDeltaMovement();
        LivingEntity shooter = source.getOwner() instanceof LivingEntity living ? living : null;
        Fireball fireball;
        if (source instanceof LargeFireball) {
            CompoundTag tag = new CompoundTag();
            source.addAdditionalSaveData(tag);
            fireball = new LargeFireball(level, shooter,
                    shooter == null ? source.position() : shooter.position(), tag.getInt("ExplosionPower"));
        } else if (shooter != null) {
            fireball = new SmallFireball(level, shooter, shooter.position());
        } else {
            fireball = new SmallFireball(level, source.getX(), source.getY(), source.getZ(), Vec3.ZERO);
        }
        fireball.setPos(source.getX(), source.getY(), source.getZ());
        Vec3 lookPos = getLookingPos(player, 20);
        Vec3 vel = lookPos.subtract(source.getEyePosition()).normalize().scale(speed.length());
        fireball.setDeltaMovement(vel);
        EntityAffection.mark(fireball);
        level.addFreshEntity(fireball);
    }

    /** 旧 Raytrace.getLookingPos：实体命中上抬 eyeHeight*0.6，未命中从脚底位置起算。 */
    private static Vec3 getLookingPos(ServerPlayer player, double range) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        HitResult hit = TpTrace.traceCombined(player.level(), player, from, to,
                e -> e instanceof LivingEntity living && living.isAlive());
        if (hit instanceof EntityHitResult entityHit) {
            return entityHit.getLocation().add(0, entityHit.getEntity().getEyeHeight() * 0.6, 0);
        }
        return hit == null || hit.getType() == HitResult.Type.MISS
                ? player.position().add(player.getLookAngle().scale(range))
                : hit.getLocation();
    }

    /** 1.12.2 VecReflection: canceled=true 对应 LivingAttackEvent 预取消（免击退）。 */
    public record DamageReflection(float remaining, boolean canceled) {
    }

    /**
     * 旧 VecReflectionContext.onLivingAttack + onLivingHurt + handleAttack：
     * reflectDamage>=1 时执行完整反射并预取消原攻击（免击退），否则仅减伤。
     */
    public static DamageReflection handleDamage(ServerPlayer player, DamageSource source, float dmg) {
        PlayerAbilityData data = player.getData(
                AcademyAttachments.PLAYER_ABILITY);
        if (!isActive(player)) return new DamageReflection(dmg, false);
        float exp = data.getProficiency("vec_reflection");
        float reflectDamage = lerpf(0.6f, 1.2f, (float) exp) * dmg;
        if (reflecting) return new DamageReflection(Math.max(0, dmg - reflectDamage), false);
        if (reflectDamage < 1f) return new DamageReflection(Math.max(0, dmg - reflectDamage), false);

        reflecting = true;
        try {
            data.consumeForced(0, lerpf(20f, 15f, (float) exp) * dmg);
            data.addProficiency("vec_reflection", dmg * 0.0004f);
            Entity immediate = source.getDirectEntity();
            if (immediate != null && immediate != player) {
                immediate.hurt(player.damageSources().playerAttack(player), reflectDamage);
                immediate.hurtMarked = true;
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                        VmEffectPacket.KIND_WAVE, immediate.getX(), immediate.getEyeY(), immediate.getZ(),
                        player.getYRot(), player.getXRot(), 1.1, 2));
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                        VmEffectPacket.KIND_SOUND, immediate.getX(), immediate.getEyeY(), immediate.getZ(),
                        0, 0, 0, VmEffectPacket.SND_VEC_REFLECTION));
            }
            return new DamageReflection(0f, true);
        } finally {
            reflecting = false;
        }
    }

    public static boolean isActive(ServerPlayer player) {
        ActiveSkillManager.ActiveState state = ActiveSkillManager.getState(player.getUUID());
        return state != null && "vec_reflection".equals(state.skillId);
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return 0;
    }
}
