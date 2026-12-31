package cn.lambdalib2.cgui;

import cn.lambdalib2.cgui.component.DragBar;
import cn.lambdalib2.cgui.component.TextBox;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** CGUI runtime: renders a widget tree and routes input events. */
@OnlyIn(Dist.CLIENT)
public class CGui {

    public final WidgetContainer root = new WidgetContainer();
    public Widget focusedWidget;
    private Widget draggingWidget;

    public void addWidget(Widget widget) {
        root.addWidget(widget);
    }

    public void clear() {
        root.clearWidgets();
        focusedWidget = null;
        draggingWidget = null;
    }

    public Widget getWidget(String path) {
        return root.getWidget(path);
    }

    @OnlyIn(Dist.CLIENT)
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
                       double originX, double originY, double width, double height) {
        for (Widget child : root.children.values()) {
            child.draw(graphics, mouseX, mouseY, partialTick, originX, originY, width, height);
        }
    }

    public Widget hitTest(double mouseX, double mouseY, double originX, double originY,
                          double width, double height) {
        // 1.12.2 gtnTraverse: last (topmost drawn) widget under the mouse wins.
        Widget found = null;
        for (Widget child : root.children.values()) {
            Widget hit = child.hitTest(mouseX, mouseY, originX, originY, width, height);
            if (hit != null) found = hit;
        }
        return found;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, double originX, double originY,
                                double width, double height) {
        Widget target = hitTest(mouseX, mouseY, originX, originY, width, height);
        focusedWidget = null;
        if (target == null) return false;
        TextBox box = target.getComponent(TextBox.class);
        if (box != null && box.allowEdit) focusedWidget = target;
        if (button == 1 && target.rightClickHandler != null) {
            target.rightClickHandler.accept(button);
            return true;
        }
        // 1.12.2 CGUI LeftClickEvent bubbles from child widgets to the parent button.
        Widget clickable = null;
        if (button == 0) {
            for (Widget w = target; w != null; w = w.parent) {
                if (w.clickHandler != null) {
                    clickable = w;
                    break;
                }
            }
            if (clickable != null) clickable.clickHandler.run();
        }

        if (button == 0) {
            DragBar bar = target.getComponent(DragBar.class);
            // Clicking the track background jumps the thumb to that position and starts dragging.
            if (bar == null && clickable == null && box == null && target.parent != null) {
                for (Widget sibling : target.parent.children.values()) {
                    DragBar candidate = sibling.getComponent(DragBar.class);
                    if (candidate == null) continue;
                    double parentOrigin = candidate.isVertical() ? target.parent.absY : target.parent.absX;
                    double mouse = candidate.isVertical() ? mouseY : mouseX;
                    bar = candidate;
                    target = sibling;
                    candidate.setValue(mouse - parentOrigin);
                    break;
                }
            }
            if (target.dragHandler != null || bar != null) {
                draggingWidget = target;
                if (bar != null) bar.beginDrag(mouseX, mouseY);
            }
        }
        return true;
    }

    public void mouseDragged(double mouseX, double mouseY) {
        if (draggingWidget == null) return;
        DragBar bar = draggingWidget.getComponent(DragBar.class);
        if (bar != null) bar.dragTo(mouseX, mouseY);
        if (draggingWidget.dragHandler != null) draggingWidget.dragHandler.accept(mouseX, mouseY);
    }

    public void mouseReleased() {
        draggingWidget = null;
    }

    public Widget getDraggingWidget() {
        return draggingWidget;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focusedWidget == null) return false;
        TextBox box = focusedWidget.getComponent(TextBox.class);
        if (box == null || !box.allowEdit) return false;
        if (keyCode == 259 && !box.content.isEmpty()) { // GLFW BACKSPACE
            box.setContent(box.content.substring(0, box.content.length() - 1));
            return true;
        }
        if (keyCode == 257 || keyCode == 335) { // GLFW ENTER / KP_ENTER
            if (box.onSubmit != null) box.onSubmit.run();
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr, int modifiers) {
        if (focusedWidget == null) return false;
        TextBox box = focusedWidget.getComponent(TextBox.class);
        if (box == null || !box.allowEdit) return false;
        if (chr < 32 || box.content.length() >= box.maxLength) return false;
        box.setContent(box.content + chr);
        return true;
    }
}
