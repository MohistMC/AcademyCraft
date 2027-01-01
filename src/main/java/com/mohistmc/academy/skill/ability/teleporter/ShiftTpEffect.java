package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ShiftTeleport 1:1。
 * 按住蓄力：主手必须为 BlockItem（否则终止）；客户端预览目标方块框 + 射线命中实体标记。
 * 松手执行：consume(ol lerp(40,30), cp lerp(260,320))：
 * 可放置 -> 在瞄准点放置主手方块；不可放置 -> 掉落物品副本；
 * 非创造 shrink(1)；沿线实体 attack dmg lerp(15,35)（范围 lerp(25,35)）；
 * exp (1+命中数)*0.002；冷却 lerp(100,60)；tp.tp_shift 音效；执行后粒子拖尾。
 */
public class ShiftTpEffect implements ChargingSkillEffect {

    @Override
    public String getId() {
        return "shift_tp";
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
        return 0; // 冷却在执行成功后手动设置
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        return isHandValid(player);
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        execute(player, data);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    /** 旧 isHandValid。 */
    public static boolean isHandValid(Player player) {
        ItemStack stack = player.getMainHandItem();
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() != null
                && !blockItem.getBlock().defaultBlockState().isAir();
    }

    /** 旧 s_execute。 */
    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        ItemStack stack = player.getMainHandItem();
        boolean attacked = isHandValid(player);

        // 旧 sendToClient(MSG_EXECUTE, attacked)：标记清除 + 拖尾由客户端预览状态处理
        if (!attacked) {
            return;
        }

        BlockItem item = (BlockItem) stack.getItem();
        Block block = item.getBlock();
        HitResult position = getTracePosition(player, exp);

        if (data.consume(getOverload(exp), getConsumption(exp))) {
            ServerLevel level = player.serverLevel();
            Vec3 hitLoc = position.getLocation();
            BlockPos placePos = position instanceof BlockHitResult blockHit
                    ? blockHit.getBlockPos().relative(blockHit.getDirection())
                    : BlockPos.containing(hitLoc.x, hitLoc.y, hitLoc.z);
            BlockState placeState = block.defaultBlockState();

            if (placeState.canSurvive(level, placePos) && level.setBlock(placePos, placeState, 3)) {
                // 放置成功
            } else {
                // 旧：不可放置 -> 掉落物品副本
                ItemStack drop = stack.copy();
                drop.setCount(1);
                level.addFreshEntity(new ItemEntity(level, hitLoc.x, hitLoc.y, hitLoc.z, drop));
            }

            if (!player.getAbilities().instabuild) {
                if (stack.getCount() <= 1) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                } else {
                    stack.setCount(stack.getCount() - 1);
                }
            }

            List<Entity> list = getTargetsInLine(player, exp);
            for (Entity target : list) {
                TPSkillHelper.critAttack(player, data, target, getDamage(exp));
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    AcademySounds.TP_TP_SHIFT, SoundSource.AMBIENT, 0.5f, 1f);
            data.addProficiency(getId(), getExpIncr(list.size()));
            data.setCooldown(getId(), (int) lerpf(100f, 60f, exp));
        }

