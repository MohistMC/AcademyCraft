package cn.lambdalib2.cgui.component;

import net.minecraft.client.gui.GuiGraphics;

/** Hover/idle tint overlay, directly mapped from 1.12.2 CGUI XML. */
public class Tint extends CGUIComponent {

    public int idleColor = 0x00000000;
    public int hoverColor = 0x00000000;
    public boolean affectTexture = true;

    /** Returns the tint color to modulate a sibling DrawTexture, or null if overlay mode. */
    public int effectiveColor() {
        return widget != null && widget.isHovered() ? hoverColor : idleColor;
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 1.12.2 Tint with affectTexture=true modulates the DrawTexture color instead
        // of painting an extra opaque-ish rectangle on top of the widget.
        if (affectTexture || widget == null || widget.transform() == null) return;
        int color = effectiveColor();
        if ((color >>> 24) == 0) return;
        Transform t = widget.transform();
        graphics.fill(0, 0, (int) Math.round(t.width), (int) Math.round(t.height), color);
    }

    @Override
    public Tint copy() {
        Tint c = new Tint();
        copyShared(c);
        c.idleColor = idleColor;
        c.hoverColor = hoverColor;
        c.affectTexture = affectTexture;
        return c;
    }
}
