package com.mohistmc.academy.world.menu;

import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.AcademyMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 无线虚能矩阵菜单 —— 槽位 0-2 约束金属板(78,11)/(53,60)/(104,60), 槽位 3 矩阵核心(78,36)。
 * 对齐 1.12.2 ContainerMatrix：每槽上限 1。
 */
public class MatrixMenu extends AcademyMenu {

    public MatrixMenu(int windowId, Inventory inv, FriendlyByteBuf data) {
        super(AcademyMenus.MATRIX_MENU.get(), windowId, inv, data, true);

        // 0-2: constraint plates
        addAcademySlot(new Slot(container, 0, 78, 11) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.CONSTRAINT_PLATE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addAcademySlot(new Slot(container, 1, 53, 60) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.CONSTRAINT_PLATE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addAcademySlot(new Slot(container, 2, 104, 60) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.CONSTRAINT_PLATE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // 3: matrix core
        addAcademySlot(new Slot(container, 3, 78, 36) {
            @Override
            public boolean mayPlace(ItemStack item) {
                return item.is(AcademyItems.MAT_CORE_0.get())
                        || item.is(AcademyItems.MAT_CORE_1.get())
                        || item.is(AcademyItems.MAT_CORE_2.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
    }
}
