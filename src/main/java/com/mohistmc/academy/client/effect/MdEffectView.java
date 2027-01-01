package com.mohistmc.academy.client.effect;

import cn.lambdalib2.particle.Particle;
import com.mohistmc.academy.client.render.particle.MdParticleFactory;
import com.mohistmc.academy.network.MdParticlePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 熔毁者客户端粒子视图：将服务端触发转换为真实 LambdaLib2 Particle 实体，
 * 由统一透明通道按 GameTimer 时间轴渲染与回收。
 */
public final class MdEffectView {

    private MdEffectView() {}

    public static void onParticlePacket(MdParticlePacket packet) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        if (packet.kind() == MdParticlePacket.BATCH) {
            float[] d = packet.data();
            for (int i = 0; i + 5 < d.length; i += 6) {
                spawn(level, d[i], d[i + 1], d[i + 2], d[i + 3], d[i + 4], d[i + 5], packet.style());
            }
        } else if (packet.kind() == MdParticlePacket.SURROUND) {
            float[] d = packet.data();
            if (mc.player == null || d.length < 9) return;
            int count = Math.min(16, Math.max(0, Math.round(d[0])));
            // 1.12.2 ACRenderingHelper.getHeightFix：仅非本地观察者 +1.6（眼高修正）
            boolean localCaster = d[8] != 0 && packet.sourceId() == mc.player.getId();
            double baseY = mc.player.getY() + (d[8] != 0 && !localCaster ? 1.6 : 0.0);
            for (int i = 0; i < count; i++) {
                double r = ranged(d[1], d[2]);
                double theta = mc.level.random.nextDouble() * Math.PI * 2;
                double h = ranged(d[3], d[4]);
                spawn(level,
                        mc.player.getX() + r * Math.sin(theta), baseY + h,
                        mc.player.getZ() + r * Math.cos(theta),
                        ranged(-d[5], d[5]), ranged(d[6], d[7]), ranged(-d[5], d[5]),
                        packet.style());
            }
        }
    }

    public static void spawn(ClientLevel level, double x, double y, double z,
                             double vx, double vy, double vz, int style) {
        Particle p = MdParticleFactory.INSTANCE.next(level,
                new Vec3(x, y, z), new Vec3(vx, vy, vz));
        if ((style & 1) != 0) {
            p.texture = MdParticleFactory.LUCK_TEXTURE;
        }
        if ((style & 2) != 0) {
            // 1.12.2 MineRaysBase.c_spawnParticles: Rigidbody gravity=0.01，无空气阻力
            p.gravity = 0.01;
            p.needRigidbody = true;
            p.linearDrag = 1.0;
        }
    }

    private static double ranged(double from, double to) {
        return from + Minecraft.getInstance().level.random.nextDouble() * (to - from);
    }
}
