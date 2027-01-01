package cn.lambdalib2.cgui.component;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Simple progress bar component, mapped from 1.12.2 CGUI XML. */
public class ProgressBar extends CGUIComponent {

    public double lower = 0;
    public double upper = 1;
    public String dir = "RIGHT";
    public boolean illustrating = false;
    public double progress = 0;
    public int color = 0xFF00BCD4;

    public double getRatio() {
        if (upper <= lower) return 0;
        return Math.clamp((progress - lower) / (upper - lower), 0, 1);
    }

    /**
     * Filled rectangle in widget-local coordinates, matching 1.12.2 ProgressBar:
     * RIGHT = [0, w*p], LEFT = [w*(1-p), w], UP = [h*(1-p), h], DOWN = [0, h*p].
     */
    public int[] bounds() {
        Transform t = widget == null ? null : widget.transform();
        if (t == null) return new int[4];
        int w = (int) Math.round(t.width);
        int h = (int) Math.round(t.height);
        double ratio = getRatio();
        if ("UP".equalsIgnoreCase(dir) || "DOWN".equalsIgnoreCase(dir)) {
            int fh = (int) Math.round(h * ratio);
            int y0 = "UP".equalsIgnoreCase(dir) ? h - fh : 0;
            return new int[]{0, y0, w, y0 + fh};
        }
        int fw = (int) Math.round(w * ratio);
        int x0 = "LEFT".equalsIgnoreCase(dir) ? w - fw : 0;
        return new int[]{x0, 0, x0 + fw, h};
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (widget == null || widget.transform() == null) return;
        int[] b = bounds();
        graphics.fill(b[0], b[1], b[2], b[3], color);
        if (illustrating) {
            graphics.drawString(Minecraft.getInstance().font,
                    (int) Math.round(getRatio() * 100) + "%", 2, 2, 0xFFFFFFFF, false);
        }
    }

    @Override
    public ProgressBar copy() {
        ProgressBar c = new ProgressBar();
        copyShared(c);
        c.lower = lower;
        c.upper = upper;
        c.dir = dir;
        c.illustrating = illustrating;
        c.progress = progress;
        c.color = color;
        return c;
    }
}
