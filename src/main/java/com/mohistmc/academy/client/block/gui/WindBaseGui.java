package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.component.DrawTexture;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.UiRef;
import com.mohistmc.academy.client.ui.layout.PageWindbaseLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.world.block.entity.WindGenBaseBlockEntity;
import com.mohistmc.academy.world.menu.WindGenBaseMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 GuiWindGenBase: tower completeness alpha + buffer histogram + altitude. */
@OnlyIn(Dist.CLIENT)
public class WindBaseGui extends AcademyCGuiContainerScreen<WindGenBaseMenu> {
    private final PageWindbaseLayout layout = new PageWindbaseLayout();

    private MachineInfoArea infoArea;

    public WindBaseGui(WindGenBaseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadContainerPages(layout);
        infoArea = new MachineInfoArea(183, 5,
                List.of(MachineInfoArea.HistElement.of("gui.academy.common.hist.buffer", 0xFF25F7FF,
                        () -> {
                            WindGenBaseBlockEntity be = windBase();
                            return be == null ? 0 : be.getEnergyStored() / (double) be.getMaxEnergyStored();
                        },
                        () -> MachineInfoArea.formatIF(windBase() == null ? 0 : windBase().getEnergyStored()))),
                List.of("gui.academy.common.prop.altitude"), true);
        mountInfoArea(infoArea);
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
    }

    private WindGenBaseBlockEntity windBase() {
        return blockEntity() instanceof WindGenBaseBlockEntity be ? be : null;
    }

    private void refresh() {
        WindGenBaseBlockEntity be = windBase();
        WindGenBaseBlockEntity.Completeness comp = be == null
                ? WindGenBaseBlockEntity.Completeness.BASE_ONLY : be.getCompleteness();

        // 1.12.2 GuiWindGenBase: Completeness -> alpha (0.2, 0.6, 1.0).
        float a0 = 0.2f, a1 = 0.6f, a2 = 1.0f;
        float mainAlpha, middleAlpha;
        switch (comp) {
            case COMPLETE -> { mainAlpha = a2; middleAlpha = a2; }
            case COMPLETE_NOT_WORKING -> { mainAlpha = a1; middleAlpha = a2; }
            case NO_TOP -> { mainAlpha = a0; middleAlpha = a2; }
            default -> { mainAlpha = a0; middleAlpha = a0; }
        }
        setIconAlpha(layout.mainUiBlockIconBaseTexture, a2);
        setIconAlpha(layout.mainUiBlockIconMiddleTexture, middleAlpha);
        setIconAlpha(layout.mainUiBlockIconMainTexture, mainAlpha);

        if (infoArea != null) {
            infoArea.setProperty(0, menu.pos == null ? "0" : String.valueOf(menu.pos.getY()));
        }
    }

    private void setIconAlpha(UiRef.TextureRef ref, float alpha) {
        DrawTexture dt = ref.component();
        if (dt != null) dt.color = (dt.color & 0x00FFFFFF) | ((int) Math.round(alpha * 255) << 24);
    }
}
