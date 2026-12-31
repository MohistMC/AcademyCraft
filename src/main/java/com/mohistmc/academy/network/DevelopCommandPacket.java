package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.develop.DevelopActionLevel;
import com.mohistmc.academy.skill.develop.DevelopActionReset;
import com.mohistmc.academy.skill.develop.DevelopManager;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.block.entity.DevMachineBlockEntity;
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

/** Client→server: 1.12.2 DeveloperUI console commands (learn / reset). */
public record DevelopCommandPacket(String command, int typeOrdinal, Optional<BlockPos> devPos)
        implements CustomPacketPayload {

    public static final Type<DevelopCommandPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "develop_command"));

    public static final StreamCodec<ByteBuf, DevelopCommandPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, DevelopCommandPacket::command,
                    ByteBufCodecs.INT, DevelopCommandPacket::typeOrdinal,
                    ByteBufCodecs.optional(BlockPos.STREAM_CODEC), DevelopCommandPacket::devPos,
                    DevelopCommandPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DevelopCommandPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            DevMachineType devType = DevMachineType.fromOrdinal(packet.typeOrdinal());
            BlockPos pos = packet.devPos().orElse(null);

            // Old isValidDeveloper: tile developer must be occupied by the requesting player.
            if (devType != DevMachineType.PORTABLE) {
                if (pos == null) return;
                if (!(player.level().getBlockEntity(pos) instanceof DevMachineBlockEntity dev)) return;
                if (dev.getMachineType() != devType || !dev.isUser(player)) return;
            }

            switch (packet.command()) {
                case "unuse" -> {
                    if (pos != null && player.level().getBlockEntity(pos) instanceof DevMachineBlockEntity dev) {
                        dev.unuse(player);
                    }
                }
                case "learn" -> {
                    if (data.hasAbility()) return;
                    if (!DevelopManager.startDevelop(player, new DevelopActionLevel(), devType, pos)) {
                        player.sendSystemMessage(Component.translatable("gui.academy.skill_tree.noenergy"));
                    }
                }
                case "reset" -> {
                    if (!DevelopManager.startDevelop(player, new DevelopActionReset(), devType, pos)) {
                        player.sendSystemMessage(Component.translatable(
                                "gui.academy.skill_tree.console.reset_fail_other"));
                    }
                }
                default -> player.sendSystemMessage(Component.translatable(
                        "gui.academy.skill_tree.console.invalid_command"));
            }
        });
    }
}
