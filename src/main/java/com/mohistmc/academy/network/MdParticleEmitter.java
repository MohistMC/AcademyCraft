package com.mohistmc.academy.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * 1.12.2 熔毁者客户端粒子的服务端触发入口。
 * 粒子实体始终只在客户端按负 ID 本地生成，不参与存档或同步。
 */
public final class MdParticleEmitter {

    public static final int STYLE_DEFAULT = 0;
    public static final int STYLE_LUCK = 1;
    public static final int STYLE_GRAVITY = 2;

    private MdParticleEmitter() {}

    /** 向附近观察者发送一组世界坐标粒子。每个元素为 {x,y,z,vx,vy,vz}。 */
    public static void emit(ServerLevel level, double cx, double cy, double cz,
                            List<double[]> particles, int style) {
        if (particles == null || particles.isEmpty()) return;
        float[] data = new float[particles.size() * 6];
        int idx = 0;
        for (double[] p : particles) {
            if (p.length < 6) continue;
            data[idx++] = (float) p[0];
            data[idx++] = (float) p[1];
            data[idx++] = (float) p[2];
            data[idx++] = (float) p[3];
            data[idx++] = (float) p[4];
            data[idx++] = (float) p[5];
        }
        if (idx == 0) return;
        if (idx < data.length) {
            float[] trimmed = new float[idx];
            System.arraycopy(data, 0, trimmed, 0, idx);
            data = trimmed;
        }
        PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 64,
                new MdParticlePacket(MdParticlePacket.BATCH, style, 0, data));
    }

    /** 对应 1.12.2 Meltdowner / ElectronMissile 围绕施法者的客户端粒子生成。 */
    public static void surround(ServerPlayer player, int count,
                                double rMin, double rMax, double hMin, double hMax,
                                double velXZ, double velYMin, double velYMax,
                                boolean heightFix) {
        float[] data = {
                count, (float) rMin, (float) rMax, (float) hMin, (float) hMax,
                (float) velXZ, (float) velYMin, (float) velYMax, heightFix ? 1f : 0f
        };
        PacketDistributor.sendToPlayersNear(player.serverLevel(), null,
                player.getX(), player.getY(), player.getZ(), 64,
                new MdParticlePacket(MdParticlePacket.SURROUND, STYLE_DEFAULT, player.getId(), data));
    }
}
