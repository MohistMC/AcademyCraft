package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.client.effect.ArcPatterns;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.entity.RailgunBeamEntity;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.vecmanip.VecReflectionEffect;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 Railgun：
 * 物品模式：按住 20 tick 后消耗主手铁锭/铁块（非创造）并发射；
 * 发射 consume(overload = lerp(180,120), cp = lerp(200,450))，成功则
 * 伤害 = lerp(60,110)，能量 = lerp(900,2000)，RangedRayDamage(range=2, maxIncrement=50, dropProb=0.05)；
 * 方块沿视线每步按硬度扣能量、5% 概率掉落、10% 概率播放破坏音效；实体按垂直于射线的距离线性衰减到 0.2 倍伤害；
 * 命中实体经验 0.01 否则 0.005；冷却 (int)lerp(300,160)；音效 em.railgun 0.5。
 */
public class RailgunEffect implements ChargingSkillEffect {

    private static final int CHARGE_TICKS = 20;
    private static final int REFLECT_DISTANCE = 15;
    private static final double RAY_RANGE = 2.0;
    private static final int MAX_INCREMENT = 50;
    private static final float DROP_PROB = 0.05f;
    private static final double RAY_STEP = 0.9;
    private static final int BLOCK_ENERGY_OVERRIDE = 233333;

    private static final Set<UUID> ARMED = new HashSet<>();

    @Override
    public String getId() {
        return "railgun";
    }

    @Override
    public int getMinChargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public int getMaxChargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    public static boolean isAccepted(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(Items.IRON_INGOT) || stack.is(Items.IRON_BLOCK));
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        ItemStack held = player.getMainHandItem();
        if (!isAccepted(held)) {
            return;
        }
        ARMED.add(player.getUUID());

        // Old spawnClientEffect: RailgunHandEffect render hook around the hand while charging.
        ServerLevel level = player.serverLevel();
        ElectroArcEntity arc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
        Vec3 eye = player.getEyePosition();
        arc.setPos(eye.x, eye.y - 0.2, eye.z);
        arc.followEntity(player);
        arc.setSurroundType(ArcPatterns.SurroundType.THIN).setSurround(0.78, 2.34).setLife(CHARGE_TICKS + 2);
        level.addFreshEntity(arc);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        return ARMED.contains(player.getUUID());
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        if (!ARMED.remove(player.getUUID())) return;
        if (ticks < CHARGE_TICKS) return;

