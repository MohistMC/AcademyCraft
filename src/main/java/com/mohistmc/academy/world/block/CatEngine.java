package com.mohistmc.academy.world.block;

import com.mohistmc.academy.energy.api.block.IWirelessNode;
import com.mohistmc.academy.energy.impl.WirelessSystem;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.block.entity.CatEngineBlockEntity;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class CatEngine extends BaseEntityBlock {

    public static final MapCodec<CatEngine> CODEC = simpleCodec(CatEngine::new);

    public CatEngine(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CatEngine> codec() {
        return CODEC;
    }

    /** 1.12.2 BlockCatEngine: EnumBlockRenderType.INVISIBLE (只有 TESR 绘制). */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatEngineBlockEntity(pos, state);
    }

    /**
     * 1.12.2 BlockCatEngine.onBlockActivated: 右键连接/断开最近的无线节点。
     * 已连接则断开并提示 unlink; 否则在 20 格内随机选一个可连接节点连接, 找不到提示 notfound。
     */
    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CatEngineBlockEntity engine)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ServerLevel serverLevel = (ServerLevel) level;
            if (WirelessSystem.isGeneratorLinked(serverLevel, engine)) {
                WirelessSystem.unlinkGenerator(serverLevel, engine);
                player.sendSystemMessage(Component.translatable("ac.cat_engine.unlink"));
            } else {
                List<IWirelessNode> nodes = WirelessSystem.getNodesInRange(serverLevel, pos);
                if (nodes.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("ac.cat_engine.notfound"));
                } else {
                    IWirelessNode node = nodes.get(level.random.nextInt(nodes.size()));
                    player.sendSystemMessage(Component.translatable("ac.cat_engine.linked", node.getNodeName()));
                    WirelessSystem.linkGenerator(serverLevel, node, engine, false, null);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, AcademyBlockEntities.CAT_ENGINE.get(), CatEngineBlockEntity::tick);
    }
}
