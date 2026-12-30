package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AbilityCategory;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import com.mohistmc.academy.skill.develop.DevelopActionSkill;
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
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LearnSkillPacket(String skillId, int typeOrdinal, Optional<BlockPos> devPos) implements CustomPacketPayload {

    public static final Type<LearnSkillPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "learn_skill"));

    public static final StreamCodec<ByteBuf, LearnSkillPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, LearnSkillPacket::skillId,
                    ByteBufCodecs.INT, LearnSkillPacket::typeOrdinal,
                    ByteBufCodecs.optional(BlockPos.STREAM_CODEC), LearnSkillPacket::devPos,
                    LearnSkillPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LearnSkillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            DevMachineType devType = DevMachineType.fromOrdinal(packet.typeOrdinal());

            if (data.getDevelopProgress() != null
                    && data.getDevelopProgress().state == DevelopProgress.DevState.DEVELOPING) {
                player.sendSystemMessage(Component.translatable("chat.academy.dev.busy"));
                return;
            }

            AbilityCategory cat = data.getCurrentAbility();
            if (cat == null) {
                player.sendSystemMessage(Component.translatable("chat.academy.learn.no_category"));
                return;
            }

            Skill skill = SkillRegistry.getSkill(cat, packet.skillId());
            if (skill == null) {
                player.sendSystemMessage(Component.translatable("chat.academy.learn.unknown_skill", packet.skillId()));
                return;
            }

            if (data.hasLearnedSkill(skill.getId())) {
                player.sendSystemMessage(Component.translatable("chat.academy.learn.already_learned")
                        .append(Component.translatable(skill.getTranslationKey())));
                return;
            }

            if (!data.canLearnSkill(skill)) {
                player.sendSystemMessage(Component.translatable("chat.academy.learn.prereq")
                        .append(Component.translatable(skill.getTranslationKey())));
                return;
            }

            if (skill.getLevel() > devType.maxLevel) {
                player.sendSystemMessage(Component.translatable("chat.academy.learn.low_sync_full", skill.getLevel()));
                return;
            }

            int actualCost = devType.getLearnCost(skill.getLevel());
            BlockPos devPos = packet.devPos().orElse(null);
            if (DevelopManager.getAvailableEnergy(player, devType, devPos) < actualCost) {
                player.sendSystemMessage(Component.translatable("chat.academy.learn.low_energy_full", actualCost));
                return;
            }

            if (DevelopManager.startDevelop(player, new DevelopActionSkill(packet.skillId()), devType, devPos)) {
                player.sendSystemMessage(Component.translatable("chat.academy.dev.started")
                        .append(Component.translatable(skill.getTranslationKey())));
            } else {
                player.sendSystemMessage(Component.translatable("chat.academy.dev.process_failed"));
            }
        });
    }

    public static void syncToClient(ServerPlayer player) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        PacketDistributor.sendToPlayer(player, new SyncAbilityDataPacket(data.toSyncTag()));
    }
}
