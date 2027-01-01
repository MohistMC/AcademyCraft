package com.mohistmc.academy.client.sound;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 FollowEntitySound：循环音源每 tick 跟随实体坐标，实体消失时停止。 */
@OnlyIn(Dist.CLIENT)
public final class FollowEntitySound extends AcademyLoopSound {

    public final Entity entity;

    public FollowEntitySound(Entity entity, SoundEvent sound, SoundSource source, float volume) {
        super(sound, source, volume, entity.position());
        this.entity = entity;
    }

    @Override
    public void tick() {
        if (!entity.isAlive() || entity.isRemoved()) {
            stop();
            return;
        }
        x = entity.getX();
        y = entity.getY();
        z = entity.getZ();
    }
}
