package com.mohistmc.academy.client;

import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;
import cn.lambdalib2.cgui.CGui;
import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.WidgetContainer;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.ProgressBar;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.loader.CGUIDocument;
import com.mohistmc.academy.AcademyCraft;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 1.12.2 TerminalInstallEffect: 4s boot/install progress with 0.2s fade-in/out
 * and 0.7s hold, driven by guis/terminal_installing.xml.
 */
@OnlyIn(Dist.CLIENT)
public class TerminalInstallProgress extends AuxGui {

    public static final TerminalInstallProgress INSTANCE = new TerminalInstallProgress();
    private static final long ANIM_LENGTH = 4000;
    private static final long WAIT = 700;
    private static final long BLEND_IN = 200;
    private static final long BLEND_OUT = 200;

    static { AuxGuiHandler.register(INSTANCE); }

    private boolean installing = false;
    private long startTime = 0;
    private CGui gui;
    private final Map<Object, Integer> baseAlpha = new IdentityHashMap<>();

    private TerminalInstallProgress() {}

    public static void start() {
        INSTANCE.installing = true;
        INSTANCE.startTime = System.currentTimeMillis();
        INSTANCE.gui = new CGui();
        INSTANCE.baseAlpha.clear();
        WidgetContainer doc = CGUIDocument.read(
                ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "guis/terminal_installing.xml"));
        for (Widget w : doc.children.values()) {
            INSTANCE.gui.addWidget(w);
            INSTANCE.captureAlphas(w);
        }
    }

    public static boolean isInstalling() {
        return INSTANCE.installing;
    }

    private void captureAlphas(Widget w) {
        for (var comp : w.components) {
            if (comp instanceof DrawTexture dt) baseAlpha.put(dt, dt.color >>> 24);
            else if (comp instanceof TextBox box) baseAlpha.put(box, box.color >>> 24);
            else if (comp instanceof ProgressBar bar) baseAlpha.put(bar, bar.color >>> 24);
        }
        for (Widget child : w.children.values()) captureAlphas(child);
    }

    private void applyAlpha(Widget w, double blend) {
        for (var comp : w.components) {
            if (comp instanceof DrawTexture dt) {
                int a = baseAlpha.getOrDefault(dt, 255);
                dt.color = (dt.color & 0x00FFFFFF) | ((int) (a * blend) << 24);
            } else if (comp instanceof TextBox box) {
                int a = baseAlpha.getOrDefault(box, 255);
                // 1.12.2 TerminalInstallEffect: 0.1 floor + 0.9 * alpha for text
                box.color = (box.color & 0x00FFFFFF)
                        | ((int) (255 * (0.1 + 0.9 * (a / 255.0) * blend)) << 24);
            } else if (comp instanceof ProgressBar bar) {
                int a = baseAlpha.getOrDefault(bar, 255);
                bar.color = (bar.color & 0x00FFFFFF) | ((int) (a * blend) << 24);
            }
        }
        for (Widget child : w.children.values()) applyAlpha(child, blend);
    }

    @Override
    public void draw(GuiGraphics graphics, int screenWidth, int screenHeight, float partialTick) {
        if (!installing || gui == null) return;
        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed >= ANIM_LENGTH + WAIT) {
            installing = false;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;

        double progress = Math.min(elapsed / (double) ANIM_LENGTH, 1.0);
        double blend = elapsed < BLEND_IN ? elapsed / (double) BLEND_IN
                : elapsed > ANIM_LENGTH ? Math.max(0, 1 - (elapsed - ANIM_LENGTH) / (double) BLEND_OUT)
                : 1.0;

        for (Widget w : gui.root.children.values()) {
            applyAlpha(w, blend);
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
