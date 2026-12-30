package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.develop.DevelopActionLevel;
import com.mohistmc.academy.skill.develop.DevelopManager;
import com.mohistmc.academy.skill.develop.DevelopProgress;
import com.mohistmc.academy.world.block.DevMachineType;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Starts DevelopActionLevel (ability category induction / level upgrade). */
public record DevelopLevelPacket(int typeOrdinal, Optional<BlockPos> devPos) implements CustomPacketPayload {

    public static final Type<DevelopLevelPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "develop_level"));

    public static final StreamCodec<ByteBuf, DevelopLevelPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, DevelopLevelPacket::typeOrdinal,
                    ByteBufCodecs.optional(BlockPos.STREAM_CODEC), DevelopLevelPacket::devPos,
                    DevelopLevelPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DevelopLevelPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            DevMachineType devType = DevMachineType.fromOrdinal(packet.typeOrdinal());

            if (data.getDevelopProgress() != null
                    && data.getDevelopProgress().state == DevelopProgress.DevState.DEVELOPING) {
                player.sendSystemMessage(Component.translatable("chat.academy.dev.busy"));
                return;
            }
            if (data.getPlayerLevel() >= 5) {
                return;
            }
            if (DevelopManager.startDevelop(player, new DevelopActionLevel(), devType, packet.devPos().orElse(null))) {
                player.sendSystemMessage(Component.translatable("chat.academy.dev.started")
                        .append(Component.translatable("gui.academy.record.level")));
            } else {
                player.sendSystemMessage(Component.translatable("chat.academy.dev.process_failed"));
            }
        });
    }
}
