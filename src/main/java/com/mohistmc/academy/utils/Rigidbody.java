package com.mohistmc.academy.utils;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 1.12.2 cn.lambdalib2.util.entityx.handlers.Rigidbody + cn.lambdalib2.util.Raytrace 1:1 移植。
 *
 * <p>accurateCollision=true 时，按 1.12.2 EntityBlock 的 1x1x1 碰撞盒（宽/2=0.5、高=1.0，
 * Y 从脚底 posY 到 posY+height）取 8 个角点，逐角点向 {@code corner + motion} 做精确射线；
 * 命中实体（AABB 外扩 0.3）或方块（逐格 DDA + 体素碰撞形状裁剪，最多 200 步）后派发碰撞回调。
 * 之后按 gravity / linearDrag 更新 motion、记录 prevPos、并 {@code setPos(pos + motion)}。
 */
public class Rigidbody {

    /** 1.12.2 cn.lambdalib2.util.IBlockSelector。 */
    @FunctionalInterface
    public interface IBlockSelector {
        boolean accepts(Level level, BlockPos pos, BlockState state);
    }

    /** 1.12.2 BlockSelectors.filNormal：具备碰撞形状且非液体/火焰等不可碰撞方块。 */
    public static final IBlockSelector FIL_NORMAL = (level, pos, state) ->
            !state.getCollisionShape(level, pos).isEmpty();

    public double gravity = 0.0;
    public double linearDrag = 1.0;
    public Predicate<Entity> entitySel;
    public IBlockSelector blockFil = FIL_NORMAL;
    public boolean accurateCollision = false;

    /** 1.12.2 Rigidbody.onUpdate 的碰撞事件等价回调。 */
    protected void onCollide(HitResult result) {
    }

    /**
     * 1.12.2 Rigidbody.onUpdate：先以当前 motion 做碰撞射线并回调，再施加重力/阻力、推进位置。
     */
    public HitResult onUpdate(Entity entity, Level level) {
        HitResult hit = traceCollision(entity, level);
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            onCollide(hit);
        }

