package cn.lambdalib2.util;

/** 1.12.2 LambdaLib2 Color：可变 RGBA 颜色，供粒子模板与工厂装饰器使用。 */
public class Color {

    private int r, g, b, a;

    public Color() {
        this(255, 255, 255, 255);
    }

    public Color(int r, int g, int b, int a) {
        set(r, g, b, a);
    }

    public Color set(int r, int g, int b, int a) {
        this.r = clamp(r);
        this.g = clamp(g);
        this.b = clamp(b);
        this.a = clamp(a);
        return this;
    }

    public Color setAlpha(int alpha) {
        this.a = clamp(alpha);
        return this;
    }

    public int getRed() { return r; }
    public int getGreen() { return g; }
    public int getBlue() { return b; }
    public int getAlpha() { return a; }

    public float rf() { return r / 255f; }
    public float gf() { return g / 255f; }
    public float bf() { return b / 255f; }
    public float af() { return a / 255f; }

    public int getARGB() {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public Color copy() {
        return new Color(r, g, b, a);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }
}
