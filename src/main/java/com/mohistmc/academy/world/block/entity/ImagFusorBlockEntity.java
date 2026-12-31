package com.mohistmc.academy.world.block.entity;

import com.mohistmc.academy.capability.EnergyItemHelper;
import com.mohistmc.academy.capability.SidedItemHandler;
import com.mohistmc.academy.crafting.AcademyRecipeTypes;
import com.mohistmc.academy.crafting.ImagFusorRecipe;
import com.mohistmc.academy.crafting.ImagFusorRecipeInput;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.AcademyFluids;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.block.ImagFusor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 虚能融合机方块实体 —— 1.12.2 TileImagFusor：
 * 5 槽（0 输入 crystal / 1 产物 / 2 相位单元输入 / 3 能量 / 4 空单元输出）、
 * 2000 IF 缓冲、50 IF/t 带宽、每 tick 消耗 12 IF、120 tick 完成、8000mB 相位液罐。
 *
 * @author Mgazul
 */
public class ImagFusorBlockEntity extends AcademyContainerBlockEntity implements IWirelessReceiver, IFluidHandler {

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int FLUID_INPUT_SLOT = 2;
    public static final int ENERGY_SLOT = 3;
    public static final int EMPTY_UNIT_SLOT = 4;

    public static final int MAX_FLUID = 8000;
    public static final int PHASE_LIQUID_PER_UNIT = 1000;
    public static final double WORK_SPEED = 1.0 / 120;
    public static final double CONSUME_PER_TICK = 12;
    public static final int SEARCH_TICKS = 10;
    public static final int SYNC_TICKS = 5;
    public static final int MAX_ENERGY = 2000;
    public static final double BANDWIDTH = 50;

    private int fluidAmount = 0;
    private double workProgress = 0;
    private double storedEnergy = 0;
    private int checkCooldown = SEARCH_TICKS;
    private int syncCooldown = SYNC_TICKS;
    private ItemStack currentRecipeInput = ItemStack.EMPTY;

    // Client-side loop sound cooldown.
    private int soundCooldown = 0;

    public ImagFusorBlockEntity(BlockPos pos, BlockState state) {
        super(AcademyBlockEntities.IMAG_FUSOR.get(), pos, state);
        setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
    }

    @Override
    public int getContainerSize() {
        return 5;
    }

    public int getFluidAmount() { return fluidAmount; }
    public double getWorkProgress() { return workProgress; }
    public int getProcessingTime() { return (int) Math.round(workProgress * 120); }
    public int getMaxFluid() { return MAX_FLUID; }
    public int getProcessingDuration() { return 120; }
    public int getEnergy() { return (int) storedEnergy; }
    public int getMaxEnergy() { return MAX_ENERGY; }

    /** 1.12.2 TileImagFusor.isWorking(): currentRecipe != null. */
    public boolean isWorking() {
        return isStillWorking();
    }

    private boolean isStillWorking() {
        if (currentRecipeInput.isEmpty()) return false;
        ItemStack input = getItems().get(INPUT_SLOT);
        return !input.isEmpty() && ItemStack.isSameItemSameComponents(input, currentRecipeInput);
    }

    private ImagFusorRecipe findRecipe(ItemStack input) {
        if (level == null || input.isEmpty()) return null;
        return level.getRecipeManager()
                .getRecipeFor(AcademyRecipeTypes.IMAG_FUSOR.get(), new ImagFusorRecipeInput(input), level)
                .map(RecipeHolder::value).orElse(null);
    }

    // ==================== IWirelessReceiver ====================

    @Override
    public double getRequiredEnergy() {
        return MAX_ENERGY - storedEnergy;
    }

    @Override
    public double injectEnergy(double amt) {
        double give = Math.min(amt, MAX_ENERGY - storedEnergy);
        if (give < 0) give = 0;
        storedEnergy += give;
        setChanged();
        return amt - give;
    }

    @Override
    public double pullEnergy(double amt) {
        double a = Math.min(amt, storedEnergy);
        storedEnergy -= a;
        if (a > 0) setChanged();
        return a;
    }

    @Override
    public double getBandwidth() {
        return BANDWIDTH;
    }

