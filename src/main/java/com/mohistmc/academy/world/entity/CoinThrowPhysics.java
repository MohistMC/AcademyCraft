package com.mohistmc.academy.world.entity;

/**
 * Pure-Java physics for 1.12.2 EntityCoinThrowing, usable in offline regression tests.
 */
public final class CoinThrowPhysics {

    public static final double INITVEL = 0.92;
    public static final double GRAVITY = 0.06;
    public static final int MAXLIFE = 120;
    public static final double QTE_WINDOW = 0.7;

    private CoinThrowPhysics() {}

    /** 0 -> 0.5 while rising, 0.5 -> 1.0 while falling (old getProgress()). */
    public static double progress(double motionY, double posY, double maxHt, double initHt) {
        if (motionY > 0) {
            return (INITVEL - motionY) / INITVEL * 0.5;
        }
        double span = maxHt - initHt;
        return Math.min(1.0, 0.5 + (span > 1e-6 ? (maxHt - posY) / span : 0.0) * 0.5);
    }
}
