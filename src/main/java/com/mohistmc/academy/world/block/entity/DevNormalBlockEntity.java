package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.block.DevMachineType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 能力开发机(普通) —— 1.12.2 TileDeveloper.Normal：DeveloperType.NORMAL (50000 / MK2=100)。
 */
public class DevNormalBlockEntity extends DevMachineBlockEntity {

    public static final int MAX_ENERGY = 50000;

    public DevNormalBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.DEV_NORMAL.get(), pos, state, DevMachineType.NORMAL);
    }
}
