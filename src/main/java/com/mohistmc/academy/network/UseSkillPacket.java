package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillEffect;
import com.mohistmc.academy.skill.SkillPreset;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UseSkillPacket(int slotIndex) implements CustomPacketPayload {

    public static final Type<UseSkillPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "use_skill"));

    public static final StreamCodec<ByteBuf, UseSkillPacket> STREAM_CODEC =
            ByteBufCodecs.INT.map(UseSkillPacket::new, UseSkillPacket::slotIndex);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UseSkillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);

            if (!data.isAbilityActive()) {
                player.sendSystemMessage(Component.translatable("chat.academy.skill.inactive"));
                return;
            }

            if (packet.slotIndex() < 0 || packet.slotIndex() >= SkillPreset.SLOT_COUNT) return;

            Skill skill = data.getSlotSkill(data.getCurrentPresetIndex(), packet.slotIndex());
            if (skill == null) {
                player.sendSystemMessage(Component.translatable("chat.academy.skill.slot_empty"));
                return;
            }

            if (!data.hasLearnedSkill(skill.getId())) {
                player.sendSystemMessage(Component.translatable("chat.academy.skill.not_learned", skill.getId()));
                return;
            }

            if (data.isOnCooldown(skill.getId())) {
                return; // 冷却中，静默忽略
            }

            if (!data.canUseSkill(skill)) {
                player.sendSystemMessage(Component.translatable("chat.academy.skill.cp_low"));
                return;
            }

            SkillEffect effect = skill.getEffect();
            if (effect == null) {
                player.sendSystemMessage(Component.translatable("chat.academy.skill.no_effect"));
                return;
            }

            data.useSkill(skill);
            effect.execute(player, data);
            // 旧版各技能自行 setCooldown；未显式设置时回退到 effect 默认冷却
            if (!data.isDevMode() && !data.isOnCooldown(skill.getId())) {
                int cd = effect.getCooldownTicks(data.getProficiency(skill.getId()));
                if (cd > 0) data.setCooldown(skill.getId(), cd);
            }

            data.syncTo(player);
        });
    }
}
