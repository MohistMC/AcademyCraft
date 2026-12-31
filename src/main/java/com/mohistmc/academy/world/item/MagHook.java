package com.mohistmc.academy.world.item;

import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.entity.MagHookProjectileEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 1.12.2 ItemMagHook: throws the magnetic hook on right click. */
public class MagHook extends AcademyItem {

    public MagHook() {
        super(new Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(player, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EGG_THROW, SoundSource.PLAYERS, 0.5f,
                0.4f / (level.random.nextFloat() * 0.4f + 0.8f));
        if (!level.isClientSide()) {
            MagHookProjectileEntity hook = new MagHookProjectileEntity(
                    AcademyEntities.MAG_HOOK_PROJECTILE.get(), level);
            hook.configure(player);
            level.addFreshEntity(hook);
            if (!player.hasInfiniteMaterials()) stack.shrink(1);
        }
        return InteractionResultHolder.success(stack);
    }
}
