package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.ActiveSkillManager;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.TickingSkillEffect;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillChargingManager;
import com.mohistmc.academy.skill.SkillEffect;
import com.mohistmc.academy.skill.SkillPreset;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SkillKeyDownPacket(int slotIndex) implements CustomPacketPayload {

    public static final Type<SkillKeyDownPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "skill_key_down"));

    public static final StreamCodec<ByteBuf, SkillKeyDownPacket> STREAM_CODEC =
            ByteBufCodecs.INT.map(SkillKeyDownPacket::new, SkillKeyDownPacket::slotIndex);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SkillKeyDownPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);

            if (!data.isAbilityActive()) return;

            if (packet.slotIndex() < 0 || packet.slotIndex() >= SkillPreset.SLOT_COUNT) return;

            Skill skill = data.getSlotSkill(data.getCurrentPresetIndex(), packet.slotIndex());
            if (skill == null) return;

            if (!data.hasLearnedSkill(skill.getId())) return;

            if (!data.canUseSkill(skill)) return;

            SkillEffect effect = skill.getEffect();

            // 1.12.2 开关型持续上下文（如 Flashing）：按下切换开/关，关闭走 terminate + 冷却
            if (effect instanceof TickingSkillEffect tickingEffect) {
                ActiveSkillManager.ActiveState active = ActiveSkillManager.getState(player.getUUID());
                if (active != null && active.skillId.equals(skill.getId())) {
                    ActiveSkillManager.stop(player.getUUID());
                    tickingEffect.onSkillTerminate(player, data);
                    PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                    if (!data.isDevMode() && !data.isOnCooldown(skill.getId())) {
                        int cd = effect.getCooldownTicks(data.getProficiency(skill.getId()));
                        if (cd > 0) data.setCooldown(skill.getId(), cd);
                    }
                } else {
                    if (active != null || SkillChargingManager.isCharging(player.getUUID())) return;
                    if (!data.canUseSkill(skill)) return;
                    ActiveSkillManager.start(player.getUUID(), packet.slotIndex(), skill.getId());
                    boolean ok = tickingEffect.onSkillStart(player, data);
                    if (!ok) {
                        ActiveSkillManager.stop(player.getUUID());
                        tickingEffect.onSkillTerminate(player, data);
                        if (!data.isDevMode() && !data.isOnCooldown(skill.getId())) {
                            int cd = effect.getCooldownTicks(data.getProficiency(skill.getId()));
                            if (cd > 0) data.setCooldown(skill.getId(), cd);
                        }
                    } else {
                        PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                    }
                }
                data.syncTo(player);
                return;
            }

            if (!(effect instanceof ChargingSkillEffect chargingEffect)) return;

            if (SkillChargingManager.isCharging(player.getUUID())) return;

            SkillChargingManager.startCharging(player.getUUID(), packet.slotIndex());
            chargingEffect.onChargingStart(player, data);
            data.syncTo(player);
        });
    }
}
