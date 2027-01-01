package cn.lambdalib2.cgui.component;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.CGUIComponent;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Textured quad component, directly mapped from 1.12.2 CGUI XML. */
public class DrawTexture extends CGUIComponent {

    public ResourceLocation texture;
    public int color = 0xFFFFFFFF;
    public boolean writeDepth = true;
    public boolean doesUseUV = false;
    public float u = 0, v = 0;
    public int texWidth = 0, texHeight = 0;
    /** UV slice size; defaults to the full texture when unset (1.12.2 atlas rows). */
    public int uWidth = 0, vHeight = 0;
    public int depthTestMode = 0;

    public DrawTexture() {}

    public DrawTexture(Widget widget) {
        super(widget);
    }

    public DrawTexture setColor(int argb) {
        this.color = argb;
        return this;
    }

    public DrawTexture setTexture(ResourceLocation texture) {
        this.texture = texture;
        return this;
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (widget == null || widget.transform() == null) return;
        Transform t = widget.transform();
        int w = (int) Math.round(t.width);
        int h = (int) Math.round(t.height);
        if (w <= 0 || h <= 0) return;
        if (texture == null) {
            // 1.12.2 DrawTexture with a null texture paints a solid color block (e.g. category lines).
            if ((color >>> 24) != 0) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                graphics.fill(0, 0, w, h, color);
            }
            return;
        }

        int tintColor = color;
        Tint tint = widget.getComponent(Tint.class);
        if (tint != null && tint.affectTexture && (tint.effectiveColor() >>> 24) != 0) {
            tintColor = tint.effectiveColor();
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(
                ((tintColor >> 16) & 0xFF) / 255f,
                ((tintColor >> 8) & 0xFF) / 255f,
                (tintColor & 0xFF) / 255f,
                ((tintColor >> 24) & 0xFF) / 255f);
        if (doesUseUV && texWidth > 0 && texHeight > 0) {
            int uw = uWidth > 0 ? uWidth : texWidth;
            int vh = vHeight > 0 ? vHeight : texHeight;
            graphics.blit(texture, 0, 0, w, h, u, v, uw, vh, texWidth, texHeight);
        } else {
            graphics.blit(texture, 0, 0, w, h, 0, 0, w, h, Math.max(w, 1), Math.max(h, 1));
        }
        graphics.setColor(1f, 1f, 1f, 1f);
    }

    @Override
    public DrawTexture copy() {
        DrawTexture c = new DrawTexture();
        copyShared(c);
        c.texture = texture;
        c.color = color;
        c.writeDepth = writeDepth;
        c.doesUseUV = doesUseUV;
        c.u = u;
        c.v = v;
        c.texWidth = texWidth;
        c.texHeight = texHeight;
        c.uWidth = uWidth;
        c.vHeight = vHeight;
        c.depthTestMode = depthTestMode;
        return c;
    }
}
