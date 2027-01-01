package cn.lambdalib2.particle;

import cn.lambdalib2.particle.decorators.ParticleDecorator;
import com.mohistmc.academy.client.render.LocalEffectSpawner;
import com.mohistmc.academy.world.AcademyEntities;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 1.12.2 LambdaLib2 ParticleFactory：按模板与装饰器生成客户端本地粒子。 */
public class ParticleFactory {

    protected final ParticleTemplate template;
    private final List<ParticleDecorator> decorators = new ArrayList<>();

    public ParticleFactory(ParticleTemplate template) {
        this.template = template;
    }

    public ParticleFactory addDecorator(ParticleDecorator decorator) {
        decorators.add(decorator);
        return this;
    }

    public Particle next(Level level) {
        Particle p = new Particle(AcademyEntities.PARTICLE.get(), level);
        p.size = template.size;
        p.texture = template.texture;
        p.color.set(template.color.getRed(), template.color.getGreen(),
                template.color.getBlue(), template.color.getAlpha());
        p.fadeInTime = template.fadeInTime;
        p.hasLight = template.hasLight;
        p.needRigidbody = template.needRigidbody;
        p.ignoreFrustumCheck = template.ignoreFrustumCheck;
        p.linearDrag = template.linearDrag;
        p.gravity = template.gravity;
        if (template.fadeAfterStart >= 0) {
            p.fadeAfter(template.fadeAfterStart, template.fadeAfterTime);
        }
        for (ParticleDecorator decorator : decorators) {
            decorator.decorate(p);
        }
        if (level.isClientSide()) {
            LocalEffectSpawner.spawn(p);
        }
        return p;
    }

    /** 1.12.2 next(World, Vec3d pos, Vec3d vel)：指定初始位置与速度生成粒子。 */
    public Particle next(Level level, Vec3 pos, Vec3 vel) {
        Particle p = next(level);
        p.setPosition(pos.x, pos.y, pos.z);
        p.setVelocity(vel.x, vel.y, vel.z);
        return p;
    }
}
