package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 Groundshock 1:1：按住>=5 tick 且着地时释放，Plotter 沿视线水平方向推进，
 * 能量 lerp(60,120)、iter lerp(10,25)、5 组横向偏移概率、石头→圆石/草→泥土，
 * 破坏方块与击飞活体；exp==1 时额外破坏 ±5 范围硬度<=0.6 方块。
 */
public class GroundShockEffect implements ChargingSkillEffect {

    public static final int MIN_TICKS = 5;
    public static final double GROUND_BREAK_PROB = 0.3;

    @Override
    public String getId() {
        return "ground_shock";
    }

    @Override
    public int getMinChargeTicks() {
        return MIN_TICKS;
    }

    @Override
    public int getMaxChargeTicks() {
        return 200;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        return ticks <= 200;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        if (ticks < MIN_TICKS || !player.onGround()) return;
        float exp = data.getProficiency(getId());
        if (!data.consume(lerpf(15f, 10f, exp), lerpf(80f, 150f, exp))) return;

        var level = player.level();
        Vec3 look = player.getLookAngle().normalize();
        Plotter plotter = new Plotter((int) Math.floor(player.getX()),
                (int) Math.floor(player.getY()) - 1, (int) Math.floor(player.getZ()),
                look.x, 0, look.z);

        double energy = lerpf(60, 120, exp);
        int iter = (int) lerpf(10, 25, exp);
        float damage = lerpf(4f, 6f, exp);
        float dropRate = lerpf(0.3f, 1.0f, exp);
        float ySpeed = (0.6f + level.random.nextFloat() * 0.3f) * lerpf(0.8f, 1.3f, exp);

        Vec3 rot = new Vec3(-look.z, 0, look.x); // planeLook.rotateYaw(90)
        List<Object[]> deltas = List.of(
                new Object[]{Vec3.ZERO, 1.0},
                new Object[]{rot, 0.7},
                new Object[]{rot.scale(-1), 0.7},
                new Object[]{rot.scale(2), 0.3},
                new Object[]{rot.scale(-2), 0.3});

        Set<BlockPos> visitedBlocks = new HashSet<>();
        Set<Entity> visitedEntities = new HashSet<>();

        while (energy > 0 && iter > 0) {
            int[] next = plotter.next();
            iter--;
            for (Object[] entry : deltas) {
                Vec3 delta = (Vec3) entry[0];
                double prob = (Double) entry[1];
                if (level.random.nextDouble() >= prob) continue;
                BlockPos pos = new BlockPos((int) Math.floor(next[0] + delta.x),
                        (int) Math.floor(next[1] + delta.y), (int) Math.floor(next[2] + delta.z));
                BlockState state = level.getBlockState(pos);
                Block block = state.getBlock();
                if (state.isAir() || visitedBlocks.contains(pos)) continue;
                visitedBlocks.add(pos);

                if (block == Blocks.STONE && canBreak(player, pos)) {
                    level.setBlockAndUpdate(pos, Blocks.COBBLESTONE.defaultBlockState());
                    energy -= 0.4;
                } else if (block == Blocks.GRASS_BLOCK && canBreak(player, pos)) {
                    level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
                    energy -= 0.2;
                } else if (block instanceof FarmBlock) {
                    energy -= 0.1;
                } else {
                    energy -= 0.5;
                }

                if (level.random.nextDouble() < GROUND_BREAK_PROB) {
                    energy = breakWithForce(player, new BlockPos(next[0], next[1], next[2]),
                            false, dropRate, energy);
                }

                AABB aabb = new AABB(pos.getX() - 0.2, pos.getY() - 0.2, pos.getZ() - 0.2,
                        pos.getX() + 1.4, pos.getY() + 2.2, pos.getZ() + 1.4);
                List<Entity> entities = level.getEntities(player, aabb,
                        e -> e instanceof LivingEntity && e.isAlive() && e != player);
                for (Entity entity : entities) {
                    if (!visitedEntities.add(entity)) continue;
                    energy -= 1;
                    entity.hurt(player.damageSources().playerAttack(player), damage);
                    entity.setDeltaMovement(entity.getDeltaMovement().add(0, ySpeed, 0));
                    entity.hurtMarked = true;
                    data.addProficiency(getId(), 0.002f);
                }
            }
            for (int d = 1; d <= 3; d++) {
                energy = breakWithForce(player, new BlockPos(next[0], next[1] + d, next[2]),
                        false, dropRate, energy);
            }
        }

        energy = Double.MAX_VALUE;
        if (exp == 1.0f) {
            int x0 = (int) player.getX(), y0 = (int) player.getY(), z0 = (int) player.getZ();
            for (int x = x0 - 5; x < x0 + 5; x++) {
                for (int y = y0 - 1; y < y0 + 1; y++) {
                    for (int z = z0 - 5; z < z0 + 5; z++) {
                        BlockPos bp = new BlockPos(x, y, z);
                        if (level.getBlockState(bp).getDestroySpeed(level, bp) <= 0.6f) {
                            breakWithForce(player, bp, true, dropRate, energy);
                        }
                    }
                }
            }
        }

        data.addProficiency(getId(), 0.001f);
        data.setCooldown(getId(), getCooldownTicks(exp));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_SOUND, player.getX(), player.getY(), player.getZ(),
                0, 0, 0, VmEffectPacket.SND_GROUNDSHOCK));
        int sent = 0;
        for (BlockPos bp : visitedBlocks) {
            if (sent++ >= 32) break;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                    VmEffectPacket.KIND_BLOCK_CRACK, bp.getX(), bp.getY(), bp.getZ(),
                    0, 0, 0, 4 + level.random.nextInt(5)));
        }
        data.syncTo(player);
    }

    private static double breakWithForce(ServerPlayer player, BlockPos pos, boolean drop,
                                         float dropRate, double energy) {
        var level = player.level();
        if (!canBreak(player, pos)) return energy;
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || energy < hardness || block == Blocks.FARMLAND
                || !state.getFluidState().isEmpty()) return energy;
        energy -= hardness;
        if (drop && level.random.nextFloat() < dropRate) {
            Block.dropResources(state, level, pos, null, player, player.getMainHandItem());
        }
        level.destroyBlock(pos, false);
        level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                SoundEvents.ANVIL_DESTROY, SoundSource.AMBIENT, 0.5f, 1f);
        return energy;
    }

    private static boolean canBreak(ServerPlayer player, BlockPos pos) {
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(player.level(), pos,
                player.level().getBlockState(pos), player);
        return !NeoForge.EVENT_BUS.post(event).isCanceled();
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(80f, 40f, proficiency);
    }
}
