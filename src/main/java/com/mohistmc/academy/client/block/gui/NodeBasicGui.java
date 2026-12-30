package com.mohistmc.academy.client.block.gui;

import com.mohistmc.academy.world.menu.NodeBasicMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Basic wireless node GUI (1.12.2 GuiNode: inventory + wireless pages + info area). */
@OnlyIn(Dist.CLIENT)
public class NodeBasicGui extends BaseNodeGui<NodeBasicMenu> {

    public NodeBasicGui(NodeBasicMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }
}
