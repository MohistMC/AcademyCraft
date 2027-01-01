package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageInvLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.world.menu.WindGenMainMenu;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 GuiWindGenMain: InventoryPage("windmain") + altitude property. */
@OnlyIn(Dist.CLIENT)
public class WindMainGui extends AcademyCGuiContainerScreen<WindGenMainMenu> {
    private final PageInvLayout layout = new PageInvLayout();

    private static final ResourceLocation UI_WINDMAIN = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/guis/ui/ui_windmain.png");

    public WindMainGui(WindGenMainMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadMachineGui(layout);
        Widget block = layout.mainUiBlock.widget();
        if (block != null) {
            DrawTexture dt = block.getComponent(DrawTexture.class);
            if (dt != null) dt.setTexture(UI_WINDMAIN);
        }
        MachineInfoArea info = new MachineInfoArea(183, 5, List.of(),
                List.of("gui.academy.common.prop.altitude"), false);
        mountInfoArea(info);
        info.setProperty(0, menu.pos == null ? "0" : String.valueOf(menu.pos.getY()));
    }
}
