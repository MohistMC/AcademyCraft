package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.TeleporterView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 传送者技能服务端→客户端视觉/音效通知（1.12.2 各 MSG_* CLIENT 监听的等价物）：
 * TYPE_CRIT_PARTICLES  旧 TPCritHitEvent -> CriticalHitEffect
 * TYPE_TRAIL_THREATEN  旧 TTContextC.c_end 粒子拖尾（威胁传送）
 * TYPE_TRAIL_SHIFT     旧 STContextC.c_end 粒子拖尾（置换传送）
 * TYPE_BLOOD_SPLASH    旧 FRContextC.c_endEffect 血花 + tp.guts 音效
 * TYPE_FLASH_SOUND     旧 Flashing clientPerform 音效（tp.tp_flashing）
 * TYPE_GRAVITY_CANCEL  旧 GravityCancellor（仅执行者本人收到）
 * TYPE_TP_SOUND        旧 c_sound / l_onKeyUp 音效（tp.tp 0.5）
 */
public record TpEffectPacket(int kind, double x, double y, double z,
                             double destX, double destY, double destZ,
                             double width, double height)
        implements CustomPacketPayload {

    public static final int TYPE_CRIT_PARTICLES = 0;
    public static final int TYPE_TRAIL_THREATEN = 1;
    public static final int TYPE_TRAIL_SHIFT = 2;
    public static final int TYPE_BLOOD_SPLASH = 3;
    public static final int TYPE_FLASH_SOUND = 4;
    public static final int TYPE_GRAVITY_CANCEL = 5;
    public static final int TYPE_TP_SOUND = 6;

    public static final Type<TpEffectPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "tp_effect"));

    public static final StreamCodec<ByteBuf, TpEffectPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public TpEffectPacket decode(ByteBuf buf) {
            return new TpEffectPacket(
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf));
        }

        @Override
        public void encode(ByteBuf buf, TpEffectPacket packet) {
            ByteBufCodecs.INT.encode(buf, packet.kind);
            ByteBufCodecs.DOUBLE.encode(buf, packet.x);
            ByteBufCodecs.DOUBLE.encode(buf, packet.y);
            ByteBufCodecs.DOUBLE.encode(buf, packet.z);
            ByteBufCodecs.DOUBLE.encode(buf, packet.destX);
            ByteBufCodecs.DOUBLE.encode(buf, packet.destY);
            ByteBufCodecs.DOUBLE.encode(buf, packet.destZ);
            ByteBufCodecs.DOUBLE.encode(buf, packet.width);
            ByteBufCodecs.DOUBLE.encode(buf, packet.height);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TpEffectPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> TeleporterView.onServerEffect(packet));
    }
}
