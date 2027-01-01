package com.mohistmc.academy.client.gui;

import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;
import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2 WaveEffectUI 1:1（VecDeviation 0.2/100/1.4、VecReflection 0.4/110/1.6）：
 * 全屏随机涟漪，life 1.5~2.5s、size (0.8~1.2)*avgSize + 20*age、
 * alpha=maxAlpha*(age/life<.2? age/(.2*life) : <.5? 1 : 1-(prog-.5)/.5)。
 * 旧 vm_wave.glsl 自定义 shader 以 glow_circle 纹理 + 常规透明度混合近似。
 */
public class VecWaveHudOverlay extends AuxGui {

    public static final VecWaveHudOverlay INSTANCE = new VecWaveHudOverlay();
    static {
        AuxGuiHandler.register(INSTANCE);
    }

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/effects/glow_circle.png");
    private static final RandomSource RAND = RandomSource.create();

    private record Ripple(float life, double x, double y, double age, float size) {
    }

    private final List<Ripple> ripples = new ArrayList<>();
    private float maxAlpha;
    private float avgSize;
    private float intensity;
    private long lastMs = -1;

    private VecWaveHudOverlay() {
    }

    /** 0=关闭, 1=VecDeviation, 3=VecReflection（与 VmEffectPacket.KIND_WAVE_UI extra 一致）。 */
    public static void setMode(int mode) {
        INSTANCE.configure(switch (mode) {
            case 1 -> new float[]{0.2f, 100f, 1.4f};
            case 3 -> new float[]{0.4f, 110f, 1.6f};
            default -> null;
        });
    }

    private void configure(float[] params) {
        if (params == null) {
            maxAlpha = 0;
            intensity = 0;
            ripples.clear();
            lastMs = -1;
        } else {
            maxAlpha = params[0];
            avgSize = params[1];
            intensity = params[2];
            lastMs = System.currentTimeMillis();
        }
    }

    @Override
    public void draw(GuiGraphics graphics, int w, int h, float partialTick) {
        if (maxAlpha <= 0) return;
        long now = System.currentTimeMillis();
        if (lastMs < 0) lastMs = now;
        double dt = Math.min((now - lastMs) / 1000.0, 0.1);
        lastMs = now;

        List<Ripple> next = new ArrayList<>();
        for (Ripple r : ripples) {
            double age = r.age() + dt;
            if (age < r.life()) next.add(new Ripple(r.life(), r.x(), r.y(), age, r.size()));
        }
        ripples.clear();
        ripples.addAll(next);
        if (RAND.nextFloat() < dt * intensity) {
            ripples.add(new Ripple(1.5f + RAND.nextFloat(), RAND.nextFloat() * w, RAND.nextFloat() * h,
                    0, (0.8f + RAND.nextFloat() * 0.4f) * avgSize));
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (Ripple r : ripples) {
            double prog = r.age() / r.life();
            float alpha = maxAlpha * (prog < 0.2 ? (float) (prog / 0.2)
                    : prog < 0.5 ? 1f : (float) (1 - (prog - 0.5) / 0.5));
            int size = Math.max(1, (int) Math.round(r.size() + r.age() * 20));
            graphics.setColor(1f, 1f, 1f, alpha);
            graphics.blit(TEXTURE, (int) Math.round(r.x() - size / 2.0),
                    (int) Math.round(r.y() - size / 2.0), size, size, 0f, 0f, 1, 1, 1, 1);
        }
        graphics.setColor(1f, 1f, 1f, 1f);
    }
}
