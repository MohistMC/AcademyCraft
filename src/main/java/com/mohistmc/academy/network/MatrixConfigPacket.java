package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.energy.impl.WiWorldData;
import com.mohistmc.academy.energy.impl.WirelessNet;
import com.mohistmc.academy.world.block.entity.MatrixBlockEntity;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端→服务端：矩阵所有者修改无线网络的 SSID 或密码
 * (1.12.2 MatrixNetProxy.MSG_CHANGE_SSID / MSG_CHANGE_PASSWORD).
 */
public record MatrixConfigPacket(BlockPos pos, Optional<String> ssid, Optional<String> password)
        implements CustomPacketPayload {

    public static final Type<MatrixConfigPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "matrix_config"));

    public static final StreamCodec<ByteBuf, MatrixConfigPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, MatrixConfigPacket::pos,
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), MatrixConfigPacket::ssid,
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), MatrixConfigPacket::password,
                    MatrixConfigPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MatrixConfigPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ServerLevel level = player.serverLevel();
            if (!(level.getBlockEntity(packet.pos()) instanceof MatrixBlockEntity matrix)) return;

            if (!matrix.isOwner(player)) {
                player.sendSystemMessage(Component.translatable("chat.academy.matrix.owner_only"));
                return;
            }
            if (!matrix.isInitialized()) {
                player.sendSystemMessage(Component.translatable("chat.academy.matrix.not_initialized"));
                return;
            }

            WiWorldData data = WiWorldData.getNonCreate(level);
            WirelessNet net = data != null ? data.getNetwork(matrix) : null;
            boolean changed = false;

            if (packet.ssid().isPresent() && !packet.ssid().get().isEmpty()) {
                String newSSID = packet.ssid().get();
                matrix.setSSID(newSSID);
                if (net != null) net.setSSID(newSSID);
                changed = true;
                player.sendSystemMessage(Component.translatable("chat.academy.matrix.ssid_changed", newSSID));
            }
            if (packet.password().isPresent()) {
                String newPass = packet.password().get();
                matrix.setPassword(newPass);
                if (net != null) net.resetPassword(newPass);
                changed = true;
                player.sendSystemMessage(Component.translatable("chat.academy.matrix.pass_changed"));
            }
            if (changed) {
                level.sendBlockUpdated(packet.pos(), matrix.getBlockState(), matrix.getBlockState(), Block.UPDATE_ALL);
            }
        });
    }
}
