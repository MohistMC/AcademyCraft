package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.develop.DevelopActionReset;
import com.mohistmc.academy.skill.develop.DevelopManager;
import com.mohistmc.academy.skill.develop.DevelopProgress;
import com.mohistmc.academy.world.block.entity.DevAdvancedBlockEntity;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.item.BaseFactor;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端→服务端：高级开发机控制台命令。
 */
public record ConsoleCommandPacket(BlockPos pos, String command) implements CustomPacketPayload {

    public static final Type<ConsoleCommandPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "console_command"));

    public static final StreamCodec<ByteBuf, ConsoleCommandPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ConsoleCommandPacket::pos,
                    ByteBufCodecs.STRING_UTF8, ConsoleCommandPacket::command,
                    ConsoleCommandPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConsoleCommandPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            Level level = player.level();
            BlockEntity be = level.getBlockEntity(packet.pos());

            if (!(be instanceof DevAdvancedBlockEntity dev)) {
                player.sendSystemMessage(Component.translatable("chat.academy.dev.no_machine"));
                return;
            }

            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);

            switch (packet.command()) {
                case "learn" -> {
                    // 技能学习走技能树 GUI 流程（OpenDevGuiPacket）
                    player.sendSystemMessage(Component.translatable("chat.academy.dev.select_skill"));
                }
                case "reset" -> {
                    if (data.getDevelopProgress() != null
                            && data.getDevelopProgress().state == DevelopProgress.DevState.DEVELOPING) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.busy"));
                        return;
                    }
                    if (!dev.isReadyForReset()) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.reset_need_items"));
                        return;
                    }
                    if (data.getPlayerLevel() < 3) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.reset_need_level"));
                        return;
                    }
                    if (!data.hasAbility()) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.reset_none"));
                        return;
                    }

                    ItemStack factorStack = dev.getItems().get(1);
                    if (!(factorStack.getItem() instanceof BaseFactor factor)) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.insert_factor"));
                        return;
                    }
                    if (factor.getCategory() == data.getCurrentAbility()) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.same_target"));
                        return;
                    }

                    if (DevelopManager.startDevelop(player, new DevelopActionReset(),
                            DevMachineType.ADVANCED, packet.pos())) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.started")
                                .append(Component.translatable(factor.getCategory().getTranslationKey())));
                    } else {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.process_failed"));
                    }
                }
                default -> {
                    player.sendSystemMessage(Component.translatable("chat.academy.dev.unknown_command", packet.command()));
                    player.sendSystemMessage(Component.translatable("chat.academy.dev.commands"));
                }
            }
        });
    }
}
