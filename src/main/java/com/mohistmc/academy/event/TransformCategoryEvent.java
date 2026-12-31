package com.mohistmc.academy.event;

import com.mohistmc.academy.skill.AbilityCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 1.12.2 TransformCategoryEvent: fired when a player tries to switch ability category with a magnetic coil.
 * Cancelable; when canceled the reset is aborted and no items are consumed.
 */
public class TransformCategoryEvent extends PlayerEvent implements ICancellableEvent {

    public final AbilityCategory category;
    public final int level;

    public TransformCategoryEvent(Player player, AbilityCategory category, int level) {
        super(player);
        this.category = category;
        this.level = level;
    }
}
