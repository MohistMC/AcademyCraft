package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 MarkTeleport 1:1。
 * 按住蓄力：射程 (ticks+1)*2，上限 min(lerp(25,60), cp/每格消耗 lerp(12,4))；
 * 客户端 TPMarking 实时预览落点。松手执行：
 * 距离 < 3.0 终止（无冷却无消耗）；否则 consumeForced(ol lerp(40,20), dist*lerp(12,4))，
 * 下骑、传送、fallDistance=0、exp 0.00018*dist、冷却 lerp(30,0)、tp.tp 音效。
 */
public class MarkTeleportEffect implements ChargingSkillEffect {

    public static final double MINIMUM_VALID_DISTANCE = 3.0;

    @Override
    public String getId() {
        return "mark_teleport";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return 72000;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return 0; // 冷却在成功传送后手动设置
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        execute(player, data, ticks);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    /** 旧 s_execute。 */
    private void execute(ServerPlayer player, PlayerAbilityData data, int ticks) {
        float exp = data.getProficiency(getId());
        Vec3 dest = getDest(player, data, ticks);
        double distance = player.position().distanceTo(dest);
        if (distance < MINIMUM_VALID_DISTANCE) {
            // 旧：TODO 播放中止音效（空实现）
            return;
        }
        // 旧 sendToClient(MSG_SOUND) + consumeWithForce
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new TpEffectPacket(TpEffectPacket.TYPE_TP_SOUND,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 0, 0));
        data.consumeForced(lerpf(40f, 20f, exp), (float) (distance * getCPB(exp)));
        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.teleportTo(dest.x, dest.y, dest.z);
        data.addProficiency(getId(), (float) (0.00018f * distance));
        player.fallDistance = 0;
        data.setCooldown(getId(), (int) lerpf(30f, 0f, exp));
        TPSkillHelper.incrTPCount(player);
        data.syncTo(player);
    }

    /** 旧 getMaxDist。 */
    public static double getMaxDist(float exp, float cp, int ticks) {
        double max = lerpf(25f, 60f, exp);
        double cplim = cp / getCPB(exp);
        return Math.min((ticks + 1) * 2.0, Math.min(max, cplim));
    }

    /** 旧 getCPB：每格消耗。 */
    public static float getCPB(float exp) {
        return lerpf(12f, 4f, exp);
    }

    /**
     * 旧 getDest：联合射线（living + 方块），按命中面偏移；
     * 实体命中 y += eyeHeight；MISS -> 眼 + look*dist。
     */
    public static Vec3 getDest(ServerPlayer player, PlayerAbilityData data, int ticks) {
        return getDest(player.serverLevel(), player,
                data.getProficiency("mark_teleport"), data.getCurrentCp(), ticks);
    }

    /** 客户端/服务端共用落点判定（旧 MTContext.getDest）。 */
    public static Vec3 getDest(Level level, Player player, float exp, float cp, int ticks) {
        double dist = getMaxDist(exp, cp, ticks);
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(dist));

        HitResult mop = TpTrace.traceCombined(level, player, from, to,
                e -> e instanceof LivingEntity living && living.isAlive());
        double x, y, z;
        if (mop.getType() != HitResult.Type.MISS) {
            x = mop.getLocation().x;
            y = mop.getLocation().y;
            z = mop.getLocation().z;
            if (mop instanceof BlockHitResult blockHit && mop.getType() == HitResult.Type.BLOCK) {
                BlockPos bp = blockHit.getBlockPos();
                switch (blockHit.getDirection()) {
                    case DOWN -> y -= 1.0;
                    case UP -> y += 1.8;
                    case NORTH -> {
                        z -= .6;
                        y = bp.getY() + 1.7;
                    }
                    case SOUTH -> {
                        z += .6;
                        y = bp.getY() + 1.7;
                    }
                    case WEST -> {
                        x -= .6;
                        y = bp.getY() + 1.7;
                    }
                    case EAST -> {
                        x += .6;
                        y = bp.getY() + 1.7;
                    }
                    default -> {
                    }
                }
                // check head
                if (blockHit.getDirection().getAxis().isHorizontal()) {
                    int hx = (int) x, hy = (int) (y + 1), hz = (int) z;
                    if (!level.getBlockState(new BlockPos(hx, hy, hz)).isAir()) {
                        y -= 1.25;
                    }
                }
            } else if (mop instanceof EntityHitResult entityHit) {
                y += entityHit.getEntity().getEyeHeight();
            }
        } else {
            Vec3 mo = from.add(player.getLookAngle().scale(dist));
            x = mo.x;
            y = mo.y;
            z = mo.z;
        }
        return new Vec3(x, y, z);
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }
}
