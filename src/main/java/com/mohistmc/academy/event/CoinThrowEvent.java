package com.mohistmc.academy.event;

import com.mohistmc.academy.world.entity.CoinEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** 1.12.2 CoinThrowEvent: fired on both sides when a player throws a coin. */
public class CoinThrowEvent extends PlayerEvent {

    public final CoinEntity coin;

    public CoinThrowEvent(Player player, CoinEntity coin) {
        super(player);
        this.coin = coin;
    }
}
