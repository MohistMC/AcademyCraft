package cn.lambdalib2.cgui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Alpha-blended texture drawing helper for CGUI screens. */
@OnlyIn(Dist.CLIENT)
public final class CGuiRenderUtils {

    private CGuiRenderUtils() {}

    public static void blitTranslucent(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int h) {
        blitTranslucent(g, tex, x, y, w, h, 0, 0, 1, 1);
    }

    public static void blitTranslucent(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int h,
                                       float u0, float v0, float u1, float v1) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int texW = (int) ((u1 - u0) > 0.0001f ? w / (u1 - u0) : w);
        int texH = (int) ((v1 - v0) > 0.0001f ? h / (v1 - v0) : h);
        int uOff = (int) (u0 * texW);
        int vOff = (int) (v0 * texH);
        g.blit(tex, x, y, uOff, vOff, w, h, texW, texH);
    }
}
