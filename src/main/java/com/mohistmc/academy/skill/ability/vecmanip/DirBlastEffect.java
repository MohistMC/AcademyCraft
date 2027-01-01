package com.mohistmc.academy.skill.ability.vecmanip;

import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.TpTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 DirectedBlastwave 1:1：蓄力 (6,50)/200，联合射线 4 格定点爆破，
 * 3 格内实体伤害击退 + 半径 3(distSq<=6) 方块破坏，按熟练度分档硬度上限。
 */
public class DirBlastEffect implements ChargingSkillEffect {

    public static final int MIN_TICKS = 6;
    public static final int MAX_ACCEPTED_TICKS = 50;
    public static final int MAX_TOLERANT_TICKS = 200;
    public static final double RANGE = 4.0;
    public static final double AOE_RANGE = 3.0;

    @Override
    public String getId() {
        return "dir_blast";
    }

    @Override
    public int getMinChargeTicks() {
        return MIN_TICKS;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_TOLERANT_TICKS;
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
        return ticks <= MAX_TOLERANT_TICKS;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        if (ticks <= MIN_TICKS || ticks >= MAX_ACCEPTED_TICKS) return;
        float exp = data.getProficiency(getId());
        if (!data.consume(lerpf(50f, 30f, exp), lerpf(160f, 200f, exp))) return;

        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        HitResult trace = TpTrace.traceCombined(player.level(), player, from, to,
                e -> e instanceof LivingEntity living && living.isAlive());

        Vec3 position;
        if (trace == null || trace.getType() == HitResult.Type.MISS) {
            position = player.position().add(player.getLookAngle().scale(RANGE));
        } else if (trace.getType() == HitResult.Type.BLOCK) {
            BlockPos bp = ((BlockHitResult) trace).getBlockPos();
            position = new Vec3(bp.getX(), bp.getY(), bp.getZ());
        } else if (trace.getType() == HitResult.Type.ENTITY) {
            Entity target = ((EntityHitResult) trace).getEntity();
            position = new Vec3(target.getX(), target.getEyeY(), target.getZ());
        } else {
            position = trace.getLocation();
        }
        data.setCooldown(getId(), getCooldownTicks(exp));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_WAVE, position.x, position.y, position.z,
                player.getYRot(), player.getXRot(), 1.0, 2));
        // 旧 DirectedBlastwave.effectAt：ACSounds.playClient(world, pos, directed_blast, AMBIENT, 0.5f, 1.0f)
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_SOUND, position.x, position.y, position.z,
                0, 0, 0, VmEffectPacket.SND_DIRECTED_BLAST));

        float breakProb = lerpf(0.5f, 0.8f, exp);
        float breakHardness = exp < 0.25f ? 2.9f : (exp < 0.5f ? 25f : 55f);
        float damage = lerpf(10f, 25f, exp);
        float dropRate = lerpf(0.4f, 0.9f, exp);

        boolean effective = false;
        AABB area = new AABB(position, position).inflate(AOE_RANGE);
        List<Entity> entities = new ArrayList<>(player.level().getEntities(player, area,
                e -> e.isAlive() && e != player));
        for (Entity entity : entities) {
            entity.hurt(player.damageSources().playerAttack(player), damage);
            DirShockEffect.knockback(player, entity, exp);
            Vec3 delta = entity.position().subtract(player.position()).normalize().scale(0.24);
            entity.setDeltaMovement(delta);
            entity.hurtMarked = true;
            effective = true;
        }

        int cx = (int) Math.floor(position.x + 0.5), cy = (int) Math.floor(position.y + 0.5),
                cz = (int) Math.floor(position.z + 0.5);
        for (int i = cx - 3; i < cx + 3; i++) {
            for (int j = cy - 3; j < cy + 3; j++) {
                for (int k = cz - 3; k < cz + 3; k++) {
                    int dx = i - cx, dy = j - cy, dz = k - cz;
                    int distSq = dx * dx + dy * dy + dz * dz;
                    if (distSq > 6 || (distSq != 0 && player.level().random.nextFloat() >= breakProb)) continue;
                    BlockPos bpos = new BlockPos(i, j, k);
                    if (!canBreak(player, bpos)) continue;
                    BlockState state = player.level().getBlockState(bpos);
                    if (state.isAir()) continue;
                    float hardness = state.getDestroySpeed(player.level(), bpos);
                    if (hardness < 0 || hardness > breakHardness) continue;
                    Block block = state.getBlock();
                    if (exp == 1.0f) {
                        player.level().addFreshEntity(new ItemEntity(
                                player.level(), i + 0.5, j + 0.5, k + 0.5, new ItemStack(block)));
                    } else if (player.level().random.nextFloat() < dropRate) {
                        Block.dropResources(state, player.level(), bpos, null, player, ItemStack.EMPTY);
                    }
                    player.level().destroyBlock(bpos, false);
                }
            }
        }

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new VmEffectPacket(
                VmEffectPacket.KIND_BLOCK_CRACK, position.x, position.y, position.z,
                0, 0, 0, 30));
        data.addProficiency(getId(), effective ? 0.0025f : 0.0012f);
        data.syncTo(player);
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
        return (int) lerpf(80f, 50f, proficiency);
    }
}
