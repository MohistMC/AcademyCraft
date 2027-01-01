package com.mohistmc.academy.skill.ability.teleporter;

import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ThreateningTeleport 1:1。
 * 按住蓄力（无 tick 消耗，主手为空则终止）；松手执行：
 * 主手非空且 consume(ol lerp(18,10), cp lerp(35,100)) 后：
 * 纯实体射线 range lerp(8,15) 命中活体 -> attackIgnoreArmor dmg lerp(3,6)（needle ×1.5），
 * 掉落概率 0.3；未命中实体 -> 纯方块射线取落点生成主手物品副本（概率 1.0）；
 * 非创造 shrink(1)；exp (attacked?1:0.2)*0.003；冷却 lerp(30,15)。
 * 客户端：蓄力期间威胁标记；执行后粒子拖尾（仅攻击时）。
 */
public class ThreateningTeleportEffect implements ChargingSkillEffect {

    @Override
    public String getId() {
        return "threatening_teleport";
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
        return 0; // 冷却在执行成功后手动设置（旧 s_execute 内 setCooldown）
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        // 旧 s_madeAlive / s_tick：主手为空终止（无冷却）
        return !player.getMainHandItem().isEmpty();
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        execute(player, data);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
    }

    /** 旧 s_execute。 */
    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        ItemStack curStack = player.getMainHandItem();
        if (!curStack.isEmpty() && data.consume(lerpf(18f, 10f, exp), lerpf(35f, 100f, exp))) {
            TraceResult result = calcDropPos(player, exp);
            double dropProb = 1.0;
            boolean attacked = false;
            if (result.target != null) {
                attacked = true;
                TPSkillHelper.critAttackIgnoreArmor(player, data, result.target, getDamage(curStack, exp));
                dropProb = 0.3;
            }
            if (!player.getAbilities().instabuild) {
                curStack.shrink(1);
            }
            if (player.getRandom().nextDouble() < dropProb) {
                ItemStack drop = curStack.copy();
                drop.setCount(1);
                player.serverLevel().addFreshEntity(new ItemEntity(
                        player.serverLevel(), result.x, result.y, result.z, drop));
            }
            data.addProficiency(getId(), (attacked ? 1f : 0.2f) * 0.003f);
            data.setCooldown(getId(), (int) lerpf(30f, 15f, exp));

            // 旧 TTContextC.c_end：仅攻击时生成粒子拖尾 + tp.tp 音效
            if (attacked) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new TpEffectPacket(
                        TpEffectPacket.TYPE_TRAIL_THREATEN,
                        player.getX(), player.getY(), player.getZ(),
                        result.x, result.y, result.z, 0, 0));
            }
        }
        data.syncTo(player);
    }

    private float getDamage(ItemStack stack, float exp) {
        float dmg = lerpf(3f, 6f, exp);
        if (stack.getItem() == AcademyItems.NEEDLE.get()) dmg *= 1.5f;
        return dmg;
    }

    /**
     * 旧 calcDropPos：先纯实体射线（living），MISS 后纯方块射线，仍 MISS -> 眼 + look*range。
     */
    public static TraceResult calcDropPos(ServerPlayer player, float exp) {
        return calcDropPos(player.serverLevel(), player, exp);
    }

    /** 客户端/服务端共用落点判定（旧 TTContext.calcDropPos）。 */
    public static TraceResult calcDropPos(Level level, Player player, float exp) {
        double range = lerpf(8f, 15f, exp);
        Vec3 eye = player.getEyePosition();
        Vec3 to = eye.add(player.getLookAngle().scale(range));

        EntityHitResult ent = TpTrace.traceEntitiesOnly(level, player, eye, to,
                e -> e instanceof LivingEntity living && living.isAlive());
        if (ent != null) {
            TraceResult ret = new TraceResult();
            ret.target = ent.getEntity();
            ret.x = ent.getEntity().getX();
            ret.y = ent.getEntity().getY() + ent.getEntity().getBbHeight();
            ret.z = ent.getEntity().getZ();
            return ret;
        }
        HitResult block = TpTrace.traceBlocksOnly(level, player, eye, to);
        if (block.getType() != HitResult.Type.MISS) {
            TraceResult ret = new TraceResult();
            ret.x = block.getLocation().x;
            ret.y = block.getLocation().y;
            ret.z = block.getLocation().z;
            return ret;
        }
        TraceResult ret = new TraceResult();
        ret.x = to.x;
        ret.y = to.y;
        ret.z = to.z;
        return ret;
    }

    public static class TraceResult {
        public double x;
        public double y;
        public double z;
        public Entity target;
    }

}
