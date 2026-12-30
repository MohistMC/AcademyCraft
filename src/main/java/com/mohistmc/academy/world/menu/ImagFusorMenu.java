package com.mohistmc.academy.world.menu;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.AcademyMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ImagFusorMenu extends AcademyMenu {

    public ImagFusorMenu(int windowId, Inventory inv, FriendlyByteBuf data) {
        super(AcademyMenus.IMAG_FUSOR_MENU.get(), windowId, inv, data, true);

        addAcademySlot(new Slot(container, 0, 15, 10) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get());
            }
        });

        addAcademySlot(new Slot(container, 1, 145, 10) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return false;
            }
        });

        addAcademySlot(new Slot(container, 2, 15, 49) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.CRYSTAL_LOW.get()) || item.is(AcademyItems.CRYSTAL_NORMAL.get());
            }
        });

        addAcademySlot(new Slot(container, 3, 145, 49) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return false;
            }
        });

        // 1.12.2 ContainerImagFusor.SLOT_ENERGY_INPUT at (42, 80), +2 for CGUI alignment.
        addAcademySlot(new Slot(container, 4, 44, 80) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return EnergyItemHelper.isEnergyItem(item);
            }
        });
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
            } else {
                if (!this.moveItemStackTo(itemstack1, 0, 5, false)) {
                    return ItemStack.EMPTY;
                }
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
