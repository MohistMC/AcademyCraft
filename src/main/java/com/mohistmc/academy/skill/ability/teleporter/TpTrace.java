package com.mohistmc.academy.skill.ability.teleporter;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * 1.12.2 lambdalib2 Raytrace 的 1.21 等价实现：
 * - traceCombined：方块 + 实体联合射线，取最近命中（旧 traceLiving/perform 语义）。
 * - traceEntitiesOnly：过滤全部方块的纯实体射线（旧 BlockSelectors.filEverything 语义）。
 * - traceBlocksOnly：EntitySelectors.nothing() 语义的纯方块射线。
 */
public final class TpTrace {

    private TpTrace() {
    }

    /** 旧 Raytrace.perform / traceLiving：联合射线，返回最近命中（BLOCK 或 ENTITY）。 */
    public static HitResult traceCombined(Level level, Entity exclude, Vec3 from, Vec3 to,
                                          Predicate<Entity> entityPred) {
        HitResult best = null;
        double bestDist = Double.MAX_VALUE;

        BlockHitResult block = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, exclude));
        if (block.getType() != HitResult.Type.MISS) {
            best = block;
            bestDist = from.distanceTo(block.getLocation());
        }

        EntityHitResult ent = traceEntitiesOnly(level, exclude, from, to, entityPred);
        if (ent != null) {
            double d = from.distanceTo(ent.getLocation());
            if (d < bestDist) {
                best = ent;
            }
        }
        return best;
    }

    /** 纯实体射线：对每个候选实体 bbox（旧 Raytrace.rayTraceEntities 外扩 0.3）clip，取最近。 */
    public static EntityHitResult traceEntitiesOnly(Level level, Entity exclude, Vec3 from, Vec3 to,
                                                    Predicate<Entity> entityPred) {
        EntityHitResult best = null;
        double bestDist = Double.MAX_VALUE;
        double range = from.distanceTo(to);
        for (Entity e : level.getEntities(exclude,
                new AABB(Math.min(from.x, to.x), Math.min(from.y, to.y), Math.min(from.z, to.z),
                        Math.max(from.x, to.x), Math.max(from.y, to.y), Math.max(from.z, to.z))
                        .inflate(Math.max(1.0, range)),
                e -> e != exclude && entityPred.test(e))) {
            var clip = e.getBoundingBox().inflate(0.3).clip(from, to);
            if (clip.isPresent()) {
                double d = from.distanceTo(clip.get());
                if (d < bestDist) {
                    bestDist = d;
                    best = new EntityHitResult(e, clip.get());
                }
            }
        }
        return best;
    }

    /** 旧 Raytrace.traceLiving(player, range, EntitySelectors.nothing())：纯方块射线。 */
    public static BlockHitResult traceBlocksOnly(Level level, Entity exclude, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, exclude));
    }
}
