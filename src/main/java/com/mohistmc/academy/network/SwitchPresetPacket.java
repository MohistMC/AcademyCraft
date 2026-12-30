package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: switch active skill preset, authoritative on server. */
public record SwitchPresetPacket(int presetIndex) implements CustomPacketPayload {

    public static final Type<SwitchPresetPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "switch_preset"));

    public static final StreamCodec<ByteBuf, SwitchPresetPacket> STREAM_CODEC =
            ByteBufCodecs.INT.map(SwitchPresetPacket::new, SwitchPresetPacket::presetIndex);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SwitchPresetPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (packet.presetIndex() < 0 || packet.presetIndex() >= PlayerAbilityData.PRESET_COUNT) return;
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            data.setCurrentPreset(packet.presetIndex());
            data.syncTo(player);
        });
    }
}
