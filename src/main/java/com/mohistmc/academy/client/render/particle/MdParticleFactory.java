package com.mohistmc.academy.client.render.particle;

import cn.lambdalib2.particle.ParticleTemplate;
import cn.lambdalib2.particle.ParticleFactory;
import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import net.minecraft.resources.ResourceLocation;

/** 1.12.2 MdParticleFactory：熔毁射线与护盾的绿色能量粒子。 */
public final class MdParticleFactory {

    public static final ResourceLocation LUCK_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/md_particle_luck.png");

    public static final ParticleFactory INSTANCE;

    static {
        ParticleTemplate template = new ParticleTemplate();
        template.texture = ResourceLocation.fromNamespaceAndPath(
                AcademyCraft.MODID, "textures/effects/md_particle.png");
        INSTANCE = new ParticleFactory(template);
        INSTANCE.addDecorator(particle -> {
            int life = RandUtils.rangei(25, 55);
            particle.fadeAfter(life, 20);
            particle.color.setAlpha(RandUtils.rangei(76, 152));
            particle.size = RandUtils.rangef(0.05f, 0.07f);
        });
    }

    private MdParticleFactory() {}
}
