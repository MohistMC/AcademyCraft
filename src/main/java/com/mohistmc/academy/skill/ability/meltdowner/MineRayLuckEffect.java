package com.mohistmc.academy.skill.ability.meltdowner;

import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.world.AcademySounds;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/**
 * 1.12.2 MineRayLuck 1:1 —— range 20、harvest 5、speed 0.5→1、cp 50→35、
 * overload 350→300、cd 60→30、exp 0.0003、时运 3 掉落、luck 粒子贴图。
 */
public class MineRayLuckEffect extends MineRaysBaseEffect {

    @Override
    public String getId() {
        return "mine_ray_luck";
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
        return 50f;
    }

    @Override
    protected float cpR() {
        return 35f;
    }

    @Override
    protected float overloadL() {
        return 350f;
    }

    @Override
    protected float overloadR() {
        return 300f;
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
        return MdRayEntity.Style.LUCK;
    }

    @Override
    protected int fortuneLevel() {
        return 3;
    }

    @Override
    protected String particleTexture() {
        return "md_particle_luck.png";
    }

    @Override
    protected Holder<SoundEvent> startupSound() {
        return AcademySounds.MD_MINE_LUCK_STARTUP;
    }
}
