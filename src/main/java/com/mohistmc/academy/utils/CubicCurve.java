package com.mohistmc.academy.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 1.12.2 LambdaLib2 CubicCurve 1:1：按 x 排序的 Hermite 三次样条，
 * 内点斜率取相邻割线均值，端点取单侧割线，端点外按端点斜率线性外推。
 */
public final class CubicCurve {

    public record Point(double x, double y) implements Comparable<Point> {
        @Override
        public int compareTo(Point other) {
            return Double.compare(x, other.x);
        }
    }

    private final List<Point> pts = new ArrayList<>();

    public void addPoint(double x, double y) {
        pts.add(new Point(x, y));
        pts.sort(Comparator.naturalOrder());
    }

    public int pointCount() {
        return pts.size();
    }

    public Point getPoint(int index) {
        return pts.get(index);
    }

    public void reset() {
        pts.clear();
    }

    public double valueAt(double x) {
        if (pts.isEmpty()) return 0;
        int i = 0;
        while (i < pts.size() && pts.get(i).x() < x) i++;
        if (i == pts.size()) {
            Point last = pts.get(pts.size() - 1);
            double slope = pts.size() >= 2 ? k(pts.size() - 1, 1.0) : 0;
            return last.y() + (x - last.x()) * slope;
        }
        if (i == 0) {
            Point first = pts.get(0);
            return first.y() + (x - first.x()) * k(0, 1.0);
        }
        Point p0 = pts.get(i - 1);
        Point p1 = pts.get(i);
        double dx = p1.x() - p0.x();
        double t = (x - p0.x()) / dx;
        double t2 = t * t;
        double t3 = t2 * t;
        double y0 = p0.y(), y1 = p1.y();
        double m0 = k(i - 1, dx), m1 = k(i, dx);
        return t3 * (m0 + m1 + 2 * y0 - 2 * y1)
                + t2 * (-2 * m0 - m1 - 3 * y0 + 3 * y1)
                + t * m0 + y0;
    }

    /** 端点外推与段内切线斜率：k(i, dx) = slope(i) * dx。 */
    private double k(int i, double dx) {
        double slope;
        if (i == 0) {
            slope = pts.size() == 1 ? 0 : ik(0, 1);
        } else if (i == pts.size() - 1) {
            slope = ik(i, i - 1);
        } else {
            slope = 0.5 * (ik(i + 1, i) + ik(i, i - 1));
        }
        return slope * dx;
    }

    private double ik(int a, int b) {
        Point pa = pts.get(a), pb = pts.get(b);
        return (pb.y() - pa.y()) / (pb.x() - pa.x());
    }
}
