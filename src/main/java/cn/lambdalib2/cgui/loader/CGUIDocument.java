package cn.lambdalib2.cgui.loader;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.WidgetContainer;
import cn.lambdalib2.cgui.component.CGUIComponent;
import cn.lambdalib2.cgui.component.DragBar;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.Outline;
import cn.lambdalib2.cgui.component.ProgressBar;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.component.Tint;
import cn.lambdalib2.cgui.component.Transform;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.xml.parsers.DocumentBuilderFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/** Loads 1.12.2 LambdaLib2 CGUI XML documents into the 1.21.1 widget runtime. */
@OnlyIn(Dist.CLIENT)
public final class CGUIDocument {

    private static final ResourceLocation MISSING =
            ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/cgui/missing.png");

    private CGUIDocument() {}

    public static WidgetContainer read(ResourceLocation id) {
        var resOpt = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resOpt.isEmpty()) {
            throw new IllegalArgumentException("Missing CGUI document: " + id);
        }
        try (InputStream in = resOpt.get().open()) {
            return parse(in);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse CGUI document: " + id, e);
        }
    }

    public static WidgetContainer parse(InputStream in) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        var builder = factory.newDocumentBuilder();
        var doc = builder.parse(in);
        WidgetContainer root = new WidgetContainer();
        Element rootEl = doc.getDocumentElement();
        for (Element child : elements(rootEl)) {
            if ("Widget".equals(child.getTagName())) {
                root.addWidget(parseWidget(child));
            }
        }
        return root;
    }

    private static Widget parseWidget(Element el) {
        Widget widget = new Widget(el.getAttribute("name"));
        for (Element child : elements(el)) {
            if ("Component".equals(child.getTagName())) {
                CGUIComponent comp = parseComponent(child);
                if (comp != null) widget.addComponent(comp);
            } else if ("Widget".equals(child.getTagName())) {
                widget.addWidget(parseWidget(child));
            }
        }
        DragBar bar = widget.getComponent(DragBar.class);
        Transform t = widget.transform();
        if (bar != null && t != null) {
            if (!bar.axisExplicit) bar.axis = t.width > t.height ? "x" : "y";
            bar.value = bar.isVertical() ? t.y : t.x;
        }
        return widget;
    }

    private static CGUIComponent parseComponent(Element el) {
        String cls = el.getAttribute("class");
        String simple = cls.substring(cls.lastIndexOf('.') + 1);
        CGUIComponent comp = switch (simple) {
            case "Transform" -> new Transform();
            case "DrawTexture" -> new DrawTexture();
            case "Tint" -> new Tint();
            case "TextBox" -> new TextBox();
            case "ProgressBar" -> new ProgressBar();
            case "DragBar" -> new DragBar();
            case "Outline" -> new Outline();
            default -> null;
        };
        if (comp == null) return null;

        for (Element field : elements(el)) {
            setField(comp, field);
        }
        return comp;
    }

    private static void setField(CGUIComponent comp, Element field) {
        String name = field.getTagName();
        String text = field.getTextContent() == null ? "" : field.getTextContent().trim();
        boolean isNull = "true".equalsIgnoreCase(field.getAttribute("isNull"));

        if (comp instanceof Transform t) {
            switch (name) {
                case "width" -> t.width = num(text, 0);
                case "height" -> t.height = num(text, 0);
                case "x" -> t.x = num(text, 0);
                case "y" -> t.y = num(text, 0);
                case "pivotX" -> t.pivotX = num(text, 0);
                case "pivotY" -> t.pivotY = num(text, 0);
                case "scale" -> t.scale = num(text, 1);
                case "doesDraw" -> t.doesDraw = Boolean.parseBoolean(text);
                case "doesListenKey" -> t.doesListenKey = Boolean.parseBoolean(text);
                case "alignWidth" -> t.alignWidth = Transform.Align.valueOf(text.toUpperCase(Locale.ROOT));
                case "alignHeight" -> t.alignHeight = Transform.VAlign.valueOf(text.toUpperCase(Locale.ROOT));
                default -> { }
            }
            return;
        }
        if (comp instanceof DrawTexture d) {
            switch (name) {
                case "texture" -> d.texture = isNull ? null : parseTexture(text);
                case "color" -> d.color = parseColor(field);
                case "zLevel" -> d.zLevel = num(text, 0);
                case "writeDepth" -> d.writeDepth = Boolean.parseBoolean(text);
                case "doesUseUV" -> d.doesUseUV = Boolean.parseBoolean(text);
                case "u" -> d.u = (float) num(text, 0);
                case "v" -> d.v = (float) num(text, 0);
                case "texWidth" -> d.texWidth = (int) num(text, 0);
                case "texHeight" -> d.texHeight = (int) num(text, 0);
                case "uWidth" -> d.uWidth = (int) num(text, 0);
                case "vHeight" -> d.vHeight = (int) num(text, 0);
                case "depthTestMode" -> { }
                default -> { }
            }
            return;
        }
        if (comp instanceof Tint t) {
            switch (name) {
                case "idleColor" -> { if (hasColorChild(field)) t.idleColor = parseColor(field); }
                case "hoverColor" -> { if (hasColorChild(field)) t.hoverColor = parseColor(field); }
                case "affectTexture" -> t.affectTexture = Boolean.parseBoolean(text);
                case "color" -> t.idleColor = parseColor(field);
                default -> { }
            }
            return;
        }
        if (comp instanceof TextBox b) {
            switch (name) {
                case "content" -> b.setContent(text);
                case "font" -> b.font = text;
                case "option" -> setTextBoxOption(b, field);
                case "localized" -> b.localized = Boolean.parseBoolean(text);
                case "allowEdit" -> b.allowEdit = Boolean.parseBoolean(text);
                case "emit" -> b.emit = Boolean.parseBoolean(text);
                case "doesEcho" -> b.doesEcho = Boolean.parseBoolean(text);
                case "echoChar" -> { if (!text.isEmpty()) b.echoChar = text.substring(0, 1); }
                case "xOffset" -> b.xOffset = (float) num(text, 0);
                case "yOffset" -> b.yOffset = (float) num(text, 0);
                default -> { }
            }
            return;
        }
        if (comp instanceof ProgressBar p) {
            switch (name) {
                case "lower" -> p.lower = num(text, 0);
                case "upper" -> p.upper = num(text, 1);
                case "dir" -> p.dir = text;
                case "illustrating" -> p.illustrating = Boolean.parseBoolean(text);
                case "progress" -> p.progress = num(text, 0);
                case "color" -> p.color = parseColor(field);
                default -> { }
            }
            return;
        }
        if (comp instanceof DragBar d) {
            switch (name) {
                case "lower" -> d.lower = num(text, 0);
                case "upper" -> d.upper = num(text, 1);
                case "loer" -> d.lower = num(text, 0);
                case "axis" -> { d.axis = text; d.axisExplicit = true; }
                default -> { }
            }
            return;
        }
        if (comp instanceof Outline o) {
            switch (name) {
                case "lineWidth" -> o.lineWidth = (int) num(text, 1);
                case "color" -> o.color = parseColor(field);
                default -> { }
            }
        }
    }

    private static void setTextBoxOption(TextBox b, Element option) {
        for (Element field : elements(option)) {
            switch (field.getTagName()) {
                case "fontSize" -> b.fontSize = (float) num(field.getTextContent(), 10);
                case "align" -> b.align = field.getTextContent().trim();
                case "heightAlign" -> b.heightAlign = field.getTextContent().trim();
                case "color" -> b.color = parseColor(field);
                default -> { }
            }
        }
    }

    private static ResourceLocation parseTexture(String text) {
        if (text == null || text.isEmpty() || text.endsWith("<null>")) return null;
        if (text.contains("null") || text.startsWith("lambdalib:") || text.startsWith("liutils:")) return MISSING;
        String path = text.replaceFirst("^academy:", "");
        return ResourceLocation.fromNamespaceAndPath("academy", path);
    }

    private static boolean hasColorChild(Element el) {
        return el.getElementsByTagName("red").getLength() > 0;
    }

    private static int parseColor(Element el) {
        if (hasColorChild(el)) {
            int r = (int) num(textOf(el, "red"), 255);
            int g = (int) num(textOf(el, "green"), 255);
            int b = (int) num(textOf(el, "blue"), 255);
            int a = (int) num(textOf(el, "alpha"), 255);
            return (a << 24) | (r << 16) | (g << 8) | b;
        }
        String text = el.getTextContent().trim();
        if (text.startsWith("#")) text = text.substring(1);
        try {
            long v = Long.parseLong(text);
            return v <= 0xFFFFFF ? (int) (0xFF000000 | v) : (int) v;
        } catch (NumberFormatException e) {
            return 0xFFFFFFFF;
        }
    }

    private static String textOf(Element el, String tag) {
        NodeList list = el.getElementsByTagName(tag);
        return list.getLength() > 0 ? list.item(0).getTextContent().trim() : "";
    }

    private static double num(String s, double fallback) {
        try { return Double.parseDouble(s); } catch (Exception e) { return fallback; }
    }

    private static List<Element> elements(Element parent) {
        List<Element> out = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n instanceof Element e) out.add(e);
        }
        return out;
    }
}
