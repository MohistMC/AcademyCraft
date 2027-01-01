package com.mohistmc.academy.client.render;

import cn.lambdalib2.util.GameTimer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2 透明渲染通道（shouldRenderInPass(1)）在 1.21.1 中的统一实现。
 * 在 AFTER_LEVEL 阶段集中绘制所有 ACEffect 实体，按 effectOrder 排序并按
 * 环境亮度调暗，同时在 GameTimer 时间轴上回收已过期的本地特效。
 */
@EventBusSubscriber(modid = "academy", value = Dist.CLIENT)
public final class EffectRenderStage {

    private static final float NIGHT_FLOOR = 0.40f;
    private static final Matrix4f CAM_ROTATION = new Matrix4f();
    private static MultiBufferSource.BufferSource buffers;

    private EffectRenderStage() {}

    public static Matrix4f cameraRotation() {
        return CAM_ROTATION;
    }

    private static MultiBufferSource.BufferSource effectBuffers() {
        if (buffers == null) {
            buffers = MultiBufferSource.immediate(new ByteBufferBuilder(2048));
        }
        return buffers;
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            // 1.21.1 的阶段事件 poseStack 为单位矩阵，真正的相机旋转矩阵在 modelViewMatrix 中
            CAM_ROTATION.set(event.getModelViewMatrix());
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;

        CAM_ROTATION.set(event.getModelViewMatrix());
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 cam = event.getCamera().getPosition();
        double now = GameTimer.getPausableTime();

        for (Entity local : LocalEffectSpawner.localEffects()) {
            if (!local.isRemoved()) local.tick();
        }

        PoseStack pose = new PoseStack();
        pose.mulPose(CAM_ROTATION);
        MultiBufferSource.BufferSource source = effectBuffers();

        List<Entity> expired = null;
        List<Entity> effects = new ArrayList<>();
        for (Entity e : level.entitiesForRendering()) {
            if (e instanceof ACEffect fx) {
                if (fx.effectExpired(now)) {
                    if (expired == null) expired = new ArrayList<>();
                    expired.add(e);
                } else {
                    effects.add(e);
                }
            }
        }

        if (effects.size() > 1) {
            effects.sort((a, b) -> Integer.compare(order(a, cam), order(b, cam)));
        }

        float dim = ambientFactor(level, cam, pt);
        if (dim < 1.0f) RenderSystem.setShaderColor(dim, dim, dim, 1.0f);

        boolean drawn = false;
        for (Entity e : effects) {
            double sx = Mth.lerp(pt, e.xOld, e.getX());
            double sy = Mth.lerp(pt, e.yOld, e.getY());
            double sz = Mth.lerp(pt, e.zOld, e.getZ());
            pose.pushPose();
            try {
                pose.translate(sx - cam.x, sy - cam.y, sz - cam.z);
                EffectDrawers.draw(e, new EffectDrawCtx(pt, cam, pose, source));
            } finally {
                pose.popPose();
            }
            drawn = true;
        }
        if (drawn) source.endBatch();
        if (dim < 1.0f) RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (expired != null) {
            for (Entity e : expired) e.discard();
        }
        LocalEffectSpawner.localEffects().removeIf(Entity::isRemoved);
    }

    public static int order(Entity entity, Vec3 cam) {
        return entity instanceof ACEffect fx ? fx.effectOrder(cam) : 0;
    }

    public static void onLevelUnload() {
        LocalEffectSpawner.clear();
    }

    /** 1.12.2 夜间特效亮度下限：白天 1.0，夜间不低于 0.40。 */
    private static float ambientFactor(ClientLevel level, Vec3 cam, float pt) {
        BlockPos bp = BlockPos.containing(cam);
        float sky = level.getLightEngine().getLayerListener(LightLayer.SKY).getLightValue(bp) / 15.0f
                * (1.0f - level.getSkyDarken(pt));
        float block = level.getLightEngine().getLayerListener(LightLayer.BLOCK).getLightValue(bp) / 15.0f;
        float env = Math.max(sky, block);
        return NIGHT_FLOOR + (1.0f - NIGHT_FLOOR) * env;
    }
}
