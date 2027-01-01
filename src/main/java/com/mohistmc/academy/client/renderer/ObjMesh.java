package com.mohistmc.academy.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Wavefront OBJ mesh with group (g) support for 1.12.2 multi-part block models. */
public final class ObjMesh {

    private final List<Face> faces = new ArrayList<>();
    private final Map<String, List<Face>> groups = new HashMap<>();

    private ObjMesh() {}

    public static ObjMesh load(ResourceLocation location) {
        var res = Minecraft.getInstance().getResourceManager().getResource(location);
        if (res.isEmpty()) return new ObjMesh();
        try (InputStream in = res.get().open();
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return parse(reader);
        } catch (IOException ignored) {
            return new ObjMesh();
        }
    }

    /** Parses Wavefront OBJ content; usable offline for automated regression tests. */
    public static ObjMesh parse(BufferedReader reader) {
        ObjMesh mesh = new ObjMesh();
        List<float[]> verts = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> norms = new ArrayList<>();
        String currentGroup = "default";
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] p = line.trim().split("\\s+");
                if (p.length == 0) continue;
                switch (p[0]) {
                    case "g" -> currentGroup = p.length > 1 ? p[1] : "default";
                    case "v" -> verts.add(new float[]{
                            Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                    case "vt" -> uvs.add(new float[]{
                            Float.parseFloat(p[1]), 1f - Float.parseFloat(p[2])});
                    case "vn" -> norms.add(new float[]{
                            Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                    case "f" -> {
                        int[][] idx = new int[p.length - 1][3];
                        for (int i = 1; i < p.length; i++) {
                            String[] parts = p[i].split("/");
                            idx[i - 1][0] = ref(parts, 0, verts.size());
                            idx[i - 1][1] = parts.length > 1 && !parts[1].isEmpty()
                                    ? ref(parts, 1, uvs.size()) : -1;
                            idx[i - 1][2] = parts.length > 2 && !parts[2].isEmpty()
                                    ? ref(parts, 2, norms.size()) : -1;
                        }
                        for (int i = 1; i < idx.length - 1; i++) {
                            mesh.addTriangle(verts, uvs, norms, idx[0], idx[i], idx[i + 1], currentGroup);
                        }
                    }
                    default -> { }
                }
            }
        } catch (IOException | NumberFormatException | ArrayIndexOutOfBoundsException ignored) {
            return mesh;
        }
        return mesh;
    }

    private static int ref(String[] parts, int i, int size) {
        int v = Integer.parseInt(parts[i]);
        return v > 0 ? v - 1 : size + v;
    }

    private void addTriangle(List<float[]> verts, List<float[]> uvs, List<float[]> norms,
                             int[] a, int[] b, int[] c, String group) {
        if (a[0] < 0 || a[0] >= verts.size() || b[0] < 0 || b[0] >= verts.size()
                || c[0] < 0 || c[0] >= verts.size()) return;
        float[] na = normal(a, b, c, verts, norms);
        float[] nb = normal(b, c, a, verts, norms);
        float[] nc = normal(c, a, b, verts, norms);
        float[] ua = uv(a, uvs), ub = uv(b, uvs), uc = uv(c, uvs);
        Face face = new Face(
                new float[]{verts.get(a[0])[0], verts.get(b[0])[0], verts.get(c[0])[0]},
                new float[]{verts.get(a[0])[1], verts.get(b[0])[1], verts.get(c[0])[1]},
                new float[]{verts.get(a[0])[2], verts.get(b[0])[2], verts.get(c[0])[2]},
                new float[]{ua[0], ub[0], uc[0]},
                new float[]{ua[1], ub[1], uc[1]},
                new float[]{na[0], nb[0], nc[0]},
                new float[]{na[1], nb[1], nc[1]},
                new float[]{na[2], nb[2], nc[2]});
        faces.add(face);
        groups.computeIfAbsent(group, k -> new ArrayList<>()).add(face);
    }

    private static float[] normal(int[] a, int[] b, int[] c, List<float[]> verts, List<float[]> norms) {
        if (a[2] >= 0 && a[2] < norms.size()) return norms.get(a[2]);
        float[] v0 = verts.get(a[0]), v1 = verts.get(b[0]), v2 = verts.get(c[0]);
        float ux = v1[0] - v0[0], uy = v1[1] - v0[1], uz = v1[2] - v0[2];
        float vx = v2[0] - v0[0], vy = v2[1] - v0[1], vz = v2[2] - v0[2];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        return len > 0 ? new float[]{nx / len, ny / len, nz / len} : new float[]{0, 1, 0};
    }

    private static float[] uv(int[] idx, List<float[]> uvs) {
        if (idx[1] >= 0 && idx[1] < uvs.size()) return uvs.get(idx[1]);
        return new float[]{0, 0};
    }

    public void render(VertexConsumer consumer, PoseStack.Pose pose, int light, int overlay) {
        renderFaces(faces, consumer, pose, light, overlay);
    }

    /** 1.12.2 ObjLegacyRender.renderPart：只绘制指定 g 分组。 */
    public void renderPart(VertexConsumer consumer, PoseStack.Pose pose, int light, int overlay, String group) {
        List<Face> part = groups.get(group);
        if (part != null) renderFaces(part, consumer, pose, light, overlay);
    }

    private static void renderFaces(List<Face> list, VertexConsumer consumer, PoseStack.Pose pose,
                                    int light, int overlay) {
        for (Face face : list) {
            for (int i = 0; i < 3; i++) {
                consumer.addVertex(pose, face.x()[i], face.y()[i], face.z()[i])
                        .setColor(255, 255, 255, 255)
                        .setUv(face.u()[i], face.v()[i])
                        .setOverlay(overlay)
                        .setLight(light)
                        .setNormal(pose, face.nx()[i], face.ny()[i], face.nz()[i]);
            }
        }
    }

    public Set<String> partNames() {
        return groups.keySet();
    }

    public boolean isEmpty() {
        return faces.isEmpty();
    }

    public int triangleCount() {
        return faces.size();
    }

    public int partTriangleCount(String group) {
        List<Face> part = groups.get(group);
        return part == null ? 0 : part.size();
    }

    private record Face(float[] x, float[] y, float[] z,
                        float[] u, float[] v,
                        float[] nx, float[] ny, float[] nz) {}
}
