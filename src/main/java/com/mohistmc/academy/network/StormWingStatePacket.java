package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.vecmanip.StormWingEffect;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 旧 StormWing.MSG_UPDSTATE：客户端 WASD 方向变化→服务端持续加速方向同步。
 */
public record StormWingStatePacket(boolean applying, double dirX, double dirY, double dirZ)
        implements CustomPacketPayload {

    public static final Type<StormWingStatePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "storm_wing_state"));

    public static final StreamCodec<ByteBuf, StormWingStatePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, StormWingStatePacket::applying,
            ByteBufCodecs.DOUBLE, StormWingStatePacket::dirX,
            ByteBufCodecs.DOUBLE, StormWingStatePacket::dirY,
            ByteBufCodecs.DOUBLE, StormWingStatePacket::dirZ,
            StormWingStatePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StormWingStatePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            StormWingEffect.setDirection(player.getUUID(), packet.applying(),
                    packet.dirX(), packet.dirY(), packet.dirZ(), data);
        });
    }
}
