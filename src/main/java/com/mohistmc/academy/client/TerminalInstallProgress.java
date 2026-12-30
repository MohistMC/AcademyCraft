package com.mohistmc.academy.client;

import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;
import cn.lambdalib2.cgui.CGui;
import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.WidgetContainer;
import cn.lambdalib2.cgui.component.ProgressBar;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.loader.CGUIDocument;
import com.mohistmc.academy.AcademyCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Terminal install progress driven by guis/terminal_installing.xml (1.12.2 CGUI). */
@OnlyIn(Dist.CLIENT)
public class TerminalInstallProgress extends AuxGui {

    public static final TerminalInstallProgress INSTANCE = new TerminalInstallProgress();
    private static final int DURATION_MS = 3000;

    static { AuxGuiHandler.register(INSTANCE); }

    private boolean installing = false;
    private long startTime = 0;
    private CGui gui;

    private TerminalInstallProgress() {}

    public static void start() {
        INSTANCE.installing = true;
        INSTANCE.startTime = System.currentTimeMillis();
        INSTANCE.gui = new CGui();
        WidgetContainer doc = CGUIDocument.read(
                ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "guis/terminal_installing.xml"));
        for (Widget w : doc.children.values()) INSTANCE.gui.addWidget(w);
    }

    public static boolean isInstalling() {
        return INSTANCE.installing;
    }

    @Override
    public void draw(GuiGraphics graphics, int screenWidth, int screenHeight, float partialTick) {
        if (!installing || gui == null) return;
        float progress = Math.min((System.currentTimeMillis() - startTime) / (float) DURATION_MS, 1.0f);
        if (progress >= 1.0f) {
            installing = false;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;

        for (Widget w : gui.root.children.values()) {
            ProgressBar bar = w.getComponent(ProgressBar.class);
            if (bar != null) bar.progress = progress;
            for (Widget child : w.children.values()) {
                ProgressBar childBar = child.getComponent(ProgressBar.class);
                if (childBar != null) childBar.progress = progress;
                TextBox box = child.getComponent(TextBox.class);
                if (box != null && ("tag".equals(child.name) || box.getContent().contains("%"))) {
                    box.setContent(String.format(Component.translatable("gui.academy.terminal.installing").getString(),
                            progress * 100));
                }
            }
        }
        Widget root = gui.root.children.values().iterator().next();
        int ox = (screenWidth - (int) root.transform().width) / 2 - (int) root.transform().x;
        int oy = (screenHeight - (int) root.transform().height) / 2 - (int) root.transform().y;
        gui.render(graphics, 0, 0, 0, ox, oy, screenWidth, screenHeight);
    }
}
