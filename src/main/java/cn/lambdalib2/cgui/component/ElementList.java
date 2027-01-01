package cn.lambdalib2.cgui.component;

import cn.lambdalib2.cgui.Widget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Vertical element list mapped from 1.12.2 LambdaLib2 CGUI.
 * Elements are stacked from the top of the owner widget and shifted by progress;
 * the owner widget clips its children while this component is attached.
 */
public class ElementList extends CGUIComponent {

    private final List<Widget> items = new ArrayList<>();
    private final List<Double> baseY = new ArrayList<>();
    private double contentHeight;
    private double progress;

    public void addWidget(Widget child) {
        if (child == null || widget == null) return;
        double y = contentHeight;
        items.add(child);
        baseY.add(y);
        contentHeight += child.transform().effectiveHeight();
        child.transform().x = 0;
        child.transform().y = y - progress;
        child.name = "el_" + items.size();
        widget.addWidget(child);
    }

    public double getContentHeight() {
        return contentHeight;
    }

    public double getMaxProgress() {
        double viewHeight = widget == null || widget.transform() == null
                ? 0 : widget.transform().effectiveHeight();
        return Math.max(0, contentHeight - viewHeight);
    }

    public double getProgress() {
        return progress;
    }

    public void setProgress(int p) {
        setProgress((double) p);
    }

    public void setProgress(double p) {
        progress = Math.clamp(p, 0, getMaxProgress());
        for (int i = 0; i < items.size(); i++) {
            items.get(i).transform().y = baseY.get(i) - progress;
        }
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Rendering and clipping are handled by Widget.draw for the owner widget.
    }

    /** Copies the empty list state; runtime rows are rebuilt after the copy is mounted. */
    @Override
    public ElementList copy() {
        ElementList c = new ElementList();
        copyShared(c);
        return c;
    }
}
