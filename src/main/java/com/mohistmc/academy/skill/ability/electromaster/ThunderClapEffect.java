package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.client.effect.RippleMarkEntity;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyEntities;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 ThunderClap：按住蓄力 40~60 tick。
 * 起手消耗 overload = lerp(390,252)；每 tick（tick<=40）消耗 cp = lerp(18,25)；
 * 按住期间移动速度从 0.1 降至 0.001；松开时若 >=40 tick：
 * 落点生成 visual-only 闪电，对落点 radius = lerp(15,30) 内实体造成
 * lerp(36,72) * lerp(1.0,1.2,(tick-40)/60) 伤害并按距离线性衰减（1→0）；
 * 冷却 (int)(tick * lerp(10,6))，经验 0.003。
 */
public class ThunderClapEffect implements ChargingSkillEffect {

    private static final int MIN_TICKS = 40;
    private static final int MAX_TICKS = 60;
    private static final double DISTANCE = 40.0;

    private static final Map<UUID, Double> ORIGINAL_SPEED = new HashMap<>();
    private static final Map<UUID, ElectroArcEntity> SURROUND = new HashMap<>();
    private static final Map<UUID, RippleMarkEntity> MARK = new HashMap<>();
    private static final Map<UUID, Vec3> TARGET = new HashMap<>();

    @Override
    public String getId() {
        return "thunder_clap";
    }

    @Override
    public int getMinChargeTicks() {
        return MIN_TICKS;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_TICKS;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        if (!data.consume(lerpf(390, 252, exp), 0)) {
            // CP 为 0 时不会失败；保留校验语义
            return;
        }

        ServerLevel level = player.serverLevel();
        Vec3 target = traceTarget(level, player);
        TARGET.put(player.getUUID(), target);

        ElectroArcEntity surround = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
        surround.setPos(player.getX(), player.getY(), player.getZ());
        surround.followEntity(player);
        surround.setSurroundType(ArcPatterns.SurroundType.BOLD).setSurround(0.78, 2.34).setLife(100);
        level.addFreshEntity(surround);
        SURROUND.put(player.getUUID(), surround);

        RippleMarkEntity mark = new RippleMarkEntity(AcademyEntities.RIPPLE_MARK.get(), level);
        mark.setPos(target.x, target.y, target.z);
        mark.setLife(MAX_TICKS + 10);
        mark.setColor(0xCCCCCCB3); // (204,204,204,179)
        level.addFreshEntity(mark);
        MARK.put(player.getUUID(), mark);

        AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr != null && !ORIGINAL_SPEED.containsKey(player.getUUID())) {
            ORIGINAL_SPEED.put(player.getUUID(), attr.getBaseValue());
        }
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        ServerLevel level = player.serverLevel();
        Vec3 target = traceTarget(level, player);
        TARGET.put(player.getUUID(), target);
        RippleMarkEntity mark = MARK.get(player.getUUID());
        if (mark != null && mark.isAlive()) {
            mark.setPos(target.x, target.y, target.z);
        }

        float exp = data.getProficiency(getId());
        if (ticks <= MIN_TICKS) {
            if (!data.consume(0, lerpf(18, 25, exp))) {
                return false;
            }
        }

        AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        Double original = ORIGINAL_SPEED.get(player.getUUID());
        if (attr != null && original != null) {
            double speed = Math.max(0.001, 0.1 - (0.1 - 0.001) / 60.0 * ticks);
            attr.setBaseValue(original * (speed / 0.1));
        }
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        cleanup(player);
        if (ticks < MIN_TICKS) return;

        ServerLevel level = player.serverLevel();
        float exp = data.getProficiency(getId());
        Vec3 target = TARGET.getOrDefault(player.getUUID(), traceTarget(level, player));

        if (ElectromasterHelper.canBreak(player, BlockPos.containing(target))) {
            LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
            if (lightning != null) {
                lightning.moveTo(target.x, target.y, target.z);
                lightning.setVisualOnly(true);
                level.addFreshEntity(lightning);
            }
        }

        float damage = lerpf(36, 72, exp) * lerpf(1.0f, 1.2f, (ticks - 40.0f) / 60.0f);
        float range = lerpf(15, 30, exp);
        ElectromasterHelper.attackRange(player, target.x, target.y, target.z, range, damage, null);

        level.playSound(null, target.x, target.y, target.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.AMBIENT, 1.0f, 1.0f);

        if (!data.isDevMode()) {
            data.setCooldown(getId(), (int) (ticks * lerpf(10, 6, exp)));
            data.addProficiency(getId(), 0.003f);
        }
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        cleanup(player);
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 蓄力技能
    }

    private void cleanup(ServerPlayer player) {
        AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        Double original = ORIGINAL_SPEED.remove(player.getUUID());
        if (attr != null && original != null) {
            attr.setBaseValue(original);
        }
        ElectroArcEntity surround = SURROUND.remove(player.getUUID());
        if (surround != null) surround.discard();
        RippleMarkEntity mark = MARK.remove(player.getUUID());
        if (mark != null) mark.discard();
        TARGET.remove(player.getUUID());
    }

    /** Old Raytrace.traceLiving(player, 40, EntitySelectors.nothing()): 只追踪方块。 */
    private Vec3 traceTarget(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (double d = 0.0; d <= DISTANCE; d += 0.1) {
            Vec3 p = eye.add(look.scale(d));
            BlockPos bp = BlockPos.containing(p);
            BlockState state = level.getBlockState(bp);
            if (!state.isAir() && !state.getCollisionShape(level, bp).isEmpty() && !state.canBeReplaced()) {
                return p;
            }
        }
        return eye.add(look.scale(DISTANCE));
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) (MAX_TICKS * lerpf(10, 6, proficiency));
    }
}
