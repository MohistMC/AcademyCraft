package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.clampf;
import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 PenetrateTeleport 1:1。
 * 按住期间客户端滚轮调距（0.5 ~ maxDist lerp(10,35)，并受 cp/每格消耗 限制），
 * 目标点由 3 阶段步进（STEP=0.8：先穿入 -> 再穿出 -> 再走 4 步余量）确定，穿墙可传送。
 * 松手执行（自定义 PenetrateTeleportPacket 携带距离）：
 * 目标不可用 -> 终止（无冷却无消耗）；否则 consumeForced(ol lerp(80,50), dist*lerp(14,9))，
 * exp 0.00014*dist，冷却 lerp(50,30)，下骑、传送、清空坠落。
 */
public class PenetrateTeleportEffect implements ChargingSkillEffect {

    public static final float MIN_DIST = 0.5f;
    private static final double STEP = 0.8;

    @Override
    public String getId() {
        return "penetrate_teleport";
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
        // 释放走自定义 PenetrateTeleportPacket（携带滚轮距离）
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    /** 旧 s_execute(MSG_EXECUTE, dist)，由 PenetrateTeleportPacket 调用。 */
    public void executeRelease(ServerPlayer player, PlayerAbilityData data, float dist) {
        // 旧 PTContext.l_onKeyUp：松手即播放 tp.tp 0.5（无论落点是否可用）
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new TpEffectPacket(TpEffectPacket.TYPE_TP_SOUND,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 0, 0));
        float exp = data.getProficiency(getId());
        float curDist = clampf(MIN_DIST, getMaxDistance(exp), dist);
        Dest dest = getDest(player, data, curDist);
        if (!dest.available) {
            return; // 旧 terminate()，无冷却无消耗
        }

        double x = dest.pos.x;
        double y = dest.pos.y;
        double z = dest.pos.z;
        double distance = player.position().distanceTo(new Vec3(x, y, z));
        data.consumeForced(lerpf(80f, 50f, exp), (float) (distance * getConsumption(exp)));
        data.addProficiency(getId(), (float) (0.00014f * distance));
        data.setCooldown(getId(), (int) lerpf(50f, 30f, exp));
        TPSkillHelper.incrTPCount(player);
        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.teleportTo(x, y, z);
        player.fallDistance = 0;
        data.syncTo(player);
    }

    private float getConsumption(float exp) {
        return lerpf(14f, 9f, exp);
    }

    public static float getMaxDistance(float exp) {
        return lerpf(10f, 35f, exp);
    }

    /**
     * 旧 getDest：3 阶段步进。stage0 等待离开实体方块，stage1 等待重新进入空位，
     * stage2 累计至多 4 步后停止；stage==1 表示未穿出（不可用）。
     * cplim = CP / 每格消耗。
     */
    public Dest getDest(ServerPlayer player, PlayerAbilityData data, float curDist) {
        return getDest(player.serverLevel(), player, curDist,
                data.getProficiency(getId()), data.getCurrentCp());
    }

    /** 客户端/服务端共用目标点步进（旧 PTContext.getDest）。 */
    public Dest getDest(Level level, Player player, float curDist, float exp, float cp) {
        double dist = Math.min(curDist, getMaxDistance(exp));
        double cplim = cp / getConsumption(exp);
        dist = Math.min(dist, cplim);

        int stage = 0;
        int counter = 0;
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        Vec3 dir = player.getLookAngle().normalize();

        double totalStep = 0.0;
        while (totalStep <= dist) {
            boolean b = hasPlace(level, x, y, z);
            if (stage == 0) {
                if (!b) stage = 1;
            } else if (stage == 1) {
                if (b) stage = 2;
            } else {
                counter += 1;
                if (!b || counter > 4) {
                    break;
                }
            }
            totalStep += STEP;
            x += STEP * dir.x;
            y += STEP * dir.y;
            z += STEP * dir.z;
        }
        return new Dest(new Vec3(x, y, z), stage != 1);
    }

    /** 旧 hasPlace：两格均不可碰撞（canCollideCheck(false) 的近似 = 无碰撞箱）。 */
    private boolean hasPlace(Level level, double x, double y, double z) {
        BlockPos pos1 = BlockPos.containing(x, y, z);
        BlockPos pos2 = pos1.above();
        BlockState s1 = level.getBlockState(pos1);
        BlockState s2 = level.getBlockState(pos2);
        return !s1.canOcclude() && !s2.canOcclude();
    }

    /** 旧 updateDistance（滚轮），由客户端在本地调用同款钳制。 */
    public static float updateDistance(float curDist, float exp, float delta) {
        float min = MIN_DIST;
        float max = lerpf(10f, 35f, exp);
        if (delta + curDist >= min && delta + curDist <= max) {
            return curDist + delta;
        }
        return curDist;
    }

    public static class Dest {
        public final Vec3 pos;
        public final boolean available;

        public Dest(Vec3 pos, boolean available) {
            this.pos = pos;
            this.available = available;
        }
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }
}
