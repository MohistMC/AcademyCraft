package com.mohistmc.academy.client.sound;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 PositionedSound：固定坐标循环音源。 */
@OnlyIn(Dist.CLIENT)
public class PositionedSound extends AcademyLoopSound {

    public PositionedSound(Vec3 pos, SoundEvent sound, SoundSource source, float volume) {
        super(sound, source, volume, pos);
    }
}