    // ==================== Tick ====================

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) {
            clientTick(level, pos, state);
            return;
        }

        // --- 1.12.2 TileImagFusor.update ---
        if (!isStillWorking()) {
            if (--checkCooldown <= 0) {
                checkCooldown = SEARCH_TICKS;
                ItemStack input = getItems().get(INPUT_SLOT);
                if (!input.isEmpty() && findRecipe(input) != null) {
                    currentRecipeInput = input.copy();
                    workProgress = 0;
                }
            }
        }

        if (isStillWorking()) {
            updateWork();
        }

        // Liquid: phase liquid unit -> 1000 mB into tank, empty unit out.
        ItemStack imagIn = getItems().get(FLUID_INPUT_SLOT);
        ItemStack imagOut = getItems().get(EMPTY_UNIT_SLOT);
        if (!imagIn.isEmpty() && imagIn.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get())
                && fluidAmount + PHASE_LIQUID_PER_UNIT <= MAX_FLUID
                && (imagOut.isEmpty() || (imagOut.is(AcademyItems.MATTER_UNIT_NONE.get())
                && imagOut.getCount() < imagOut.getMaxStackSize()))) {
            fluidAmount += PHASE_LIQUID_PER_UNIT;
            imagIn.shrink(1);
            if (imagIn.isEmpty()) getItems().set(FLUID_INPUT_SLOT, ItemStack.EMPTY);
            if (imagOut.isEmpty()) {
                getItems().set(EMPTY_UNIT_SLOT, new ItemStack(AcademyItems.MATTER_UNIT_NONE.get()));
            } else {
                imagOut.grow(1);
            }
            setChanged();
        }

        // Energy slot: pull min(capacity - energy, bandwidth) from energy item.
        ItemStack energyItem = getItems().get(ENERGY_SLOT);
        if (EnergyItemHelper.isEnergyItem(energyItem)) {
            double want = Math.min(MAX_ENERGY - storedEnergy, getBandwidth());
            if (want > 0) {
                int gain = EnergyItemHelper.extractEnergy(energyItem, (int) want, false);
                if (gain > 0) injectEnergy(gain);
            }
        }

        // Sync tank/energy/progress to clients every 5 ticks like old SYNC_INTV.
        if (--syncCooldown <= 0) {
            syncCooldown = SYNC_TICKS;
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
        updateWorkingState(level, pos, state);
    }

    private void updateWork() {
        ItemStack input = getItems().get(INPUT_SLOT);
        ItemStack output = getItems().get(OUTPUT_SLOT);
        if (input.isEmpty()) {
            abortWorking();
            return;
        }
        ImagFusorRecipe recipe = findRecipe(input);
        if (recipe == null) {
            abortWorking();
            return;
        }
        // 1.12.2 work conditions: enough liquid and output compatible.
        if (fluidAmount < recipe.getPhaseLiquid()
                || (!output.isEmpty() && !ItemStack.isSameItemSameComponents(output, recipe.getOutput()))) {
            abortWorking();
            return;
        }
        if (isActionBlocked(recipe)) return;

        if (pullEnergy(CONSUME_PER_TICK) != CONSUME_PER_TICK) {
            abortWorking();
            return;
        }
        workProgress += WORK_SPEED;
        if (workProgress >= 1.0) {
            endWorking(recipe);
        }
    }

    private boolean isActionBlocked(ImagFusorRecipe recipe) {
        ItemStack input = getItems().get(INPUT_SLOT);
        ItemStack output = getItems().get(OUTPUT_SLOT);
        if (input.getCount() < 1) return true;
        if (fluidAmount < recipe.getPhaseLiquid()) return true;
        ItemStack result = recipe.getOutput();
        return !output.isEmpty()
                && (!ItemStack.isSameItemSameComponents(output, result)
                || output.getCount() + result.getCount() > output.getMaxStackSize());
    }

    private void endWorking(ImagFusorRecipe recipe) {
        if (isStillWorking()) {
            fluidAmount = Math.max(0, fluidAmount - recipe.getPhaseLiquid());
            ItemStack input = getItems().get(INPUT_SLOT);
            input.shrink(1);
            if (input.isEmpty()) getItems().set(INPUT_SLOT, ItemStack.EMPTY);
            ItemStack output = getItems().get(OUTPUT_SLOT);
            if (!output.isEmpty()) {
                output.grow(recipe.getOutput().getCount());
            } else {
                getItems().set(OUTPUT_SLOT, recipe.getOutput());
            }
        }
        workProgress = 0;
        currentRecipeInput = ItemStack.EMPTY;
        checkCooldown = 0;
        setChanged();
    }

    private void abortWorking() {
        workProgress = 0;
        currentRecipeInput = ItemStack.EMPTY;
    }

    /** Old BlockImagFusor.getActualState: frame 1..4 animated while working, 0 idle. */
    private void updateWorkingState(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof ImagFusor)) return;
        int frame = 0;
        if (isStillWorking()) {
            frame = 1 + (int) ((level.getGameTime() / 20.0f * 2.5f) % 4);
        }
        if (state.getValue(ImagFusor.FRAME) != frame) {
            level.setBlock(pos, state.setValue(ImagFusor.FRAME, frame), Block.UPDATE_CLIENTS);
        }
    }

    /** Old TileImagFusor.updateSounds: loop machine.imag_fusor_work while actively working. */
    private void clientTick(Level level, BlockPos pos, BlockState state) {
        if (!isStillWorking()) {
            soundCooldown = 0;
            return;
        }
        if (--soundCooldown <= 0) {
            soundCooldown = 19;
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    AcademySounds.MACHINE_IMAG_FUSOR_WORK.value(), SoundSource.BLOCKS, 0.6f, 1.0f, false);
        }
    }

    // ==================== Items / Side automation ====================

    /** Old TileImagFusor.isItemValidForSlot is inherited default (any item) for hoppers; container slots restrict. */
    public static boolean isSlotValid(Level level, int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_SLOT -> isRecipeInput(level, stack);
            case FLUID_INPUT_SLOT -> stack.is(AcademyItems.MATTER_UNIT_PHASE_LIQUID.get());
            case ENERGY_SLOT -> EnergyItemHelper.isEnergyItem(stack);
            default -> false;
        };
    }

    private static boolean isRecipeInput(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) return false;
        return level.getRecipeManager()
                .getRecipeFor(AcademyRecipeTypes.IMAG_FUSOR.get(), new ImagFusorRecipeInput(stack), level)
                .isPresent();
    }

    private boolean slotFilter(int slot, ItemStack stack) {
        return isSlotValid(level, slot, stack);
    }

    private final IItemHandler handlerTop = new SidedItemHandler(this,
            new int[]{INPUT_SLOT, FLUID_INPUT_SLOT}, true, false, this::slotFilter);
    private final IItemHandler handlerBottom = new SidedItemHandler(this,
            new int[]{OUTPUT_SLOT, EMPTY_UNIT_SLOT, ENERGY_SLOT}, true, true, this::slotFilter);
    private final IItemHandler handlerSide = new SidedItemHandler(this,
            new int[]{ENERGY_SLOT}, true, false, this::slotFilter);

    public IItemHandler getHandlerForSide(Direction side) {
        if (side == null) return handlerBottom;
        return switch (side) {
            case UP -> handlerTop;
            case DOWN -> handlerBottom;
            default -> handlerSide;
        };
    }

    // ==================== IFluidHandler (old tank: only fluidImagProj) ====================

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return fluidAmount > 0
                ? new FluidStack(AcademyFluids.PHASE_LIQUID.get(), fluidAmount)
                : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return MAX_FLUID;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is(AcademyFluids.PHASE_LIQUID.get());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.is(AcademyFluids.PHASE_LIQUID.get())) return 0;
        int filled = Math.min(resource.getAmount(), MAX_FLUID - fluidAmount);
        if (filled > 0 && action.execute()) {
            fluidAmount += filled;
            setChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.is(AcademyFluids.PHASE_LIQUID.get())) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, fluidAmount);
        if (drained <= 0) return FluidStack.EMPTY;
        if (action.execute()) {
            fluidAmount -= drained;
            setChanged();
        }
        return new FluidStack(AcademyFluids.PHASE_LIQUID.get(), drained);
    }

    // ==================== NBT / Sync ====================

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("fluidAmount")) fluidAmount = tag.getInt("fluidAmount");
        if (tag.contains("workProgress")) workProgress = tag.getDouble("workProgress");
        if (tag.contains("processingTime")) workProgress = tag.getInt("processingTime") / 120.0;
        if (tag.contains("storedEnergy")) storedEnergy = tag.getDouble("storedEnergy");
        currentRecipeInput = ItemStack.EMPTY;
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("fluidAmount", fluidAmount);
        tag.putDouble("workProgress", workProgress);
        tag.putDouble("storedEnergy", storedEnergy);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.putInt("fluidAmount", fluidAmount);
        tag.putDouble("workProgress", workProgress);
        tag.putDouble("storedEnergy", storedEnergy);
        return tag;
    }
}
