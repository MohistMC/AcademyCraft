package com.mohistmc.academy.client.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 TileEntitySound：方块实体失效时自动停止的循环音源。 */
@OnlyIn(Dist.CLIENT)
public final class TileEntitySound extends PositionedSound {

    private final Level level;
    private final BlockPos pos;

    public TileEntitySound(Level level, BlockPos pos, SoundEvent sound, float volume) {
        super(new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5),
                sound, SoundSource.BLOCKS, volume);
        this.level = level;
        this.pos = pos.immutable();
    }

    @Override
    public void tick() {
        if (level.getBlockEntity(pos) == null || level.getBlockState(pos).isAir()) {
            stop();
        }
    }
}
