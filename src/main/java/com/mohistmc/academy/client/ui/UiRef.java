package com.mohistmc.academy.client.ui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.CGUIComponent;
import cn.lambdalib2.cgui.component.DragBar;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.ElementList;
import cn.lambdalib2.cgui.component.Outline;
import cn.lambdalib2.cgui.component.ProgressBar;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.component.Tint;
import cn.lambdalib2.cgui.component.Transform;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Strongly typed handle to a widget and one of its components, resolved when the
 * layout is built. Replaces fragile string paths such as "main/parent_left/text_exp".
 */
@OnlyIn(Dist.CLIENT)
public class UiRef<T extends CGUIComponent> {

    private final String path;
    private Widget widget;
    private T component;
    private Runnable click;
    private Consumer<Integer> rightClick;
    private Consumer<Widget> frame;
    private BiConsumer<Double, Double> drag;
    private Boolean visible;
    private Boolean listenKey;

    UiRef(String path) {
        this.path = path;
    }

    @SuppressWarnings("unchecked")
    void bindRaw(Widget widget, CGUIComponent component) {
        bind(widget, (T) component);
    }

    void bind(Widget widget, T component) {
        this.widget = widget;
        this.component = component;
        if (click != null) widget.listenClick(click);
        if (rightClick != null) widget.listenRightClick(rightClick);
        if (frame != null) widget.listenFrame(frame);
        if (drag != null) widget.listenDrag(drag);
        if (visible != null) widget.transform().doesDraw = visible;
        if (listenKey != null) widget.transform().doesListenKey = listenKey;
    }

    public Widget widget() {
        return widget;
    }

    public T component() {
        return component;
    }

    public String path() {
        return path;
    }

    public UiRef<T> onClick(Runnable handler) {
        this.click = handler;
        if (widget != null) widget.listenClick(handler);
        return this;
    }

    public UiRef<T> onRightClick(Consumer<Integer> handler) {
        this.rightClick = handler;
        if (widget != null) widget.listenRightClick(handler);
        return this;
    }

    public UiRef<T> onFrame(Consumer<Widget> handler) {
        this.frame = handler;
        if (widget != null) widget.listenFrame(handler);
        return this;
    }

    public UiRef<T> onDrag(BiConsumer<Double, Double> handler) {
        this.drag = handler;
        if (widget != null) widget.listenDrag(handler);
        return this;
    }

    public UiRef<T> visible(boolean visible) {
        this.visible = visible;
        if (widget != null) widget.transform().doesDraw = visible;
        return this;
    }

    public UiRef<T> doesListenKey(boolean listenKey) {
        this.listenKey = listenKey;
        if (widget != null) widget.transform().doesListenKey = listenKey;
        return this;
    }

    public UiRef<T> zLevel(double zLevel) {
        if (component != null) component.zLevel = zLevel;
        return this;
    }

    public UiRef<T> enabled(boolean enabled) {
        if (component != null) component.enabled = enabled;
        return this;
    }

    /** Handle to a widget's Transform (the always-present component). */
    public static final class WidgetRef extends UiRef<Transform> {
        WidgetRef(String path) {
            super(path);
        }

        public WidgetRef addWidget(Widget child) {
            widget().addWidget(child);
            return this;
        }

        public WidgetRef clearWidgets() {
            widget().clearWidgets();
            return this;
        }

        public Widget child(String name) {
            return widget().getWidget(name);
        }

        @Override
        public WidgetRef onClick(Runnable handler) {
            super.onClick(handler);
            return this;
        }

        @Override
        public WidgetRef visible(boolean visible) {
            super.visible(visible);
            return this;
        }
    }

    public static final class TextureRef extends UiRef<DrawTexture> {
        TextureRef(String path) {
            super(path);
        }

        public TextureRef texture(String raw) {
            component().texture = UiDefaults.texture(raw);
            return this;
        }

        public TextureRef texture(ResourceLocation texture) {
            component().texture = texture;
            return this;
        }

