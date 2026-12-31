package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** HUD Layout editor driven by guis/ui_edit.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class HudLayoutGui extends AcademyCGuiScreen {

    public HudLayoutGui() {
        super(Component.translatable("gui.academy.hud.title"));
        returnToTerminalOnEsc();
    }

    @Override
    protected void initGui() {
        loadGui("guis/ui_edit.xml");
        Widget body = widget("main/body");
        Widget template = widget("main/body/template");
        if (body == null || template == null) return;
        template.transform().doesDraw = false;

        setText("main/header", Component.translatable("gui.academy.hud.title").getString());
        setText("editbox/text_x", "X-");
        setText("editbox/text_y", "Y-");
        setText("editbox/edit_x", "X+");
        setText("editbox/edit_y", "Y+");

        final String[] selected = {HudLayoutConfig.ELEMENTS[0]};
        int y = 0;
        for (String id : HudLayoutConfig.ELEMENTS) {
            HudLayoutConfig.Element e = HudLayoutConfig.get(id);
            Widget row = template.copy();
            row.name = "row_" + id;
            row.transform().doesDraw = true;
            row.transform().x = 0;
            row.transform().y = y;
            row.transform().width = 128;
            row.transform().height = 24;
            TextBox box = row.getComponent(TextBox.class);
            if (box != null) {
                box.fontSize = 9;
                box.setContent(Component.translatable("gui.academy.hud." + id).getString()
                        + " " + Component.translatable(e.enabled
                        ? "gui.academy.hud.enabled" : "gui.academy.hud.disabled").getString()
                        + " (" + e.offsetX + "," + e.offsetY + ")");
            }
            row.listenClick(() -> {
                selected[0] = id;
                HudLayoutConfig.set(id, !e.enabled, e.offsetX, e.offsetY);
                Minecraft.getInstance().setScreen(new HudLayoutGui());
            });
            body.addWidget(row);
            y += 28;
        }

        bind("editbox/text_x", () -> shift(selected[0], -10, 0));
        bind("editbox/edit_x", () -> shift(selected[0], 10, 0));
        bind("editbox/text_y", () -> shift(selected[0], 0, -10));
        bind("editbox/edit_y", () -> shift(selected[0], 0, 10));
        bind("main/header", this::backToTerminal);
    }

    private void shift(String id, int dx, int dy) {
        HudLayoutConfig.Element e = HudLayoutConfig.get(id);
        HudLayoutConfig.set(id, e.enabled, e.offsetX + dx, e.offsetY + dy);
        Minecraft.getInstance().setScreen(new HudLayoutGui());
    }
}
