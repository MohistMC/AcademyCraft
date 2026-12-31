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

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/** 1.12.2 Railgun.MSG_COIN_PERFORM: fire the railgun when the coin reaches progress > 0.7. */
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

            CoinEntity coin = CoinEntity.getPlayerCoin(player);
            if (coin == null || coin.getProgress() <= 0.7) return;

            float exp = data.getProficiency("railgun");
            float cp = lerpf(200, 450, exp);
            float overload = lerpf(180, 120, exp);
            if (!data.isDevMode() && data.getCurrentCp() < cp) return;

            // Consume the coin instead of returning it to the hand (old coin.setDead()).
            coin.discard();
            if (!data.isDevMode()) {
                data.addOverload(overload);
                data.setCurrentCp(data.getCurrentCp() - cp);
                data.setCooldown("railgun", (int) lerpf(300, 160, exp));
            }
            new RailgunEffect().performRailgun(player, data, exp);
            data.syncTo(player);
        });
    }
}