        public TextureRef color(int argb) {
            component().color = argb;
            return this;
        }

        public TextureRef uv(float u, float v, int texWidth, int texHeight, int uWidth, int vHeight) {
            DrawTexture tex = component();
            tex.doesUseUV = true;
            tex.u = u;
            tex.v = v;
            tex.texWidth = texWidth;
            tex.texHeight = texHeight;
            tex.uWidth = uWidth;
            tex.vHeight = vHeight;
            return this;
        }

        public TextureRef writeDepth(boolean writeDepth) {
            component().writeDepth = writeDepth;
            return this;
        }

        @Override
        public TextureRef zLevel(double zLevel) {
            super.zLevel(zLevel);
            return this;
        }
    }

    public static final class TextBoxRef extends UiRef<TextBox> {
        TextBoxRef(String path) {
            super(path);
        }

        public TextBoxRef content(String content) {
            component().setContent(content);
            return this;
        }

        public TextBoxRef localized(String key) {
            TextBox box = component();
            box.localized = true;
            box.setContent(key);
            return this;
        }

        public TextBoxRef fontSize(float fontSize) {
            component().fontSize = fontSize;
            return this;
        }

        public TextBoxRef align(String align, String heightAlign) {
            TextBox box = component();
            box.align = align;
            box.heightAlign = heightAlign;
            return this;
        }

        public TextBoxRef color(int argb) {
            component().color = argb;
            return this;
        }

        public TextBoxRef font(String font) {
            component().font = font;
            return this;
        }

        public TextBoxRef offset(float xOffset, float yOffset) {
            TextBox box = component();
            box.xOffset = xOffset;
            box.yOffset = yOffset;
            return this;
        }

        public TextBoxRef emit(boolean emit) {
            component().emit = emit;
            return this;
        }

        public TextBoxRef editable(boolean editable) {
            component().allowEdit = editable;
            return this;
        }

        public TextBoxRef echo(char echoChar) {
            TextBox box = component();
            box.doesEcho = true;
            box.echoChar = String.valueOf(echoChar);
            return this;
        }
    }

    public static final class ProgressRef extends UiRef<ProgressBar> {
        ProgressRef(String path) {
            super(path);
        }

        public ProgressRef progress(double progress) {
            component().progress = progress;
            return this;
        }

        public ProgressRef bounds(double lower, double upper) {
            ProgressBar bar = component();
            bar.lower = lower;
            bar.upper = upper;
            return this;
        }

        public ProgressRef dir(String dir) {
            component().dir = dir;
            return this;
        }

        public ProgressRef color(int argb) {
            component().color = argb;
            return this;
        }

        public ProgressRef illustrating(boolean illustrating) {
            component().illustrating = illustrating;
            return this;
        }
    }

    public static final class TintRef extends UiRef<Tint> {
        TintRef(String path) {
            super(path);
        }

        public TintRef colors(int idle, int hover, boolean affectTexture) {
            Tint tint = component();
            tint.idleColor = idle;
            tint.hoverColor = hover;
            tint.affectTexture = affectTexture;
            return this;
        }
    }

    public static final class OutlineRef extends UiRef<Outline> {
        OutlineRef(String path) {
            super(path);
        }

        public OutlineRef style(int lineWidth, int argb) {
            component().lineWidth = lineWidth;
            component().color = argb;
            return this;
        }
    }

    public static final class DragBarRef extends UiRef<DragBar> {
        DragBarRef(String path) {
            super(path);
        }

        public DragBarRef bounds(double lower, double upper) {
            component().lower = lower;
            component().upper = upper;
            return this;
        }

        public DragBarRef axis(String axis) {
            DragBar bar = component();
            bar.axis = axis;
            bar.axisExplicit = true;
            return this;
        }
    }

    public static final class ElementListRef extends UiRef<ElementList> {
        ElementListRef(String path) {
            super(path);
        }

        public ElementListRef add(Widget child) {
            component().addWidget(child);
            return this;
        }
    }
}
