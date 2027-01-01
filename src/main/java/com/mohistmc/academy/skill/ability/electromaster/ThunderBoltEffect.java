package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.SkillEffect;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ThunderBolt：单次按键。
 * cp = lerp(280,420), overload = lerp(50,27)；射程 20，AOE 半径 8；
 * 主目标伤害 lerp(10,25)，AOE 伤害 lerp(6,15)；exp>0.2 时 80% 施加缓慢（目标 40t，AOE 20t，等级 3）；
 * 命中时经验 0.005，否则 0.003；冷却 (int)lerp(120,50)。
 */
public class ThunderBoltEffect implements SkillEffect {

    private static final double RANGE = 20.0;
    private static final double AOE_RANGE = 8.0;

    @Override
    public String getId() {
        return "thunder_bolt";
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        if (!data.consume(lerpf(50, 27, exp), lerpf(280, 420, exp))) return;

        ServerLevel level = player.serverLevel();
        float damage = lerpf(10, 25, exp);
        float aoeDamage = lerpf(6, 15, exp);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(RANGE));

        Entity target = null;
        Vec3 point = end;
        EntityHitResult entityHit = traceEntity(level, player, eye, end);
        double entityDist = entityHit == null ? Double.MAX_VALUE : eye.distanceTo(entityHit.getLocation());
        BlockTrace blockHit = traceBlock(level, eye, end, RANGE);
        double blockDist = blockHit == null ? Double.MAX_VALUE : eye.distanceTo(blockHit.hitPos);

        if (entityHit != null && entityDist <= blockDist) {
            target = entityHit.getEntity();
            point = entityHit.getLocation().add(0, target.getEyeHeight(), 0);
        } else if (blockHit != null) {
            point = blockHit.hitPos;
        }

        if (target != null) {
            ElectromasterHelper.attack(player, target, damage);
            if (exp > 0.2f && level.random.nextFloat() < 0.8f && target instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
            }
        }

        final Entity hitTarget = target;
        List<Entity> aoes = new ArrayList<>();
        for (Entity e : level.getEntities(player, new AABB(point.x - AOE_RANGE, point.y - AOE_RANGE, point.z - AOE_RANGE,
                point.x + AOE_RANGE, point.y + AOE_RANGE, point.z + AOE_RANGE),
                e -> e instanceof LivingEntity && e.isAlive() && e != player && e != hitTarget)) {
            aoes.add(e);
            ElectromasterHelper.attack(player, e, aoeDamage);
            if (exp > 0.2f && level.random.nextFloat() < 0.8f && e instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3));
            }
        }

        boolean effective = target != null || !aoes.isEmpty();
        if (!data.isDevMode()) {
            data.addProficiency(getId(), effective ? 0.005f : 0.003f);
            data.setCooldown(getId(), (int) lerpf(120, 50, exp));
        }

        // 客户端视觉：3 条 strongArc（length=RANGE, lengthFixed=true）+ 每个 AOE 目标一条 aoeArc，点为目标落点
        for (int i = 0; i < 3; i++) {
            ElectroArcEntity mainArc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
            mainArc.setPos(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
            mainArc.setOwner(player).setBeamRotation(player.getYRot(), player.getXRot());
            mainArc.setBeamPattern(ArcPatterns.Pattern.STRONG).setLengthFixed(true).setBeam(RANGE).setLife(20);
            level.addFreshEntity(mainArc);
        }
        for (Entity e : aoes) {
            ElectroArcEntity aoeArc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
            aoeArc.setPos(point.x, point.y, point.z);
            Vec3 eyePos = e.getEyePosition();
            double dx = eyePos.x - point.x;
            double dy = eyePos.y - point.y;
            double dz = eyePos.z - point.z;
            float yaw = (float) (-Math.atan2(dx, dz) * 180.0 / Math.PI);
            float pitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI);
            aoeArc.setBeamRotation(yaw, pitch);
            aoeArc.setBeamPattern(ArcPatterns.Pattern.AOE).setLengthFixed(false)
                    .setBeam(Math.sqrt(dx * dx + dy * dy + dz * dz))
                    .setLife(15 + level.random.nextInt(10));
            level.addFreshEntity(aoeArc);
        }
        AcademySounds.playSound(level, player.getX(), player.getY(), player.getZ(),
                AcademySounds.EM_ARC_STRONG, SoundSource.AMBIENT, 0.6f, 1.0f);
    }

    private EntityHitResult traceEntity(ServerLevel level, Player player, Vec3 start, Vec3 end) {
        Entity closest = null;
        double closestDist = Double.MAX_VALUE;
        Vec3 hitPos = null;
        for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(RANGE + 2),
                e -> e != player && e.isAlive() && e.isPickable())) {
            var clip = entity.getBoundingBox().inflate(0.3).clip(start, end);
            if (clip.isPresent()) {
                double d = start.distanceTo(clip.get());
                if (d < closestDist) {
                    closestDist = d;
                    closest = entity;
                    hitPos = clip.get();
                }
            }
        }
        return closest == null ? null : new EntityHitResult(closest, hitPos);
    }

    private BlockTrace traceBlock(ServerLevel level, Vec3 start, Vec3 end, double range) {
        Vec3 dir = end.subtract(start).normalize();
        for (double d = 0.0; d <= range; d += 0.1) {
            Vec3 p = start.add(dir.scale(d));
            BlockPos bp = BlockPos.containing(p);
            BlockState state = level.getBlockState(bp);
            if (!state.isAir() && !state.getCollisionShape(level, bp).isEmpty()
                    && !state.canBeReplaced()) {
                return new BlockTrace(p, bp);
            }
        }
        return null;
    }

    private record BlockTrace(Vec3 hitPos, BlockPos pos) {}

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(120, 50, proficiency);
    }
}
