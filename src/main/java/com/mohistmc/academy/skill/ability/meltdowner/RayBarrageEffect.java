package com.mohistmc.academy.skill.ability.meltdowner;

import com.mohistmc.academy.client.effect.MdRayBarrageEntity;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.PassiveSkillHandler;
import com.mohistmc.academy.skill.SkillEffect;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.entity.SilbarnEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.mohistmc.academy.utils.MathUtils.angleYawinRange;
import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 RayBarrage 1:1。
 * 消耗 overload=lerp(300,140) / cp=lerp(450,380)；exp 0.005；冷却 lerp(100,40)。
 * 有未命中 Silbarn 标记弹（trace 20 格）→ 弹幕模式：Silbarn 碎裂 + 从其位置散射
 * 25-30 条射线 FX + 55° yaw/±55° pitch 扇形内实体受 scattered=lerp(10,18)
 * （旧 epitch 分母 dz*dz+dz*dz quirk 照搬）；
 * 否则 plain：单射线至 20 格注视点，命中实体受 plain=lerp(25,60)；PRERAY 特效。
 */
public class RayBarrageEffect implements SkillEffect {

    public static final double DISPLAY_RAY_DIST = 20;
    public static final double RAY_DIST = 20;
    public static final float BARRAGE_RANGE = 55;

    @Override
    public String getId() {
        return "ray_barrage";
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());

        ServerLevel level = player.serverLevel();

        // 旧 s_consume：trace 20 格找未命中的 Silbarn 标记弹
        SilbarnEntity silbarn = null;
        ElectromasterHelper.TraceHit trace = ElectromasterHelper.traceLiving(player, DISPLAY_RAY_DIST);
        if (trace != null && !trace.isBlock() && trace.entity() instanceof SilbarnEntity s && !s.isHit()) {
            silbarn = s;
        }

        float cp = lerpf(450f, 380f, exp);
        float overload = lerpf(300f, 140f, exp);
        if (!data.consume(overload, cp)) {
            data.syncTo(player);
            return;
        }

