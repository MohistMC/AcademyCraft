package com.mohistmc.academy.world.item;

import com.mohistmc.academy.event.CoinThrowEvent;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.entity.CoinEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

/** 1.12.2 ItemCoin: throws the server-authoritative coin and posts CoinThrowEvent. */
public class Coin extends AcademyItem {

    public Coin() {
        super(new Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CoinEntity.clearStaleCoin(player);
        if (CoinEntity.hasPlayerCoinInAir(player)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide()) {
            CoinEntity coin = new CoinEntity(AcademyEntities.COIN_ENTITY.get(), level);
            coin.setThrower(player, hand);
            level.addFreshEntity(coin);
            NeoForge.EVENT_BUS.post(new CoinThrowEvent(player, coin));
            if (!player.isCreative()) stack.shrink(1);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
