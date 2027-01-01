package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.MdEffectView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 1.12.2 熔毁者客户端 MdParticleFactory 的触发包。
 * kind=BATCH: data 每 6 float 为一个粒子 (x, y, z, vx, vy, vz)。
 * kind=SURROUND: data = {count, rMin, rMax, hMin, hMax, velXZ, velYMin, velYMax, heightFix}，
 *                由客户端按本地观察者位置与视角生成，对应旧 ACRenderingHelper.getHeightFix。
 * style 位标志：1=md_particle_luck 纹理，2=挖掘粒子重力 0.01（旧 Rigidbody MotionHandler）。
 */
public record MdParticlePacket(int kind, int style, int sourceId, float[] data)
        implements CustomPacketPayload {

    public static final int BATCH = 0;
    public static final int SURROUND = 1;

    public static final Type<MdParticlePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "md_particle"));

    public static final StreamCodec<ByteBuf, MdParticlePacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public MdParticlePacket decode(ByteBuf buf) {
            int kind = ByteBufCodecs.INT.decode(buf);
            int style = ByteBufCodecs.INT.decode(buf);
            int sourceId = ByteBufCodecs.INT.decode(buf);
            int len = ByteBufCodecs.INT.decode(buf);
            if (len < 0 || len > 256) {
                return new MdParticlePacket(kind, style, sourceId, new float[0]);
            }
            float[] data = new float[len];
            for (int i = 0; i < len; i++) {
                data[i] = ByteBufCodecs.FLOAT.decode(buf);
            }
            return new MdParticlePacket(kind, style, sourceId, data);
        }

        @Override
        public void encode(ByteBuf buf, MdParticlePacket packet) {
            ByteBufCodecs.INT.encode(buf, packet.kind);
            ByteBufCodecs.INT.encode(buf, packet.style);
            ByteBufCodecs.INT.encode(buf, packet.sourceId);
            ByteBufCodecs.INT.encode(buf, packet.data.length);
            for (float f : packet.data) {
                ByteBufCodecs.FLOAT.encode(buf, f);
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MdParticlePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> MdEffectView.onParticlePacket(packet));
    }
}