        if (silbarn != null) {
            final SilbarnEntity mark = silbarn;
            Vec3 origin = silbarn.position();
            // 旧：post CollideEvent 使其碎裂（hit=true、碎片、10 tick 后消失）
            silbarn.triggerHit();

            // 旧 MSG_EFFECT_BARRAGE：从 silbarn 位置以玩家 yaw/pitch 散射
            MdRayBarrageEntity barrage = new MdRayBarrageEntity(AcademyEntities.MD_RAY_BARRAGE.get(), level);
            barrage.setPos(origin.x, origin.y, origin.z);
            barrage.setup(origin, player.getYRot(), player.getXRot(), level.random.nextLong());
            level.addFreshEntity(barrage);
            level.playSound(null, origin.x, origin.y, origin.z,
                    AcademySounds.MD_RAY_SMALL, SoundSource.AMBIENT, 0.5f, 1.0f);

            // 旧扇形判定：yaw ±27.5、pitch ±55，AABB 由 4 角射线围成
            float yaw = player.getYRot();
            float pitch = player.getXRot();
            float minYaw = yaw - BARRAGE_RANGE / 2;
            float maxYaw = yaw + BARRAGE_RANGE / 2;
            float minPitch = pitch - BARRAGE_RANGE;
            float maxPitch = pitch + BARRAGE_RANGE;

            Vec3 mo = player.getLookAngle();
            Vec3 v0 = player.position();
            Vec3 v1 = v0.add(rotate(mo, minYaw, minPitch).scale(RAY_DIST));
            Vec3 v2 = v0.add(rotate(mo, minYaw, maxPitch).scale(RAY_DIST));
            Vec3 v3 = v0.add(rotate(mo, maxYaw, maxPitch).scale(RAY_DIST));
            Vec3 v4 = v0.add(rotate(mo, maxYaw, minPitch).scale(RAY_DIST));

            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (Vec3 v : List.of(v0, v1, v2, v3, v4)) {
                minX = Math.min(minX, v.x);
                minY = Math.min(minY, v.y);
                minZ = Math.min(minZ, v.z);
                maxX = Math.max(maxX, v.x);
                maxY = Math.max(maxY, v.y);
                maxZ = Math.max(maxZ, v.z);
            }
            AABB aabb = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
            float scattered = getScatteredDamage(exp);

            for (Entity e : level.getEntities(mark, aabb,
                    e2 -> e2 != mark && e2 != player && e2.isAlive())) {
                // 旧二次校验（epitch 分母 dz*dz+dz*dz quirk 照搬）
                double dx = e.getX() - player.getX();
                double dy = (e.getY() + e.getEyeHeight()) - (player.getY() + player.getEyeHeight());
                double dz = e.getZ() - player.getZ();
                float eyaw = (float) (-(Math.atan2(dx, dz) * 180.0 / Math.PI));
                float epitch = (float) (-(Math.atan2(dy, Math.sqrt(dz * dz + dz * dz)) * 180.0 / Math.PI));
                if (angleYawinRange(minYaw, maxYaw, eyaw) && minPitch <= epitch && epitch <= maxPitch
                        && e instanceof LivingEntity living) {
                    living.hurt(player.damageSources().playerAttack(player), scattered);
                    PassiveSkillHandler.markRadIntensify(player, living);
                }
            }
        } else {
            // 旧 plain：单射线 + plain 伤害
            Vec3 dest = ElectromasterHelper.lookingPos(player, RAY_DIST);
            ElectromasterHelper.TraceHit hit = ElectromasterHelper.traceLiving(player, RAY_DIST);
            if (hit != null && !hit.isBlock() && hit.entity() instanceof LivingEntity living) {
                living.hurt(player.damageSources().playerAttack(player), getPlainDamage(exp));
                PassiveSkillHandler.markRadIntensify(player, living);
            }

            // 旧 MSG_EFFECT_PRERAY：眼上 1.6 → 目标，life = hit ? 50 : 30
            Vec3 from = player.getEyePosition().add(0, 1.6, 0);
            Vec3 delta = dest.subtract(from);
            MdRayEntity ray = new MdRayEntity(AcademyEntities.MD_RAY.get(), level);
            ray.setPos(from.x, from.y, from.z);
            ray.configure(from, delta.normalize(), delta.length(), MdRayEntity.Style.PRERAY,
                    hit != null ? 50 : 30);
            level.addFreshEntity(ray);
            level.playSound(null, from.x, from.y, from.z,
                    AcademySounds.MD_RAY_SMALL, SoundSource.AMBIENT, 0.8f, 1.0f);
        }

        data.addProficiency(getId(), 0.005f);
        data.setCooldown(getId(), (int) lerpf(100, 40, exp));
        data.syncTo(player);
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(100, 40, proficiency);
    }

    private float getPlainDamage(float exp) {
        return lerpf(25f, 60f, exp);
    }

    private float getScatteredDamage(float exp) {
        return lerpf(10f, 18f, exp);
    }

    /** 旧 VecUtils.multiply(mo.rotateYaw(yaw).rotatePitch(pitch))。 */
    private static Vec3 rotate(Vec3 look, float yawDeg, float pitchDeg) {
        float yawRad = (float) Math.toRadians(yawDeg);
        float pitchRad = (float) Math.toRadians(pitchDeg);
        // rotateYaw: 绕 Y 轴
        double x1 = look.x * Math.cos(yawRad) + look.z * Math.sin(yawRad);
        double z1 = -look.x * Math.sin(yawRad) + look.z * Math.cos(yawRad);
        Vec3 yawed = new Vec3(x1, look.y, z1);
        // rotatePitch: 绕 X 轴
        double y2 = yawed.y * Math.cos(pitchRad) - yawed.z * Math.sin(pitchRad);
        double z2 = yawed.y * Math.sin(pitchRad) + yawed.z * Math.cos(pitchRad);
        return new Vec3(yawed.x, y2, z2);
    }
}
