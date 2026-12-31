package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.CGuiScreen;
import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.WidgetContainer;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.loader.CGUIDocument;
import com.mohistmc.academy.AcademyCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Shared helper for AcademyCraft CGUI (1.12.2 XML-driven) screens. */
@OnlyIn(Dist.CLIENT)
public abstract class AcademyCGuiScreen extends CGuiScreen {

    /** 1.12.2 TerminalUI stayed mounted as AuxGui; screens launched from the terminal return to it on ESC. */
    protected boolean returnToTerminalOnEsc = false;

    protected AcademyCGuiScreen(Component title) {
        super(title);
    }

    public AcademyCGuiScreen returnToTerminalOnEsc() {
        this.returnToTerminalOnEsc = true;
        return this;
    }

    @Override
    protected boolean onEscape() {
        if (!returnToTerminalOnEsc) return false;
        backToTerminal();
        return true;
    }

    /** Loads an old 1.12.2 CGUI XML document into this screen's widget tree. */
    protected WidgetContainer loadGui(String xmlPath) {
        WidgetContainer doc = CGUIDocument.read(
                ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, xmlPath));
        for (Widget widget : doc.children.values()) {
            gui.addWidget(widget);
        }
        return doc;
    }

    protected Widget widget(String path) {
        return gui.getWidget(path);
    }

    protected void setText(String path, String text) {
        Widget w = widget(path);
        if (w != null) {
            TextBox box = w.getComponent(TextBox.class);
            if (box != null) box.setContent(text);
        }
    }

    protected void setLocalized(String path, String key) {
        Widget w = widget(path);
        if (w != null) {
            TextBox box = w.getComponent(TextBox.class);
            if (box != null) {
                box.localized = true;
                box.setContent(key);
            }
        }
    }

    protected void bind(String path, Runnable action) {
        Widget w = widget(path);
        if (w != null) w.listenClick(action);
    }

    protected void backToTerminal() {
        Minecraft.getInstance().setScreen(new DataTerminalGui());
    }
}
