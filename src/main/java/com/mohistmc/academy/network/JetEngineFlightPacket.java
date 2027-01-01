package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.JetEngineClientHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 1.12.2 JetEngine c_tUpdateEffect/c_tEndEffect: local walk speed 0.07f -> 0.1f. */
public record JetEngineFlightPacket(boolean active) implements CustomPacketPayload {

    public static final Type<JetEngineFlightPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "jet_engine_flight"));

    public static final StreamCodec<ByteBuf, JetEngineFlightPacket> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(JetEngineFlightPacket::new, JetEngineFlightPacket::active);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JetEngineFlightPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> JetEngineClientHandler.setFlying(packet.active()));
    }
}
