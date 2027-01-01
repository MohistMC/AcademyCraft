package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.CoinQteState;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.electromaster.RailgunEffect;
import com.mohistmc.academy.world.entity.CoinEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 1.12.2 Railgun.MSG_COIN_PERFORM: 客户端 QTE 在硬币 progress > 0.7 时发送。
 * 服务端 coin.setDead() 后执行 performServer（CP/过载消耗在 performRailgun 内完成）。
 */
public record CoinQtePacket() implements CustomPacketPayload {

    public static final CoinQtePacket INSTANCE = new CoinQtePacket();

    public static final Type<CoinQtePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "coin_qte"));

    public static final StreamCodec<ByteBuf, CoinQtePacket> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CoinQtePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            if (!data.isAbilityActive() || !CoinQteState.hasRailgun(data)) return;
            if (data.isOnCooldown("railgun")) return;
            if (!data.hasLearnedSkill("railgun")) return;

            CoinEntity coin = CoinEntity.getPlayerCoin(player);
            if (coin == null || coin.getProgress() <= 0.7) return;

            // Old consumeCoinAtServer: coin.setDead(); performServer(player);
            coin.discard();
            new RailgunEffect().performRailgun(player, data);
            data.syncTo(player);
        });
    }
}
