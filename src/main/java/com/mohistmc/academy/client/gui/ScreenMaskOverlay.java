package com.mohistmc.academy.client.gui;
import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import com.mojang.blaze3d.systems.RenderSystem;

/**
 * 屏幕遮罩特效 —— 能力激活时屏幕染上淡蓝色，超载时染红色，平滑渐变过渡。
 */
@OnlyIn(Dist.CLIENT)
public class ScreenMaskOverlay extends AuxGui {
    public static final ScreenMaskOverlay INSTANCE = new ScreenMaskOverlay();
    static { AuxGuiHandler.register(INSTANCE); }


    private static final ResourceLocation TEX_MASK =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/effects/screen_mask.png");

    private static final float CHANGE_PER_SEC = 1.0f;

    private static final float[] COLOR_ACTIVE = {0.0f, 0.75f, 1.0f};
    private static final float ACTIVE_ALPHA = 0.24f;

    private static final float[] COLOR_OVERLOAD = {208 / 255f, 20 / 255f, 20 / 255f};
    private static final float OVERLOAD_ALPHA = 0.67f;

    private static double r, g, b, a;
    private static long lastFrame;

    public void draw(GuiGraphics graphics, int w, int h, float partialTick) {

        HudLayoutConfig.Element layout = HudLayoutConfig.get("mask");
        if (!layout.enabled) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.options.hideGui) return;

        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (!data.hasAbility()) return;

        // 目标颜色与透明度
        float[] target;
        float targetA;
        if (data.getCurrentOverload() >= data.getMaxOverload() && data.getMaxOverload() > 0) {
            target = COLOR_OVERLOAD;
            targetA = OVERLOAD_ALPHA;
        } else if (data.isAbilityActive()) {
            target = COLOR_ACTIVE;
            targetA = ACTIVE_ALPHA;
        } else {
            target = null;
            targetA = 0;
        }

        long now = System.currentTimeMillis();
        long dt = lastFrame == 0 ? 0 : now - lastFrame;
        lastFrame = now;

        if (target == null) {
            if (a != 0) {
                // 逐渐淡出
                r = balanceTo(r, 0, dt);
                g = balanceTo(g, 0, dt);
                b = balanceTo(b, 0, dt);
                a = balanceTo(a, 0, dt);
            }
        } else {
            r = balanceTo(r, target[0], dt);
            g = balanceTo(g, target[1], dt);
            b = balanceTo(b, target[2], dt);
            a = balanceTo(a, targetA, dt);
        }

        if (a <= 0.005) {
            r = g = b = 0;
            return;
        }

        GuiGraphics gg = graphics;
        // 与 Return BackgroundMask 一致：setShaderColor 调制 + 开启混合保留纹理 alpha
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // 1.21.1 GuiGraphics uses vertex color, not RenderSystem.setShaderColor.
        gg.setColor((float) r, (float) g, (float) b, (float) a);
        gg.blit(TEX_MASK, 0, 0, w, h, 0, 0, 512, 288, 512, 288);
        gg.setColor(1, 1, 1, 1);
    }

    private static double balanceTo(double from, double to, long dt) {
        double delta = to - from;
        delta = Math.signum(delta) * Math.min(Math.abs(delta), dt / 1000.0 * CHANGE_PER_SEC);
        return from + delta;
    }
}
