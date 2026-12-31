package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.world.AcademyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 吐司猫发电方块实体 —— 1.12.2 TileCatEngine.
 * 继承自 TileGeneratorBase("infinite_generator", 0, 2000, 200): 每 tick 只在缓冲有缺口时
 * 补 min(缺口, 500), 缓冲 2000, 输出带宽 200/tick; 每 20 tick 同步一次 NBT 供渲染器读取发电量。
 */
public class CatEngineBlockEntity extends BlockEntity implements IWirelessGenerator {

    /** 1.12.2 TileCatEngine: super("infinite_generator", 0, 2000, 200). */
    public static final double BUFFER_SIZE = 2000;
    public static final double BANDWIDTH = 200;
    /** 1.12.2 TileCatEngine.getGeneration: min(required, 500). */
    public static final double MAX_GENERATION = 500;

    /** NBT 键 "energy". */
    private double energy;
    /** NBT 键 "tickGen": 本 tick 实际发电量, 同步到客户端供渲染器决定转动速度. */
    public double thisTickGen;
    /** 客户端渲染器状态 (不存 NBT). */
    public double rotation;
    public long lastRender;
    /** 1.12.2 TileGeneratorBase: 每 20 tick 同步一次. */
    private int updateTicker = 20;

    public CatEngineBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.CAT_ENGINE.get(), pos, state);
    }

    // ==================== Tick ====================

    public static void tick(Level level, BlockPos pos, BlockState state, CatEngineBlockEntity engine) {
        if (level.isClientSide) return;
        double required = BUFFER_SIZE - engine.energy;
        double oldEnergy = engine.energy;
        engine.energy += engine.getGeneration(required);
        if (engine.energy > BUFFER_SIZE) engine.energy = BUFFER_SIZE;
        if (engine.energy != oldEnergy) setChanged(level, pos, state);

        if (--engine.updateTicker == 0) {
            engine.updateTicker = 20;
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    /** 1.12.2 TileCatEngine.getGeneration(required): 记录并返回 min(required, 500). */
    public double getGeneration(double required) {
        return thisTickGen = generationFor(required);
    }

    public static double generationFor(double required) {
        return Math.min(required, MAX_GENERATION);
    }

    // ==================== IWirelessGenerator ====================

    @Override
    public double getProvidedEnergy(double req) {
        double give = Math.min(req, energy);
        energy -= give;
        if (give > 0) setChanged();
        return give;
    }

    @Override
    public double getBandwidth() {
        return BANDWIDTH;
    }

    // ==================== Accessors ====================

    public double getEnergy() { return energy; }

    public void setEnergy(double energy) {
        this.energy = energy;
        setChanged();
    }

    // ==================== NBT ====================

    private void writeSync(CompoundTag tag) {
        tag.putDouble("energy", energy);
        tag.putDouble("tickGen", thisTickGen);
    }

    private void readSync(CompoundTag tag) {
        energy = tag.getDouble("energy");
        thisTickGen = tag.getDouble("tickGen");
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readSync(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeSync(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        writeSync(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
