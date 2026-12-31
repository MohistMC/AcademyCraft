package com.mohistmc.academy.listener;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.renderer.DeveloperPortableRenderer;
import com.mohistmc.academy.client.renderer.MagHookItemRenderer;
import com.mohistmc.academy.world.AcademyItems;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Binds the 1.12.2 OBJ 3D developer model to the portable developer item. */
@EventBusSubscriber(modid = AcademyCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientItemRenderRegistry {

    private static final IClientItemExtensions PORTABLE_EXTENSION = new IClientItemExtensions() {
        private DeveloperPortableRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) renderer = new DeveloperPortableRenderer();
            return renderer;
        }
    };

    private static final IClientItemExtensions MAG_HOOK_EXTENSION = new IClientItemExtensions() {
        private MagHookItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) renderer = new MagHookItemRenderer();
            return renderer;
        }
    };

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(PORTABLE_EXTENSION, AcademyItems.DEVELOPER_PORTABLE.get());
        event.registerItem(MAG_HOOK_EXTENSION, AcademyItems.MAG_HOOK.get());
    }
}
