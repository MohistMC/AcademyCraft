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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Node of the declarative UI tree; builds the 1.12.2-compatible Widget runtime tree. */
@OnlyIn(Dist.CLIENT)
public final class UiNode {

    private final String name;
    private final String path;
    private final Map<String, UiRef<?>> paths;
    private final Transform transform = new Transform();
    private final List<CGUIComponent> components = new ArrayList<>();
    private final List<UiRef<?>> refs = new ArrayList<>();
    private final List<UiNode> children = new ArrayList<>();
    private final UiRef.WidgetRef widgetRef;

    UiNode(String name, String path, Map<String, UiRef<?>> paths) {
        this.name = name;
        this.path = path;
        this.paths = paths;
        this.widgetRef = new UiRef.WidgetRef(path);
        this.refs.add(widgetRef);
        this.components.add(transform);
        widgetRef.bindRaw(null, transform);
        this.paths.put(path, widgetRef);
    }

    public String name() {
        return name;
    }

    public String path() {
        return path;
    }

    public UiRef.WidgetRef reference() {
        return widgetRef;
    }

    public UiNode size(double width, double height) {
        transform.width = width;
        transform.height = height;
        return this;
    }

    public UiNode pos(double x, double y) {
        transform.x = x;
        transform.y = y;
        return this;
    }

    public UiNode pivot(double x, double y) {
        transform.pivotX = x;
        transform.pivotY = y;
        return this;
    }

    public UiNode scale(double scale) {
        transform.scale = scale;
        return this;
    }

    public UiNode align(Transform.Align width, Transform.VAlign height) {
        transform.alignWidth = width;
        transform.alignHeight = height;
        return this;
    }

    public UiNode center() {
        return align(Transform.Align.CENTER, Transform.VAlign.CENTER);
    }

    public UiNode visible(boolean visible) {
        transform.doesDraw = visible;
        return this;
    }

    public UiNode doesListenKey(boolean doesListenKey) {
        transform.doesListenKey = doesListenKey;
        return this;
    }

    public UiRef.WidgetRef widget(String childName, Consumer<UiNode> configure) {
        String childPath = path.isEmpty() ? childName : path + "/" + childName;
        UiNode child = new UiNode(childName, childPath, paths);
        children.add(child);
        if (configure != null) configure.accept(child);
        return child.widgetRef;
    }

    public UiRef.TextureRef texture(String raw) {
        return texture(UiDefaults.texture(raw));
    }

    public UiRef.TextureRef texture(ResourceLocation texture) {
        DrawTexture comp = new DrawTexture();
        comp.texture = texture;
        return add(comp, new UiRef.TextureRef(path));
    }

    /** Solid-colour / textureless quad (1.12.2 XML texture isNull="true"). */
    public UiRef.TextureRef noTexture() {
        return add(new DrawTexture(), new UiRef.TextureRef(path));
    }

    public UiRef.TextBoxRef text(String content) {
        TextBox comp = new TextBox();
        comp.setContent(content);
        return add(comp, new UiRef.TextBoxRef(path));
    }

    public UiRef.TextBoxRef localized(String key) {
        TextBox comp = new TextBox();
        comp.localized = true;
        comp.setContent(key);
        return add(comp, new UiRef.TextBoxRef(path));
    }

    public UiRef.ProgressRef progress(double progress) {
        ProgressBar comp = new ProgressBar();
        comp.progress = progress;
        return add(comp, new UiRef.ProgressRef(path));
    }

    public UiRef.TintRef tint(int idleColor, int hoverColor, boolean affectTexture) {
        Tint comp = new Tint();
        comp.idleColor = idleColor;
        comp.hoverColor = hoverColor;
        comp.affectTexture = affectTexture;
        return add(comp, new UiRef.TintRef(path));
    }

    public UiRef.OutlineRef outline(int lineWidth, int argb) {
        Outline comp = new Outline();
        comp.lineWidth = lineWidth;
        comp.color = argb;
        return add(comp, new UiRef.OutlineRef(path));
    }

    /** DragBar with axis inferred from widget size (matches 1.12.2 XML default). */
    public UiRef.DragBarRef dragBar(double lower, double upper) {
        DragBar comp = new DragBar();
        comp.lower = lower;
        comp.upper = upper;
        return add(comp, new UiRef.DragBarRef(path));
    }

    public UiRef.DragBarRef dragBar(double lower, double upper, String axis) {
        DragBar comp = new DragBar();
        comp.lower = lower;
        comp.upper = upper;
        comp.axis = axis;
        comp.axisExplicit = true;
        return add(comp, new UiRef.DragBarRef(path));
    }

    public UiRef.ElementListRef elementList() {
        return add(new ElementList(), new UiRef.ElementListRef(path));
    }

    public <T extends CGUIComponent> UiRef<T> component(T comp) {
        return add(comp, new UiRef<>(path));
    }

    private <T extends CGUIComponent, R extends UiRef<T>> R add(T comp, R ref) {
        components.add(comp);
        refs.add(ref);
        // Expose the component immediately so fluent DSL calls work before build().
        ref.bindRaw(null, comp);
        return ref;
    }

    /** Builds the Widget subtree and binds all typed refs in one pass. */
    Widget build() {
        Widget widget = new Widget(name);
        for (int i = 0; i < components.size(); i++) {
            CGUIComponent comp = components.get(i);
            widget.addComponent(comp);
            refs.get(i).bindRaw(widget, comp);
        }
        // Same DragBar normalization as 1.12.2 CGUI XML parseWidget.
        DragBar bar = widget.getComponent(DragBar.class);
        if (bar != null) {
            if (!bar.axisExplicit) bar.axis = transform.width > transform.height ? "x" : "y";
            bar.value = bar.isVertical() ? transform.y : transform.x;
        }
        for (UiNode child : children) {
            widget.addWidget(child.build());
        }
        return widget;
    }

    List<UiNode> children() {
        return children;
    }
}
