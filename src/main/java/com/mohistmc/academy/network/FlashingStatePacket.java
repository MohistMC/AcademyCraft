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
 * 旧 Flashing MSG_MADEALIVE/MSG_TERMINATED 客户端联动：
 * 服务端开关型上下文状态同步，客户端据此捕获/释放 WASD 方向键。
 */
public record FlashingStatePacket(boolean active) implements CustomPacketPayload {

    public static final Type<FlashingStatePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "flashing_state"));

    public static final StreamCodec<ByteBuf, FlashingStatePacket> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(FlashingStatePacket::new, FlashingStatePacket::active);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FlashingStatePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> TeleporterView.onFlashingState(packet.active()));
    }
}
