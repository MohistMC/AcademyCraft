package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.energy.api.block.IWirelessNode;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.energy.impl.WiWorldData;
import com.mohistmc.academy.energy.impl.WirelessSystem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import com.mohistmc.academy.energy.api.block.IWirelessUser;
import net.minecraft.network.chat.Component;

/**
 * 客户端→服务端：断开机器与节点的连接。
 */
public record DisconnectFromNodePacket(BlockPos machinePos) implements CustomPacketPayload {

    public static final Type<DisconnectFromNodePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "disconnect_from_node"));

    public static final StreamCodec<ByteBuf, DisconnectFromNodePacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, DisconnectFromNodePacket::machinePos,
                    DisconnectFromNodePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DisconnectFromNodePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerLevel level = player.serverLevel();
                BlockEntity be = level.getBlockEntity(packet.machinePos());
                if (be == null) return;

                WiWorldData data = WiWorldData.getNonCreate(level);
                if (data == null) return;

                if (be instanceof IWirelessNode node) {
                    boolean ok = WirelessSystem.unlinkNode(level, node);
                    player.sendSystemMessage(Component.translatable(
                            ok ? "chat.academy.node.disconnected" : "chat.academy.node.not_connected"));
                    return;
                }

                if (be instanceof IWirelessGenerator || be instanceof IWirelessReceiver) {
                    var conn = data.getNodeConnection(
                            be instanceof IWirelessGenerator gen ? gen
                                    : (IWirelessUser) be
                    );
                    if (conn != null) {
                        conn.dispose();
                        player.sendSystemMessage(Component.translatable("chat.academy.node.disconnected"));
                    } else {
                        player.sendSystemMessage(Component.translatable("chat.academy.node.not_connected"));
                    }
                }
            }
        });
    }
}