        ItemStack equipped = player.getMainHandItem();
        if (isAccepted(equipped)) {
            if (!player.isCreative()) {
                equipped.shrink(1);
                if (equipped.isEmpty()) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
            }
            performRailgun(player, data);
        }
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        ARMED.remove(player.getUUID());
    }

    /** Old performServer(player): consume CP/overload then fire the ranged ray. */
    public void performRailgun(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        float cp = lerpf(200, 450, exp);
        float overload = lerpf(180, 120, exp);

        if (!data.consume(overload, cp)) {
            return;
        }

        float damage = lerpf(60, 110, exp);
        float energy = lerpf(900, 2000, exp);

        double[] lengthOut = {45.0};
        boolean hitEntity = performRangedRay(player, damage, energy, lengthOut);

        if (!data.isDevMode()) {
            data.addProficiency(getId(), hitEntity ? 0.01f : 0.005f);
            data.setCooldown(getId(), (int) lerpf(300, 160, exp));
        }

        // MSG_PERFORM client: sound + EntityRailgunFX equivalent (existing RailgunBeamEntity).
        // 旧版反射时光束长度收敛到反射体距离。
        ServerLevel level = player.serverLevel();
        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        RailgunBeamEntity beam = new RailgunBeamEntity(AcademyEntities.RAILGUN_BEAM.get(), level);
        beam.setPos(start.x, start.y, start.z);
        beam.setBeam(start, dir, lengthOut[0]);
        beam.followOwner(player);
        level.addFreshEntity(beam);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                AcademySounds.EM_RAILGUN.value(), SoundSource.AMBIENT, 0.5f, 1.0f);
    }

    /** 旧 RangedRayDamage.Reflectible：命中矢量反射持有者时反射，光束停止并收缩长度。 */
    private boolean performRangedRay(ServerPlayer player, float startDamage, float totalEnergy, double[] lengthOut) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position();
        Vec3 slope = player.getLookAngle();
        double range = RAY_RANGE;
        int maxIncrement = MAX_INCREMENT;

        Vec3 upRef = Math.abs(slope.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 vp0 = slope.cross(upRef).normalize();
        Vec3 vp1 = vp0.cross(slope).normalize();

        boolean hitEntity = false;

        // ===== Entity Damage =====
        Vec3[] corners = new Vec3[8];
        corners[0] = start.add(vp0.scale(-range)).add(vp1.scale(-range));
        corners[1] = start.add(vp0.scale(range)).add(vp1.scale(-range));
        corners[2] = start.add(vp0.scale(range)).add(vp1.scale(range));
        corners[3] = start.add(vp0.scale(-range)).add(vp1.scale(range));
        for (int i = 0; i < 4; i++) {
            corners[4 + i] = corners[i].add(slope.scale(maxIncrement));
        }
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (Vec3 c : corners) {
            minX = Math.min(minX, c.x);
            minY = Math.min(minY, c.y);
            minZ = Math.min(minZ, c.z);
            maxX = Math.max(maxX, c.x);
            maxY = Math.max(maxY, c.y);
            maxZ = Math.max(maxZ, c.z);
        }
        AABB aabb = new AABB(minX, minY, minZ, maxX, maxY, maxZ);

        double finalRange = range;
        List<Entity> targets = new ArrayList<>(level.getEntities(player, aabb,
                e -> e != player && e.isAlive() && e.position().subtract(start).cross(slope).length() < finalRange * 1.2));
        targets.sort((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));

        double maxDistSq = Double.MAX_VALUE;
        for (Entity target : targets) {
            Vec3 dv = target.position().subtract(start);
            float dist = (float) Math.min(maxIncrement, dv.cross(slope).length());
            float realDmg = startDamage * lerpf(1f, 0.2f, dist / maxIncrement);
            if (target instanceof LivingEntity living) {
                if (living instanceof ServerPlayer sp && isReflector(sp)) {
                    // 旧 Reflectible.applyAttack -> attackReflect 被取消 -> callback：
                    // 光束在反射体处停止，方块破坏限制在 shooter<->reflector 距离内。
                    hitEntity |= reflectRailgun(player, sp);
                    lengthOut[0] = Math.min(lengthOut[0], sp.distanceTo(player));
                    maxDistSq = sp.distanceToSqr(player);
                    break;
                }
                living.hurt(player.damageSources().playerAttack(player), realDmg);
                hitEntity = true;
            }
        }

        // ===== Block Destruction =====
        {
            Set<BlockPos> processed = new HashSet<>();
            for (double s = -range; s <= range; s += RAY_STEP) {
                for (double t = -range; t <= range; t += RAY_STEP) {
                    double rr = range * (0.9 + level.random.nextDouble() * 0.2);
                    if (s * s + t * t > rr * rr) continue;
                    Vec3 pos = start.add(vp0.scale(s)).add(vp1.scale(t));
                    processed.add(BlockPos.containing(pos));
                }
            }

            if (!processed.isEmpty()) {
                float ave = totalEnergy / processed.size();
                for (BlockPos coords : processed) {
                    float lineEnergy = ave * (0.95f + level.random.nextFloat() * 0.1f);
                    processLine(level, player, coords.getX(), coords.getY(), coords.getZ(),
                            slope, lineEnergy, maxDistSq);
                }
            }
        }

        return hitEntity;
    }

    /** 旧 VecReflectionContext.onReflect 取消条件近似：已学会 vec_reflection 且能力处于激活状态的玩家。 */
    private boolean isReflector(ServerPlayer sp) {
        PlayerAbilityData spData = sp.getData(AcademyAttachments.PLAYER_ABILITY);
        return spData.hasLearnedSkill("vec_reflection") && VecReflectionEffect.isActive(sp);
    }

    /** 旧 Railgun.reflectServer + MSG_REFLECT 客户端特效。 */
    private boolean reflectRailgun(ServerPlayer shooter, ServerPlayer reflector) {
        ServerLevel level = shooter.serverLevel();
        boolean hit = false;

        // 从反射体处反向 raytrace（15 格），命中实体造成 14 伤害
        ElectromasterHelper.TraceHit result = ElectromasterHelper.traceLiving(reflector, REFLECT_DISTANCE);
        if (result != null && !result.isBlock() && result.entity() instanceof LivingEntity living) {
            living.hurt(shooter.damageSources().playerAttack(shooter), 14.0f);
            hit = true;
        }

        // MSG_REFLECT 客户端：在 shooter 视线上反射体距离处生成 FX，朝向反射体视角，长度 15
        double dist = shooter.distanceTo(reflector);
        Vec3 mo = ElectromasterHelper.lookingPos(shooter, dist);
        Vec3 dir = reflector.getLookAngle();
        RailgunBeamEntity beam = new RailgunBeamEntity(AcademyEntities.RAILGUN_BEAM.get(), level);
        beam.setPos(mo.x, mo.y, mo.z);
        beam.setBeam(mo, dir, REFLECT_DISTANCE);
        level.addFreshEntity(beam);

        return hit;
    }

    private void processLine(ServerLevel level, ServerPlayer player,
                             int x0, int y0, int z0, Vec3 slope, float energy, double maxDistSq) {
        Plotter plotter = new Plotter(x0, y0, z0, slope.x, slope.y, slope.z);
        int incrs = 0;
        for (int i = 0; i <= MAX_INCREMENT && energy > 0; ++i) {
            ++incrs;
            int[] coords = plotter.next();
            int x = coords[0], y = coords[1], z = coords[2];

            int dx = x0 - x, dy = y0 - y, dz = z0 - z;
            int dsq = dx * dx + dy * dy + dz * dz;
            if (dsq > maxDistSq) break;

            boolean snd = incrs < 20;
            BlockPos pos = new BlockPos(x, y, z);
            energy = destroyBlock(level, player, energy, pos, snd);

            if (level.random.nextDouble() < 0.05) {
                Direction dir = Direction.values()[level.random.nextInt(6)];
                energy = destroyBlock(level, player, energy, pos.relative(dir), snd);
            }
        }
    }

    private float destroyBlock(ServerLevel level, ServerPlayer player, float energy, BlockPos pos, boolean snd) {
        BlockState blockState = level.getBlockState(pos);
        Block block = blockState.getBlock();
        float hardness = blockState.getDestroySpeed(level, pos);
        if (hardness < 0) hardness = BLOCK_ENERGY_OVERRIDE;

        if (ElectromasterHelper.canBreak(player, pos) && energy >= hardness) {
            if (!blockState.isAir()) {
                if (level.random.nextDouble() < DROP_PROB) {
                    Block.dropResources(blockState, level, pos, null, player, ItemStack.EMPTY);
                }
                if (snd && level.random.nextDouble() < 0.1) {
                    var soundType = blockState.getSoundType(level, pos, player);
                    level.playSound(null, pos.getX() + 0.5f, pos.getY() + 0.5f, pos.getZ() + 0.5f,
                            soundType.getBreakSound(), SoundSource.BLOCKS,
                            (soundType.getVolume() + 1.0f) / 2.0f, soundType.getPitch());
                }
            }
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            return energy - hardness;
        }
        return 0;
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(300, 160, proficiency);
    }

    /** Port of cn.academy.util.Plotter (1.12.2). */
    private static final class Plotter {
        private enum Axis { X, Y, Z }

        private final Axis axis;
        private final double dyx, dzx;
        private final int dirflag;
        private int x0, y0, z0;
        private int x, y, z;

        Plotter(int x0, int y0, int z0, double dx, double dy, double dz) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;

            double adx = Math.abs(dx), ady = Math.abs(dy), adz = Math.abs(dz);
            if (adz > ady && adz > adx) {
                double tempD = dz; dz = dx; dx = tempD;
                int tempI = z0; z0 = x0; x0 = tempI;
                this.axis = Axis.Z;
            } else if (ady > adx) {
                double tempD = dy; dy = dx; dx = tempD;
                int tempI = y0; y0 = x0; x0 = tempI;
                this.axis = Axis.Y;
            } else if (adx > 0) {
                this.axis = Axis.X;
            } else {
                throw new RuntimeException("Zero slope vector");
            }

            this.x = x0;
            this.y = y0;
            this.z = z0;
            this.dyx = dy / dx;
            this.dzx = dz / dx;
            this.dirflag = dx > 0 ? 1 : -1;
        }

        int[] next() {
            int nextX = x + dirflag;
            double valy = y0 + (nextX - x0) * dyx;
            double valz = z0 + (nextX - x0) * dzx;
            if (Math.abs(valy - y) > 0.5) {
                y += (int) Math.signum(dyx) * dirflag;
            } else if (Math.abs(valz - z) > 0.5) {
                z += (int) Math.signum(dzx) * dirflag;
            } else {
                x = nextX;
            }

            return switch (axis) {
                case X -> new int[]{x, y, z};
                case Y -> new int[]{y, x, z};
                case Z -> new int[]{z, y, x};
            };
        }
    }
}
