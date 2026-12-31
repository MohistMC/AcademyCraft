package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.block.DevMachineType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 能力开发机(高级) —— 1.12.2 TileDeveloper.Advanced：DeveloperType.ADVANCED (200000 / MK3=300)。
 */
public class DevAdvancedBlockEntity extends DevMachineBlockEntity {

    public static final int MAX_ENERGY = 200000;

    public DevAdvancedBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.DEV_ADVANCED.get(), pos, state, DevMachineType.ADVANCED);
    }
}
