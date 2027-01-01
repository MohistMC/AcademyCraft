package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.energy.api.block.IWirelessNode;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 CurrentCharging：持续按住型。
 * 起手 consume(overload = lerp(65,48), 0) 并锁住过载下限；
 * 空手：射线 15 格，命中 IWirelessNode/IWirelessReceiver 时充能 floor(lerp(15,35))（无视带宽），
 * 每 tick 经验 0.0001(有效)/0.00003(无效)，消耗 cp = lerp(3,7)（不足则终止）；
 * 持物：每 tick consume(0, lerp(3,7))，若主手是能量物品则充能 floor(lerp(15,35))。
 * 无冷却。
 */
public class ChargingEffect implements ChargingSkillEffect {

    private static final double DISTANCE = 15.0;
    private static final int MAX_TICKS = 72000;

    private static final Map<UUID, ChannelState> STATES = new HashMap<>();

    private static final class ChannelState {
        boolean isItem;
        float exp;
        float overload;
        ElectroArcEntity arc;
        ElectroArcEntity surround;
    }

    @Override
    public String getId() {
        return "charging";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_TICKS;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        boolean isItem = !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty();

        data.consume(lerpf(65, 48, exp), 0);

        ChannelState state = new ChannelState();
        state.isItem = isItem;
        state.exp = exp;
        state.overload = data.getCurrentOverload();

        ServerLevel level = player.serverLevel();
        if (!isItem) {
            ElectroArcEntity arc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
            arc.setPos(player.getX(), player.getEyeY(), player.getZ());
            arc.setOwner(player);
            arc.setBeamPattern(ArcPatterns.Pattern.CHARGING).setLengthFixed(false).setBeam(1.0)
                    .setLife(MAX_TICKS + 10).setWiggle(0.8f, 0.2f, 0.8f);
            level.addFreshEntity(arc);
            state.arc = arc;

            ElectroArcEntity surround = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
            surround.setPos(player.getX(), player.getY(), player.getZ());
            surround.setSurroundType(ArcPatterns.SurroundType.NORMAL).setSurround(1.0, 1.0).setLife(100000);
            level.addFreshEntity(surround);
            state.surround = surround;
        } else {
            ElectroArcEntity surround = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
            surround.setPos(player.getX(), player.getY(), player.getZ());
            surround.followEntity(player);
            surround.setSurroundType(ArcPatterns.SurroundType.THIN).setSurround(0.78, 2.34).setLife(100000);
            level.addFreshEntity(surround);
            state.surround = surround;
        }

        AcademySounds.playSound(player, AcademySounds.EM_CHARGE_LOOP, 0.3f, 1.0f);
        STATES.put(player.getUUID(), state);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        ChannelState state = STATES.get(player.getUUID());
        if (state == null) return false;

        data.keepOverload(state.overload);

        if (ticks % 20 == 0) {
            AcademySounds.playSound(player, AcademySounds.EM_CHARGE_LOOP, 0.3f, 1.0f);
        }

        float exp = state.exp;
        int chargeSpeed = (int) Math.floor(lerpf(15, 35, exp));

        if (!state.isItem) {
            ElectromasterHelper.TraceHit hit = ElectromasterHelper.traceLiving(player, DISTANCE);
            boolean good = false;
            if (hit != null && hit.isBlock()) {
                if (chargeBlock(player.serverLevel(), hit.blockPos(), chargeSpeed)) {
                    good = true;
                }
            }
            addExp(data, good ? 0.0001f : 0.00003f);

            updateArc(player, state, hit);

            if (!data.consume(0, lerpf(3, 7, exp))) {
                cleanup(player);
                return false;
            }
            return true;
        }

        ItemStack stack = player.getMainHandItem();
        if (stack != null && data.consume(0, lerpf(3, 7, exp))) {
            boolean good = EnergyItemHelper.isEnergyItem(stack);
            if (good) {
                EnergyItemHelper.receiveEnergy(stack, chargeSpeed, false);
            }
            addExp(data, good ? 0.0001f : 0.00003f);
            if (state.surround != null && state.surround.isAlive()) {
                if (!state.isItem) {
                    state.surround.setPos(player.getX(), player.getY(), player.getZ());
                }
                state.surround.setDrawEnabled(true);
            }
            return true;
        }

        cleanup(player);
        return false;
    }

    private void updateArc(ServerPlayer player, ChannelState state, ElectromasterHelper.TraceHit hit) {
        Vec3 eye = player.getEyePosition();
        Vec3 target;
        boolean good = false;
        if (hit != null) {
            target = hit.hitPos();
            if (hit.isBlock()) {
                BlockEntity be = player.serverLevel().getBlockEntity(hit.blockPos());
                good = isSupported(be);
            }
        } else {
            target = eye.add(player.getLookAngle().scale(DISTANCE));
        }

        if (state.arc != null && state.arc.isAlive()) {
            Vec3 delta = target.subtract(eye);
            double len = delta.length();
            if (len > 0.01) {
                state.arc.setPos(eye.x, eye.y, eye.z);
                state.arc.setBeam(len);
                float yaw = (float) (Math.atan2(-delta.x, delta.z) * 180.0 / Math.PI);
                float pitch = (float) (-Math.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z)) * 180.0 / Math.PI);
                state.arc.setBeamRotation(yaw, pitch);
            }
        }

        if (state.surround != null && state.surround.isAlive()) {
            if (good && hit != null && hit.blockPos() != null) {
                BlockPos bp = hit.blockPos();
                state.surround.setPos(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5);
                state.surround.setDrawEnabled(true);
            } else {
                state.surround.setDrawEnabled(false);
            }
        }
    }

    private void addExp(PlayerAbilityData data, float amount) {
        if (!data.isDevMode()) {
            data.addProficiency(getId(), amount);
        }
    }

    private static boolean isSupported(BlockEntity be) {
        return be instanceof IWirelessNode || be instanceof IWirelessReceiver;
    }

    /** Old EnergyBlockHelper.charge(tile, amt, ignoreBandwidth=true). */
    private static boolean chargeBlock(ServerLevel level, BlockPos pos, int amount) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof IWirelessNode node) {
            double max = node.getMaxEnergy() - node.getEnergy();
            double charge = Math.min(amount, max);
            node.setEnergy(node.getEnergy() + charge);
            return true;
        }
        if (be instanceof IWirelessReceiver receiver) {
            receiver.injectEnergy(amount);
            return true;
        }
        return false;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        cleanup(player);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        cleanup(player);
    }

    private void cleanup(ServerPlayer player) {
        ChannelState state = STATES.remove(player.getUUID());
        if (state != null) {
            if (state.arc != null) state.arc.discard();
            if (state.surround != null) state.surround.discard();
        }
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return 0;
    }
}