        Vec3 motion = entity.getDeltaMovement();
        double mx = motion.x * linearDrag;
        double my = (motion.y - gravity) * linearDrag;
        double mz = motion.z * linearDrag;
        entity.setDeltaMovement(mx, my, mz);
        entity.setOldPosAndRot();
        entity.setPos(entity.getX() + mx, entity.getY() + my, entity.getZ() + mz);
        return hit;
    }

    /** 1.12.2 Rigidbody.onUpdate 中 accurateCollision 分支的碰撞射线检测。 */
    public HitResult traceCollision(Entity entity, Level level) {
        Vec3 motion = entity.getDeltaMovement();
        if (accurateCollision) {
            float halfW = entity.getBbWidth() / 2.0F;
            float height = entity.getBbHeight();
            double x = entity.getX(), y = entity.getY(), z = entity.getZ();
            double h = halfW;
            Vec3[] corners = {
                new Vec3(x - h, y, z - h), new Vec3(x - h, y, z + h),
                new Vec3(x + h, y, z + h), new Vec3(x + h, y, z - h),
                new Vec3(x - h, y + height, z - h), new Vec3(x - h, y + height, z + h),
                new Vec3(x + h, y + height, z + h), new Vec3(x + h, y + height, z - h)
            };
            for (Vec3 corner : corners) {
                HitResult hit = Raytrace.perform(level, corner, corner.add(motion), entitySel, blockFil);
                if (hit != null) {
                    return hit;
                }
            }
            return null;
        }
        Vec3 start = entity.position();
        return Raytrace.perform(level, start, start.add(motion), entitySel, blockFil);
    }

    /** 1.12.2 cn.lambdalib2.util.Raytrace。 */
    public static final class Raytrace {

        /** 取实体与方块中距离起点更近的命中；均无命中返回 null（等价旧 MISS 不派发事件）。 */
        public static HitResult perform(Level level, Vec3 start, Vec3 end,
                                        Predicate<Entity> entitySel, IBlockSelector blockFil) {
            HitResult entityHit = rayTraceEntities(level, start, end, entitySel);
            HitResult blockHit = rayTraceBlocks(level, start, end, blockFil);
            if (entityHit != null && blockHit != null) {
                return start.distanceToSqr(entityHit.getLocation())
                        <= start.distanceToSqr(blockHit.getLocation()) ? entityHit : blockHit;
            }
            return entityHit != null ? entityHit : blockHit;
        }

        /** 1.12.2 Raytrace.rayTraceEntities：可碰撞实体 AABB 外扩 0.3，取最近命中点。 */
        public static HitResult rayTraceEntities(Level level, Vec3 start, Vec3 end,
                                                 Predicate<Entity> entitySel) {
            AABB searchBox = new AABB(start, end).inflate(1.0);
            List<Entity> list = level.getEntities((Entity) null, searchBox,
                    e -> entitySel == null || entitySel.test(e));
            Entity best = null;
            Vec3 bestPos = null;
            double minDist = 0.0;
            for (Entity entity : list) {
                if (!entity.isPickable()) {
                    continue;
                }
                if (entitySel != null && !entitySel.test(entity)) {
                    continue;
                }
                Optional<Vec3> hitVec = entity.getBoundingBox().inflate(0.3).clip(start, end);
                if (hitVec.isEmpty()) {
                    continue;
                }
                double distSq = start.distanceToSqr(hitVec.get());
                if (distSq < minDist || minDist == 0.0) {
                    best = entity;
                    bestPos = hitVec.get();
                    minDist = distSq;
                }
            }
            return best == null ? null : new EntityHitResult(best, bestPos);
        }

        /** 1.12.2 Raytrace.rayTraceBlocks：200 步逐格 DDA + 每格 collisionRayTrace。 */
        public static HitResult rayTraceBlocks(Level level, Vec3 start, Vec3 end,
                                               IBlockSelector blockFil) {
            IBlockSelector filter = blockFil == null ? FIL_NORMAL : blockFil;
            return rayTraceBlocks(start, end, pos -> {
                if (!level.isInWorldBounds(pos)) return null;
                BlockState state = level.getBlockState(pos);
                return filter.accepts(level, pos, state) ? state.getCollisionShape(level, pos) : null;
            });
        }

        /** DDA 纯几何核心：shapeAt 返回该格的碰撞形状，null / 空形状表示不可碰撞。 */
        public static HitResult rayTraceBlocks(Vec3 start, Vec3 end,
                                               Function<BlockPos, VoxelShape> shapeAt) {
            Vec3 cur = start;
            int endX = Mth.floor(end.x);
            int endY = Mth.floor(end.y);
            int endZ = Mth.floor(end.z);
            int x = Mth.floor(cur.x);
            int y = Mth.floor(cur.y);
            int z = Mth.floor(cur.z);

            BlockHitResult initial = shapeTrace(shapeAt, new BlockPos(x, y, z), start, end);
            if (initial != null) {
                return initial;
            }

            for (int i = 0; i < 200; i++) {
                if (x == endX && y == endY && z == endZ) {
                    return null;
                }
                boolean bx = true, by = true, bz = true;
                double tMaxX = 999.0, tMaxY = 999.0, tMaxZ = 999.0;
                // 1.12.2 中 tMax* 存放下一个体素边界的绝对坐标，不是相对距离
                if (endX > x) {
                    tMaxX = x + 1.0;
                } else if (endX < x) {
                    tMaxX = x;
                } else {
                    bx = false;
                }
                if (endY > y) {
                    tMaxY = y + 1.0;
                } else if (endY < y) {
                    tMaxY = y;
                } else {
                    by = false;
                }
                if (endZ > z) {
                    tMaxZ = z + 1.0;
                } else if (endZ < z) {
                    tMaxZ = z;
                } else {
                    bz = false;
                }

                double tDeltaX = 999.0, tDeltaY = 999.0, tDeltaZ = 999.0;
                double dx = end.x - cur.x;
                double dy = end.y - cur.y;
                double dz = end.z - cur.z;
                if (bx) {
                    tDeltaX = (tMaxX - cur.x) / dx;
                }
                if (by) {
                    tDeltaY = (tMaxY - cur.y) / dy;
                }
                if (bz) {
                    tDeltaZ = (tMaxZ - cur.z) / dz;
                }

                Direction side;
                if (tDeltaX < tDeltaY && tDeltaX < tDeltaZ) {
                    side = endX > x ? Direction.EAST : Direction.WEST;
                    cur = new Vec3(tMaxX, cur.y + dy * tDeltaX, cur.z + dz * tDeltaX);
                } else if (tDeltaY < tDeltaZ) {
                    side = endY > y ? Direction.DOWN : Direction.UP;
                    cur = new Vec3(cur.x + dx * tDeltaY, tMaxY, cur.z + dz * tDeltaY);
                } else {
                    side = endZ > z ? Direction.NORTH : Direction.SOUTH;
                    cur = new Vec3(cur.x + dx * tDeltaZ, cur.y + dy * tDeltaZ, tMaxZ);
                }

                x = Mth.floor(cur.x);
                if (side == Direction.WEST) x--;
                y = Mth.floor(cur.y);
                if (side == Direction.UP) y--;
                z = Mth.floor(cur.z);
                if (side == Direction.SOUTH) z--;

                BlockHitResult hit = shapeTrace(shapeAt, new BlockPos(x, y, z), start, end);
                if (hit != null) {
                    return hit;
                }
            }
            return null;
        }

        private static BlockHitResult shapeTrace(Function<BlockPos, VoxelShape> shapeAt,
                                                 BlockPos pos, Vec3 start, Vec3 end) {
            VoxelShape shape = shapeAt.apply(pos);
            if (shape == null || shape.isEmpty()) {
                return null;
            }
            return shape.clip(start, end, pos);
        }
    }
}
