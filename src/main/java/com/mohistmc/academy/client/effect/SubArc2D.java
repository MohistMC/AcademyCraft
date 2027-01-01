package com.mohistmc.academy.client.effect;

import java.util.Random;

/**
 * 1.12.2 SubArc2D 1:1 移植：2D 电弧精灵（帧切换 + 随机显隐）。
 */
public final class SubArc2D {

    private static final Random RAND = new Random();

    private final int templateCount;

    private final double x;
    private final double y;
    private double size;
    private int texId;

    private int tick;

    private boolean draw = true;
    private boolean dead;

    private double frameRate = 1.0;
    private double switchRate = 1.0;

    private int life = 30;

    public SubArc2D(double x, double y, int templateCount) {
        this.templateCount = templateCount;
        this.x = x;
        this.y = y;
        this.texId = RAND.nextInt(templateCount);
    }

    public void tick() {
        if (RAND.nextDouble() < 0.5 * frameRate) {
            texId = RAND.nextInt(templateCount);
        }
        if (RAND.nextDouble() < 0.9) tick++;
        if (tick == life) dead = true;

        if (draw) {
            if (RAND.nextDouble() < 0.4 * switchRate) draw = false;
        } else {
            if (RAND.nextDouble() < 0.3 * switchRate) draw = true;
        }
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getSize() {
        return size;
    }

    public int getTexId() {
        return texId;
    }

    public boolean isDraw() {
        return draw;
    }

    public boolean isDead() {
        return dead;
    }

    public SubArc2D setSize(double size) {
        this.size = size;
        return this;
    }

    public SubArc2D setFrameRate(double frameRate) {
        this.frameRate = frameRate;
        return this;
    }

    public SubArc2D setSwitchRate(double switchRate) {
        this.switchRate = switchRate;
        return this;
    }

    public SubArc2D setLife(int life) {
        this.life = life;
        return this;
    }
}
