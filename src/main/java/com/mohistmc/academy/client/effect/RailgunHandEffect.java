package com.mohistmc.academy.client.effect;

import cn.lambdalib2.util.ViewOptimize;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.EffectRenderStage;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 1.12.2 RailgunHandEffect：railgun 蓄力时在手部播放 arc_burst 序列帧 billboard。
 * 40 帧，每帧 40ms（总 1600ms）。
 * 第一人称在相机空间偏移 (0, cos(pitch)*eyeHeight, sin(pitch)*eyeHeight) + (.26, -.15, -.24)，scale 0.4；
 * 第三人称经 ViewOptimize 视角修正后在玩家本地空间 (0, 1.8, -1) 并随俯仰旋转。
 */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class RailgunHandEffect {

    private static final double PER_FRAME_MS = 40.0;
    private static final int COUNT = 40;
    private static final long TOTAL_MS = (long) (PER_FRAME_MS * COUNT);

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[COUNT];

    static {
        for (int i = 0; i < COUNT; i++) {
            TEXTURES[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/arc_burst/" + i + ".png");
        }
    }

    private static long startMs = -1;
    private static MultiBufferSource.BufferSource buffers;

    private RailgunHandEffect() {
    }

    public static void start() {
        startMs = System.currentTimeMillis();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        if (startMs < 0) return;

        long elapsed = System.currentTimeMillis() - startMs;
        if (elapsed >= TOTAL_MS) {
            startMs = -1;
            return;
        }
        int frame = (int) (elapsed / PER_FRAME_MS);

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        float pitch = player.getXRot();
        boolean firstPerson = ViewOptimize.isFirstPerson(() -> player);

        Vector3f[] corners = new Vector3f[4];
        Vec3 origin;
        boolean cameraSpace;
        if (firstPerson) {
            float pitchRad = pitch * Mth.DEG_TO_RAD;
            float eh = player.getEyeHeight();
            float ox = 0.26f;
            float oy = Mth.cos(pitchRad) * eh - 0.15f;
            float oz = Mth.sin(pitchRad) * eh - 0.24f;
            corners[0] = new Vector3f(ox - 0.4f, oy - 0.4f, oz);
            corners[1] = new Vector3f(ox - 0.4f, oy + 0.4f, oz);
            corners[2] = new Vector3f(ox + 0.4f, oy + 0.4f, oz);
            corners[3] = new Vector3f(ox + 0.4f, oy - 0.4f, oz);
            origin = event.getCamera().getPosition();
            cameraSpace = true;
        } else {
            Quaternionf yawQ = new Quaternionf().rotationY(-player.getYRot() * Mth.DEG_TO_RAD);
            Quaternionf pitchQ = new Quaternionf().rotationX(pitch * Mth.DEG_TO_RAD);
            Vector3f base = new Vector3f(0, 1.8f, -1);
            yawQ.transform(base);
            pitchQ.transform(base);
            Vector3f axX = new Vector3f(1, 0, 0);
            yawQ.transform(axX);
            pitchQ.transform(axX);
            Vector3f axY = new Vector3f(0, 1, 0);
            yawQ.transform(axY);
            pitchQ.transform(axY);
            corners[0] = new Vector3f(base).fma(-1, axX).fma(-1, axY);
            corners[1] = new Vector3f(base).fma(-1, axX).fma(1, axY);
            corners[2] = new Vector3f(base).fma(1, axX).fma(1, axY);
            corners[3] = new Vector3f(base).fma(1, axX).fma(-1, axY);
            origin = player.position();
            cameraSpace = false;
        }

        drawBillboard(TEXTURES[frame], corners, origin, cameraSpace);
    }

    private static void drawBillboard(ResourceLocation texture, Vector3f[] corners,
                                      Vec3 origin, boolean cameraSpace) {
        if (buffers == null) {
            buffers = MultiBufferSource.immediate(new ByteBufferBuilder(256));
        }
        PoseStack pose = new PoseStack();
        // AFTER_LEVEL 的 modelViewMatrix 是纯相机旋转矩阵，因此相机空间顶点直接乘旋转；
        // 世界空间顶点需先减去相机位置再乘旋转。
        pose.mulPose(EffectRenderStage.cameraRotation());
        if (!cameraSpace) {
            Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            pose.translate(origin.x - cam.x, origin.y - cam.y, origin.z - cam.z);
        }
        VertexConsumer vc = buffers.getBuffer(ACRenderTypes.handBurst(texture));
        float[][] uvs = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        for (int i = 0; i < 4; i++) {
            Vector3f c = corners[i];
            vc.addVertex(pose.last().pose(), c.x, c.y, c.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(uvs[i][0], uvs[i][1])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(0xF000F0);
        }
        buffers.endBatch();
    }
}
