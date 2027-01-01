package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DragBar;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.ui.layout.AboutLayout;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** About app, reproducing 1.12.2 AppAbout.AboutUI (guis/about.xml + config/about.conf layout). */
@OnlyIn(Dist.CLIENT)
public class AboutAppGui extends AcademyCGuiScreen {

    private static final float FONT_SIZE = 30f;

    private static final int TEXT_DISABLE = 0xFFFFFFFF;
    private static final int TEXT_ENABLE = 0xFF3D3F4B;
    private static final int BTN_DISABLE = 0x33FFFFFF;
    private static final int BTN_ENABLE = 0x80FFFFFF;
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int LINK_COLOR = 0xFF5BB4FF;
    private static final int LINK_COLOR_HOVER = 0xFF8ECBFF;

    private enum Tab { CREDITS, DONATE }

    private enum TextAlign { LEFT, CENTER, RIGHT }

    private static class TextItem {
        float x;
        float y;
        String text;
        TextAlign align;
        boolean bold;
        float fontSize = FONT_SIZE;

        TextItem(float x, float y, String text, TextAlign align) {
            this.x = x;
            this.y = y;
            this.text = text;
            this.align = align;
        }

        TextItem setBold() {
            this.bold = true;
            return this;
        }

        TextItem setFontSize(float size) {
            this.fontSize = size;
            return this;
        }
    }

    private static class LinkItem extends TextItem {
        String url;

        LinkItem(float x, float y, String text, String url, TextAlign align) {
            super(x, y, text, align);
            this.url = url;
        }
    }

    private final AboutLayout layout = new AboutLayout();
    private final List<TextItem> credits = new ArrayList<>();
    private final List<TextItem> donate = new ArrayList<>();
    private Tab tab = Tab.CREDITS;
    private float creditsMaxY;
    private Widget btnCredits;
    private Widget btnDonate;
    private Widget scrollArea;
    private DragBar dragBar;
    private String hoveringUrl;

    public AboutAppGui() {
        super(Component.translatable("item.academy.app_about"));
    }

    @Override
    protected void initGui() {
        initTexts();
        installLayout(layout);
        btnCredits = layout.mainAreaBtnCredits.widget();
        btnDonate = layout.mainAreaBtnDonate.widget();
        scrollArea = layout.mainAreaScrollArea.widget();
        dragBar = layout.mainAreaDragBarDragBar.component();
        layout.mainAreaBtnCredits.onClick(() -> setTab(Tab.CREDITS));
        layout.mainAreaBtnDonate.onClick(() -> setTab(Tab.DONATE));
        setTab(Tab.CREDITS);
    }

    private void initTexts() {
        credits.clear();
        donate.clear();

        List<String> header = new ArrayList<>();
        List<String[]> staff = new ArrayList<>();
        try {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "texts/about_credits.txt");
            var resOpt = Minecraft.getInstance().getResourceManager().getResource(id);
            if (resOpt.isPresent()) {
                try (InputStream in = resOpt.get().open();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String[] currentGroup = null;
                    String ln;
                    while ((ln = reader.readLine()) != null) {
                        if (ln.isBlank()) continue;
                        String trimmed = ln.trim();
                        if (trimmed.startsWith("==") && trimmed.endsWith("==")) {
                            currentGroup = new String[]{trimmed.substring(2, trimmed.length() - 2).trim()};
                            staff.add(currentGroup);
                        } else if (Character.isWhitespace(ln.charAt(0)) && currentGroup != null) {
                            String[] grown = Arrays.copyOf(currentGroup, currentGroup.length + 1);
                            grown[currentGroup.length] = trimmed;
                            currentGroup = grown;
                            staff.set(staff.size() - 1, currentGroup);
                        } else if (currentGroup == null) {
                            header.add(trimmed);
                        }
                    }
                }
            }
        } catch (IOException ignored) {
            // Credits resource is shipped with the mod; leave the lists empty if unavailable.
        }

        List<TextItem> l = credits;
        float y = 2 * FONT_SIZE;
        for (String s : header) {
            l.add(new TextItem(0, y, s, TextAlign.CENTER).setBold());
            y += FONT_SIZE;
        }

        y += 2 * FONT_SIZE;
        for (String[] group : staff) {
            l.add(new TextItem(-30, y, group[0], TextAlign.RIGHT).setBold());
            for (int i = 1; i < group.length; i++) {
                l.add(new TextItem(30, y, group[i], TextAlign.LEFT));
                y += FONT_SIZE;
            }
            y += 0.5f * FONT_SIZE;
        }

        // Legacy supporter list removed for the 1.21.1 port; keep the closing line from 1.12.2.
        y += FONT_SIZE;
        l.add(new TextItem(0, y, "Thank you for playing!", TextAlign.CENTER).setBold());
        y += FONT_SIZE;
        creditsMaxY = y + 30;

