package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.sound.ClientLoopSounds;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 1.12.2 ACSounds.playClient(FollowEntitySound/TileEntitySound) server -> client bridge. */
public record LoopSoundPacket(String soundPath, boolean start, Optional<UUID> entityId,
                              Optional<BlockPos> pos, float volume) implements CustomPacketPayload {

    public static final Type<LoopSoundPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "loop_sound"));

    private static final StreamCodec<ByteBuf, Optional<UUID>> OPTIONAL_UUID =
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).map(
                    opt -> opt.map(UUID::fromString),
                    opt -> opt.map(UUID::toString));

    public static final StreamCodec<ByteBuf, LoopSoundPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, LoopSoundPacket::soundPath,
            ByteBufCodecs.BOOL, LoopSoundPacket::start,
            OPTIONAL_UUID, LoopSoundPacket::entityId,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), LoopSoundPacket::pos,
            ByteBufCodecs.FLOAT, LoopSoundPacket::volume,
            LoopSoundPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static String key(String soundPath, Optional<UUID> entityId, Optional<BlockPos> pos) {
        return soundPath + ":" + entityId.map(UUID::toString)
                .orElseGet(() -> pos.map(BlockPos::toString).orElse("local"));
    }

    public static void handle(LoopSoundPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ClientLoopSounds.handle(packet));
    }

    public static void startOnEntity(Entity entity, String soundPath, float volume) {
        PacketDistributor.sendToAllPlayers(new LoopSoundPacket(soundPath, true,
                Optional.of(entity.getUUID()), Optional.empty(), volume));
    }

    public static void stopOnEntity(Entity entity, String soundPath) {
        PacketDistributor.sendToAllPlayers(new LoopSoundPacket(soundPath, false,
                Optional.of(entity.getUUID()), Optional.empty(), 1f));
    }
}
