package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.FlashingEffect;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 旧 Flashing MSG_PERFORM：客户端松开方向键后请求定向闪烁传送（keyid 1=A 2=D 3=W 4=S）。
 */
public record FlashingPerformPacket(int keyId) implements CustomPacketPayload {

    public static final Type<FlashingPerformPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "flashing_perform"));

    public static final StreamCodec<ByteBuf, FlashingPerformPacket> STREAM_CODEC =
            ByteBufCodecs.INT.map(FlashingPerformPacket::new, FlashingPerformPacket::keyId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FlashingPerformPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            FlashingEffect.perform(player, data, packet.keyId());
        });
    }
}
