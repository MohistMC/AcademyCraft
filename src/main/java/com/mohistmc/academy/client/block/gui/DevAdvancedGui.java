package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.network.ConsoleCommandPacket;
import com.mohistmc.academy.world.block.entity.DevAdvancedBlockEntity;
import com.mohistmc.academy.world.menu.DevAdvancedMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/** Advanced Developer console GUI (1.12.2 CGUI): status + command input. */
@OnlyIn(Dist.CLIENT)
public class DevAdvancedGui extends AcademyCGuiContainerScreen<DevAdvancedMenu> {

    private static final ResourceLocation UI_DEV_ADVANCED = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/guis/ui/ui_developerright.png");

    public DevAdvancedGui(DevAdvancedMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadMachineGui("guis/rework/page_inv.xml");
        Widget block = widget("main/ui_block");
        if (block != null) {
            DrawTexture dt = block.getComponent(DrawTexture.class);
            if (dt != null) dt.setTexture(UI_DEV_ADVANCED);
        }
        Widget main = widget("main");
        if (main == null) return;
        addLine(main, "console_title", 8, 5, 0xFF00BCD4, 9);
        addLine(main, "console_status", 8, 30, 0xFFCCCCCC, 8);
        addLine(main, "console_coil", 8, 44, 0xFFCCCCCC, 8);
        addLine(main, "console_hint", 8, 96, 0xFF888888, 8);

        Widget input = new Widget("console_input");
        input.transform().x = 8;
        input.transform().y = 80;
        input.transform().width = 140;
        input.transform().height = 14;
        TextBox box = new TextBox();
        box.fontSize = 9;
        box.color = 0xFF00FF00;
        box.allowEdit = true;
        box.maxLength = 24;
        box.onSubmit = () -> {
            String cmd = box.getContent().trim().toLowerCase(Locale.ROOT);
            if (!cmd.isEmpty() && menu.pos != null) {
                PacketDistributor.sendToServer(new ConsoleCommandPacket(menu.pos, cmd));
            }
            box.setContent("");
        };
        input.addComponent(box);
        main.addWidget(input);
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
        setText("main/console_title", Component.translatable("gui.academy.dev.title").getString());
        if (blockEntity() instanceof DevAdvancedBlockEntity dev) {
            String status = dev.isReadyForReset()
                    ? Component.translatable("gui.academy.dev.ready").getString()
                    : Component.translatable("gui.academy.dev.standby").getString();
            setText("main/console_status", status);
            String coil = dev.hasCoil()
                    ? Component.translatable("gui.academy.dev.coil_ok").getString()
                    : Component.translatable("gui.academy.dev.coil_missing").getString();
            String factor = dev.hasFactor()
                    ? Component.translatable("gui.academy.dev.factor_ok").getString()
                    : Component.translatable("gui.academy.dev.factor_missing").getString();
            setText("main/console_coil", coil + "  " + factor);
        }
        setText("main/console_hint", Component.translatable("gui.academy.dev.console_hint").getString());
    }
}
