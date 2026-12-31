package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.ClientPacketHandlers;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server→client: result of a 1.12.2 FreqTransmitterUI.Syncs request. */
public record FreqTransmitterResponsePacket(int requestId, boolean success, String data)
        implements CustomPacketPayload {

    public static final Type<FreqTransmitterResponsePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "freq_transmitter_response"));

    public static final StreamCodec<ByteBuf, FreqTransmitterResponsePacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, FreqTransmitterResponsePacket::requestId,
                    ByteBufCodecs.BOOL, FreqTransmitterResponsePacket::success,
                    ByteBufCodecs.STRING_UTF8, FreqTransmitterResponsePacket::data,
                    FreqTransmitterResponsePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FreqTransmitterResponsePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().isClientSide()) {
                ClientPacketHandlers.onFreqTransmitterResponse(packet.requestId(), packet.success(), packet.data());
            }
        });
    }
}
