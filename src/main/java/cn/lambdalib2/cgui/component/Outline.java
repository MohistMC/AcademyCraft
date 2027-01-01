package cn.lambdalib2.cgui.component;

import net.minecraft.client.gui.GuiGraphics;

/** Outline component, mapped from 1.12.2 CGUI XML. */
public class Outline extends CGUIComponent {

    public int lineWidth = 1;
    public int color = 0xFF00BCD4;

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (widget == null || widget.transform() == null || lineWidth <= 0) return;
        Transform t = widget.transform();
        int w = (int) Math.round(t.width);
        int h = (int) Math.round(t.height);
        graphics.fill(0, 0, w, lineWidth, color);
        graphics.fill(0, h - lineWidth, w, h, color);
        graphics.fill(0, 0, lineWidth, h, color);
        graphics.fill(w - lineWidth, 0, w, h, color);
    }

    @Override
    public Outline copy() {
        Outline c = new Outline();
        copyShared(c);
        c.lineWidth = lineWidth;
        c.color = color;
        return c;
    }
}
