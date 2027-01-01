package com.mohistmc.academy.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 1.12.2 RendererRayComposite 的分层射线渲染实现：
 * 依次绘制三段光晕纹理带（blend_in / tile / blend_out）、内层实心圆柱、外层实心圆柱；
 * 圆柱使用 12 边截面与 y=sqrt(x) 的四段抛物面端头。
 */
public final class RayCompositeRenderer {

    private static final int DIV = 12;
    private static final int HEAD_DIV = 4;
    private static final double[] SINS = new double[DIV];
    private static final double[] COSINES = new double[DIV];

    static {
        double step = Math.PI * 2 / DIV;
        for (int i = 0; i < DIV; i++) {
            SINS[i] = Math.sin(step * i);
            COSINES[i] = Math.cos(step * i);
        }
    }

    private RayCompositeRenderer() {}

    /**
     * @param pose 已相对相机/实体完成平移的矩阵栈
     * @param start 射线起点（世界坐标）
     * @param dir 射线朝向（单位向量）
     * @param len 当前可见长度
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers,
                            Vec3 start, Vec3 dir, double len, RayAppearance app) {
        if (app.alpha() <= 0.001 || app.widthFactor() <= 0.001 || len <= 0.001) return;

        Vec3 look = dir.normalize();
        Vec3 origin = start.add(app.handOffset());

        Vec3 up = app.firstPersonUp();
        if (up == null) {
            Vec3 perp = app.handOffset().lengthSqr() > 1e-8
                    ? app.handOffset().normalize()
                    : look.cross(new Vec3(0, 1, 0));
            up = perp.cross(look);
            if (up.lengthSqr() < 1e-8) up = look.cross(new Vec3(0, 1, 0));
            up = up.normalize();
        } else {
            up = up.normalize();
        }
        Vec3 side = look.cross(up).normalize();
        if (side.lengthSqr() < 1e-8) side = new Vec3(1, 0, 0);

        drawGlow(pose, buffers, origin, look, up, len, app);
        drawCylinder(pose, buffers, origin, look, up, side, len,
                app.inWidth() * app.widthFactor(), app.inR(), app.inG(), app.inB(), (float) (app.inA() * app.alpha()),
                app.headFixIn());
        drawCylinder(pose, buffers, origin, look, up, side, len,
                app.outWidth() * app.widthFactor(), app.outR(), app.outG(), app.outB(), (float) (app.outA() * app.alpha()),
                1.0);
    }

    /** 1.12.2 RendererRayGlow：按 blend_in / tile / blend_out 三段绘制光晕带。 */
    private static void drawGlow(PoseStack pose, MultiBufferSource buffers,
                                 Vec3 start, Vec3 look, Vec3 up, double len, RayAppearance app) {
        double width = app.glowWidth() * app.widthFactor();
        float alpha = (float) (app.glowAlpha() * app.alpha());
        if (alpha <= 0.001 || width <= 0.001) return;

        Vec3 s = start.add(look.scale(app.glowStartFix()));
        Vec3 e = start.add(look.scale(len + app.glowEndFix()));
        double total = e.subtract(s).length();
        if (total <= 0.001) return;

        double blend = Math.min(width, total * 0.45);
        Vec3 mid1 = s.add(look.scale(blend));
        Vec3 mid2 = e.add(look.scale(-blend));

        drawBoard(pose, buffers, app.blendIn(), s, mid1, up, width, 1f, 1f, 1f, alpha);
        drawBoard(pose, buffers, app.tile(), mid1, mid2, up, width, 1f, 1f, 1f, alpha);
        drawBoard(pose, buffers, app.blendOut(), mid2, e, up, width, 1f, 1f, 1f, alpha);
    }

    private static void drawBoard(PoseStack pose, MultiBufferSource buffers,
                                  ResourceLocation tex,
                                  Vec3 start, Vec3 end, Vec3 up, double width,
                                  float r, float g, float b, float a) {
        double half = width / 2;
        Vec3 v1 = start.add(up.scale(half));
        Vec3 v2 = start.add(up.scale(-half));
        Vec3 v3 = end.add(up.scale(-half));
        Vec3 v4 = end.add(up.scale(half));
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(ACRenderTypes.rayGlow(tex));
        vc.addVertex(m, (float) v1.x, (float) v1.y, (float) v1.z).setColor(r, g, b, a).setUv(0, 1);
        vc.addVertex(m, (float) v2.x, (float) v2.y, (float) v2.z).setColor(r, g, b, a).setUv(0, 0);
        vc.addVertex(m, (float) v3.x, (float) v3.y, (float) v3.z).setColor(r, g, b, a).setUv(1, 0);
        vc.addVertex(m, (float) v4.x, (float) v4.y, (float) v4.z).setColor(r, g, b, a).setUv(1, 1);
    }

