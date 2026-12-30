package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Advances active development actions each server tick. */
@EventBusSubscriber(modid = AcademyCraft.MODID)
public final class DevelopTickHandler {

    private DevelopTickHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DevelopManager.tick(player);
            player.getData(AcademyAttachments.PLAYER_ABILITY).tickInterference();
        }
    }
}
