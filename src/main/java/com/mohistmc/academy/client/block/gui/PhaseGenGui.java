package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageInvLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.world.block.entity.PhaseGenBlockEntity;
import com.mohistmc.academy.world.menu.PhaseGenMenu;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 GuiPhaseGen: InventoryPage("phasegen") + wireless + energy/liquid dual histogram. */
@OnlyIn(Dist.CLIENT)
public class PhaseGenGui extends AcademyCGuiContainerScreen<PhaseGenMenu> {
    private final PageInvLayout layout = new PageInvLayout();

    private static final ResourceLocation UI_PHASEGEN = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/guis/ui/ui_phasegen.png");

    private MachineInfoArea infoArea;

    public PhaseGenGui(PhaseGenMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadContainerPages(layout);
        Widget block = layout.mainUiBlock.widget();
        if (block != null) {
            DrawTexture dt = block.getComponent(DrawTexture.class);
            if (dt != null) dt.setTexture(UI_PHASEGEN);
        }
        infoArea = new MachineInfoArea(183, 5, List.of(
                MachineInfoArea.HistElement.of("gui.academy.common.hist.energy", 0xFF25C4FF,
                        () -> {
                            PhaseGenBlockEntity gen = phaseGen();
                            return gen == null ? 0 : gen.getStoredEnergy() / gen.getMaxEnergy();
                        },
                        () -> MachineInfoArea.formatIF(phaseGen() == null ? 0 : phaseGen().getStoredEnergy())),
                MachineInfoArea.HistElement.of("IF", 0xFFB983FB,
                        () -> {
                            PhaseGenBlockEntity gen = phaseGen();
                            return gen == null ? 0 : gen.getLiquidAmount() / (double) gen.getTankSize();
                        },
                        () -> String.format("%d mB", phaseGen() == null ? 0 : phaseGen().getLiquidAmount()))
        ), List.of(), false);
        mountInfoArea(infoArea);
    }

    private PhaseGenBlockEntity phaseGen() {
        return blockEntity() instanceof PhaseGenBlockEntity gen ? gen : null;
    }
}
