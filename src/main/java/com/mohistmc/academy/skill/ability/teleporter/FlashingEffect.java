package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.network.FlashingStatePacket;
import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.ActiveSkillManager;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.TickingSkillEffect;
import com.mohistmc.academy.utils.MathUtils;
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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 Flashing 1:1（开关型持续技能）。
 * 按下技能键开/关上下文。开启时：
 * consume(ol_start lerp(250,180), cp_start lerp(80,60))，失败终止；此后每 tick 锁定过载下限；
 * 持续 max_time lerp(60,150) tick 后终止；任何终止 -> 冷却 lerp(900,400)。
 * 按住 WASD（keyid 1=A 2=D 3=W 4=S）蓄势，松开 -> FlashingPerformPacket：
 * consume(0, lerp(13,6)) 后沿方向 raytrace dist lerp(12,18)（起点的脚部位置 -> 眼+dir*dist），
 * 按命中面偏移落点，下骑、传送、fallDistance=0，exp .002，tp.tp_flashing 音效 + 本地重力失效 40t。
 * 终止前可多次闪烁。
 */
public class FlashingEffect implements TickingSkillEffect {

    /** 旧 dirs：null, -Z(a 左), +Z(d 右), +X(w 前), -X(s 后)。 */
    public static final Vec3[] DIRS = {
            null,
            new Vec3(0, 0, -1),
            new Vec3(0, 0, 1),
            new Vec3(1, 0, 0),
            new Vec3(-1, 0, 0)
    };

    private static final Map<UUID, FlashState> STATES = new HashMap<>();

    private static class FlashState {
        float exp;
        float consumption;
        float overloadKeep;
        int maxTime;
        int ticks;
    }

    @Override
    public String getId() {
        return "flashing";
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        // 旧 serverTerminated：冷却 lerp(900,400)
        return (int) lerpf(900f, 400f, proficiency);
    }

    @Override
    public boolean onSkillStart(ServerPlayer player, PlayerAbilityData data) {
        FlashState state = new FlashState();
        state.exp = data.getProficiency(getId());
        state.consumption = lerpf(13f, 6f, state.exp);
        state.maxTime = (int) lerpf(60f, 150f, state.exp);

        // 旧 serverMadeAlive：起手 consume(overload_start, consumption_start)，失败终止
        if (!data.consume(lerpf(250f, 180f, state.exp), lerpf(80f, 60f, state.exp))) {
            data.syncTo(player);
            return false;
        }
        state.overloadKeep = data.getCurrentOverload();
        STATES.put(player.getUUID(), state);
        PacketDistributor.sendToPlayer(player, new FlashingStatePacket(true));
        data.syncTo(player);
        return true;
    }

    @Override
    public boolean onSkillTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        FlashState state = STATES.get(player.getUUID());
        if (state == null) return false;
        state.ticks = ticks;
        // 旧 serverTick：锁定过载下限 + 超时终止
        data.keepOverload(state.overloadKeep);
        if (ticks > state.maxTime) return false;
        return true;
    }

    @Override
    public void onSkillTerminate(ServerPlayer player, PlayerAbilityData data) {
        STATES.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new FlashingStatePacket(false));
        data.syncTo(player);
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 开关型持续技能：由 SkillKeyDownPacket 的 TickingSkillEffect 分支驱动
    }

    /** 旧 serverPerform(MSG_PERFORM, keyid)，由 FlashingPerformPacket 调用。 */
    public static void perform(ServerPlayer player, PlayerAbilityData data, int keyid) {
        FlashState state = ActiveSkillManager.isActive(player.getUUID())
                ? STATES.get(player.getUUID()) : null;
        if (state == null || keyid < 1 || keyid >= DIRS.length) {
            return;
        }
        if (data.consume(0, state.consumption)) {
            Vec3 dest = getDest(player, state.exp, keyid);
            if (player.isPassenger()) {
                player.stopRiding();
            }
            player.teleportTo(dest.x, dest.y, dest.z);
            player.fallDistance = 0;

            data.addProficiency("flashing", 0.002f);
            TPSkillHelper.incrTPCount(player);

            // 旧 sendToClient(MSG_PERFORM)：音效 + 执行者本地重力失效
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new TpEffectPacket(
                    TpEffectPacket.TYPE_FLASH_SOUND,
                    player.getX(), player.getY(), player.getZ(), 0, 0, 0, 0, 0));
            PacketDistributor.sendToPlayer(player, new TpEffectPacket(
                    TpEffectPacket.TYPE_GRAVITY_CANCEL,
                    player.getX(), player.getY(), player.getZ(), 0, 0, 0, 0, 0));
            data.syncTo(player);
        }
    }

    /**
     * 旧 getDest：方向 = dirs[keyid] 绕 Z 轴转 pitch、绕 Y 轴转 (-90 - yaw)（旧 Vec3d.rotateYaw 语义），
     * 射线从"脚部位置"到"眼 + dir*dist"（dist lerp(12,18)），
     * 联合射线（living 排除施法者）；按命中面偏移；实体命中 y += eyeHeight。
     */
    public static Vec3 getDest(ServerPlayer player, float exp, int keyid) {
        return getDest(player.serverLevel(), player, exp, keyid);
    }

    /** 客户端/服务端共用的落点预测（旧 getDest）。 */
    public static Vec3 getDest(Level level, Player player, float exp, int keyid) {
        double dist = lerpf(12f, 18f, exp);

        Vec3 dir = copy(DIRS[keyid]);
        dir = rotateAroundZ(dir, player.getXRot() * MathUtils.PI_F / 180);
        dir = rotateYaw(dir, (-90 - player.getYRot()) * MathUtils.PI_F / 180);

        Vec3 from = player.position();
        Vec3 dst = player.getEyePosition().add(dir.scale(dist));
        HitResult mop = TpTrace.traceCombined(level, player, from, dst,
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
                        y = mop.getLocation().y + 1.7;
                    }
                    case SOUTH -> {
                        z += .6;
                        y = mop.getLocation().y + 1.7;
                    }
                    case WEST -> {
                        x -= .6;
                        y = mop.getLocation().y + 1.7;
                    }
                    case EAST -> {
                        x += .6;
                        y = mop.getLocation().y + 1.7;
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
            x = dst.x;
            y = dst.y;
            z = dst.z;
        }

        return new Vec3(x, y, z);
    }

    private static Vec3 copy(Vec3 v) {
        return new Vec3(v.x, v.y, v.z);
    }

    /** 旧 VecUtils.rotateAroundZ。 */
    private static Vec3 rotateAroundZ(Vec3 vec, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3(vec.x * cos - vec.y * sin, vec.x * sin + vec.y * cos, vec.z);
    }

    /** 旧 1.12 Vec3d.rotateYaw 语义（1.21 Vec3 无此方法）。 */
    private static Vec3 rotateYaw(Vec3 vec, double yaw) {
        float f = (float) Math.cos(yaw);
        float f1 = (float) Math.sin(yaw);
        double d0 = vec.x * f + vec.z * f1;
        double d2 = vec.z * f - vec.x * f1;
        return new Vec3(d0, vec.y, d2);
    }
}
