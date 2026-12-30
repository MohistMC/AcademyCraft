package com.mohistmc.academy.world.menu;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.world.AcademyMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class AbilityInterfererMenu extends AcademyMenu {

    public AbilityInterfererMenu(int windowId, Inventory inv, BlockPos pos) {
        super(AcademyMenus.ABILITY_INTERFERER_MENU.get(), windowId, inv, null, true);
        this.pos = pos;
        container.reloadItems();
        addAcademySlot(new Slot(container, 0, 139, 25) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return EnergyItemHelper.isEnergyItem(item);
            }
        });
    }
}
