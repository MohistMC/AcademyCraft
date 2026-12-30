package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.gui.SkillTreeGui;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.menu.DevNormalMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Normal Developer screen: status plus a shortcut to the CGUI skill tree. */
@OnlyIn(Dist.CLIENT)
public class DevNormalGui extends AcademyCGuiContainerScreen<DevNormalMenu> {

    public DevNormalGui(DevNormalMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadMachineGui("guis/rework/page_inv.xml");
        Widget main = widget("main");
        if (main == null) return;
        addLine(main, "dev_title", 8, 4, 0xFF00BCD4, 9);
        addLine(main, "dev_status", 8, 18, 0xFFCCCCCC, 8);
        addLine(main, "dev_energy", 8, 32, 0xFFCCCCCC, 8);
        addLine(main, "dev_hint", 8, 46, 0xFF888888, 8);
        Widget open = new Widget("dev_open_tree");
        open.transform().x = 8;
        open.transform().y = 62;
        open.transform().width = 100;
        open.transform().height = 14;
        TextBox label = new TextBox();
        label.fontSize = 9;
        label.color = 0xFF66DDFF;
        label.setContent(Component.translatable("gui.academy.tree.title").getString());
        open.addComponent(label);
        open.listenClick(() -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new SkillTreeGui(false, false, DevMachineType.NORMAL,
                    DevMachineType.NORMAL.energy, DevMachineType.NORMAL.energy, null));
        });
        main.addWidget(open);
        refresh();
    }

    private static void addLine(Widget parent, String name, int x, int y, int color, float fontSize) {
        Widget w = new Widget(name);
        w.transform().x = x;
        w.transform().y = y;
        w.transform().width = 156;
        w.transform().height = 12;
        TextBox box = new TextBox();
        box.fontSize = fontSize;
        box.color = color;
        w.addComponent(box);
        parent.addWidget(w);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
    }

    private void refresh() {
        setText("main/dev_title", Component.translatable("gui.academy.dev.title").getString());
        setText("main/dev_status", Component.translatable("gui.academy.dev.standby").getString());
        setText("main/dev_energy", Component.translatable("gui.academy.tree.if_energy").getString()
                + ": " + DevMachineType.NORMAL.energy);
        setText("main/dev_hint", Component.translatable("gui.academy.tree.title_suffix",
                DevMachineType.NORMAL.displayName().getString()).getString());
    }
}
