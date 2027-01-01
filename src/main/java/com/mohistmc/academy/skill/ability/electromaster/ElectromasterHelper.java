package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.world.AcademyBlocks;
import com.mohistmc.academy.world.entity.MagHookEntity;
import com.mohistmc.academy.world.entity.MagHookProjectileEntity;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * 1.12.2 CatElectromaster + EMDamageHelper + MineDetect.isOreBlock 的共享判定。
 * normalMetalBlocks: rail, iron_bars, iron_block, activator_rail, detector_rail, golden_rail, sticky_piston, piston
 * weakMetalBlocks: dispenser, hopper, iron_ore
 * metalEntities: minecart 系列 + iron_golem (+ MagHook)
 */
public final class ElectromasterHelper {

    private static final Set<Block> NORMAL_METAL_BLOCKS = Set.of(
            Blocks.RAIL, Blocks.IRON_BARS, Blocks.IRON_BLOCK,
            Blocks.POWERED_RAIL, Blocks.ACTIVATOR_RAIL, Blocks.DETECTOR_RAIL,
            Blocks.STICKY_PISTON, Blocks.PISTON);

    private static final Set<Block> WEAK_METAL_BLOCKS = Set.of(
            Blocks.DISPENSER, Blocks.HOPPER, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE);

    private ElectromasterHelper() {}

    public static boolean isNormalMetalBlock(BlockState state) {
        return NORMAL_METAL_BLOCKS.contains(state.getBlock());
    }

    public static boolean isWeakMetalBlock(BlockState state) {
        return WEAK_METAL_BLOCKS.contains(state.getBlock());
    }

    public static boolean isMetalBlock(BlockState state) {
        return isNormalMetalBlock(state) || isWeakMetalBlock(state);
    }

    public static boolean isEntityMetallic(Entity entity) {
        if (entity == null) return false;
        if (entity instanceof MagHookEntity || entity instanceof MagHookProjectileEntity) return true;
        if (entity instanceof IronGolem) return true;
        return entity instanceof AbstractMinecart;
    }

    public static boolean isOreBlock(BlockState state) {
        return state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)
                || state.is(AcademyBlocks.CRYSTAL_ORE.get())
                || state.is(AcademyBlocks.RESO_ORE.get())
                || state.is(AcademyBlocks.IMAGSIL_ORE.get());
    }

    /** Old MineDetect: min(3, harvestLevel + 1); 0 when not advanced. */
    public static int mineDetectLevel(BlockState state, boolean advanced) {
        if (!advanced) return 0;
        int harvest;
        if (state.is(BlockTags.NEEDS_IRON_TOOL) || state.is(BlockTags.NEEDS_DIAMOND_TOOL)) harvest = 2;
        else if (state.is(BlockTags.NEEDS_STONE_TOOL)) harvest = 1;
        else harvest = 0;
        return Math.min(3, harvest + 1);
    }

    /** Old EMDamageHelper.attack: attack + 30% chance to power a creeper. */
    public static void attack(Player player, Entity target, float damage) {
        target.hurt(player.damageSources().playerAttack(player), damage);
        if (target instanceof Creeper creeper && player.getRandom().nextFloat() < 0.3f) {
            setCreeperPowered(creeper);
        }
    }

    @SuppressWarnings("unchecked")
    private static void setCreeperPowered(Creeper creeper) {
        try {
            Field field = Creeper.class.getDeclaredField("DATA_IS_POWERED");
            field.setAccessible(true);
            EntityDataAccessor<Boolean> accessor = (EntityDataAccessor<Boolean>) field.get(null);
            creeper.getEntityData().set(accessor, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to power creeper", e);
        }
    }

    /** Old AbilityContext.attackRange falloff: lerp(0, damage, 1 - dist/range). */
    public static void attackRange(Player player, double x, double y, double z, double range, float damage, Entity exclude) {
        for (LivingEntity living : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(x - range, y - range, z - range, x + range, y + range, z + range),
                e -> e.isAlive() && e != player && e != exclude)) {
            double dist = Math.sqrt(living.distanceToSqr(x, y, z));
            if (dist <= range) {
                float factor = (float) (1.0 - dist / range);
                if (factor > 0) {
                    attack(player, living, damage * factor);
                }
            }
        }
    }

    public static boolean canBreak(Player player, BlockPos pos) {
        BlockEvent.BreakEvent evt = new BlockEvent.BreakEvent(
                (ServerLevel) player.level(), pos, player.level().getBlockState(pos), player);
        NeoForge.EVENT_BUS.post(evt);
        return !evt.isCanceled();
    }

    /** 1.12.2 RayTraceResult equivalent (block or entity hit). */
    public record TraceHit(BlockPos blockPos, Vec3 hitPos, Entity entity) {
        public boolean isBlock() {
            return entity == null && blockPos != null;
        }
    }

    /** Old Raytrace.traceLiving(player, range): nearest entity (bbox clip) or solid block along look. */
    public static TraceHit traceLiving(ServerPlayer player, double range) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(range));

        EntityHitResult entityHit = null;
        double entityDist = range + 1;
        for (Entity e : player.level().getEntities(player, player.getBoundingBox().inflate(range + 2),
                e -> e != player && e.isAlive() && e.isPickable())) {
            var clip = e.getBoundingBox().inflate(0.3).clip(start, end);
            if (clip.isPresent()) {
                double d = start.distanceTo(clip.get());
                if (d < entityDist) {
                    entityDist = d;
                    entityHit = new EntityHitResult(e, clip.get());
                }
            }
        }

        double blockDist = range + 1;
        BlockPos blockPos = null;
        Vec3 blockHit = null;
        for (double d = 0.0; d <= range; d += 0.1) {
            Vec3 p = start.add(look.scale(d));
            BlockPos bp = BlockPos.containing(p);
            BlockState state = player.level().getBlockState(bp);
            if (!state.isAir() && !state.getCollisionShape(player.level(), bp).isEmpty()
                    && !state.canBeReplaced()) {
                blockDist = d;
                blockPos = bp;
                blockHit = p;
                break;
            }
        }

        if (entityHit != null && entityDist <= blockDist) {
            return new TraceHit(null, entityHit.getLocation(), entityHit.getEntity());
        }
        if (blockPos != null) {
            return new TraceHit(blockPos, blockHit, null);
        }
        return null;
    }

    /** Old Raytrace.traceLiving(player, range, nothing, blockFilter): first block accepted by filter. */
    public static TraceHit traceBlocks(ServerPlayer player, double range, Predicate<BlockState> filter) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (double d = 0.0; d <= range; d += 0.1) {
            Vec3 p = start.add(look.scale(d));
            BlockPos bp = BlockPos.containing(p);
            BlockState state = player.level().getBlockState(bp);
            if (!state.isAir() && filter.test(state)) {
                return new TraceHit(bp, p, null);
            }
        }
        return null;
    }

    /** Old Raytrace.getLookingPos(player, range): hit point or look * range when nothing hit. */
    public static Vec3 lookingPos(ServerPlayer player, double range) {
        TraceHit hit = traceLiving(player, range);
        if (hit != null) return hit.hitPos();
        return player.getEyePosition().add(player.getLookAngle().scale(range));
    }
}