    /** 1.12.2 RendererRayCylinder：端头 + 12 边柱 + 反向端头。 */
    private static void drawCylinder(PoseStack pose, MultiBufferSource buffers,
                                     Vec3 origin, Vec3 axX, Vec3 axY, Vec3 axZ, double len,
                                     double baseWidth, float r, float g, float b, float a,
                                     double headFix) {
        double width = baseWidth;
        if (a <= 0.001 || width <= 0.0001) return;
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(ACRenderTypes.rayCylinder());

        double offset = width * (1.0 - headFix);
        emitHead(vc, m, origin, axX, axY, axZ,
                offset, width * headFix, width, width, r, g, b, a);
        emitTube(vc, m, origin, axX, axY, axZ,
                width, len - width, width, width, r, g, b, a);
        emitHead(vc, m, origin, axX, axY, axZ,
                len + width - offset, -width * headFix, width, -width, r, g, b, a);
    }

    private static void emitQuad(VertexConsumer vc, Matrix4f m, Vec3 origin,
                                 Vec3 axX, Vec3 axY, Vec3 axZ,
                                 double ox, double sx, double sy, double sz,
                                 double[] lx, double[] ly, double[] lz,
                                 float r, float g, float b, float a) {
        for (int i = 0; i < 4; i++) {
            double x = ox + sx * lx[i];
            double y = sy * ly[i];
            double z = sz * lz[i];
            Vec3 p = origin.add(axX.scale(x)).add(axY.scale(y)).add(axZ.scale(z));
            vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
        }
    }

    private static void emitHead(VertexConsumer vc, Matrix4f m, Vec3 origin,
                                 Vec3 axX, Vec3 axY, Vec3 axZ,
                                 double ox, double sx, double sy, double sz,
                                 float r, float g, float b, float a) {
        double[] lx = new double[4], ly = new double[4], lz = new double[4];
        for (int i = 0; i < HEAD_DIV; i++) {
            double x0 = (double) i / HEAD_DIV;
            double x1 = (double) (i + 1) / HEAD_DIV;
            double y0 = Math.sqrt(x0);
            double y1 = Math.sqrt(x1);
            for (int j = 0; j < DIV; j++) {
                int k = (j + 1) % DIV;
                lx[0] = x0; ly[0] = y0 * SINS[j]; lz[0] = y0 * COSINES[j];
                lx[1] = x1; ly[1] = y1 * SINS[j]; lz[1] = y1 * COSINES[j];
                lx[2] = x1; ly[2] = y1 * SINS[k]; lz[2] = y1 * COSINES[k];
                lx[3] = x0; ly[3] = y0 * SINS[k]; lz[3] = y0 * COSINES[k];
                emitQuad(vc, m, origin, axX, axY, axZ, ox, sx, sy, sz, lx, ly, lz, r, g, b, a);
            }
        }
    }

    private static void emitTube(VertexConsumer vc, Matrix4f m, Vec3 origin,
                                 Vec3 axX, Vec3 axY, Vec3 axZ,
                                 double ox, double sx, double sy, double sz,
                                 float r, float g, float b, float a) {
        double[] lx = new double[4], ly = new double[4], lz = new double[4];
        for (int j = 0; j < DIV; j++) {
            int k = (j + 1) % DIV;
            lx[0] = 0; ly[0] = SINS[j]; lz[0] = COSINES[j];
            lx[1] = 1; ly[1] = SINS[j]; lz[1] = COSINES[j];
            lx[2] = 1; ly[2] = SINS[k]; lz[2] = COSINES[k];
            lx[3] = 0; ly[3] = SINS[k]; lz[3] = COSINES[k];
            emitQuad(vc, m, origin, axX, axY, axZ, ox, sx, sy, sz, lx, ly, lz, r, g, b, a);
        }
    }
}
