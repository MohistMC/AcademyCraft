package com.mohistmc.academy.world.block;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Shared visual blockstate properties of the three wireless node tiers (1.12.2 BlockNode.CONNECTED/ENERGY). */
public interface NodeVisualBlock {
    IntegerProperty workingProperty();

    BooleanProperty connectedProperty();
}
