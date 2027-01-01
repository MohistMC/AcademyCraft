package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.ProgressBar;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageImagfusorLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.crafting.AcademyRecipeTypes;
import com.mohistmc.academy.crafting.ImagFusorRecipe;
import com.mohistmc.academy.crafting.ImagFusorRecipeInput;
import com.mohistmc.academy.world.block.entity.ImagFusorBlockEntity;
import com.mohistmc.academy.world.menu.ImagFusorMenu;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 GuiImagFusor: wireless + energy/liquid dual histogram + IDLE/consumeLiquid. */
@OnlyIn(Dist.CLIENT)
public class ImagFusorGui extends AcademyCGuiContainerScreen<ImagFusorMenu> {
    private final PageImagfusorLayout layout = new PageImagfusorLayout();

    private MachineInfoArea infoArea;

    public ImagFusorGui(ImagFusorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadContainerPages(layout);
        infoArea = new MachineInfoArea(183, 5, List.of(
                MachineInfoArea.HistElement.of("gui.academy.common.hist.energy", 0xFF25C4FF,
                        () -> {
                            ImagFusorBlockEntity fusor = imagFusor();
                            return fusor == null || fusor.getMaxEnergy() <= 0
                                    ? 0 : fusor.getEnergy() / (double) fusor.getMaxEnergy();
                        },
                        () -> MachineInfoArea.formatIF(imagFusor() == null ? 0 : imagFusor().getEnergy())),
                MachineInfoArea.HistElement.of("gui.academy.common.hist.liquid", 0xFF7680DE,
                        () -> {
                            ImagFusorBlockEntity fusor = imagFusor();
                            return fusor == null || fusor.getMaxFluid() <= 0
                                    ? 0 : fusor.getFluidAmount() / (double) fusor.getMaxFluid();
                        },
                        () -> String.format("%d mB", imagFusor() == null ? 0 : imagFusor().getFluidAmount()))
        ), List.of(), false);
        mountInfoArea(infoArea);
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
    }

    private ImagFusorBlockEntity imagFusor() {
        return blockEntity() instanceof ImagFusorBlockEntity f ? f : null;
    }

    private void refresh() {
        ImagFusorBlockEntity fusor = imagFusor();
        if (fusor == null) return;
        layout.mainTextImagneededText.content(requiredLiquidText());
        Widget bar = layout.mainProgress.widget();
        ProgressBar pb = bar == null ? null : bar.getComponent(ProgressBar.class);
        if (pb != null) {
            pb.progress = fusor.getProcessingDuration() > 0
                    ? Math.clamp(fusor.getProcessingTime() / (double) fusor.getProcessingDuration(), 0, 1) : 0;
        }
    }

    /** 1.12.2 GuiImagFusor: "IDLE" or recipe.consumeLiquid. */
    private String requiredLiquidText() {
        var level = Minecraft.getInstance().level;
        if (level == null || menu.container.getContainerSize() <= ImagFusorBlockEntity.INPUT_SLOT) return "IDLE";
        ItemStack input = menu.container.getItem(ImagFusorBlockEntity.INPUT_SLOT);
        if (input.isEmpty()) return "IDLE";
        ImagFusorRecipe recipe = level.getRecipeManager()
                .getRecipeFor(AcademyRecipeTypes.IMAG_FUSOR.get(), new ImagFusorRecipeInput(input), level)
                .map(RecipeHolder::value).orElse(null);
        return recipe == null ? "IDLE" : String.valueOf(recipe.getPhaseLiquid());
    }
}
