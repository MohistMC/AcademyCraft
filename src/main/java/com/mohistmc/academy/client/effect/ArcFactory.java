package com.mohistmc.academy.client.effect;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 1.12.2 ArcFactory 移植：L-system 风格的闪电/电弧模板生成与绘制。
 * 以带纹理的四边形带渲染（旧 ShaderSimple + textures/effects/arc/line_segment.png）。
 */
public final class ArcFactory {

    private static final Random rand = new Random();

    public double width = 0.1;
    public double lengthShrink = 0.7;
    public double alphaShrink = 0.9;
    public int passes = 6;
    public double maxOffset = 1.5;
    public double branchFactor = 0.4;
    public double widthShrink = 0.7;
    public Vec3 normal = new Vec3(0, 0, 1);

    private List<List<Segment>> listAll = new ArrayList<>();
    private List<List<Segment>> bufferAll = new ArrayList<>();

    private void handleSingle(List<Segment> list, List<Segment> buffer, double offset) {
        buffer.clear();

        for (Segment s : list) {
            Point ave = average(s.start, s.end);
            float theta = rand.nextFloat() * Mth.TWO_PI;
            double sin = Mth.sin(theta);
            double cos = Mth.cos(theta);
            double off = rand.nextFloat() * offset;
            double x = ave.pt.x;
            double y = ave.pt.y + off * sin;
            double z = ave.pt.z + off * cos;
            ave.pt = new Vec3(x, y, z);

            Segment s2 = new Segment(ave, s.end, s.alpha);
            s.end = ave;
            buffer.add(s);
            buffer.add(s2);

            if (rand.nextDouble() < branchFactor) {
                Vec3 dir = ave.pt.subtract(s.start.pt).scale(lengthShrink);
                dir = randomRotate(10.0, dir);

                double w2 = ave.width * widthShrink;
                Point p1 = new Point(ave.pt, w2);
                Point p2 = new Point(ave.pt.add(dir), w2);
                List<Segment> toAdd = new ArrayList<>();
                toAdd.add(new Segment(p1, p2, s.alpha * alphaShrink));
                bufferAll.add(toAdd);
                listAll.add(new ArrayList<>());
            }
        }
    }

    public Arc[] generateList(int count, double lengthFrom, double lengthTo) {
        Arc[] arr = new Arc[count];
        for (int i = 0; i < count; ++i) {
            arr[i] = generate(lengthFrom + rand.nextDouble() * (lengthTo - lengthFrom));
        }
        return arr;
    }

    public Arc generate(double length) {
        listAll = new ArrayList<>();
        bufferAll = new ArrayList<>();

        Vec3 v0 = new Vec3(0, 0, 0);
        Vec3 v1 = new Vec3(length, 0, 0);
        List<Segment> init = new ArrayList<>();
        init.add(new Segment(new Point(v0, width), new Point(v1, width), 1.0));
        listAll.add(init);
        bufferAll.add(new ArrayList<>());

        boolean flip = false;
        double offset = maxOffset;
        for (int i = 0; i < passes; ++i) {
            if (flip) {
                for (int j = 0; j < listAll.size(); ++j) {
                    handleSingle(bufferAll.get(j), listAll.get(j), offset);
                }
            } else {
                for (int j = 0; j < listAll.size(); ++j) {
                    handleSingle(listAll.get(j), bufferAll.get(j), offset);
                }
            }
            flip = !flip;
            offset /= 2;
        }

        return new Arc(flip ? bufferAll : listAll, normal, length);
    }

    private static Point average(Point pa, Point pb) {
        Vec3 v = pa.pt.add(pb.pt).scale(0.5);
        return new Point(v, (pa.width + pb.width) / 2);
    }

    /** 旧 ArcFactory.randomRotate：绕三轴各随机旋转 [-a, a]。 */
    private static Vec3 randomRotate(double range, Vec3 dir) {
        double a = (rand.nextDouble() * 2 * range - range) / 180.0 * Math.PI;
        Vec3 ret = dir;
        ret = rotateX(ret, rand.nextDouble() * 2 * a - a);
        ret = rotateY(ret, rand.nextDouble() * 2 * a - a);
        ret = rotateZ(ret, rand.nextDouble() * 2 * a - a);
        return ret;
    }

    private static Vec3 rotateX(Vec3 v, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return new Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c);
    }

    private static Vec3 rotateY(Vec3 v, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return new Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c);
    }

    private static Vec3 rotateZ(Vec3 v, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return new Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z);
    }

    private static final class Point {
        Vec3 pt;
        double width;

        Point(Vec3 pt, double width) {
            this.pt = pt;
            this.width = width;
        }
    }

    private static final class Segment {
        Point start;
        Point end;
        double alpha;

        Segment(Point start, Point end, double alpha) {
            this.start = start;
            this.end = end;
            this.alpha = alpha;
        }
    }

    /** 已生成的弧模板。旧 Arc.buildList 的延迟绘制等价物：每帧按当前随机扰动重建四边形带。 */
    public static final class Arc {
        private final List<List<Segment>> segmentList;
        private final Vec3 normal;
        public final double length;

        Arc(List<List<Segment>> list, Vec3 normal, double length) {
            this.segmentList = new ArrayList<>(list);
            this.normal = normal;
            this.length = length;
        }

        public void draw(VertexConsumer vc, Matrix4f matrix, double limit) {
            for (List<Segment> list : segmentList) {
                Vec3 lastDir = null;
                for (Segment s : list) {
                    if (s.start.pt.x > limit) {
                        break;
                    }
                    Vec3 segVec = s.end.pt.subtract(s.start.pt);
                    Vec3 dir = randomRotate(15.0, segVec.cross(normal));
                    if (dir.lengthSqr() < 1e-9) {
                        continue;
                    }
                    dir = dir.normalize();
                    if (lastDir == null) {
                        lastDir = dir;
                    }

                    Vec3 p1 = s.start.pt.add(lastDir.scale(s.start.width));
                    Vec3 p2 = s.start.pt.add(lastDir.scale(-s.start.width));
                    Vec3 p3 = s.end.pt.add(dir.scale(s.end.width));
                    Vec3 p4 = s.end.pt.add(dir.scale(-s.end.width));

                    float alpha = (float) s.alpha;
                    addVert(vc, matrix, p1, 0.0, 0.0, alpha);
                    addVert(vc, matrix, p2, 0.0, 1.0, alpha);
                    addVert(vc, matrix, p4, 1.0, 1.0, alpha);
                    addVert(vc, matrix, p3, 1.0, 0.0, alpha);

                    lastDir = dir;
                }
            }
        }

        private static void addVert(VertexConsumer vc, Matrix4f matrix, Vec3 vec, double u, double v, float alpha) {
            vc.addVertex(matrix, (float) vec.x, (float) vec.y, (float) vec.z)
                    .setColor(1.0f, 1.0f, 1.0f, alpha)
                    .setUv((float) u, (float) v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(0.0f, 0.0f, 1.0f);
        }
    }
}
