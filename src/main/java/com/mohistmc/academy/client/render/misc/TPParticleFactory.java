package com.mohistmc.academy.client.render.misc;

import cn.lambdalib2.particle.ParticleFactory;
import cn.lambdalib2.particle.ParticleTemplate;
import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import net.minecraft.resources.ResourceLocation;

/** 1.12.2 TPParticleFactory：传送轨迹的紫白光点。 */
public final class TPParticleFactory {

    public static final ParticleFactory INSTANCE;

    static {
        ParticleTemplate template = new ParticleTemplate();
        template.texture = ResourceLocation.fromNamespaceAndPath(
                AcademyCraft.MODID, "textures/effects/tp_particle.png");
        template.size = 0.1f;
        template.hasLight = false;
        template.color.set(255, 255, 255, 255);
        INSTANCE = new ParticleFactory(template);
        INSTANCE.addDecorator(particle -> {
            particle.size = RandUtils.rangef(0.1f, 0.2f);
            particle.color.setAlpha(RandUtils.rangei(153, 204));
            particle.fadeAfter(20, 20);
        });
    }

    private TPParticleFactory() {}
}
