package com.mohistmc.academy.client.render.misc;

import cn.lambdalib2.particle.Particle;
import cn.lambdalib2.particle.ParticleFactory;
import cn.lambdalib2.particle.ParticleTemplate;
import cn.lambdalib2.util.RandUtils;
import cn.lambdalib2.util.entityx.MotionHandler;
import com.mohistmc.academy.AcademyCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Random;

/** 1.12.2 IronSandParticles：围绕施法者旋转的铁砂粒子。 */
public final class IronSandParticles {

    private final ResourceLocation[] textures = new ResourceLocation[5];
    private final Random rand = new Random();
    private final ParticleFactory factory;
    private final Player player;

    public IronSandParticles(Player player) {
        this.player = player;
        for (int i = 0; i < textures.length; i++) {
            textures[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/ironsand/" + i + ".png");
        }
        ParticleTemplate template = new ParticleTemplate();
        template.size = 0.6f;
        template.needRigidbody = false;
        this.factory = new ParticleFactory(template) {
            @Override
            public Particle next(Level level) {
                Particle ret = super.next(level);
                ret.fadeAfter(RandUtils.rangei(40, 60), 20);
                ret.fadeInTime = 10;
                ret.ignoreFrustumCheck = true;

                double theta = rand.nextDouble() * Math.PI * 2;
                double r = 1.7 + RandUtils.ranged(-0.1, 0.1);
                double dy = RandUtils.ranged(-1.6, -1.5);
                double dvR = RandUtils.ranged(-0.01, 0.01);
                double dvY = RandUtils.ranged(0.01, 0.02);
                double spin = 3;

                ret.texture = textures[RandUtils.rangei(0, textures.length)];
                ret.setPosition(
                        player.getX() + r * Math.sin(theta),
                        player.getY() + dy,
                        player.getZ() + r * Math.cos(theta));

                ret.addMotionHandler(new MotionHandler<Particle>() {
                    private double rad = r;

                    @Override
                    public String getID() {
                        return "surround";
                    }

                    @Override
                    public void onStart() {
                        onUpdate();
                    }

                    @Override
                    public void onUpdate() {
                        Particle target = getTarget();
                        double time = (target.getParticleLife() / 1000.0) % (Math.PI * 2);
                        target.setPosition(
                                player.getX() + rad * Math.sin(theta + spin * time),
                                target.getY() + dvY,
                                player.getZ() + rad * Math.cos(theta + spin * time));
                        rad += dvR;
                    }
                });
                return ret;
            }
        };
    }

    public void tick() {
        int n = RandUtils.rangei(2, 3);
        for (int i = 0; i < n; i++) {
            factory.next(player.level());
        }
    }
}
