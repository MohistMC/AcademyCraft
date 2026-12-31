package com.mohistmc.academy.world.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;

public class MachineFrame extends Block {

    public MachineFrame() {
        super(Properties.of()
                .sound(SoundType.STONE)
                .strength(0.0f)
                .requiresCorrectToolForDrops()
        );

    }


}
