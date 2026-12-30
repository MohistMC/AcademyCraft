package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.block.AbilityInterferer;
import com.mohistmc.academy.world.block.entity.AbilityInterfererBlockEntity;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client→server: Ability Interferer configuration (old MSG_UPDATE_* channels). */
public record InterfererConfigPacket(BlockPos pos, boolean enabled, int range, String whitelistCsv)
        implements CustomPacketPayload {

    public static final Type<InterfererConfigPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "interferer_config"));

    public static final StreamCodec<ByteBuf, InterfererConfigPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, InterfererConfigPacket::pos,
                    ByteBufCodecs.BOOL, InterfererConfigPacket::enabled,
                    ByteBufCodecs.INT, InterfererConfigPacket::range,
                    ByteBufCodecs.STRING_UTF8, InterfererConfigPacket::whitelistCsv,
                    InterfererConfigPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InterfererConfigPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player.distanceToSqr(packet.pos().getX() + 0.5, packet.pos().getY() + 0.5,
                    packet.pos().getZ() + 0.5) > 64) return;
            if (!(player.level().getBlockEntity(packet.pos()) instanceof AbilityInterfererBlockEntity be)) return;
            if (be.getPlacer() != null && !be.canControl(player)) return;

            Set<String> whitelist = packet.whitelistCsv().isEmpty()
                    ? Set.of()
                    : Arrays.stream(packet.whitelistCsv().split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).limit(32)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            be.applyConfig(packet.enabled(), packet.range(), whitelist);
            player.level().setBlockAndUpdate(packet.pos(),
                    player.level().getBlockState(packet.pos()).setValue(AbilityInterferer.STATUS, packet.enabled() ? 1 : 0));
        });
    }
}
