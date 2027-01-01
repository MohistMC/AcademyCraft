package com.mohistmc.academy.skill.ability.meltdowner;

import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.network.MdParticleEmitter;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.vecmanip.VecReflectionEffect;
import com.mohistmc.academy.skill.ability.PassiveSkillHandler;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 Meltdowner 1:1。
 * 开始消耗 overload=lerp(200,170)（keepOverload）；每 tick consume(0, lerp(10,15))；
 * >100 tick 终止；<20 tick 松手终止。释放：ct=min(ticks,40)，
 * timeRate=lerp(0.8,1.2,(ct-20)/20)，startDamage=timeRate*lerp(18,50)、
 * energy=timeRate*lerp(300,700)、圆盘半径 lerp(2,3)；
 * 旧 RangedRayDamage.Reflectible 引擎（反射回调：长度收敛 + 反向 10 格 0.5*lerp(20,50) 伤害）；
 * 经验 timeRate*0.002；冷却 timeRate*20*lerp(15,7)；FX：MD 射线（length 30 起，反射收敛）。
 */
public class MeltdownerEffect implements ChargingSkillEffect {

    public static final int TICKS_MIN = 20;
    public static final int TICKS_MAX = 40;
    public static final int TICKS_TOLE = 100;
    public static final int MAX_INCREMENT = 50;

    private static final Map<UUID, MDState> STATES = new HashMap<>();

    private static class MDState {
        float exp;
        float overloadKeep;
    }

    @Override
    public String getId() {
        return "meltdowner";
    }

    @Override
    public int getMinChargeTicks() {
        return 0;
    }

    @Override
    public int getMaxChargeTicks() {
        return TICKS_TOLE;
    }

    @Override
    public boolean showChargingHud() {
        return false;
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        // 实际冷却在 perform() 内按 timeRate(ct) 计算；此处为中性 timeRate=1 的接口回退值
        return (int) (20 * lerpf(15, 7, proficiency));
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        MDState state = new MDState();
        state.exp = data.getProficiency(getId());
        STATES.put(player.getUUID(), state);

        float overload = lerpf(200f, 170f, state.exp);
        data.consume(overload, 0);
        state.overloadKeep = data.getCurrentOverload();
        data.syncTo(player);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        MDState state = STATES.get(player.getUUID());
        if (state == null) return false;
        data.keepOverload(state.overloadKeep);
        if (!data.consume(0, lerpf(10f, 15f, state.exp)) || ticks > TICKS_TOLE) {
            return false;
        }
        // 1.12.2 Meltdowner.c_tick：围绕施法者的 MdParticle（r .7~1, h -1.2~0, vel ±.03 / .01~.05）
        MdParticleEmitter.surround(player, RandUtils.rangei(2, 3),
                0.7, 1, -1.2, 0, 0.03, 0.01, 0.05, true);
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        MDState state = STATES.remove(player.getUUID());
        if (state == null) return;
        if (ticks < TICKS_MIN) {
            data.syncTo(player);
            return;
        }
        perform(player, data, state.exp, ticks);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        STATES.remove(player.getUUID());
        data.syncTo(player);
    }

