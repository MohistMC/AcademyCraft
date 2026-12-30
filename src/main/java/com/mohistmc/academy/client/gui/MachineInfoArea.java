package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.CGUIComponent;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.ProgressBar;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 1.12.2 TechUI.ContainerUI.InfoArea: right-side translucent panel with a
 * vertical multi-channel histogram, colored legends and machine properties.
 * Layout follows the exact element()/blank() recursion of InfoArea (see AutoTests.testInfoAreaLayout).
 */
@OnlyIn(Dist.CLIENT)
public class MachineInfoArea {

    private static final ResourceLocation HISTOGRAM =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/histogram.png");
    private static final ResourceLocation BLEND_QUAD =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/blend_quad.png");
    private static final ResourceLocation LINE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/line.png");

    /** Exact 1.12.2 single-histogram, single-property layout values. */
    public static final int PANEL_HEIGHT = 99;
    public static final int HIST_Y = -20;
    public static final int LEGEND_Y = 64;
    public static final int SEP_Y = 75;
    public static final int PROP_Y = 83;

    public record HistElement(String labelKey, int color, DoubleSupplier value, Supplier<String> desc) {
        public static HistElement of(String labelKey, int color, DoubleSupplier value, Supplier<String> desc) {
            return new HistElement(labelKey, color, value, desc);
        }
    }

    /** 1.12.2 InfoArea element()/blank() recursion result. */
    public record Layout(int histY, int[] legendY, int sepY, int[] propY, int height) {}

    public static Layout layout(int histCount, int propCount) {
        return layout(histCount, propCount, true);
    }

    public static Layout layout(int histCount, int propCount, boolean withSep) {
        float elemY = 10;
        int histY = (int) elemY;
        int[] legendY = new int[histCount];
        if (histCount > 0) {
            elemY += -30; // blank(-30) BEFORE element(histogram)
            histY = (int) elemY;
            elemY += 210 * 0.4f; // element(210x210, scale 0.4)
            for (int i = 0; i < histCount; i++) {
                legendY[i] = (int) elemY;
                elemY += 8; // histProperty height
            }
        }
        if (withSep) elemY += 3; // blank(3) before seplineInfo
        int sepY = (int) elemY;
        if (withSep) elemY += 8; // seplineInfo height
        int[] propY = new int[propCount];
        for (int i = 0; i < propCount; i++) {
            propY[i] = (int) elemY;
            elemY += 8; // property height
        }
        int height = (int) Math.max(50, elemY + 8);
        return new Layout(histY, legendY, sepY, propY, height);
    }

    public final Widget root;
    private final List<HistElement> elements = new ArrayList<>();
    private final List<String> propKeys = new ArrayList<>();
    private final List<ProgressBar> histBars = new ArrayList<>();
    private final List<Widget> histValueRows = new ArrayList<>();
    private final List<Widget> propValues = new ArrayList<>();
    private double posX, posY;
    private boolean withSep = true;

    /** Backward-compatible single-histogram constructor (SolarGenGui). */
    public MachineInfoArea(double x, double y, String histLabelKey, int histColor, String... propKeys) {
        this(x, y, List.of(HistElement.of(histLabelKey, histColor, () -> 0, () -> "0 IF")),
                List.of(propKeys), true);
    }

    public MachineInfoArea(double x, double y, List<HistElement> elems, List<String> propKeys) {
        this(x, y, elems, propKeys, true);
    }

    public MachineInfoArea(double x, double y, List<HistElement> elems, List<String> propKeys,
                           boolean withSep) {
        this.posX = x;
        this.posY = y;
        this.withSep = withSep;
        this.elements.addAll(elems);
        this.propKeys.addAll(propKeys);
        this.root = new Widget("info_area");
        build();
    }

    private void build() {
        root.clearWidgets();
        root.clearComponents();
        histBars.clear();
        histValueRows.clear();
        propValues.clear();

        Layout layout = layout(elements.size(), propKeys.size(), withSep);
        Transform rt = root.transform();
        rt.x = posX;
        rt.y = posY;
        rt.width = 100;
        rt.height = layout.height();
        rt.alignWidth = Transform.Align.LEFT;
        rt.alignHeight = Transform.VAlign.TOP;

        // 1.12.2 TechUI.BlendQuad: 3x3-sliced blend_quad.png + top/bottom white lines.
        root.addComponent(new CGUIComponent() {
            @Override
            public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                Transform t = widget.transform();
                int w = (int) Math.round(t.width), h = (int) Math.round(t.height);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                int[] xs = {-4, 0, w, w + 4};
                int[] ys = {-4, 0, h, h + 4};
                // Colors.monoBlend(0.0f, 0.5f) == fromFloat(0, 0, 0, 0.5): pure black 50%.
                graphics.setColor(0f, 0f, 0f, 0.5f);
                for (int i = 0; i < 3; i++) {
                    for (int j = 0; j < 3; j++) {
                        int uw = xs[i + 1] - xs[i], vh = ys[j + 1] - ys[j];
                        graphics.blit(BLEND_QUAD, xs[i], ys[j], uw, vh,
                                i * 16, j * 16, 16, 16, 48, 48);
                    }
                }
                graphics.setColor(1f, 1f, 1f, 1f);
                graphics.blit(LINE, -3, -5, w + 6, 8, 0, 0, 338, 15, 338, 15);
                graphics.blit(LINE, -3, h - 3, w + 6, 8, 0, 0, 338, 15, 338, 15);
            }
        });

