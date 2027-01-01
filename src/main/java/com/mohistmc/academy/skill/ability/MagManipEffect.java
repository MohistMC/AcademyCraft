package com.mohistmc.academy.skill.ability;

import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.entity.MagManipEntityBlock;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 MagManip：按住悬空操控金属方块，松开时发射。
 * 起手：主手是金属方块物品且非创造则消耗 1 个并生成携带该方块的实体；否则射线 10 格寻找金属方块
 * （不可破坏则终止），移除并生成实体；实体跟随玩家头部前方 2 格。
 * 松开：实体距离 < 5 且 consume(overload = lerp(35,20), cp = lerp(140,270)) 时朝 lookingPos(20)
 * 以 lerp(0.5,1.0) 速度发射；冷却 (int)lerp(60,40)，经验 0.005；未发射则原地掉落。
 */
public class MagManipEffect implements ChargingSkillEffect {

    private static final double MAX_DISTANCE = 10.0;
    private static final int MAX_TICKS = 72000;

    private static final Map<UUID, ManipState> STATES = new HashMap<>();

    private static final class ManipState {
        float consumption;
        float overload;
        int cooldown;
        float speed;
        MagManipEntityBlock entity;
    }

    @Override
    public String getId() {
        return "mag_manip";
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

    private static boolean accepts(BlockState state) {
        return !state.isAir() && ElectromasterHelper.isMetalBlock(state);
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        ManipState state = new ManipState();
        state.consumption = lerpf(140, 270, exp);
        state.overload = lerpf(35, 20, exp);
        state.cooldown = (int) lerpf(60, 40, exp);
        state.speed = lerpf(0.5f, 1.0f, exp);

        ServerLevel level = player.serverLevel();
        ItemStack stack = player.getMainHandItem();
        Block heldBlock = stack.isEmpty() ? Blocks.AIR : Block.byItem(stack.getItem());

        if (heldBlock != Blocks.AIR && accepts(heldBlock.defaultBlockState())) {
            if (!player.isCreative()) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
            }
            MagManipEntityBlock entity = createEntity(level, player, heldBlock.defaultBlockState());
            Vec3 head = player.getEyePosition();
            entity.setPos(head.x, head.y, head.z);
            level.addFreshEntity(entity);
            state.entity = entity;
            updateMoveTo(player, entity);
        } else {
            ElectromasterHelper.TraceHit hit = ElectromasterHelper.traceBlocks(player, MAX_DISTANCE,
                    bs -> accepts(bs));
            if (hit != null && hit.blockPos() != null) {
                var pos = hit.blockPos();
                if (!ElectromasterHelper.canBreak(player, pos)) {
                    STATES.put(player.getUUID(), state);
                    sendStartSound(player);
                    return;
                }
                BlockState bs = level.getBlockState(pos);
                level.removeBlock(pos, false);
                MagManipEntityBlock entity = createEntity(level, player, bs);
                entity.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                level.addFreshEntity(entity);
                state.entity = entity;
                updateMoveTo(player, entity);
            }
        }

        STATES.put(player.getUUID(), state);
        sendStartSound(player);
    }

    private MagManipEntityBlock createEntity(ServerLevel level, ServerPlayer player, BlockState state) {
        MagManipEntityBlock entity = new MagManipEntityBlock(AcademyEntities.MAG_MANIP_BLOCK.get(), level);
        // 1.12.2: new MagManipEntityBlock(player, 10) — 实际传入的伤害固定为 10
        entity.configure(player.getUUID(), state, 10.0f);
        return entity;
    }

    private void sendStartSound(ServerPlayer player) {
        AcademySounds.playSound(player, AcademySounds.EM_LF_LOOP, 0.5f, 1.0f);
    }

    private void updateMoveTo(ServerPlayer player, MagManipEntityBlock entity) {
        Vec3 origin = player.getEyePosition().subtract(0, 0.1, 0);
        Vec3 pos = origin.add(player.getLookAngle().scale(2.0));
        entity.setMoveTo(pos.x, pos.y, pos.z);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        ManipState state = STATES.get(player.getUUID());
        if (state == null) return false;
        if (state.entity == null || !state.entity.isAlive() || state.entity.isRemoved()) {
            STATES.remove(player.getUUID());
            return false;
        }
        updateMoveTo(player, state.entity);
        if (ticks % 20 == 0) {
            sendStartSound(player);
        }
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        ManipState state = STATES.remove(player.getUUID());
        if (state == null || state.entity == null || !state.entity.isAlive()) return;

        MagManipEntityBlock entity = state.entity;
        entity.stopMoveTo();
        entity.setPlaceOnCollide(true);

        double distSq = player.distanceToSqr(entity.getX(), entity.getY(), entity.getZ());
        if (distSq < 25 && data.consume(state.overload, state.consumption)) {
            Vec3 pos = ElectromasterHelper.lookingPos(player, 20.0);
            Vec3 delta = pos.subtract(entity.position());
            Vec3 velocity = delta.normalize().scale(state.speed);
            entity.launch(velocity);

            if (!data.isDevMode()) {
                data.setCooldown(getId(), state.cooldown);
                data.addProficiency(getId(), 0.005f);
            }
            AcademySounds.playSound(player, AcademySounds.EM_MAG_MANIP, 1.0f, 1.0f);
        }
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        ManipState state = STATES.remove(player.getUUID());
        if (state != null && state.entity != null && state.entity.isAlive()) {
            state.entity.stopMoveTo();
            state.entity.setPlaceOnCollide(true);
        }
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(60, 40, proficiency);
    }
}
