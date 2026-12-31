package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.world.AcademyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class NodeBasicBlockEntity extends BaseNodeBlockEntity {
    public NodeBasicBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.NODE_BASIC.get(), pos, state);
        // 1.12.2 BlockNode.NodeType.BASIC("basic", 15000, 150, 9, 5)
        setMaxEnergy(15000);
        setBandwidth(150);
    }

    @Override
    public double getRange() {
        return 9.0;
    }

    @Override
    public int getCapacity() {
        return 5;
    }
}
