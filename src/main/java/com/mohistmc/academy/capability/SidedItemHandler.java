package com.mohistmc.academy.capability;

import com.mohistmc.academy.world.block.entity.AcademyContainerBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Sided {@link IItemHandler} view over an {@link AcademyContainerBlockEntity}.
 * Mirrors 1.12.2 {@code ISidedInventory} slot ranges and insert/extract rules.
 */
public class SidedItemHandler implements IItemHandler {

    @FunctionalInterface
    public interface SlotFilter {
        boolean test(int slot, ItemStack stack);
    }

    private final AcademyContainerBlockEntity holder;
    private final int[] slots;
    private final boolean canInsert;
    private final boolean canExtract;
    private final SlotFilter filter;
    private final int slotLimit;

    public SidedItemHandler(AcademyContainerBlockEntity holder, int[] slots, boolean canInsert,
                            boolean canExtract, SlotFilter filter) {
        this(holder, slots, canInsert, canExtract, filter, 64);
    }

    public SidedItemHandler(AcademyContainerBlockEntity holder, int[] slots, boolean canInsert,
                            boolean canExtract, SlotFilter filter, int slotLimit) {
        this.holder = holder;
        this.slots = slots;
        this.canInsert = canInsert;
        this.canExtract = canExtract;
        this.filter = filter;
        this.slotLimit = slotLimit;
    }

    private boolean allowed(int index, ItemStack stack) {
        return filter == null || filter.test(slots[index], stack);
    }

    @Override
    public int getSlots() {
        return slots.length;
    }

    @NotNull
    @Override
    public ItemStack getStackInSlot(int slot) {
        return holder.getItems().get(slots[slot]);
    }

    @NotNull
    @Override
    public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (!canInsert || stack.isEmpty() || !allowed(slot, stack)) return stack;
        ItemStack existing = holder.getItems().get(slots[slot]);
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return stack;
        int limit = Math.min(slotLimit, stack.getMaxStackSize());
        int room = limit - existing.getCount();
        if (room <= 0) return stack;
        int moved = Math.min(room, stack.getCount());
        if (!simulate) {
            if (existing.isEmpty()) {
                ItemStack copy = stack.copy();
                copy.setCount(moved);
                holder.getItems().set(slots[slot], copy);
            } else {
                existing.grow(moved);
            }
            holder.setChanged();
        }
        ItemStack left = stack.copy();
        left.shrink(moved);
        return left;
    }

    @NotNull
    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!canExtract || amount <= 0) return ItemStack.EMPTY;
        ItemStack existing = holder.getItems().get(slots[slot]);
        if (existing.isEmpty()) return ItemStack.EMPTY;
        int moved = Math.min(amount, existing.getCount());
        ItemStack out = existing.copy();
        out.setCount(moved);
        if (!simulate) {
            existing.shrink(moved);
            if (existing.isEmpty()) holder.getItems().set(slots[slot], ItemStack.EMPTY);
            holder.setChanged();
        }
        return out;
    }

    @Override
    public int getSlotLimit(int slot) {
        return slotLimit;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return canInsert && allowed(slot, stack);
    }
}
