package com.mohistmc.academy.client.block.gui;

import com.mohistmc.academy.world.menu.NodeStandardMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Standard wireless node GUI (1.12.2 GuiNode: inventory + wireless pages + info area). */
@OnlyIn(Dist.CLIENT)
public class NodeStandardGui extends BaseNodeGui<NodeStandardMenu> {

    public NodeStandardGui(NodeStandardMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }
}
