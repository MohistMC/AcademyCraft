package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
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
 * 第三人称在玩家本地空间 (0, 1.8, -1) 并随俯仰旋转（近似）。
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

    private RailgunHandEffect() {
    }

    public static void start() {
        startMs = System.currentTimeMillis();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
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
        boolean firstPerson = mc.options.getCameraType().isFirstPerson();

        // billboard 四个角的本地空间坐标 + 世界原点
        Vector3f[] corners = new Vector3f[4];
        Vec3 origin;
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
            Quaternionf camRot = event.getCamera().rotation();
            for (Vector3f c : corners) camRot.transform(c);
            origin = event.getCamera().getPosition();
        } else {
            // 玩家本地空间：yaw 旋转 + (0,1.8,-1) + 俯仰旋转（旧 glRotated(-pitch)）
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
        }

        drawBillboard(TEXTURES[frame], corners, origin);
    }

    private static void drawBillboard(ResourceLocation texture, Vector3f[] corners, Vec3 origin) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorTexLightmapShader);
        RenderSystem.setShaderTexture(0, texture);

        BufferBuilder bb = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
        float[][] uvs = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        for (int i = 0; i < 4; i++) {
            Vector3f c = corners[i];
            bb.addVertex((float) origin.x + c.x, (float) origin.y + c.y, (float) origin.z + c.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(uvs[i][0], uvs[i][1])
                    .setLight(0xF000F0);
        }
        BufferUploader.drawWithShader(bb.buildOrThrow());

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
