package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Frequency Transmitter App: operation guide (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class FreqTransmitterGui extends AcademyCGuiScreen {

    public FreqTransmitterGui() {
        super(Component.translatable("app.academy.freq_transmitter"));
    }

    @Override
    protected void initGui() {
        Widget panel = new Widget("main");
        panel.transform().x = 0;
        panel.transform().y = 0;
        panel.transform().width = 240;
        panel.transform().height = 160;
        String[] keys = {"gui.academy.freq.title", "gui.academy.freq.help",
                "gui.academy.freq.step1", "gui.academy.freq.step2", "gui.academy.freq.step3"};
        int y = 10;
        for (String key : keys) {
            Widget row = new Widget("line_" + y);
            row.transform().x = 8;
            row.transform().y = y;
            row.transform().width = 224;
            row.transform().height = 14;
            TextBox box = new TextBox();
            box.fontSize = 9;
            box.color = key.equals("gui.academy.freq.title") ? 0xFF00BCD4 : 0xFFCCCCCC;
            box.setContent(Component.translatable(key).getString());
            row.addComponent(box);
            panel.addWidget(row);
            y += key.equals("gui.academy.freq.title") ? 22 : 16;
        }
        gui.addWidget(panel);
        bind("main", this::backToTerminal);
    }
}
