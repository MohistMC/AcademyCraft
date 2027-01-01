package cn.lambdalib2.particle.decorators;

import cn.lambdalib2.particle.Particle;

/** 1.12.2 ParticleDecorator：粒子工厂在生成时应用的随机化钩子。 */
@FunctionalInterface
public interface ParticleDecorator {
    void decorate(Particle particle);
}
