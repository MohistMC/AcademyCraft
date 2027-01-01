package com.mohistmc.academy.skill.ability.meltdowner;

import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/**
 * 1.12.2 MineRayBasic 1:1 —— range 10、harvest 2、speed 0.2→0.4、cp 12→7、
 * overload 200→150、cd 40→20、exp 0.0005、正常掉落。
 */
public class MineRayBasicEffect extends MineRaysBaseEffect {

    @Override
    public String getId() {
        return "mine_ray_basic";
    }

    @Override
    protected float range(float exp) {
        return 10f;
    }

    @Override
    protected int harvestLevel() {
        return 2;
    }

    @Override
    protected float speedL() {
        return 0.2f;
    }

    @Override
    protected float speedR() {
        return 0.4f;
    }

    @Override
    protected float cpL() {
        return 12f;
    }

    @Override
    protected float cpR() {
        return 7f;
    }

    @Override
    protected float overloadL() {
        return 200f;
    }

    @Override
    protected float overloadR() {
        return 150f;
    }

    @Override
    protected float cooldownL() {
        return 40f;
    }

    @Override
    protected float cooldownR() {
        return 20f;
    }

    @Override
    protected float expIncr() {
        return 0.0005f;
    }

    @Override
    protected MdRayEntity.Style rayStyle() {
        return MdRayEntity.Style.BASIC;
    }

    @Override
    protected Holder<SoundEvent> startupSound() {
        return AcademySounds.MD_MINE_BASIC_STARTUP;
    }
}
