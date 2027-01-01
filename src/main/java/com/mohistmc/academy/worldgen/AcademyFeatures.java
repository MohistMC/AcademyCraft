package com.mohistmc.academy.worldgen;

import com.mohistmc.academy.AcademyCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 1.12.2 world generation features ported to 1.21.1 datapack-driven features. */
public final class AcademyFeatures {

    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, AcademyCraft.MODID);

    public static final DeferredHolder<Feature<?>, PhaseLiquidLakeFeature> PHASE_LIQUID_LAKE =
            FEATURES.register("phase_liquid_lake", () -> PhaseLiquidLakeFeature.INSTANCE);

    public static final DeferredHolder<Feature<?>, GatedOreFeature> ORE_RESO =
            FEATURES.register("gated_ore_reso", () -> new GatedOreFeature("reso_ore"));

    public static final DeferredHolder<Feature<?>, GatedOreFeature> ORE_CONSTRAINT_METAL =
            FEATURES.register("gated_ore_constraint_metal", () -> new GatedOreFeature("constraint_metal"));

    public static final DeferredHolder<Feature<?>, GatedOreFeature> ORE_CRYSTAL =
            FEATURES.register("gated_ore_crystal", () -> new GatedOreFeature("crystal_ore"));

    public static final DeferredHolder<Feature<?>, GatedOreFeature> ORE_IMAGSIL =
            FEATURES.register("gated_ore_imagsil", () -> new GatedOreFeature("imagsil_ore"));

    private AcademyFeatures() {}
}
