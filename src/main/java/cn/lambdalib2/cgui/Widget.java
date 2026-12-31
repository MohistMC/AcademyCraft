package cn.lambdalib2.cgui;

import cn.lambdalib2.cgui.component.CGUIComponent;
import cn.lambdalib2.cgui.component.DragBar;
import cn.lambdalib2.cgui.component.ElementList;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.component.Transform;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Widget tree node, 1.12.2 CGUI API compatibility layer. */
@OnlyIn(Dist.CLIENT)
public class Widget {

    public String name;
    public Widget parent;
    public final Map<String, Widget> children = new LinkedHashMap<>();
    public final List<CGUIComponent> components = new ArrayList<>();

    public boolean hovered = false;
    public boolean focused = false;
    public Runnable clickHandler;
    public Consumer<Integer> rightClickHandler;
    public Consumer<Widget> frameHandler;
    public BiConsumer<Double, Double> dragHandler;

    /** Absolute origin computed during the last render pass. */
    public double absX, absY;

    public Widget() {
        this("");
    }

    public Widget(String name) {
        this.name = name;
        addComponent(new Transform());
    }

    public Transform transform() {
        return getComponent(Transform.class);
    }

    public Widget addWidget(Widget child) {
        child.parent = this;
        children.put(child.name, child);
        return child;
    }

    /** Deep-copies this widget subtree (old CGUI Widget.copy API). */
    public Widget copy() {
        Widget copy = new Widget(name);
        Transform src = transform();
        Transform dst = copy.transform();
        if (src != null && dst != null) {
            dst.width = src.width;
            dst.height = src.height;
            dst.x = src.x;
            dst.y = src.y;
            dst.pivotX = src.pivotX;
            dst.pivotY = src.pivotY;
            dst.scale = src.scale;
            dst.doesDraw = src.doesDraw;
            dst.doesListenKey = src.doesListenKey;
            dst.alignWidth = src.alignWidth;
            dst.alignHeight = src.alignHeight;
        }
        for (CGUIComponent c : components) {
            if (c instanceof Transform) continue;
            try {
                CGUIComponent cc = c.getClass().getDeclaredConstructor().newInstance();
                for (Field f : c.getClass().getFields()) {
                    f.set(cc, f.get(c));
                }
                cc.widget = copy;
                copy.components.add(cc);
            } catch (ReflectiveOperationException ignored) {
            }
        }
        for (Widget child : children.values()) copy.addWidget(child.copy());
        return copy;
    }

    public Widget child(String name) {
        return children.get(name);
    }

    public Widget getWidget(String path) {
        if (path == null || path.isEmpty()) return this;
        String[] parts = path.split("/");
        Widget current = this;
        for (String part : parts) {
            if (current == null) return null;
            current = current.children.get(part);
        }
        return current;
    }

    public void removeWidget(String name) {
        children.remove(name);
    }

    public void clearWidgets() {
        children.clear();
    }

    /** Removes all non-Transform components (keeps the widget's Transform). */
    public void clearComponents() {
        components.removeIf(c -> !(c instanceof Transform));
    }

    public <T extends CGUIComponent> T addComponent(T component) {
        if (component.widget == null) component.widget = this;
        if (component instanceof Transform) {
            for (int i = 0; i < components.size(); i++) {
                if (components.get(i) instanceof Transform) {
                    components.set(i, component);
                    return component;
                }
            }
        }
        components.add(component);
        return component;
    }

    @SuppressWarnings("unchecked")
    public <T extends CGUIComponent> T getComponent(Class<T> cls) {
        for (CGUIComponent c : components) {
            if (cls.isInstance(c)) return (T) c;
        }
        return null;
    }

    public void removeComponent(Class<? extends CGUIComponent> cls) {
        components.removeIf(cls::isInstance);
    }

    public boolean isHovered() { return hovered; }
    public boolean isFocused() { return focused; }
    public void listenClick(Runnable handler) { this.clickHandler = handler; }
    public void listenRightClick(Consumer<Integer> handler) { this.rightClickHandler = handler; }
    public void listenFrame(Consumer<Widget> handler) { this.frameHandler = handler; }
    public void listenDrag(BiConsumer<Double, Double> handler) { this.dragHandler = handler; }

