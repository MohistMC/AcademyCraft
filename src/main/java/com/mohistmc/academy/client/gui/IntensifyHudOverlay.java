package com.mohistmc.academy.client.gui;

import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.SubArc2D;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 1.12.2 CurrentChargingHUD 1:1 移植（BodyIntensify 的全屏蓄力 HUD）：
 * - 蓄力开始：黑色遮罩 + em_intensify_mask 蓝色遮罩 0.5s 淡入，
 *   屏幕中心周围生成 5-7 条 2D 电弧（phi 0.84..0.96，size 25..30，life 233333）。
 * - 释放：startBlend(performed) —— performed 且第一人称时额外生成 10-15 条电弧
 *   （phi 0.6..1，size 35..40，life 25，switchRate 0.2），0.2s 淡出后 1s 移除。
 * - 中断/失败：startBlend(false)，仅淡出。
 */
public class IntensifyHudOverlay extends AuxGui {

    public static final IntensifyHudOverlay INSTANCE = new IntensifyHudOverlay();
    static {
        AuxGuiHandler.register(INSTANCE);
    }

    private static final ResourceLocation MASK_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/em_intensify_mask.png");
    private static final int MASK_W = 1923;
    private static final int MASK_H = 1080;
    private static final ResourceLocation[] ARC_TEXTURES = new ResourceLocation[10];
    private static final int ARC_W = 119;
    private static final int ARC_H = 109;

    static {
        for (int i = 0; i < ARC_TEXTURES.length; i++) {
            ARC_TEXTURES[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/arcs/" + i + ".png");
        }
    }

    /** 1.12.2 BLEND_TIME = 0.5s, BLEND_OUT_TIME = 0.2s */
    private static final long BLEND_TIME = 500;
    private static final long BLEND_OUT_TIME = 200;

    private static final RandomSource RAND = RandomSource.create();

    private static final List<SubArc2D> arcs = new ArrayList<>();
    private static long activeAt = -1;
    private static long blendAt = -1;
    private static long lastTickMs = 0;

    private IntensifyHudOverlay() {
    }

    /** 由 SyncChargingStatePacket 调用：body_intensify 开始蓄力时激活 HUD。 */
    public static void onChargingState(int ticks, String skillId) {
        if ("body_intensify".equals(skillId) && ticks >= 0 && activeAt < 0) {
            start();
        }
    }

    private static void start() {
        long now = System.currentTimeMillis();
        activeAt = now;
        blendAt = -1;
        lastTickMs = now;
        arcs.clear();

        int gen = 5 + RAND.nextInt(3);
        while (gen-- > 0) {
            double phi = 0.84 + RAND.nextDouble() * 0.12;
            double theta = RAND.nextDouble() * Math.PI * 2;
            double size = 25 + RAND.nextDouble() * 5;
            arcs.add(new SubArc2D(phi * Math.sin(theta), phi * Math.cos(theta), ARC_TEXTURES.length)
                    .setSize(size).setFrameRate(0.3).setSwitchRate(0.0).setLife(233333));
        }
    }

    /** 1.12.2 startBlend(regen)：释放(成功/失败)与中断时调用。 */
    public static void startBlend(boolean regen) {
        if (activeAt < 0) {
            return;
        }
        blendAt = System.currentTimeMillis();
        arcs.clear();

        if (regen && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            int gen = 10 + RAND.nextInt(6);
            while (gen-- > 0) {
                double phi = 0.6 + RAND.nextDouble() * 0.4;
                double theta = RAND.nextDouble() * Math.PI * 2;
                double size = 35 + RAND.nextDouble() * 5;
                arcs.add(new SubArc2D(phi * Math.sin(theta), phi * Math.cos(theta), ARC_TEXTURES.length)
                        .setSize(size).setFrameRate(0.3).setSwitchRate(0.2).setLife(25));
            }
        }
    }

    private static void reset() {
        activeAt = -1;
        blendAt = -1;
        arcs.clear();
    }

    @Override
    public void draw(GuiGraphics graphics, int w, int h, float partialTick) {
        if (activeAt < 0) {
            return;
        }
        long now = System.currentTimeMillis();
        // 超时保护：60s 未结束自动复位
        if (now - activeAt > 60_000) {
            reset();
            return;
        }
        boolean blendingOut = blendAt >= 0;
        if (blendingOut && now - blendAt > 1000) {
            reset();
            return;
        }

        double mAlpha = blendingOut
                ? Math.max(0, 1.0 - (now - blendAt) / (double) BLEND_OUT_TIME)
                : Math.min((now - activeAt) / (double) BLEND_TIME, 1.0);

        // 20Hz 推进电弧动画（旧 AuxGui.onTick -> arcHandler.tick）
        if (lastTickMs == 0) {
            lastTickMs = now;
        }
        while (now - lastTickMs >= 50) {
            lastTickMs += 50;
            for (SubArc2D arc : arcs) {
                arc.tick();
            }
        }
        Iterator<SubArc2D> iter = arcs.iterator();
        while (iter.hasNext()) {
            if (iter.next().isDead()) {
                iter.remove();
            }
        }

        // Black Mask
        int maskAlpha = (int) (0.1 * mAlpha * 255.0) << 24;
        if (maskAlpha != 0) {
            graphics.fill(0, 0, w, h, maskAlpha);
        }
        graphics.flush();

        // Blue Mask
        drawStretch(graphics, MASK_TEXTURE, 0, 0, w, h, (float) mAlpha);

        // SubArc
        float arcAlpha = blendingOut ? 0.4f : 0.3f;
        for (SubArc2D arc : arcs) {
            if (!arc.isDraw()) {
                continue;
            }
            double x = w / 2.0 * arc.getX() - arc.getSize() / 2.0;
            double y = h / 2.0 * arc.getY() - arc.getSize() / 2.0;
            double size = arc.getSize();
            drawStretch(graphics, ARC_TEXTURES[arc.getTexId()],
                    (int) Math.round(x), (int) Math.round(y),
                    (int) Math.round(x + size), (int) Math.round(y + size), arcAlpha);
        }
    }

    /**
     * GUI 空间全区域纹理绘制（等价旧 HudUtils.rect 全 UV 拉伸）。
     * 走 GuiGraphics/RenderType.gui() 的 TRANSLUCENT_TRANSPARENCY，避免裸 Tesselator
     * 与 GuiGraphics 共享 BufferBuilder 冲突导致 alpha 纹理黑底。
     */
    private static void drawStretch(GuiGraphics graphics, ResourceLocation texture,
                                    int x1, int y1, int x2, int y2, float alpha) {
        int w = Math.max(1, x2 - x1);
        int h = Math.max(1, y2 - y1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0f, 1.0f, 1.0f, alpha);
        graphics.blit(texture, x1, y1, w, h, 0f, 0f, 1, 1, 1, 1);
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
