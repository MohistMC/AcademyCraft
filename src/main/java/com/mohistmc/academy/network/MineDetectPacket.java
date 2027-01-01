package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.MineDetectView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 1.12.2 MineDetect MSG_EFFECT：服务端仅向执行者下发 (range, advanced)，
 * 由客户端本地扫描渲染高亮（旧 HandlerEntity 行为）。
 */
public record MineDetectPacket(float range, boolean advanced) implements CustomPacketPayload {

    public static final Type<MineDetectPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "mine_detect"));

    public static final StreamCodec<ByteBuf, MineDetectPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, MineDetectPacket::range,
                    ByteBufCodecs.BOOL, MineDetectPacket::advanced,
                    MineDetectPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MineDetectPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> MineDetectView.start(packet.range(), packet.advanced()));
    }
}
