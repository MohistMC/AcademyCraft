package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.ProgressBar;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageMetalformerLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.crafting.MetalFormerRecipes.Mode;
import com.mohistmc.academy.network.MetalFormerActionMessage;
import com.mohistmc.academy.world.block.entity.MetalFomerBlockEntity;
import com.mohistmc.academy.world.menu.MetalFomerMenu;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 GuiMetalFormer: mode selector, progress, tooltip + wireless + energy histogram. */
@OnlyIn(Dist.CLIENT)
public class MetalFomerGui extends AcademyCGuiContainerScreen<MetalFomerMenu> {
    private final PageMetalformerLayout layout = new PageMetalformerLayout();

    private static final ResourceLocation[] MODE_ICONS = {
            icon("icon_former_plate"), icon("icon_former_incise"),
            icon("icon_former_etch"), icon("icon_former_refine")
    };
    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/icons/" + name + ".png");
    }

    private MachineInfoArea infoArea;

    public MetalFomerGui(MetalFomerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadContainerPages(layout);
        layout.mainBtnLeft.onClick( () -> {
            if (menu.pos != null) MetalFormerActionMessage.send(menu.pos, -1);
        });
        layout.mainBtnRight.onClick( () -> {
            if (menu.pos != null) MetalFormerActionMessage.send(menu.pos, 1);
        });
        infoArea = new MachineInfoArea(183, 5, List.of(
                MachineInfoArea.HistElement.of("gui.academy.common.hist.energy", 0xFF25C4FF,
                        () -> {
                            MetalFomerBlockEntity be = metalFormer();
                            return be == null || be.getMaxEnergy() <= 0
                                    ? 0 : be.getEnergy() / be.getMaxEnergy();
                        },
                        () -> MachineInfoArea.formatIF(metalFormer() == null ? 0 : metalFormer().getEnergy()))),
                List.of(), false);
        mountInfoArea(infoArea);
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
        Widget icon = layout.mainIconMode.widget();
        if (icon != null && icon.hovered) {
            Mode mode = menu.getMode();
            String text = Component.translatable(
                    "gui.academy.metal_former.mode." + mode.name().toLowerCase(Locale.ROOT)).getString();
            int tw = this.font.width(text);
            int x = (int) (originX + (localX(mouseX) + 10) * uiScale);
            int y = (int) (originY + (localY(mouseY) + 12) * uiScale);
            graphics.fill(x - 4, y - 2, x + (int) (tw * uiScale) + 4,
                    y + (int) (this.font.lineHeight * uiScale) + 2, 0x80000000);
            graphics.drawString(this.font, text, x, y, 0xCCFFFFFF, false);
        }
    }

    private MetalFomerBlockEntity metalFormer() {
        return blockEntity() instanceof MetalFomerBlockEntity be ? be : null;
    }

    private void refresh() {
        Widget icon = layout.mainIconMode.widget();
        if (icon != null) {
            DrawTexture dt = icon.getComponent(DrawTexture.class);
            if (dt != null) dt.setTexture(MODE_ICONS[menu.getMode().ordinal()]);
        }
        Widget bar = layout.mainProgress.widget();
        if (bar != null) {
            ProgressBar pb = bar.getComponent(ProgressBar.class);
            if (pb != null) pb.progress = Math.clamp(menu.getProgress(), 0, 1);
        }
    }
}
