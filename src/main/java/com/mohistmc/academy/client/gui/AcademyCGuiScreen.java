package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.CGuiScreen;
import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.WidgetContainer;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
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

    /** Installs a Java-declared UiLayout into the CGUI widget tree (P3 replacement for loadGui). */
    protected final WidgetContainer installLayout(UiLayout layout) {
        UiBuilder builder = new UiBuilder();
        layout.build(builder);
        WidgetContainer doc = builder.build();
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
