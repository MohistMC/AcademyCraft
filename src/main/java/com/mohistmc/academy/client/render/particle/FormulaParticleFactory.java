package com.mohistmc.academy.client.render.particle;

import cn.lambdalib2.particle.ParticleFactory;
import cn.lambdalib2.particle.ParticleTemplate;
import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import net.minecraft.resources.ResourceLocation;

/** 1.12.2 FormulaParticleFactory：暴击/传送的公式符号序列粒子。 */
public final class FormulaParticleFactory {

    public static final ParticleFactory INSTANCE;

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[10];

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/formula/" + i + ".png");
        }
        ParticleTemplate template = new ParticleTemplate();
        template.color.set(220, 220, 220, 255);
        template.hasLight = false;
        INSTANCE = new ParticleFactory(template);
        INSTANCE.addDecorator(particle -> {
            particle.size = RandUtils.rangef(1.0f, 1.7f);
            particle.color.setAlpha(Math.min(255, RandUtils.rangei(152, 384)));
            particle.texture = TEXTURES[RandUtils.nextInt(TEXTURES.length)];
            particle.fadeInTime = 2;
            particle.fadeAfter(RandUtils.rangei(10, 15), 20);
        });
    }

    private FormulaParticleFactory() {}
}
