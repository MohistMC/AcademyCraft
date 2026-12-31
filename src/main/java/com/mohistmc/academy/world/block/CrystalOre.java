package com.mohistmc.academy.world.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;

public class CrystalOre extends Block {

    public CrystalOre() {
        super(Properties.of()
                .sound(SoundType.STONE)
                .strength(3.0f)
                .requiresCorrectToolForDrops()
        );

    }

}