        // 旧 STContextC.c_end：attacked=true 时从 (x, y-0.5, z) 向 (dest[]+0.5) 生成粒子拖尾
        int[] destBlock = getTraceDest(player, exp);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new TpEffectPacket(
                TpEffectPacket.TYPE_TRAIL_SHIFT,
                player.getX(), player.getY() - 0.5, player.getZ(),
                destBlock[0] + 0.5, destBlock[1] + 0.5, destBlock[2] + 0.5, 0, 0));
        data.syncTo(player);
    }

    private float getExpIncr(int attackEntities) {
        return (1 + attackEntities) * 0.002f;
    }

    private float getDamage(float exp) {
        return lerpf(15f, 35f, exp);
    }

    private float getRange(float exp) {
        return lerpf(25f, 35f, exp);
    }

    private float getConsumption(float exp) {
        return lerpf(260f, 320f, exp);
    }

    private float getOverload(float exp) {
        return lerpf(40f, 30f, exp);
    }

    /** 旧 getTraceDest：纯方块射线 -> 目标面偏移后的方块坐标。 */
    public static int[] getTraceDest(ServerPlayer player, float exp) {
        return getTraceDest(player.serverLevel(), player, exp);
    }

    /** 客户端/服务端共用目标方块坐标（旧 STContext.getTraceDest）。 */
    public static int[] getTraceDest(Level level, Player player, float exp) {
        double range = lerpf(25f, 35f, exp);
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        BlockHitResult result = TpTrace.traceBlocksOnly(level, player, from, to);
        if (result.getType() != HitResult.Type.MISS) {
            BlockPos pos = result.getBlockPos().relative(result.getDirection());
            return new int[]{pos.getX(), pos.getY(), pos.getZ()};
        }
        Vec3 mo = lookingPos(player, range);
        return new int[]{(int) mo.x, (int) mo.y, (int) mo.z};
    }

    /** 旧 getTracePosition：目标面偏移后的命中点。 */
    private static HitResult getTracePosition(ServerPlayer player, float exp) {
        double range = lerpf(25f, 35f, exp);
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        BlockHitResult result = TpTrace.traceBlocksOnly(player.serverLevel(), player, from, to);
        if (result.getType() != HitResult.Type.MISS) {
            return result;
        }
        Vec3 mo = lookingPos(player, range);
        BlockPos bp = BlockPos.containing(mo.x, mo.y, mo.z);
        return BlockHitResult.miss(mo, Direction.DOWN, bp);
    }

    /** 旧 VecUtils.lookingPos：眼 + look*range。 */
    private static Vec3 lookingPos(Player player, double range) {
        return player.getEyePosition().add(player.getLookAngle().scale(range));
    }

    /**
     * 旧 getTargetsInLine：玩家位置 -> 目标方块中心线段，
     * 与实体 bbox（半宽 hw, 全高）做线段相交判定的活体（排除施法者）。
     */
    public static List<Entity> getTargetsInLine(ServerPlayer player, float exp) {
        return getTargetsInLine(player.serverLevel(), player, exp);
    }

    /** 客户端/服务端共用沿线实体判定（旧 STContext.getTargetsInLine）。 */
    public static List<Entity> getTargetsInLine(Level level, Player player, float exp) {
        int[] dest = getTraceDest(level, player, exp);
        Vec3 v0 = player.position();
        Vec3 v1 = new Vec3(dest[0] + .5, dest[1] + .5, dest[2] + .5);
        AABB area = new AABB(
                Math.min(v0.x, v1.x), Math.min(v0.y, v1.y), Math.min(v0.z, v1.z),
                Math.max(v0.x, v1.x), Math.max(v0.y, v1.y), Math.max(v0.z, v1.z));

        List<Entity> ret = new ArrayList<>();
        for (Entity entity : level.getEntities(player, area,
                e -> e instanceof LivingEntity living && living.isAlive() && e != player)) {
            double hw = entity.getBbWidth() / 2;
            AABB box = new AABB(entity.getX() - hw, entity.getY(), entity.getZ() - hw,
                    entity.getX() + hw, entity.getY() + entity.getBbHeight(), entity.getZ() + hw);
            if (checkLineBox(v0, v1, box)) {
                ret.add(entity);
            }
        }
        return ret;
    }

    /**
     * 旧 VecUtils.checkLineBox：线段与 AABB 相交（slab 法）。
     */
    private static boolean checkLineBox(Vec3 v0, Vec3 v1, AABB box) {
        double dx = v1.x - v0.x, dy = v1.y - v0.y, dz = v1.z - v0.z;
        double tmin = 0.0, tmax = 1.0;
        double[][] axes = {
                {v0.x, dx, box.minX, box.maxX},
                {v0.y, dy, box.minY, box.maxY},
                {v0.z, dz, box.minZ, box.maxZ}
        };
        for (double[] a : axes) {
            if (Math.abs(a[1]) < 1e-9) {
                if (a[0] < a[2] || a[0] > a[3]) return false;
            } else {
                double t1 = (a[2] - a[0]) / a[1];
                double t2 = (a[3] - a[0]) / a[1];
                if (t1 > t2) {
                    double tmp = t1;
                    t1 = t2;
                    t2 = tmp;
                }
                tmin = Math.max(tmin, t1);
                tmax = Math.min(tmax, t2);
                if (tmin > tmax) return false;
            }
        }
        return true;
    }

}
