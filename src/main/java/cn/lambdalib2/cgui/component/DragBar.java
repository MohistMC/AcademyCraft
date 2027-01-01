package cn.lambdalib2.cgui.component;

import cn.lambdalib2.cgui.Widget;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Draggable value bar, mapped from 1.12.2 LambdaLib2 CGUI XML.
 * In 1.12.2, lower/upper are the thumb's coordinates along its axis relative
 * to the parent widget, and the widget's Transform position follows value.
 */
public class DragBar extends CGUIComponent {

    public double lower = 0;
    public double upper = 1;
    public String axis = "y";
    public boolean axisExplicit = false;
    public double value = 0;

    private double dragStartMouse;
    private double dragStartValue;

    public boolean isVertical() {
        return "y".equalsIgnoreCase(axis);
    }

    public void setValue(double value) {
        this.value = Math.clamp(value, lower, upper);
        syncTransform();
    }

    public double getRatio() {
        return upper <= lower ? 0 : (value - lower) / (upper - lower);
    }

    public double getProgress() {
        return getRatio();
    }

    public void setProgress(double progress) {
        setValue(lower + (upper - lower) * Math.clamp(progress, 0, 1));
    }

    /** Moves the widget along its axis so the DrawTexture thumb follows the value. */
    public void syncTransform() {
        Widget owner = widget;
        Transform t = owner == null ? null : owner.transform();
        if (t == null) return;
        if (isVertical()) t.y = value;
        else t.x = value;
    }

    public void beginDrag(double mouseX, double mouseY) {
        dragStartMouse = isVertical() ? mouseY : mouseX;
        dragStartValue = value;
    }

    public void dragTo(double mouseX, double mouseY) {
        double current = isVertical() ? mouseY : mouseX;
        setValue(dragStartValue + (current - dragStartMouse));
    }

    /** Value-only component: the 1.12.2 XML DrawTexture renders the track and thumb. */
    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public DragBar copy() {
        DragBar c = new DragBar();
        copyShared(c);
        c.lower = lower;
        c.upper = upper;
        c.axis = axis;
        c.axisExplicit = axisExplicit;
        c.value = value;
        return c;
    }
}
