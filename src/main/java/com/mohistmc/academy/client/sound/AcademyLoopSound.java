package com.mohistmc.academy.client.sound;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 MovingSound 等价：可停止、可循环的客户端空间音源。 */
@OnlyIn(Dist.CLIENT)
public abstract class AcademyLoopSound extends AbstractSoundInstance implements TickableSoundInstance {

    protected boolean stopped = false;

    protected AcademyLoopSound(SoundEvent sound, SoundSource source, float volume, Vec3 pos) {
        super(sound.getLocation(), source, RandomSource.create());
        this.volume = volume;
        this.pitch = 1.0f;
        this.looping = true;
        this.attenuation = Attenuation.LINEAR;
        this.relative = false;
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.delay = 0;
    }

    public void stop() {
        stopped = true;
    }

    @Override
    public boolean isStopped() {
        return stopped;
    }

    @Override
    public void tick() {}
}
