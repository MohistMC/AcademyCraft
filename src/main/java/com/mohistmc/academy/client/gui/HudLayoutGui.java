package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.ui.layout.UiEditLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** HUD Layout editor driven by guis/ui_edit.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class HudLayoutGui extends AcademyCGuiScreen {

    private final UiEditLayout layout = new UiEditLayout();

    public HudLayoutGui() {
        super(Component.translatable("gui.academy.hud.title"));
        returnToTerminalOnEsc();
    }

    @Override
    protected void initGui() {
        installLayout(layout);
        Widget body = layout.mainBody.widget();
        Widget template = layout.mainBodyTemplate.widget();
        template.transform().doesDraw = false;

        layout.mainHeaderText.content(Component.translatable("gui.academy.hud.title").getString());
        layout.editboxTextXText.content("X-");
        layout.editboxTextYText.content("Y-");
        layout.editboxEditXText.content("X+");
        layout.editboxEditYText.content("Y+");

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

        layout.editboxTextX.onClick(() -> shift(selected[0], -10, 0));
        layout.editboxEditX.onClick(() -> shift(selected[0], 10, 0));
        layout.editboxTextY.onClick(() -> shift(selected[0], 0, -10));
        layout.editboxEditY.onClick(() -> shift(selected[0], 0, 10));
        layout.mainHeader.onClick(this::backToTerminal);
    }

    private void shift(String id, int dx, int dy) {
        HudLayoutConfig.Element e = HudLayoutConfig.get(id);
        HudLayoutConfig.set(id, e.enabled, e.offsetX + dx, e.offsetY + dy);
        Minecraft.getInstance().setScreen(new HudLayoutGui());
    }
}
