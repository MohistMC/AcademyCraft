package com.mohistmc.academy.world;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 1.21-native data components replacing 1.12.2 damage-based energy on stackable items. */
public final class AcademyDataComponents {

    public static final DeferredRegister.DataComponents REGISTER =
            DeferredRegister.createDataComponents(AcademyCraft.MODID);

    /** Stored energy (IF) of a stackable energy item; default = full capacity. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY =
            REGISTER.registerComponentType("energy", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    private AcademyDataComponents() {}

    public static void register(IEventBus modEventBus) {
        REGISTER.register(modEventBus);
    }
}
