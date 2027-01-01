package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageSolarLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.world.block.entity.SolarGenBlockEntity;
import com.mohistmc.academy.world.menu.SolarGenMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 GuiSolarGen: weather/time status icon frame + buffer histogram + gen_speed. */
@OnlyIn(Dist.CLIENT)
public class SolarGenGui extends AcademyCGuiContainerScreen<SolarGenMenu> {
    private final PageSolarLayout layout = new PageSolarLayout();

    private static final ResourceLocation EFFECT_SOLAR =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/effect/effect_solar.png");

    private MachineInfoArea infoArea;

    public SolarGenGui(SolarGenMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        // 1.12.2 ContainerUI: inventory page + wireless node page, switched by left-side tabs.
        loadContainerPages(layout);
        // Keep the XML transform (104x70, scale 0.6); 1.12.2 GuiSolarGen draws
        // one 104x70 row of the 104x210 effect_solar.png atlas per status.
        Widget frame = layout.mainUiBlockAnimFrame.widget();
        if (frame != null) {
            DrawTexture dt = new DrawTexture();
            dt.setTexture(EFFECT_SOLAR);
            dt.doesUseUV = true;
            dt.texWidth = 104;
            dt.texHeight = 210;
            dt.uWidth = 104;
            dt.vHeight = 70;
            dt.u = 0;
            dt.v = 0;
            frame.addComponent(dt);
        }
        infoArea = new MachineInfoArea(183, 5, List.of(
                MachineInfoArea.HistElement.of("gui.academy.common.hist.buffer", 0xFF25F7FF,
                        () -> {
                            SolarGenBlockEntity solar = solar();
                            return solar == null || solar.getMaxEnergyStored() <= 0
                                    ? 0 : solar.getStoredEnergy() / solar.getMaxEnergyStored();
                        },
                        () -> MachineInfoArea.formatIF(solar() == null ? 0 : solar().getStoredEnergy()))),
                List.of("gui.academy.common.prop.gen_speed"), true);
        mountInfoArea(infoArea);
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
        if (infoArea != null && solar() != null) {
            infoArea.setProperty(0, MachineInfoArea.formatGenRate(solar().getGenerationRate()));
        }
    }

    private SolarGenBlockEntity solar() {
        return blockEntity() instanceof SolarGenBlockEntity s ? s : null;
    }

    private void refresh() {
        Widget frame = layout.mainUiBlockAnimFrame.widget();
        DrawTexture dt = frame == null ? null : frame.getComponent(DrawTexture.class);
        if (dt != null && solar() != null) dt.v = solar().getStatus().ordinal() * 70;
    }
}
