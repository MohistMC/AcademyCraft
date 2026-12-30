package com.mohistmc.academy.client.gui;

import com.mohistmc.academy.AcademyCraft;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Scrollable text viewer for AcademyCraft documentation resources. */
@OnlyIn(Dist.CLIENT)
public class TextResourceGui extends AcademyScreen {

    private static final int GUI_WIDTH = 440;
    private static final int GUI_HEIGHT = 320;
    private static final int LINE_HEIGHT = 13;
    private static final int HEADER_H = 34;
    private static final int FOOTER_H = 20;

    private final String resourcePath;
    private final List<String> lines = new ArrayList<>();
    private int scroll = 0;
    private int maxScroll = 0;

    public TextResourceGui(Component title, String resourcePath) {
        super(title);
        this.resourcePath = resourcePath;
    }

    @Override
    protected void init() {
        super.init();
        centerGui(GUI_WIDTH, GUI_HEIGHT);
        loadLines();
        int visible = (GUI_HEIGHT - HEADER_H - FOOTER_H) / LINE_HEIGHT;
        maxScroll = Math.max(0, lines.size() - visible);
        scroll = Math.min(scroll, maxScroll);
    }

    private void loadLines() {
        lines.clear();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, resourcePath);
        var resOpt = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resOpt.isEmpty()) {
            lines.add("Missing resource: " + resourcePath);
            return;
        }
        try (InputStream in = resOpt.get().open();
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String ln;
            while ((ln = reader.readLine()) != null) {
                lines.add(ln);
            }
        } catch (IOException e) {
            lines.add("Failed to load: " + resourcePath);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        drawBackground(graphics, 0xE8080E1C);
        drawBorder(graphics, guiLeft, guiTop, GUI_WIDTH, GUI_HEIGHT, AcademyColors.ACCENT);
        drawTopBar(graphics, this.title.getString());
        drawBackButton(graphics, guiLeft + 5, guiTop + 32, mouseX, mouseY);

        int visible = (GUI_HEIGHT - HEADER_H - FOOTER_H) / LINE_HEIGHT;
        int y = guiTop + HEADER_H;
        for (int i = scroll; i < Math.min(lines.size(), scroll + visible); i++) {
            String ln = lines.get(i);
            int color = ln.startsWith("==") ? AcademyColors.TEXT_ACCENT : AcademyColors.TEXT;
            String text = ln.startsWith("==") ? ln.replace("==", "").trim() : ln;
            graphics.drawString(this.font, text, guiLeft + 30, y, color);
            y += LINE_HEIGHT;
        }

        String footer = (scroll + 1) + " / " + Math.max(1, lines.size());
        graphics.drawString(this.font, footer, guiLeft + GUI_WIDTH - this.font.width(footer) - 8,
                guiTop + GUI_HEIGHT - 14, AcademyColors.TEXT_SECONDARY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(deltaY) * 3));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovered(guiLeft + 5, guiTop + 32, 18, 18, (int) mouseX, (int) mouseY)) {
            if (this.minecraft != null) {
                this.minecraft.setScreen(new DataTerminalGui());
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