    /** 旧 s_perform。 */
    private void perform(ServerPlayer player, PlayerAbilityData data, float exp, int ticks) {
        int ct = Math.min(ticks, TICKS_MAX);
        float timeRate = lerpf(0.8f, 1.2f, (ct - 20f) / 20f);
        float startDamage = timeRate * lerpf(18f, 50f, exp);
        float energy = timeRate * lerpf(300f, 700f, exp);
        float discRange = lerpf(2f, 3f, exp);

        double[] lengthOut = {30.0};
        performRangedRay(player, startDamage, energy, discRange, lengthOut, exp);

        if (!data.isDevMode()) {
            data.addProficiency(getId(), timeRate * 0.002f);
            data.setCooldown(getId(), (int) (timeRate * 20 * lerpf(15, 7, exp)));
        }

        ServerLevel level = player.serverLevel();
        // 旧 MSG_PERFORM：EntityMDRay（起点 = 眼位 + look*1），length 30 / 反射收敛
        Vec3 start = player.getEyePosition().add(player.getLookAngle());
        Vec3 dir = player.getLookAngle();
        MdRayEntity ray = new MdRayEntity(AcademyEntities.MD_RAY.get(), level);
        ray.setPos(start.x, start.y, start.z);
        ray.configure(start, dir, lengthOut[0], MdRayEntity.Style.MD, 50);
        level.addFreshEntity(ray);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                AcademySounds.MD_MELTDOWNER, SoundSource.PLAYERS, 0.5f, 1.0f);
        data.syncTo(player);
    }

    /** 旧 s_reflected：从反射体反向 10 格 trace，命中实体造成 0.5*lerp(20,50) 伤害。 */
    private boolean reflectDamage(ServerPlayer shooter, ServerPlayer reflector, float exp) {
        ElectromasterHelper.TraceHit hit = ElectromasterHelper.traceLiving(reflector, 10);
        if (hit != null && !hit.isBlock() && hit.entity() instanceof LivingEntity living) {
            living.hurt(shooter.damageSources().playerAttack(shooter), 0.5f * lerpf(20f, 50f, exp));
            PassiveSkillHandler.markRadIntensify(shooter, living);
            return true;
        }
        return false;
    }

    /**
     * 旧 RangedRayDamage.Reflectible 引擎（与 RailgunEffect 同构）：
     * 圆盘采样 + Plotter 线能量破坏；命中反射体（vec_reflection 激活）时收敛长度并限制破坏距离。
     */
    private boolean performRangedRay(ServerPlayer player, float startDamage, float totalEnergy,
                                     double range, double[] lengthOut, float exp) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position();
        Vec3 slope = player.getLookAngle();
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
                e -> e != player && e.isAlive()
                        && e.position().subtract(start).cross(slope).length() < finalRange * 1.2));
        targets.sort((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));

        double maxDistSq = Double.MAX_VALUE;
        for (Entity target : targets) {
            Vec3 dv = target.position().subtract(start);
            float dist = (float) Math.min(maxIncrement, dv.cross(slope).length());
            float realDmg = startDamage * lerpf(1f, 0.2f, dist / maxIncrement);
            if (target instanceof LivingEntity living) {
                if (living instanceof ServerPlayer sp && isReflector(sp)) {
                    hitEntity |= reflectDamage(player, sp, exp);
                    // 旧 callback：length = min(30, distSq)（旧 getDistanceSq quirk 照搬）
                    lengthOut[0] = Math.min(lengthOut[0], sp.distanceToSqr(player));
                    maxDistSq = sp.distanceToSqr(player);

                    // 旧 MSG_REFLECTED：shooter 视线上反射体距离处的 10 格 MD 射线
                    double distance = player.getEyePosition().distanceTo(sp.getEyePosition());
                    Vec3 spawnPos = player.getEyePosition()
                            .add(player.getLookAngle().normalize().scale(distance));
                    MdRayEntity reflected = new MdRayEntity(AcademyEntities.MD_RAY.get(), level);
                    reflected.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                    reflected.configure(spawnPos, sp.getLookAngle(), 10, MdRayEntity.Style.MD, 50);
                    level.addFreshEntity(reflected);
                    break;
                }
                living.hurt(player.damageSources().playerAttack(player), realDmg);
                PassiveSkillHandler.markRadIntensify(player, living);
                hitEntity = true;
            }
        }

        // ===== Block Destruction =====
        Set<BlockPos> processed = new HashSet<>();
        for (double s = -range; s <= range; s += 0.9) {
            for (double t = -range; t <= range; t += 0.9) {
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

        return hitEntity;
    }

    /** 旧 VecReflectionContext.onReflect 取消条件近似：已学会 vec_reflection 且能力激活。 */
    private boolean isReflector(ServerPlayer sp) {
        PlayerAbilityData spData = sp.getData(AcademyAttachments.PLAYER_ABILITY);
        return spData.hasLearnedSkill("vec_reflection") && VecReflectionEffect.isActive(sp);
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
        if (hardness < 0) hardness = 233333f;

        if (ElectromasterHelper.canBreak(player, pos) && energy >= hardness) {
            if (!blockState.isAir()) {
                if (level.random.nextDouble() < 0.05) {
                    Block.dropResources(blockState, level, pos);
                }
                if (snd && level.random.nextDouble() < 0.1) {
                    level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            blockState.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.5f, 1.0f);
                }
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            return energy - hardness;
        }
        return 0f;
    }

    /** 旧 cn.academy.util.Plotter 1:1 内嵌（与 RailgunEffect 相同实现）。 */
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
                double tempD = dz;
                dz = dx;
                dx = tempD;
                int tempI = z0;
                z0 = x0;
                x0 = tempI;
                this.axis = Axis.Z;
            } else if (ady > adx) {
                double tempD = dy;
                dy = dx;
                dx = tempD;
                int tempI = y0;
                y0 = x0;
                x0 = tempI;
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

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }
}
