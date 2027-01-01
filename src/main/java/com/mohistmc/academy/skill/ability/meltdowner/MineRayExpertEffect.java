package com.mohistmc.academy.skill.ability.meltdowner;

import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/**
 * 1.12.2 MineRayExpert 1:1 —— range 20、harvest 5、speed 0.5→1、cp 25→15、
 * overload 300→200、cd 60→30、exp 0.0003、正常掉落。
 */
public class MineRayExpertEffect extends MineRaysBaseEffect {

    @Override
    public String getId() {
        return "mine_ray_expert";
    }

    @Override
    protected float range(float exp) {
        return 20f;
    }

    @Override
    protected int harvestLevel() {
        return 5;
    }

    @Override
    protected float speedL() {
        return 0.5f;
    }

    @Override
    protected float speedR() {
        return 1f;
    }

    @Override
    protected float cpL() {
        return 25f;
    }

    @Override
    protected float cpR() {
        return 15f;
    }

    @Override
    protected float overloadL() {
        return 300f;
    }

    @Override
    protected float overloadR() {
        return 200f;
    }

    @Override
    protected float cooldownL() {
        return 60f;
    }

    @Override
    protected float cooldownR() {
        return 30f;
    }

    @Override
    protected float expIncr() {
        return 0.0003f;
    }

    @Override
    protected MdRayEntity.Style rayStyle() {
        return MdRayEntity.Style.EXPERT;
    }

    @Override
    protected Holder<SoundEvent> startupSound() {
        return AcademySounds.MD_MINE_EXPERT_STARTUP;
    }
}
