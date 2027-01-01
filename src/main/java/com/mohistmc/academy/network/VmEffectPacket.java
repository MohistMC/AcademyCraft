package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.VecManipView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 矢量操控服务端→客户端视觉/音效通知（1.12.2 vecmanip 各 MSG_* CLIENT 等价物）。
 */
public record VmEffectPacket(int kind, double x, double y, double z,
                             double yaw, double pitch, double size, int extra)
        implements CustomPacketPayload {

    public static final int KIND_WAVE = 0;
    public static final int KIND_BLOOD_SPLASH = 1;
    public static final int KIND_BLOOD_SPRAY = 2;
    public static final int KIND_BLOCK_CRACK = 3;
    public static final int KIND_PLASMA_SYNC = 4;
    public static final int KIND_PLASMA_GO = 5;
    public static final int KIND_PLASMA_END = 6;
    public static final int KIND_SOUND = 7;
    public static final int KIND_STORM_WING = 8;
    public static final int KIND_PLASMA_START = 9;
    public static final int KIND_WAVE_UI = 10;

    public static final int SND_VEC_ACCEL = 0;
    public static final int SND_DIRECTED_SHOCK = 1;
    public static final int SND_BLOOD_RETRO = 2;
    public static final int SND_GROUNDSHOCK = 3;
    public static final int SND_DIRECTED_BLAST = 4;
    public static final int SND_PLASMA_CANNON_T = 5;
    public static final int SND_VEC_DEVIATION = 6;
    public static final int SND_VEC_REFLECTION = 7;

    public static final Type<VmEffectPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "vm_effect"));

    public static final StreamCodec<ByteBuf, VmEffectPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public VmEffectPacket decode(ByteBuf buf) {
            return new VmEffectPacket(
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.INT.decode(buf));
        }

        @Override
        public void encode(ByteBuf buf, VmEffectPacket packet) {
            ByteBufCodecs.INT.encode(buf, packet.kind);
            ByteBufCodecs.DOUBLE.encode(buf, packet.x);
            ByteBufCodecs.DOUBLE.encode(buf, packet.y);
            ByteBufCodecs.DOUBLE.encode(buf, packet.z);
            ByteBufCodecs.DOUBLE.encode(buf, packet.yaw);
            ByteBufCodecs.DOUBLE.encode(buf, packet.pitch);
            ByteBufCodecs.DOUBLE.encode(buf, packet.size);
            ByteBufCodecs.INT.encode(buf, packet.extra);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VmEffectPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> VecManipView.onServerEffect(packet));
    }
}