        String[] lines = new String[8];
        for (int i = 0; i < lines.length; i++) {
            lines[i] = (i >= 4 && i <= 6) ? ""
                    : Component.translatable("ac.about.donate.line" + (i < 4 ? i + 1 : 5)).getString();
        }
        float dy = 100;
        float dx = -280;
        for (String s : lines) {
            if (s.startsWith("!!")) {
                int ix = s.indexOf('|');
                String url = s.substring(ix + 1);
                String text = s.substring(2, ix);
                dy += 10;
                donate.add(new LinkItem(dx, dy, text, url, TextAlign.LEFT).setFontSize(40));
                dy += 50;
            } else {
                boolean rightAlign = false;
                if (s.startsWith("]")) {
                    rightAlign = true;
                    s = s.substring(1);
                }
                donate.add(new TextItem(rightAlign ? -dx : dx, dy, s,
                        rightAlign ? TextAlign.RIGHT : TextAlign.LEFT));
                dy += 30;
            }
        }
    }

    private void setTab(Tab type) {
        tab = type;
        setTabButtonEnable(btnCredits, tab == Tab.CREDITS);
        setTabButtonEnable(btnDonate, tab == Tab.DONATE);
        if (dragBar != null) dragBar.setProgress(0);
        hoveringUrl = null;
    }

    private static void setTabButtonEnable(Widget btn, boolean enable) {
        if (btn == null) return;
        Widget glow = btn.child("glow");
        if (glow != null) {
            DrawTexture tex = glow.getComponent(DrawTexture.class);
            if (tex != null) tex.enabled = enable;
        }
        Widget text = btn.child("text");
        if (text != null) {
            TextBox box = text.getComponent(TextBox.class);
            if (box != null) box.color = enable ? TEXT_ENABLE : TEXT_DISABLE;
        }
        DrawTexture tex = btn.getComponent(DrawTexture.class);
        if (tex != null) tex.color = enable ? BTN_ENABLE : BTN_DISABLE;
    }

    private static double absScale(Widget widget) {
        double scale = 1.0;
        for (Widget w = widget; w != null; w = w.parent) {
            if (w.transform() != null) scale *= w.transform().scale;
        }
        return scale;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (scrollArea == null) return;

        double scale = absScale(scrollArea);
        double width = scrollArea.transform().width;
        double height = scrollArea.transform().height;
        double centerX = scrollArea.absX + width * scale / 2.0;
        double top = scrollArea.absY;
        double yOffset = tab == Tab.CREDITS && dragBar != null
                ? dragBar.getProgress() * (creditsMaxY - height + 50)
                : 0;

        double[] mouse = toLocal(mouseX, mouseY);
        double areaX = scrollArea.absX;
        double areaY = scrollArea.absY;
        double areaW = width * scale;
        double areaH = height * scale;
        boolean inArea = mouse[0] >= areaX && mouse[0] < areaX + areaW
                && mouse[1] >= areaY && mouse[1] < areaY + areaH;

        int sx0 = (int) Math.floor(originX + areaX * uiScale);
        int sy0 = (int) Math.floor(originY + areaY * uiScale);
        int sx1 = (int) Math.ceil(originX + (areaX + areaW) * uiScale);
        int sy1 = (int) Math.ceil(originY + (areaY + areaH) * uiScale);
        graphics.enableScissor(Math.max(0, sx0), Math.max(0, sy0),
                Math.min(this.width, sx1), Math.min(this.height, sy1));

        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(uiScale, uiScale, 1f);

        Font font = Minecraft.getInstance().font;
        List<TextItem> list = tab == Tab.CREDITS ? credits : donate;
        String hover = null;
        for (TextItem item : list) {
            float itemY = item.y - (float) yOffset;
            if (itemY <= -50 || itemY >= height + 50) continue;
            double itemScale = (item.fontSize / 9f) * scale;
            double textW = font.width(item.text) * itemScale;
            double canvasY = top + itemY * scale;
            double canvasX = switch (item.align) {
                case CENTER -> centerX + item.x * scale - textW / 2.0;
                case RIGHT -> centerX + item.x * scale - textW;
                case LEFT -> centerX + item.x * scale;
            };
            boolean hovering = false;
            if (item instanceof LinkItem link && inArea
                    && mouse[0] >= canvasX && mouse[0] <= canvasX + textW
                    && mouse[1] >= canvasY && mouse[1] <= canvasY + item.fontSize * scale) {
                hover = link.url;
                hovering = true;
            }
            int color = item instanceof LinkItem
                    ? (hovering ? LINK_COLOR_HOVER : LINK_COLOR)
                    : TEXT_COLOR;
            drawItem(graphics, font, item, canvasX, canvasY, itemScale, color);
        }
        hoveringUrl = hover;

        graphics.pose().popPose();
        graphics.disableScissor();
    }

    private static void drawItem(GuiGraphics graphics, Font font, TextItem item,
                                 double x, double y, double scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate((float) x, (float) y, 0);
        graphics.pose().scale((float) scale, (float) scale, 1f);
        if (item.bold) {
            graphics.drawString(font, Component.literal(item.text)
                    .withStyle(ChatFormatting.BOLD), 0, 0, color, false);
        } else {
            graphics.drawString(font, item.text, 0, 0, color, false);
        }
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && hoveringUrl != null) {
            String url = hoveringUrl;
            hoveringUrl = null;
            Util.getPlatform().openUri(url);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (dragBar != null && scrollY != 0) {
            // 1.12.2: progress -= dwheel * 0.001f * 0.2f (LWJGL2 wheel notch = 120).
            double progress = dragBar.getProgress() - scrollY * 0.024;
            dragBar.setProgress(Math.clamp(progress, 0, 1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
