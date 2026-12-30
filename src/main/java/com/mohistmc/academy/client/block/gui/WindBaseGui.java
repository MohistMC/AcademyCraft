package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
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

    private MachineInfoArea infoArea;

    public WindBaseGui(WindGenBaseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadContainerPages("guis/rework/page_windbase.xml");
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
        boolean main = be != null && be.isValidMain();
        boolean middle = be != null && be.isValidMiddle();

        // 1.12.2 TileWindGenBase.Completeness -> alpha (0.2, 0.6, 1.0).
        float mainAlpha, middleAlpha;
        if (main && middle) {
            mainAlpha = 1.0f; middleAlpha = 1.0f; // COMPLETE
        } else if (!main && middle) {
            mainAlpha = 0.2f; middleAlpha = 1.0f; // NO_TOP
        } else if (!main) {
            mainAlpha = 0.2f; middleAlpha = 0.2f; // BASE_ONLY
        } else {
            mainAlpha = 0.6f; middleAlpha = 1.0f; // COMPLETE_NOT_WORKING
        }
        setIconAlpha("main/ui_block/icon_base", 1.0f);
        setIconAlpha("main/ui_block/icon_middle", middleAlpha);
        setIconAlpha("main/ui_block/icon_main", mainAlpha);

        if (infoArea != null) {
            infoArea.setProperty(0, menu.pos == null ? "0" : String.valueOf(menu.pos.getY()));
        }
    }

    private void setIconAlpha(String path, float alpha) {
        Widget w = widget(path);
        DrawTexture dt = w == null ? null : w.getComponent(DrawTexture.class);
        if (dt != null) dt.color = (dt.color & 0x00FFFFFF) | ((int) Math.round(alpha * 255) << 24);
    }
}
