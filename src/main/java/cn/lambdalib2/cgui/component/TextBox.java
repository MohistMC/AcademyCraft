package cn.lambdalib2.cgui.component;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Text box component, directly mapped from 1.12.2 CGUI XML. */
public class TextBox extends CGUIComponent {

    public String content = "";
    public String font = "default";
    public float fontSize = 10;
    public String align = "LEFT";
    public String heightAlign = "CENTER";
    public int color = 0xFFFFFFFF;
    public boolean localized = false;
    public boolean allowEdit = false;
    public Runnable onSubmit = null;
    public boolean emit = false;
    public boolean doesEcho = false;
    public String echoChar = "*";
    public float xOffset = 0;
    public float yOffset = 0;
    public int maxLength = 32;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content == null ? "" : content;
    }

    public String getDisplayText() {
        String text = localized ? Component.translatable(content).getString() : content;
        if (doesEcho && allowEdit && !text.isEmpty()) return echoChar.repeat(text.length());
        return text;
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (widget == null || widget.transform() == null) return;
        String text = getDisplayText();
        if (text == null || text.isEmpty()) return;
        if (!doesEcho && allowEdit && widget.isFocused()) text += "_";

        Transform t = widget.transform();
        float scale = Math.max(0.5f, fontSize / 9f);
        int textW = (int) (Minecraft.getInstance().font.width(text) * scale);
        int textH = (int) (9 * scale);
        int w = (int) Math.round(t.width);
        int h = (int) Math.round(t.height);

        int tx = switch (align.toUpperCase()) {
            case "RIGHT" -> w - textW - (int) xOffset;
            case "CENTER" -> (w - textW) / 2 + (int) xOffset;
            default -> (int) xOffset;
        };
        int ty = switch (heightAlign.toUpperCase()) {
            case "BOTTOM" -> h - textH - (int) yOffset;
            case "CENTER" -> (h - textH) / 2 + (int) yOffset;
            default -> (int) yOffset;
        };

        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(Minecraft.getInstance().font, text, (int) (tx / scale), (int) (ty / scale), color, false);
        graphics.pose().popPose();
    }

    @Override
    public TextBox copy() {
        TextBox c = new TextBox();
        copyShared(c);
        c.content = content;
        c.font = font;
        c.fontSize = fontSize;
        c.align = align;
        c.heightAlign = heightAlign;
        c.color = color;
        c.localized = localized;
        c.allowEdit = allowEdit;
        c.onSubmit = onSubmit;
        c.emit = emit;
        c.doesEcho = doesEcho;
        c.echoChar = echoChar;
        c.xOffset = xOffset;
        c.yOffset = yOffset;
        c.maxLength = maxLength;
        return c;
    }
}
