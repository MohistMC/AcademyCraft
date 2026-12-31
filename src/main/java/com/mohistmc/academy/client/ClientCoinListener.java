package com.mohistmc.academy.client;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.sound.ClientSoundUtils;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.entity.CoinEntity;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Plays the 1.12.2 entity.flipcoin sound locally when a synced coin appears. */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class ClientCoinListener {

    private static UUID soundedCoin = null;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        CoinEntity coin = CoinEntity.getPlayerCoin(player);
        if (coin != null && !coin.getUUID().equals(soundedCoin)) {
            soundedCoin = coin.getUUID();
            ClientSoundUtils.playClient(AcademySounds.ENTITY_FLIPCOIN,
                    SoundSource.MASTER, 0.5f, 1.0f);
        } else if (coin == null) {
            soundedCoin = null;
        }
    }
}