        // 210x210 histogram scaled 0.4; bars at (56 + idx*40, 78) 16x120.
        if (!elements.isEmpty()) {
            Widget hist = new Widget("histogram");
            Transform ht = hist.transform();
            ht.x = 2;
            ht.y = layout.histY();
            ht.width = 210;
            ht.height = 210;
            ht.scale = 0.4f;
            DrawTexture tex = new DrawTexture();
            tex.setTexture(HISTOGRAM);
            hist.addComponent(tex);
            for (int i = 0; i < elements.size(); i++) {
                HistElement elem = elements.get(i);
                Widget bar = new Widget("hist_bar_" + i);
                bar.transform().x = 56 + i * 40;
                bar.transform().y = 78;
                bar.transform().width = 16;
                bar.transform().height = 120;
                ProgressBar pb = new ProgressBar();
                pb.dir = "UP";
                pb.color = elem.color();
                pb.progress = 0.03;
                bar.addComponent(pb);
                histBars.add(pb);
                hist.addWidget(bar);
            }
            root.addWidget(hist);
        }

        // histProperty rows: icon (-3,0.5) 6x6, key (+4,0) 32x8, value (+40,0) 40x8.
        for (int i = 0; i < elements.size(); i++) {
            HistElement elem = elements.get(i);
            int rowY = layout.legendY()[i];
            Widget swatch = new Widget("hist_swatch_" + i);
            swatch.transform().x = 3;
            swatch.transform().y = rowY + 0.5;
            swatch.transform().width = 6;
            swatch.transform().height = 6;
            int color = elem.color();
            swatch.addComponent(new CGUIComponent() {
                @Override
                public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                    graphics.fill(0, 0, 6, 6, color);
                }
            });
            root.addWidget(swatch);
            if (elem.labelKey() != null && !elem.labelKey().isEmpty()) {
                root.addWidget(textRow("hist_label_" + i, 10, rowY, 32, 8,
                        Component.translatable(elem.labelKey()).getString(), 0xFFFFFFFF));
            }
            Widget value = textRow("hist_value_" + i, 46, rowY, 40, 8,
                    elem.desc() != null ? elem.desc().get() : "", 0xFFFFFFFF);
            histValueRows.add(value);
            root.addWidget(value);
        }

        // seplineInfo: widget(+3,0), FontOption(6, monoBlend(1,0.6)). Optional in 1.12.2.
        if (withSep) {
            Widget sep = textRow("sep_info", 3, layout.sepY(), 97, 8,
                    Component.translatable("gui.academy.common.sep.info").getString(), 0x99FFFFFF);
            TextBox sepBox = sep.getComponent(TextBox.class);
            if (sepBox != null) sepBox.fontSize = 6;
            root.addWidget(sep);
        }

        // kvpair: widget(+6,0), key 40x8, value(+40,0) 40x8.
        for (int i = 0; i < propKeys.size(); i++) {
            int py = layout.propY()[i];
            String key = propKeys.get(i);
            root.addWidget(textRow("prop_" + key, 6, py, 40, 8,
                    Component.translatable(key).getString(), 0xFFFFFFFF));
            Widget value = textRow("val_" + key, 46, py, 40, 8, "", 0xFFFFFFFF);
            propValues.add(value);
            root.addWidget(value);
        }
    }

    /** Refreshes histogram bars and legend descriptions from live suppliers. */
    public void tick() {
        for (int i = 0; i < elements.size(); i++) {
            HistElement elem = elements.get(i);
            if (i < histBars.size() && elem.value() != null) {
                histBars.get(i).progress = Math.clamp(elem.value().getAsDouble(), 0.03, 1.0);
            }
            if (i < histValueRows.size() && elem.desc() != null) {
                setContent(histValueRows.get(i), elem.desc().get());
            }
        }
    }

    public void setHistogram(double ratio, String valueText) {
        setHistogram(0, ratio, valueText);
    }

    public void setHistogram(int index, double ratio, String valueText) {
        if (index < 0 || index >= histBars.size()) return;
        histBars.get(index).progress = Math.clamp(ratio, 0.03, 1.0);
        if (index < histValueRows.size()) setContent(histValueRows.get(index), valueText);
    }

    public void setProperty(int index, String valueText) {
        if (index < 0 || index >= propValues.size()) return;
        setContent(propValues.get(index), valueText);
    }

    /** 1.12.2 InfoArea.reset(): removes all dynamic elements. */
    public void reset() {
        elements.clear();
        propKeys.clear();
        build();
    }

    /** 1.12.2 InfoArea rebuild (e.g. Matrix network init / SSID change). */
    public void rebuild(List<HistElement> elems, List<String> props) {
        rebuild(elems, props, withSep);
    }

    public void rebuild(List<HistElement> elems, List<String> props, boolean withSep) {
        this.withSep = withSep;
        elements.clear();
        elements.addAll(elems);
        propKeys.clear();
        propKeys.addAll(props);
        build();
    }

    /** Formats a numeric IF amount; double parameter widens int safely (no %f/Integer crash). */
    public static String formatIF(double value) {
        return String.format("%.0f IF", value);
    }

    /** Formats a generation/bandwidth rate in IF/T. */
    public static String formatRate(double value) {
        return String.format("%.0f IF/T", value);
    }

    /** Formats a generation rate with two decimals (1.12.2 GuiSolarGen). */
    public static String formatGenRate(double value) {
        return String.format("%.2fIF/T", value);
    }

    private static void setContent(Widget widget, String content) {
        TextBox box = widget.getComponent(TextBox.class);
        if (box != null) box.setContent(content == null ? "" : content);
    }

    private static Widget textRow(String name, double x, double y, double w, double h,
                                  String content, int color) {
        Widget widget = new Widget(name);
        widget.transform().x = x;
        widget.transform().y = y;
        widget.transform().width = w;
        widget.transform().height = h;
        TextBox box = new TextBox();
        box.fontSize = 8;
        box.color = color;
        box.setContent(content);
        widget.addComponent(box);
        return widget;
    }
}
