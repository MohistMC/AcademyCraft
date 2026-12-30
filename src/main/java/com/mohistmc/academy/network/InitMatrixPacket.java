package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.energy.impl.WirelessSystem;
import com.mohistmc.academy.world.block.entity.MatrixBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.chat.Component;

/**
 * 客户端→服务端：初始化矩阵网络。
 */
public record InitMatrixPacket(BlockPos pos, String ssid, String password) implements CustomPacketPayload {

    public static final Type<InitMatrixPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "init_matrix"));

    public static final StreamCodec<ByteBuf, InitMatrixPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, InitMatrixPacket::pos,
                    ByteBufCodecs.STRING_UTF8, InitMatrixPacket::ssid,
                    ByteBufCodecs.STRING_UTF8, InitMatrixPacket::password,
                    InitMatrixPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InitMatrixPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerLevel level = player.serverLevel();
                BlockEntity be = level.getBlockEntity(packet.pos());
                if (be instanceof MatrixBlockEntity matrix) {
                    // 检查所有者权限
                    if (!matrix.isOwner(player)) {
                        player.sendSystemMessage(Component.translatable("chat.academy.matrix.owner_only"));
                        return;
                    }
                    if (matrix.isInitialized()) {
                        player.sendSystemMessage(Component.translatable("chat.academy.matrix.already_init"));
                        return;
                    }

                    matrix.setSSID(packet.ssid());
                    matrix.setPassword(packet.password());
                    matrix.applyCoreLevel(0); // 默认基础核心
                    matrix.setInitialized(true);

                    boolean created = WirelessSystem.createNetwork(level, matrix, packet.ssid(), packet.password());
                    level.sendBlockUpdated(packet.pos(), matrix.getBlockState(), matrix.getBlockState(), Block.UPDATE_ALL);
                    if (created) {
                        player.sendSystemMessage(Component.translatable("chat.academy.matrix.init_ok", packet.ssid()));
                    } else {
                        player.sendSystemMessage(Component.translatable("chat.academy.matrix.conflict"));
                    }
                }
            }
        });
    }
}