    @OnlyIn(Dist.CLIENT)
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
                     double absOx, double absOy, double parentW, double parentH) {
        draw(graphics, mouseX, mouseY, partialTick, absOx, absOy, parentW, parentH, 1.0);
    }

    /**
     * 1.12.2 CGui.updateWidget/drawTraverse: widget.scale is the accumulated scale, x/y are absolute.
     * Parent layout space is the parent's unscaled width/height; parentScale converts to canvas units.
     */
    @OnlyIn(Dist.CLIENT)
    private void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
                      double absOx, double absOy, double parentW, double parentH, double parentScale) {
        Transform t = transform();
        if (t == null || !t.doesDraw || !enabled()) return;
        double[] pos = t.resolve(parentW, parentH);
        double absScale = parentScale * t.scale;
        double x = absOx + pos[0] * parentScale;
        double y = absOy + pos[1] * parentScale;
        absX = x;
        absY = y;

        hovered = mouseX >= x && mouseX < x + t.width * absScale
                && mouseY >= y && mouseY < y + t.height * absScale;

        graphics.pose().pushPose();
        double localX = pos[0];
        double localY = pos[1];
        if (t.scale != 1.0) {
            graphics.pose().translate((float) (localX + t.pivotX * t.scale), (float) (localY + t.pivotY * t.scale), 0);
            graphics.pose().scale((float) t.scale, (float) t.scale, 1f);
            graphics.pose().translate((float) -t.pivotX, (float) -t.pivotY, 0);
        } else {
            graphics.pose().translate((float) localX, (float) localY, 0);
        }

        List<CGUIComponent> sorted = new ArrayList<>(components);
        sorted.sort(Comparator.comparingDouble(c -> c.zLevel));
        for (CGUIComponent c : sorted) {
            if (c.enabled) c.draw(graphics, mouseX, mouseY, partialTick);
        }
        if (frameHandler != null) frameHandler.accept(this);

        // 1.12.2 draws the DragBar thumb above its sibling track background even when
        // the XML lists the thumb first (tutorial.xml: scroll_2 before scroll_1).
        List<Widget> ordered = new ArrayList<>(children.values());
        ordered.sort(Comparator.comparingInt(w -> w.getComponent(DragBar.class) != null ? 1 : 0));
        boolean clip = getComponent(ElementList.class) != null && t.width > 0 && t.height > 0;
        if (clip) {
            Matrix4f m = graphics.pose().last().pose();
            Vector3f p0 = m.transformPosition(new Vector3f(0, 0, 0));
            Vector3f p1 = m.transformPosition(new Vector3f((float) t.width, (float) t.height, 0));
            int sx0 = (int) Math.floor(Math.min(p0.x, p1.x));
            int sy0 = (int) Math.floor(Math.min(p0.y, p1.y));
            int sx1 = (int) Math.ceil(Math.max(p0.x, p1.x));
            int sy1 = (int) Math.ceil(Math.max(p0.y, p1.y));
            graphics.enableScissor(sx0, sy0, sx1, sy1);
        }
        for (Widget child : ordered) {
            child.draw(graphics, mouseX, mouseY, partialTick, x, y, t.width, t.height, absScale);
        }
        if (clip) {
            graphics.disableScissor();
        }
        graphics.pose().popPose();
    }

    /** Returns the deepest hovered widget under the given absolute mouse position. */
    public Widget hitTest(double mx, double my, double ox, double oy, double parentW, double parentH) {
        return hitTest(mx, my, ox, oy, parentW, parentH, 1.0);
    }

    private Widget hitTest(double mx, double my, double ox, double oy, double parentW, double parentH,
                           double parentScale) {
        Transform t = transform();
        if (t == null || !t.doesDraw || !enabled()) return null;
        double[] pos = t.resolve(parentW, parentH);
        double x = ox + pos[0] * parentScale;
        double y = oy + pos[1] * parentScale;
        double absScale = parentScale * t.scale;
        double w = t.width * absScale;
        double h = t.height * absScale;
        boolean inside = mx >= x && mx < x + w && my >= y && my < y + h;
        if (!inside) return null;

        Widget found = null;
        Widget interactive = null;
        for (Widget child : children.values()) {
            Widget hit = child.hitTest(mx, my, x, y, t.width, t.height, absScale);
            if (hit != null) {
                found = hit;
                if (hit.isInteractive()) interactive = hit;
            }
        }
        return interactive != null ? interactive : found != null ? found : this;
    }

    /** Interactive widgets (buttons, DragBar thumbs, editable text) win hit tests over track backgrounds. */
    public boolean isInteractive() {
        if (clickHandler != null || rightClickHandler != null || dragHandler != null) return true;
        if (getComponent(DragBar.class) != null) return true;
        TextBox box = getComponent(TextBox.class);
        return box != null && box.allowEdit;
    }

    protected boolean enabled() {
        return true;
    }
}
