package com.mohistmc.academy.skill.ability.vecmanip;

/**
 * 1.12.2 cn.academy.util.Plotter 1:1：沿主方向的整数体素步进器。
 * 每步沿主轴前进 1，并在偏离超过 0.5 时沿副轴修正一次。
 */
public final class Plotter {

    private enum Axis {X, Y, Z}

    private final Axis axis;
    private final double dyx, dzx;
    private final int dirflag;
    private final int x0, y0, z0;
    private int x, y, z;

    public Plotter(int ix0, int iy0, int iz0, double idx, double idy, double idz) {
        int ax0 = ix0, ay0 = iy0, az0 = iz0;
        double dx = idx, dy = idy, dz = idz;

        double adx = Math.abs(dx), ady = Math.abs(dy), adz = Math.abs(dz);
        if (adz > ady && adz > adx) {
            double dtemp = dz; dz = dx; dx = dtemp;
            int itemp = az0; az0 = ax0; ax0 = itemp;
            axis = Axis.Z;
        } else if (ady > adx) {
            double dtemp = dy; dy = dx; dx = dtemp;
            int itemp = ay0; ay0 = ax0; ax0 = itemp;
            axis = Axis.Y;
        } else if (adx > 0) {
            axis = Axis.X;
        } else {
            throw new IllegalArgumentException("Zero slope vector");
        }

        x0 = ax0;
        y0 = ay0;
        z0 = az0;
        x = x0;
        y = y0;
        z = z0;
        dyx = dy / dx;
        dzx = dz / dx;
        dirflag = dx > 0 ? 1 : -1;
    }

    public int[] next() {
        int nextX = x + dirflag;
        double valy = y0 + (nextX - x0) * dyx;
        double valz = z0 + (nextX - x0) * dzx;
        if (Math.abs(valy - y) > 0.5) {
            y += (int) Math.signum(dyx) * dirflag;
        } else if (Math.abs(valz - z) > 0.5) {
            z += (int) Math.signum(dzx) * dirflag;
        } else {
            x = nextX;
        }

        return switch (axis) {
            case X -> new int[]{x, y, z};
            case Y -> new int[]{y, x, z};
            case Z -> new int[]{z, y, x};
        };
    }
}
