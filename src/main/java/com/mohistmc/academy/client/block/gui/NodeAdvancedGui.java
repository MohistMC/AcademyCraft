package com.mohistmc.academy.client.block.gui;

import com.mohistmc.academy.world.menu.NodeAdvancedMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Advanced wireless node GUI (1.12.2 GuiNode: inventory + wireless pages + info area). */
@OnlyIn(Dist.CLIENT)
public class NodeAdvancedGui extends BaseNodeGui<NodeAdvancedMenu> {

    public NodeAdvancedGui(NodeAdvancedMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }
}
