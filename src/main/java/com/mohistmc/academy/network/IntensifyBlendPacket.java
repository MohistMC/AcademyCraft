package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.IntensifyHudOverlay;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 1.12.2 BodyIntensify MSG_EFFECT_END(performed)：释放成功与否驱动
 * CurrentChargingHUD.startBlend(regen)。
 */
public record IntensifyBlendPacket(boolean performed) implements CustomPacketPayload {

    public static final Type<IntensifyBlendPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "intensify_blend"));

    public static final StreamCodec<ByteBuf, IntensifyBlendPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, IntensifyBlendPacket::performed,
                    IntensifyBlendPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(IntensifyBlendPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> IntensifyHudOverlay.startBlend(packet.performed()));
    }
}
