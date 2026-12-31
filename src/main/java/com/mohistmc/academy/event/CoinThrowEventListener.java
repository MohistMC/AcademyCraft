package com.mohistmc.academy.event;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.EffectHelper;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.CoinQteState;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** 1.12.2 Railgun.onThrowCoin: arm the client QTE and spawn the hand charge effect. */
@EventBusSubscriber(modid = AcademyCraft.MODID)
public final class CoinThrowEventListener {

    @SubscribeEvent
    public static void onCoinThrow(CoinThrowEvent event) {
        Player player = event.getEntity();
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (!data.isAbilityActive() || !CoinQteState.hasRailgun(data)) return;

        // Client QTE is armed from the synced CoinEntity in CoinQteState.tick().
        EffectHelper.arcSpark(player.level(), player.getX(), player.getY() + 1.2, player.getZ(),
                6, 0.3);
    }
}
