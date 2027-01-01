package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DragBar;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.ui.layout.TutorialLayout;
import com.mohistmc.academy.client.gui.tutorial.RecipeViews;
import com.mohistmc.academy.tutorial.ACTutorial;
import com.mohistmc.academy.tutorial.TutorialRegistry;
import com.mohistmc.academy.tutorial.ViewGroup;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Tutorial app driven by guis/tutorial.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class TutorialAppGui extends AcademyCGuiScreen {

    /** Old 1.12.2 TutorialInit activation order, grouped by default-activated tutorials. */
    private static final String[] ORDER = {
            "welcome", "ability_basis", "misc", "develop_ability", "wireless_network",
            "ores", "phase_generator", "solar_generator", "wind_generator", "metal_former",
            "imag_fusor", "terminal", "ability_developer", "energy_bridge"
    };
    private static final int LIST_ROW_HEIGHT = 16;
    private static final int LIST_VISIBLE_ROWS = 13;

    private final List<TutorialEntry> entries = new ArrayList<>();
    private int listScroll = 0;
    private int contentScroll = 0;
    private int selected = -1;
    private final Map<Widget, Integer> lineBaseY = new HashMap<>();
    private final TutorialLayout layout = new TutorialLayout();
    private final List<ViewGroup> previews = new ArrayList<>();
    private int previewIndex = 0;
    private DragBar scrollBar;
    private int maxContentScroll = 0;

    private record TutorialEntry(String id, String title, String brief, List<String> content) {}

    public TutorialAppGui() {
        super(Component.translatable("item.academy.app_tutorial"));
        this.fullscreenFit = true;
    }

    @Override
    protected void initGui() {
        installLayout(layout);
        Widget scrollWidget = layout.frameRightPartCenterPartScroll2.widget();
        scrollBar = scrollWidget == null ? null : scrollWidget.getComponent(DragBar.class);
        if (scrollBar != null) scrollBar.axis = "y";
        Widget frame = layout.frame.widget();
        Widget list = layout.frameLeftPartList.widget();
        if (frame == null || list == null) return;

        Map<String, ResourceLocation> available = new HashMap<>();
        for (ResourceLocation res : Minecraft.getInstance().getResourceManager()
                .listResources("tutorials/zh_cn", id -> id.getPath().endsWith(".md")).keySet()) {
            String path = res.getPath();
            available.put(path.substring(path.lastIndexOf('/') + 1, path.length() - 3), res);
        }
        for (String id : ORDER) {
            ResourceLocation res = available.remove(id);
            if (res != null && TutorialRegistry.hasTutorial(id)) {
                entries.add(parseTutorial(id, readResource(res)));
            }
        }
        for (Map.Entry<String, ResourceLocation> extra : available.entrySet()) {
            if (TutorialRegistry.hasTutorial(extra.getKey())) {
                entries.add(parseTutorial(extra.getKey(), readResource(extra.getValue())));
            }
        }

        int idx = 0;
        for (TutorialEntry entry : entries) {
            Widget row = new Widget("tutorial_" + idx);
            row.transform().x = 2;
            row.transform().y = 2 + idx * LIST_ROW_HEIGHT;
            row.transform().width = 72;
            row.transform().height = 15;
            TextBox box = new TextBox();
            box.fontSize = 9;
            box.color = idx < 5 ? 0xFFFFFFFF : 0xFFAAAAAA;
            box.setContent(entry.title());
            row.addComponent(box);
            int target = idx;
            row.listenClick(() -> selectTutorial(target));
            list.addWidget(row);
            idx++;
        }
        updateListScroll();
        showWelcome();
        // 1.12.2 GuiTutorial does not close on frame clicks; ESC handles exit.
        layout.frameRightPartShowWindowBtnLeft.onClick( () -> cyclePreview(-1));
        layout.frameRightPartShowWindowBtnRight.onClick( () -> cyclePreview(1));
    }

    /** Initial 1.12.2 page: Academy Tech logo only, no tutorial content. */
    private void showWelcome() {
        selected = -1;
        previews.clear();
        previewIndex = 0;
        for (String name : new String[]{"logo0", "logo1", "logo2", "logo3"}) {
            Widget w = layout.frameRightPart.widget().child(name);
            if (w != null) w.transform().doesDraw = true;
        }
        Widget center = layout.frameRightPartCenterPart.widget();
        Widget rightWindow = layout.frameRightPartRightWindow.widget();
        Widget showWindow = layout.frameRightPartShowWindow.widget();
        if (center != null) center.transform().doesDraw = false;
        if (rightWindow != null) rightWindow.transform().doesDraw = false;
        if (showWindow != null) showWindow.transform().doesDraw = false;
    }

    private void selectTutorial(int index) {
        if (index < 0 || index >= entries.size()) return;
        TutorialEntry entry = entries.get(index);
        selected = index;
        contentScroll = 0;
        for (String name : new String[]{"logo0", "logo1", "logo2", "logo3"}) {
            Widget w = layout.frameRightPart.widget().child(name);
            if (w != null) w.transform().doesDraw = false;
        }
        Widget center = layout.frameRightPartCenterPart.widget();
        Widget rightWindow = layout.frameRightPartRightWindow.widget();
        Widget showWindow = layout.frameRightPartShowWindow.widget();
        Widget centerText = layout.frameRightPartCenterPartText.widget();
        Widget briefText = layout.frameRightPartRightWindowText.widget();
        if (center != null) center.transform().doesDraw = true;
        if (rightWindow != null) rightWindow.transform().doesDraw = true;

        // 1.12.2 ACMarkdownRenderer: content widthLimit=150 / fontSize=8, brief widthLimit=130 / fontSize=8
        if (centerText != null) {
            centerText.clearWidgets();
            lineBaseY.clear();
            int y = 2;
            for (String line : entry.content()) {
                if (line.startsWith("!IMG:")) {
                    ResourceLocation imgLoc = ResourceLocation.parse(line.substring(5));
                    int[] tex = readTextureSize(imgLoc);
                    float imgW = 150f, imgH = 75f;
                    if (tex != null) {
                        float[] size = fitImageSize(tex[0], tex[1], 150f);
                        imgW = size[0];
                        imgH = size[1];
                    }
                    Widget img = new Widget("img_" + y);
                    img.transform().x = 2;
                    img.transform().y = y;
                    img.transform().width = imgW;
                    img.transform().height = imgH;
                    DrawTexture dt = new DrawTexture();
                    dt.setTexture(imgLoc);
                    img.addComponent(dt);
                    centerText.addWidget(img);
                    lineBaseY.put(img, y);
                    y += (int) Math.ceil(imgH) + 4;
                } else if (line.isEmpty()) {
                    y += 5;
                } else {
                    boolean header = line.startsWith("## ") || line.startsWith("# ");
                    int fontSize = header ? 9 : 8;
                    String text = line.replaceFirst("^#+\\s*", "");
                    for (List<KeySpan> wrapped : wrapSpans(toSpans(text, header), 18)) {
                        Widget row = new Widget("line_" + y);
                        row.transform().x = 2;
                        row.transform().y = y;
                        row.transform().width = 150;
                        row.transform().height = 10;
                        if (wrapped.size() == 1) {
                            KeySpan span = wrapped.get(0);
                            TextBox box = new TextBox();
                            box.fontSize = fontSize;
                            box.color = span.color();
                            box.setContent(span.text());
                            row.addComponent(box);
                        } else {
                            float scale = Math.max(0.5f, fontSize / 9f);
                            double cursor = 0;
                            for (KeySpan span : wrapped) {
                                Widget part = new Widget("seg_" + y + "_" + (int) cursor);
                                part.transform().x = cursor;
                                part.transform().y = 0;
                                double advance = Math.max(1.0, Math.ceil(Minecraft.getInstance().font.width(span.text()) * scale));
                                part.transform().width = advance;
                                part.transform().height = 10;
                                TextBox box = new TextBox();
                                box.fontSize = fontSize;
                                box.color = span.color();
                                box.setContent(span.text());
                                part.addComponent(box);
                                row.addWidget(part);
                                cursor += advance;
                            }
                        }
                        centerText.addWidget(row);
                        lineBaseY.put(row, y);
                        y += header ? 12 : 10;
                    }
                }
            }
            updateContentScroll();
        }
        if (briefText != null) {
            briefText.clearWidgets();
            int y = 2;
            y = addBriefLines(briefText, wrap(entry.title(), 15), y, 9, 0xFFFFFFFF);
            addBriefLines(briefText, wrap(entry.brief(), 15), y + 3, 8, 0xFFDDDDDD);
        }

        previews.clear();
        previewIndex = 0;
        try {
            ACTutorial tut = TutorialRegistry.getTutorial(entry.id());
            if (tut != null) previews.addAll(tut.getPreview());
        } catch (RuntimeException ignored) {
        }
        buildPreviewTags();
        if (showWindow != null) showWindow.transform().doesDraw = !previews.isEmpty();
    }

    private void cyclePreview(int delta) {
        if (previews.size() <= 1) return;
        previewIndex = (previewIndex + delta + previews.size()) % previews.size();
        buildPreviewTags();
    }

    private void buildPreviewTags() {
        Widget tagArea = layout.frameRightPartShowWindowTagArea.widget();
        if (tagArea == null) return;
        tagArea.clearWidgets();
        for (int i = 0; i < previews.size(); i++) {
            ViewGroup group = previews.get(i);
            Widget tag = new Widget("tag_" + i);
            tag.transform().x = 2 + i * 18;
            tag.transform().y = 0;
            tag.transform().width = 16;
            tag.transform().height = 16;
            DrawTexture dt = new DrawTexture();
            dt.setTexture(group.getTag().icon);
            tag.addComponent(dt);
            int target = i;
            tag.listenClick(() -> {
                previewIndex = target;
                buildPreviewTags();
            });
            tagArea.addWidget(tag);
        }
    }

    private static int addBriefLines(Widget parent, List<String> lines, int y, int fontSize, int color) {
        for (String line : lines) {
            Widget row = new Widget("brief_" + y);
            row.transform().x = 4;
            row.transform().y = y;
            row.transform().width = 138;
            row.transform().height = 12;
            TextBox box = new TextBox();
            box.fontSize = fontSize;
            box.color = color;
            box.setContent(line);
            row.addComponent(box);
            parent.addWidget(row);
            y += fontSize + 3;
        }
        return y;
    }

    /** 1.12.2 GLMarkdownRenderer.refTextColor: key 标签文本使用暖色高亮。 */
    private static final int KEY_TEXT_COLOR = 0xFFE1C385;
    private static final int BODY_TEXT_COLOR = 0xFFDDDDDD;
    private static final int HEADER_TEXT_COLOR = 0xFFFFFFFF;

    private record KeySpan(String text, int color) {}

    /** 按 1.12.2 ACMarkdownRenderer 把 ![key id="..."] 解析为实际按键名（未知 id 显示 "???"）。 */
    private static List<KeySpan> toSpans(String text, boolean header) {
        if (text.isEmpty()) return List.of();
        int baseColor = header ? HEADER_TEXT_COLOR : BODY_TEXT_COLOR;
        List<KeySpan> spans = new ArrayList<>();
        Matcher m = TutorialMdParser.KEY_TAG.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) spans.add(new KeySpan(text.substring(last, m.start()), baseColor));
            spans.add(new KeySpan(TutorialMdParser.resolveKeyName(m.group(1)), KEY_TEXT_COLOR));
            last = m.end();
        }
        if (last < text.length() || spans.isEmpty()) spans.add(new KeySpan(text.substring(last), baseColor));
        return spans;
    }

    /** 与 {@link #wrap(String, int)} 相同的逐字宽度换行，但保留分段颜色。 */
    private static List<List<KeySpan>> wrapSpans(List<KeySpan> spans, int maxChars) {
        List<List<KeySpan>> lines = new ArrayList<>();
        int limit = maxChars * 2;
        List<KeySpan> line = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        int runColor = 0;
        boolean hasRun = false;
        int width = 0;
        for (KeySpan span : spans) {
            String text = span.text();
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                int w = c > 127 ? 2 : 1;
                if (width + w > limit && (hasRun || !line.isEmpty())) {
                    if (hasRun) {
                        line.add(new KeySpan(run.toString(), runColor));
                        run.setLength(0);
                        hasRun = false;
                    }
                    lines.add(line);
                    line = new ArrayList<>();
                    width = 0;
                }
                if (!hasRun || runColor != span.color()) {
                    if (hasRun) line.add(new KeySpan(run.toString(), runColor));
                    run.setLength(0);
                    runColor = span.color();
                    hasRun = true;
                }
                run.append(c);
                width += w;
            }
        }
        if (hasRun) line.add(new KeySpan(run.toString(), runColor));
        if (!line.isEmpty()) lines.add(line);
        return lines;
    }

    /** 1.12.2 GLMarkdownRenderer.onTag("img"): 保持贴图宽高比，超宽时按 widthLimit 等比缩放。 */
    public static float[] fitImageSize(int texWidth, int texHeight, float widthLimit) {
        float w = texWidth;
        float h = texHeight;
        if (w > widthLimit && w > 0) {
            float scale = widthLimit / w;
            w = widthLimit;
            h = h * scale;
        }
        return new float[] { w, h };
    }

    /** 从 PNG 资源头读取贴图宽高（IHDR），用于按 1.12.2 逻辑等比缩放教程截图。 */
    private static int[] readTextureSize(ResourceLocation loc) {
        var res = Minecraft.getInstance().getResourceManager().getResource(loc);
        if (res.isEmpty()) return null;
        try (InputStream in = res.get().open()) {
            byte[] head = in.readNBytes(24);
            if (head.length < 24) return null;
            int w = ((head[16] & 0xFF) << 24) | ((head[17] & 0xFF) << 16)
                    | ((head[18] & 0xFF) << 8) | (head[19] & 0xFF);
            int h = ((head[20] & 0xFF) << 24) | ((head[21] & 0xFF) << 16)
                    | ((head[22] & 0xFF) << 8) | (head[23] & 0xFF);
            return w > 0 && h > 0 ? new int[] { w, h } : null;
        } catch (IOException e) {
            return null;
        }
    }

    private static List<String> wrap(String text, int maxChars) {
        List<String> out = new ArrayList<>();
        if (text.isEmpty()) return out;
        StringBuilder cur = new StringBuilder();
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int w = c > 127 ? 2 : 1;
            if (width + w > maxChars * 2 && !cur.isEmpty()) {
                out.add(cur.toString());
                cur.setLength(0);
                width = 0;
            }
            cur.append(c);
            width += w;
        }
        if (!cur.isEmpty()) out.add(cur.toString());
        return out;
    }

    private static TutorialEntry parseTutorial(String id, String raw) {
        String title = id, brief = "", content = "";
        int i1 = raw.indexOf("![title]");
        int i2 = raw.indexOf("![brief]");
        int i3 = raw.indexOf("![content]");
        if (i1 >= 0 && i2 > i1) title = raw.substring(i1 + 8, i2).trim();
        if (i2 >= 0 && i3 > i2) brief = raw.substring(i2 + 8, i3).trim();
        if (i3 >= 0) content = raw.substring(i3 + 10).trim();
        String misaka = Component.translatable("academy.tutorial.misaka", 1).getString();
        title = title.replace("![misakaname]", misaka);
        brief = brief.replace("![misakaname]", misaka);
        content = content.replace("![misakaname]", misaka);

        List<String> lines = new ArrayList<>();
        for (String rawLine : content.replace("\r", "").split("\n")) {
            String line = rawLine.trim();
            if (line.startsWith("```")) continue;
            if (line.startsWith("![") && line.contains("](")) {
                int open = line.indexOf("](");
                if (line.endsWith(")")) {
                    String path = line.substring(open + 2, line.length() - 1);
                    if (path.startsWith("academy:")) path = path.substring(8);
                    lines.add("!IMG:academy:" + path);
                    continue;
                }
            }
            line = line.replace("**", "").replace("__", "");
            lines.add(line);
        }
        return new TutorialEntry(id, title, brief, lines);
    }

    private static String readResource(ResourceLocation id) {
        var resOpt = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resOpt.isEmpty()) return "";
        try (InputStream in = resOpt.get().open()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private void updateListScroll() {
        Widget list = layout.frameLeftPartList.widget();
        if (list == null) return;
        listScroll = Math.clamp(listScroll, 0, Math.max(0, list.children.size() - LIST_VISIBLE_ROWS));
        int i = 0;
        for (Widget row : list.children.values()) {
            row.transform().y = 2 + (i - listScroll) * LIST_ROW_HEIGHT;
            row.transform().doesDraw = i >= listScroll && i < listScroll + LIST_VISIBLE_ROWS;
            i++;
        }
    }

    private void updateContentScroll() {
        Widget centerText = layout.frameRightPartCenterPartText.widget();
        if (centerText == null) return;
        int maxScroll = 0;
        for (Widget row : centerText.children.values()) {
            int base = lineBaseY.getOrDefault(row, 0);
            maxScroll = Math.max(maxScroll, (int) Math.ceil(base + row.transform().height));
        }
        maxContentScroll = Math.max(0, maxScroll - 208);
        contentScroll = Math.clamp(contentScroll, 0, maxContentScroll);
        for (Widget row : centerText.children.values()) {
            int base = lineBaseY.getOrDefault(row, 0);
            int y = base - contentScroll;
            row.transform().y = y;
            row.transform().doesDraw = y >= -16 && y + row.transform().height <= 210;
        }
        if (scrollBar != null) {
            scrollBar.setProgress(maxContentScroll > 0 ? (double) contentScroll / maxContentScroll : 0);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (selected < 0 || previews.isEmpty() || previewIndex >= previews.size()) return;
        Widget area = layout.frameRightPartShowWindowArea.widget();
        if (area == null || !area.transform().doesDraw) return;
        double s = uiScale;
        double ax = originX + area.absX * s;
        double ay = originY + area.absY * s;
        float w = (float) (area.transform().width * s);
        float h = (float) (area.transform().height * s);
        double mx = mouseX - ax, my = mouseY - ay;
        boolean hovering = mx >= 0 && mx < w && my >= 0 && my < h;
        RecipeViews.lastHoverStack = ItemStack.EMPTY;

        graphics.pose().pushPose();
        graphics.pose().translate(ax, ay, 0);
        for (RecipeViews.PreviewView view : RecipeViews.buildFor(previews.get(previewIndex))) {
            view.render(graphics, w, h, mx, my, hovering, (float) ax, (float) ay, (float) s);
        }
        graphics.pose().popPose();
        if (!RecipeViews.lastHoverStack.isEmpty()) {
            graphics.renderTooltip(this.font, RecipeViews.lastHoverStack, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        boolean handled = super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        if (scrollBar != null && selected >= 0 && gui.getDraggingWidget() != null
                && gui.getDraggingWidget().getComponent(DragBar.class) == scrollBar) {
            contentScroll = (int) Math.round(scrollBar.getRatio() * maxContentScroll);
            updateContentScroll();
            return true;
        }
        return handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Widget list = layout.frameLeftPartList.widget();
        boolean inList = false;
        if (list != null) {
            double lx = localX(mouseX), ly = localY(mouseY);
            inList = lx >= list.absX && lx <= list.absX + list.transform().effectiveWidth()
                    && ly >= list.absY && ly <= list.absY + list.transform().effectiveHeight();
        }
        if (inList) {
            int before = listScroll;
            listScroll += scrollY > 0 ? -1 : 1;
            updateListScroll();
            return listScroll != before;
        }
        if (selected < 0) return false;
        int before = contentScroll;
        contentScroll += scrollY > 0 ? -20 : 20;
        updateContentScroll();
        return contentScroll != before;
    }
}
