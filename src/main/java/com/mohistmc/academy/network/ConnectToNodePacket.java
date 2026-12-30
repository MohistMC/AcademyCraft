package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.energy.api.block.IWirelessMatrix;
import com.mohistmc.academy.energy.api.block.IWirelessNode;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.energy.impl.WirelessSystem;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.chat.Component;

/**
 * 客户端→服务端：连接机器到指定节点。
 */
public record ConnectToNodePacket(BlockPos machinePos, BlockPos nodePos, Optional<String> password) implements CustomPacketPayload {

    public static final Type<ConnectToNodePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "connect_to_node"));

    public static final StreamCodec<ByteBuf, ConnectToNodePacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ConnectToNodePacket::machinePos,
                    BlockPos.STREAM_CODEC, ConnectToNodePacket::nodePos,
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), ConnectToNodePacket::password,
                    ConnectToNodePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConnectToNodePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerLevel level = player.serverLevel();

                // 获取目标
                BlockEntity nodeBe = level.getBlockEntity(packet.nodePos());
                // 获取发起机器
                BlockEntity machineBe = level.getBlockEntity(packet.machinePos());
                if (machineBe == null) {
                    player.sendSystemMessage(Component.translatable("chat.academy.node.machine_not_found"));
                    return;
                }

                // 1.12.2 WirelessNetDelegate.hNodeConnect: node joins a matrix network.
                if (machineBe instanceof IWirelessNode iNode && nodeBe instanceof IWirelessMatrix matrix) {
                    boolean ok = WirelessSystem.linkNode(level, matrix, iNode, packet.password().orElse(""));
                    player.sendSystemMessage(Component.translatable(
                            ok ? "chat.academy.node.machine_connected" : "chat.academy.node.connect_fail"));
                    return;
                }

                if (!(nodeBe instanceof IWirelessNode iNode)) {
                    player.sendSystemMessage(Component.translatable("chat.academy.node.not_found"));
                    return;
                }

                String pass = packet.password().orElse("");
                boolean needAuth = pass.isEmpty() && !iNode.getPassword().isEmpty();

                if (machineBe instanceof IWirelessGenerator gen) {
                    boolean ok = WirelessSystem.linkGenerator(level, iNode, gen, needAuth, pass);
                    if (ok) {
                        player.sendSystemMessage(Component.translatable("chat.academy.node.gen_connected"));
                    } else {
                        player.sendSystemMessage(Component.translatable("chat.academy.node.connect_fail"));
                    }
                } else if (machineBe instanceof IWirelessReceiver rec) {
                    boolean ok = WirelessSystem.linkReceiver(level, iNode, rec, needAuth, pass);
                    if (ok) {
                        player.sendSystemMessage(Component.translatable("chat.academy.node.machine_connected"));
                    } else {
                        player.sendSystemMessage(Component.translatable("chat.academy.node.connect_fail"));
                    }
                } else {
                    player.sendSystemMessage(Component.translatable("chat.academy.node.unsupported"));
                }
            }
        });
    }
}
