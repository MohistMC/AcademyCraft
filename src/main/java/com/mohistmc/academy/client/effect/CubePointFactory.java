package com.mohistmc.academy.client.effect;

import java.util.Random;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 CubePointFactory 移植：立方体表面均匀随机取点（居中）。
 */
public final class CubePointFactory {

    private static final Random RNG = new Random();
    private double w, h, l;
    private final boolean centered;

    public CubePointFactory(double w, double h, double l, boolean centered) {
        this.w = w;
        this.h = h;
        this.l = l;
        this.centered = centered;
    }

    public void setSize(double w, double h, double l) {
        this.w = w;
        this.h = h;
        this.l = l;
    }

    public Vec3 next() {
        int face = RNG.nextInt(6);
        double a, b;
        double xOffset = 0, zOffset = 0;
        if (centered) {
            xOffset = -w * 0.5;
            zOffset = -l * 0.5;
        }
        return switch (face) {
            case 0, 1 -> {
                a = RNG.nextDouble() * w;
                b = RNG.nextDouble() * l;
                yield new Vec3(a + xOffset, face == 0 ? 0 : h, b + zOffset);
            }
            case 2, 3 -> {
                a = RNG.nextDouble() * h;
                b = RNG.nextDouble() * w;
                yield new Vec3(b + xOffset, a, (face == 2 ? 0 : l) + zOffset);
            }
            default -> {
                a = RNG.nextDouble() * h;
                b = RNG.nextDouble() * l;
                yield new Vec3((face == 4 ? 0 : w) + xOffset, a, b + zOffset);
            }
        };
    }
}
