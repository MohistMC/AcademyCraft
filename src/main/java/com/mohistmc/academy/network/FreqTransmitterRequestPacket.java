package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.energy.api.block.IWirelessMatrix;
import com.mohistmc.academy.energy.api.block.IWirelessNode;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.energy.api.block.IWirelessUser;
import com.mohistmc.academy.energy.impl.WiWorldData;
import com.mohistmc.academy.energy.impl.WirelessNet;
import com.mohistmc.academy.energy.impl.WirelessSystem;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client→server: 1.12.2 FreqTransmitterUI.Syncs requests. */
public record FreqTransmitterRequestPacket(int requestId, String action, BlockPos pos,
                                           BlockPos target, String password) implements CustomPacketPayload {

    public static final Type<FreqTransmitterRequestPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "freq_transmitter_request"));

    public static final StreamCodec<ByteBuf, FreqTransmitterRequestPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, FreqTransmitterRequestPacket::requestId,
                    ByteBufCodecs.STRING_UTF8, FreqTransmitterRequestPacket::action,
                    BlockPos.STREAM_CODEC, FreqTransmitterRequestPacket::pos,
                    BlockPos.STREAM_CODEC, FreqTransmitterRequestPacket::target,
                    ByteBufCodecs.STRING_UTF8, FreqTransmitterRequestPacket::password,
                    FreqTransmitterRequestPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static boolean inRange(ServerPlayer player, BlockEntity be) {
        // 1.12.2 Syncs.inRange: player.getDistanceSq(tile.getPos()) < 64.
        return player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) < 64.0;
    }

    public static void handle(FreqTransmitterRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ServerLevel level = player.serverLevel();
            boolean ok = false;
            String data = "";
            BlockEntity be = level.getBlockEntity(packet.pos());
            WiWorldData worldData = WiWorldData.getNonCreate(level);

            switch (packet.action()) {
                case "query_ssid" -> {
                    if (be instanceof IWirelessMatrix matrix && inRange(player, be) && worldData != null) {
                        WirelessNet net = worldData.getNetwork(matrix);
                        if (net != null) {
                            ok = true;
                            data = net.getSSID() == null ? "" : net.getSSID();
                        }
                    }
                }
                case "auth_matrix" -> {
                    if (be instanceof IWirelessMatrix matrix && inRange(player, be) && worldData != null) {
                        WirelessNet net = worldData.getNetwork(matrix);
                        ok = net != null && Objects.equals(net.getPassword(), packet.password());
                    }
                }
                case "auth_node" -> {
                    if (be instanceof IWirelessNode node && inRange(player, be)) {
                        ok = Objects.equals(node.getPassword(), packet.password());
                    }
                }
                case "link_node" -> {
                    BlockEntity matrixBe = level.getBlockEntity(packet.target());
                    if (be instanceof IWirelessNode node && matrixBe instanceof IWirelessMatrix matrix
                            && inRange(player, be) && inRange(player, matrixBe)) {
                        ok = WirelessSystem.linkNode(level, matrix, node, packet.password());
                    }
                }
                case "link_user" -> {
                    BlockEntity nodeBe = level.getBlockEntity(packet.target());
                    if (be instanceof IWirelessUser user && nodeBe instanceof IWirelessNode node
                            && inRange(player, be) && inRange(player, nodeBe)
                            && Objects.equals(node.getPassword(), packet.password())) {
                        if (user instanceof IWirelessGenerator gen) {
                            ok = WirelessSystem.linkGenerator(level, node, gen, true, packet.password());
                        } else if (user instanceof IWirelessReceiver rec) {
                            ok = WirelessSystem.linkReceiver(level, node, rec, true, packet.password());
                        }
                    }
                }
                default -> { }
            }
            PacketDistributor.sendToPlayer(player,
                    new FreqTransmitterResponsePacket(packet.requestId(), ok, data));
        });
    }
}
