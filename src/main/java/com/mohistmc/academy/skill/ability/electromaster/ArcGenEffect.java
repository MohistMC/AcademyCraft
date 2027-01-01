package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.SkillEffect;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ArcGen：单次按键。
 * 消耗 overload = lerp(18,11), cp = lerp(30,70)；range = lerp(6,15), damage = lerp(5,9)；
 * 点火概率 lerp(0,0.6)，水面 exp>0.5 时 10% 掉落熟鱼；命中实体/方块分别获得经验；
 * 冷却 (int)lerp(15,5)。
 */
public class ArcGenEffect implements SkillEffect {

    @Override
    public String getId() {
        return "arc_gen";
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        float cp = lerpf(30, 70, exp);
        float overload = lerpf(18, 11, exp);
        if (!data.consume(overload, cp)) return;

        float range = lerpf(6, 15, exp);
        float damage = lerpf(5, 9, exp);
        float igniteProb = lerpf(0, 0.6f, exp);
        double fishProb = exp > 0.5f ? 0.1 : 0;

        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        TraceResult result = trace(level, player, eye, look, range);

        ElectroArcEntity arc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
        arc.setPos(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
        arc.setOwner(player).setBeamRotation(player.getYRot(), player.getXRot());
        arc.setBeamPattern(ArcPatterns.Pattern.WEAK).setLengthFixed(false).setBeam(range)
                .setLife(10).setWiggle(0.7f, 0.1f, 0.4f);
        level.addFreshEntity(arc);
        AcademySounds.playSound(level, player.getX(), player.getY(), player.getZ(),
                AcademySounds.EM_ARC_WEAK, SoundSource.AMBIENT, 0.5f, 1.0f);

        if (result == null) return;

        float expIncr;
        if (result.entity != null) {
            ElectromasterHelper.attack(player, result.entity, damage);
            expIncr = lerpf(0.0048f, 0.0072f, exp);
        } else {
            BlockPos pos = result.blockPos;
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.WATER)) {
                if (level.random.nextDouble() < fishProb) {
                    ItemEntity fish = new ItemEntity(level, result.hitPos.x, result.hitPos.y, result.hitPos.z,
                            new ItemStack(Items.COOKED_COD));
                    level.addFreshEntity(fish);
                }
            } else if (level.random.nextDouble() < igniteProb) {
                BlockPos firePos = pos.above();
                if (level.isEmptyBlock(firePos) && state.isSolid()
                        && ElectromasterHelper.canBreak(player, firePos)) {
                    level.setBlockAndUpdate(firePos, Blocks.FIRE.defaultBlockState());
                }
            }
            expIncr = lerpf(0.0018f, 0.0027f, exp);
        }
        if (!data.isDevMode()) {
            data.addProficiency(getId(), expIncr);
            data.setCooldown(getId(), (int) lerpf(15, 5, exp));
        }
    }

    private TraceResult trace(ServerLevel level, ServerPlayer player, Vec3 start, Vec3 dir, double range) {
        EntityHitResult entityHit = null;
        double entityDist = Double.MAX_VALUE;
        Vec3 end = start.add(dir.scale(range));
        for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(range + 2),
                e -> e != player && e.isAlive() && e.isPickable())) {
            var clip = entity.getBoundingBox().inflate(0.3).clip(start, end);
            if (clip.isPresent()) {
                double d = start.distanceTo(clip.get());
                if (d < entityDist) {
                    entityDist = d;
                    entityHit = new EntityHitResult(entity, clip.get());
                }
            }
        }

        TraceResult blockResult = null;
        double blockDist = Double.MAX_VALUE;
        for (double d = 0.0; d <= range; d += 0.1) {
            Vec3 p = start.add(dir.scale(d));
            BlockPos bp = BlockPos.containing(p);
            BlockState state = level.getBlockState(bp);
            boolean water = state.is(Blocks.WATER);
            if (water || !state.getCollisionShape(level, bp).isEmpty()) {
                blockResult = new TraceResult();
                blockResult.blockPos = bp;
                blockResult.hitPos = p;
                blockDist = d;
                break;
            }
        }

        if (entityHit != null && entityDist <= blockDist) {
            TraceResult r = new TraceResult();
            r.entity = entityHit.getEntity();
            r.hitPos = entityHit.getLocation();
            return r;
        }
        return blockResult;
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(15, 5, proficiency);
    }

    private static class TraceResult {
        Entity entity;
        BlockPos blockPos;
        Vec3 hitPos;
    }
}
