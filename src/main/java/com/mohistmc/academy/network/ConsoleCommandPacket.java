package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AbilityCategory;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.block.entity.DevAdvancedBlockEntity;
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
                    // 检查条件：高级开发机 + 线圈 + 因子 + 至少 Level 2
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

                    AbilityCategory newAbility = factor.getCategory();
                    if (newAbility == data.getCurrentAbility()) {
                        player.sendSystemMessage(Component.translatable("chat.academy.dev.same_target"));
                        return;
                    }

                    dev.getItems().get(0).shrink(1);
                    dev.getItems().get(1).shrink(1);
                    dev.setChanged();

                    // 执行重置：保留等级-1，更换能力
                    int newLevel = Math.max(1, data.getPlayerLevel() - 1);

                    data.reset();
                    data.setCurrentAbility(newAbility);
                    data.setPlayerLevel(newLevel);
                    data.syncTo(player);

                    player.sendSystemMessage(Component.translatable("chat.academy.dev.reset_ok"));
                    player.sendSystemMessage(Component.translatable("gui.academy.cmd.current_ability")
                            .append(Component.translatable(newAbility.getTranslationKey())));
                    player.sendSystemMessage(Component.translatable("chat.academy.dev.current_level", newLevel));
                }
                default -> {
                    player.sendSystemMessage(Component.translatable("chat.academy.dev.unknown_command", packet.command()));
                    player.sendSystemMessage(Component.translatable("chat.academy.dev.commands"));
                }
            }
        });
    }
}
