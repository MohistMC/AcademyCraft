package com.mohistmc.academy.client.block.entity.render;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.block.entity.CatEngineBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * 1.12.2 RenderCatEngine: 始终绘制的 1x1 吐司猫卡片, 面向相机绕水平轴自转,
 * 转速与本 tick 发电量 (thisTickGen) 成正比, 并带 0.03 格上下浮动。
 */
public class CatEngineRender implements BlockEntityRenderer<CatEngineBlockEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/block/cat_engine.png");

    /** 1.12.2 GameTimer 客户端时间 (毫秒, 暂停时不推进) 的起点偏移. */
    private static long storedTime;
    private static long timeLag;
    private static long beginTime;

    public CatEngineRender(BlockEntityRendererProvider.Context ctx) {
    }

    /** 1.12.2 GameTimer.getTime()*1000: 暂停时冻结的客户端毫秒时间. */
    public static long clientTimeMillis() {
        long now = System.currentTimeMillis();
        long raw;
        if (Minecraft.getInstance().isPaused()) {
            timeLag = now - storedTime;
            raw = storedTime;
        } else {
            storedTime = now - timeLag;
            raw = storedTime;
        }
        if (beginTime == 0) beginTime = raw;
        return raw - beginTime;
    }

    /** 1.12.2 RenderCatEngine: rotation += (time - lastRender) * thisTickGen * 1e-2; rotation %= 360. */
    public static double advanceRotation(double rotation, long timeMs, long lastRender, double tickGen) {
        if (lastRender != 0) {
            rotation += (timeMs - lastRender) * tickGen * 1e-2;
            rotation %= 360;
        }
        return rotation;
    }

    /** 1.12.2 RenderCatEngine: yaw = atan2(x, z) * 180 / PI, quad 再额外转 180 度面向相机. */
    public static double billboardYawDegrees(double dx, double dz) {
        return Math.atan2(dx, dz) * 180 / Math.PI;
    }

    /** 1.12.2 RenderCatEngine 浮动: 0.03 * sin(time(秒) * 0.006). */
    public static double bobOffset(double timeMs) {
        return 0.03 * Math.sin(timeMs / 1000.0 * 0.006);
    }

    @Override
    public void render(CatEngineBlockEntity engine, float partialTick, PoseStack pose, @NotNull MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        long time = clientTimeMillis();
        engine.rotation = advanceRotation(engine.rotation, time, engine.lastRender, engine.thisTickGen);
        engine.lastRender = time;

        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = engine.getBlockPos().getX() + 0.5 - camera.x;
        double dz = engine.getBlockPos().getZ() + 0.5 - camera.z;
        double yaw = billboardYawDegrees(dx, dz) + 180.0;

        pose.pushPose();
        pose.translate(0.5, bobOffset(time), 0.5);
        pose.mulPose(Axis.YP.rotationDegrees((float) yaw));
        pose.translate(0.0, 0.5, 0.0);
        pose.mulPose(Axis.XP.rotationDegrees((float) engine.rotation));
        pose.translate(-0.5, -0.5, 0.0);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        Matrix4f matrix = pose.last().pose();
        consumer.addVertex(matrix, 0f, 0f, 0f).setColor(255, 255, 255, 255).setUv(0f, 0f)
                .setOverlay(packedOverlay).setLight(packedLight).setNormal(0f, 0f, 1f);
        consumer.addVertex(matrix, 1f, 0f, 0f).setColor(255, 255, 255, 255).setUv(1f, 0f)
                .setOverlay(packedOverlay).setLight(packedLight).setNormal(0f, 0f, 1f);
        consumer.addVertex(matrix, 1f, 1f, 0f).setColor(255, 255, 255, 255).setUv(1f, 1f)
                .setOverlay(packedOverlay).setLight(packedLight).setNormal(0f, 0f, 1f);
        consumer.addVertex(matrix, 0f, 1f, 0f).setColor(255, 255, 255, 255).setUv(0f, 1f)
                .setOverlay(packedOverlay).setLight(packedLight).setNormal(0f, 0f, 1f);
        pose.popPose();
    }
}
