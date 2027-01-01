package com.mohistmc.academy.skill.ability.meltdowner;

import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.network.MdParticleEmitter;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.world.AcademyEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 MineRaysBase/MRContext 1:1 —— 矿物射线持续型技能基类。
 * 每 tick：keepOverload、consume(0, cp)、trace 方块；硬度按 speed 累减，归零时破坏方块。
 * 结束（松开/中断/CP 不足）时统一结算冷却。
 */
public abstract class MineRaysBaseEffect implements ChargingSkillEffect {

    protected static class RayState {
        float exp;
        float overloadKeep;
        int x = -1, y = -1, z = -1;
        float hardnessLeft = Float.MAX_VALUE;
        MdRayEntity ray;
    }

    protected static final Map<UUID, RayState> STATES = new HashMap<>();

    private static final int MAX_HOLD_TICKS = 72000;

    protected abstract float range(float exp);

    protected abstract int harvestLevel();

    protected abstract float speedL();

    protected abstract float speedR();

    protected abstract float cpL();

    protected abstract float cpR();

    protected abstract float overloadL();

    protected abstract float overloadR();

    protected abstract float cooldownL();

    protected abstract float cooldownR();

    protected abstract float expIncr();

    protected abstract MdRayEntity.Style rayStyle();

    /** 1.12.2 MineRayLuck 使用时运 3 掉落，其余直接正常掉落。 */
    protected int fortuneLevel() {
        return 0;
    }

    /** 粒子贴图（旧 particleTexture）。 */
    protected String particleTexture() {
        return "md_particle.png";
    }

    protected abstract Holder<SoundEvent> startupSound();

    @Override
    public final int getMinChargeTicks() {
        return 0;
    }

    @Override
    public final int getMaxChargeTicks() {
        return MAX_HOLD_TICKS;
    }

    @Override
    public final boolean showChargingHud() {
        return false;
    }

    @Override
    public final int getCooldownTicks(float proficiency) {
        return (int) lerpf(cooldownL(), cooldownR(), proficiency);
    }

    @Override
    public final void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        RayState state = new RayState();
        state.exp = data.getProficiency(getId());
        STATES.put(player.getUUID(), state);

        float overload = lerpf(overloadL(), overloadR(), state.exp);
        data.consume(overload, 0);
        state.overloadKeep = data.getCurrentOverload();

        ServerLevel level = player.serverLevel();
        MdRayEntity ray = new MdRayEntity(AcademyEntities.MD_RAY.get(), level);
        ray.configure(player.getEyePosition(), player.getLookAngle(), 15, rayStyle(), MAX_HOLD_TICKS);
        ray.followOwner(player);
        level.addFreshEntity(ray);
        state.ray = ray;

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                startupSound(), SoundSource.AMBIENT, 0.4f, 1.0f);
        data.syncTo(player);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        RayState state = STATES.get(player.getUUID());
        if (state == null) return false;

        data.keepOverload(state.overloadKeep);
        if (!data.consume(0, lerpf(cpL(), cpR(), state.exp))) {
            return false;
        }

        ServerLevel level = player.serverLevel();
        ElectromasterHelper.TraceHit hit = ElectromasterHelper.traceLiving(player, range(state.exp));
        if (hit != null && hit.isBlock()) {
            BlockPos pos = hit.blockPos();
            if (pos.getX() != state.x || pos.getY() != state.y || pos.getZ() != state.z) {
                BlockState blockState = level.getBlockState(pos);
                if (ElectromasterHelper.canBreak(player, pos)
                        && pseudoHarvestLevel(blockState) <= harvestLevel()) {
                    state.x = pos.getX();
                    state.y = pos.getY();
                    state.z = pos.getZ();
                    state.hardnessLeft = blockState.getDestroySpeed(level, pos);
                    if (state.hardnessLeft < 0) state.hardnessLeft = Float.MAX_VALUE;
                } else {
                    state.x = -1;
                    state.y = -1;
                    state.z = -1;
                }
            } else {
                state.hardnessLeft -= lerpf(speedL(), speedR(), state.exp);
                if (state.hardnessLeft <= 0) {
                    onBlockBreak(level, player, new BlockPos(state.x, state.y, state.z));
                    data.addProficiency(getId(), expIncr());
                    state.x = -1;
                    state.y = -1;
                    state.z = -1;
                }
                // 旧 MSG_PARTICLES：每 tick 目标方块 2-3 个熔毁粒子（节流为每 2 tick 1 个）
                if (state.x != -1 && ticks % 2 == 0) {
                    spawnParticle(level, state.x, state.y, state.z);
                }
            }
        } else {
            state.x = -1;
            state.y = -1;
            state.z = -1;
        }
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        finish(player, data);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        finish(player, data);
    }

    /** 旧 s_terminated：统一结算冷却。 */
    private void finish(ServerPlayer player, PlayerAbilityData data) {
        RayState state = STATES.remove(player.getUUID());
        if (state == null) return;
        if (state.ray != null) state.ray.discard();
        if (!data.isDevMode()) {
            data.setCooldown(getId(), (int) lerpf(cooldownL(), cooldownR(), state.exp));
        }
        data.syncTo(player);
    }

    /** 旧 onBlockBreak：破坏音效 + 正常/时运掉落 + 置空。 */
    protected void onBlockBreak(ServerLevel level, ServerPlayer player, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        Block block = blockState.getBlock();
        level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                blockState.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.5f, 1f);
        level.removeBlock(pos, false);
        if (fortuneLevel() > 0) {
            ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
            tool.enchant(level.registryAccess().holderOrThrow(Enchantments.FORTUNE), fortuneLevel());
            LootParams.Builder params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.TOOL, tool)
                    .withOptionalParameter(LootContextParams.THIS_ENTITY, player);
            List<ItemStack> drops = blockState.getDrops(params);
            for (ItemStack drop : drops) {
                Block.popResource(level, pos, drop);
            }
        } else {
            Block.dropResources(blockState, level, pos);
        }
    }

    /** 1.12.2 MineRaysBase.c_spawnParticles：2~3+1 个带重力 0.01 的 MdParticle。 */
    private void spawnParticle(ServerLevel level, int x, int y, int z) {
        int max = RandUtils.rangei(2, 3);
        List<double[]> parts = new ArrayList<>(max + 1);
        for (int i = 0; i <= max; i++) {
            parts.add(new double[]{
                    x + RandUtils.ranged(-.2, 1.2),
                    y + RandUtils.ranged(-.2, 1.2),
                    z + RandUtils.ranged(-.2, 1.2),
                    RandUtils.ranged(-.06, .06),
                    RandUtils.ranged(-.06, .06),
                    RandUtils.ranged(-.06, .06)});
        }
        int style = MdParticleEmitter.STYLE_GRAVITY
                | (particleTexture().contains("luck") ? MdParticleEmitter.STYLE_LUCK : 0);
        MdParticleEmitter.emit(level, x + 0.5, y + 0.5, z + 0.5, parts, style);
    }

    /** 1.21.1 移除了 getHarvestLevel：用 needs_*_tool 标签近似（0=无要求 1=石 2=铁 3=钻石+）。 */
    static int pseudoHarvestLevel(BlockState state) {
        if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return 3;
        if (state.is(BlockTags.NEEDS_IRON_TOOL)) return 2;
        if (state.is(BlockTags.NEEDS_STONE_TOOL)) return 1;
        return 0;
    }
}
