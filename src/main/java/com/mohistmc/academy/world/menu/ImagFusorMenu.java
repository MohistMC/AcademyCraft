package com.mohistmc.academy.world.menu;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.crafting.AcademyRecipeTypes;
import com.mohistmc.academy.crafting.ImagFusorRecipe;
import com.mohistmc.academy.crafting.ImagFusorRecipeInput;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.AcademyMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** 1.12.2 ContainerImagFusor: 0 输入(15,49) 1 产物(145,49) 2 相位单元输入(15,10) 3 能量(44,80) 4 空单元输出(145,10) (+2 CGUI offset). */
public class ImagFusorMenu extends AcademyMenu {

    public ImagFusorMenu(int windowId, Inventory inv, FriendlyByteBuf data) {
        super(AcademyMenus.IMAG_FUSOR_MENU.get(), windowId, inv, data, true);

        addAcademySlot(new Slot(container, 0, 15, 49) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return isRecipeInput(item);
            }
        });

        addAcademySlot(new Slot(container, 1, 145, 49) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return false;
            }
        });

        addAcademySlot(new Slot(container, 2, 15, 10) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get());
            }
        });

        addAcademySlot(new Slot(container, 3, 44, 80) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return EnergyItemHelper.isEnergyItem(item);
            }
        });

        addAcademySlot(new Slot(container, 4, 145, 10) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get());
            }
        });
    }

    private boolean isRecipeInput(ItemStack stack) {
        if (stack.isEmpty() || inv.player.level() == null) return false;
        var manager = inv.player.level().getRecipeManager();
        for (RecipeHolder<ImagFusorRecipe> holder : manager.getAllRecipesFor(AcademyRecipeTypes.IMAG_FUSOR.get())) {
            if (holder.value().matches(new ImagFusorRecipeInput(stack), inv.player.level())) return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (index < 5) {
                if (!this.moveItemStackTo(itemstack1, 5, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(itemstack1, 0, 5, false)) {
                return ItemStack.EMPTY;
            }
            if (itemstack1.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return itemstack;
    }
}
