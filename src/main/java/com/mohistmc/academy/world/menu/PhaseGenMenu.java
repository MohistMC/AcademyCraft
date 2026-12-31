package com.mohistmc.academy.world.menu;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.AcademyMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class PhaseGenMenu extends AcademyMenu {
    public PhaseGenMenu(int windowId, Inventory inv, FriendlyByteBuf data) {
        super(AcademyMenus.PHASE_GEN_MENU.get(), windowId, inv, data, true);
        addAcademySlot(new Slot(container, 0, 47, 12) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get());
            }
        });
        // 1.12.2 SlotMatterUnit(MAT_PHASE_LIQUID): output slot only accepts phase liquid units.
        addAcademySlot(new Slot(container, 1, 114, 51) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get());
            }
        });
        // 1.12.2 ContainerPhaseGen.SLOT_OUTPUT at (42, 80), +2 for CGUI alignment.
        addAcademySlot(new Slot(container, 2, 44, 80) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return EnergyItemHelper.isEnergyItem(item);
            }
        });
    }
}
