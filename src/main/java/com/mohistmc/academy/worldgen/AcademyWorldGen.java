package com.mohistmc.academy.worldgen;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.AcademyBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * 1.12.2 cn.academy.worldgen.ACWorldGen / PhaseLiquidGenerator feature keys.
 *
 * <p>The effective world generation is driven by the datapack JSON under
 * {@code data/academy/worldgen}, gated by {@link com.mohistmc.academy.config.ACConfig.Server}
 * through {@link GatedOreFeature} and {@link PhaseLiquidLakeFeature}.</p>
 */
public final class AcademyWorldGen {

    private AcademyWorldGen() {}

    public static final ResourceKey<ConfiguredFeature<?, ?>> ORE_RESO =
            key("reso_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> ORE_CONSTRAINT_METAL =
            key("constraint_metal");
    public static final ResourceKey<ConfiguredFeature<?, ?>> ORE_CRYSTAL =
            key("crystal_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> ORE_IMAGSIL =
            key("imagsil_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> PHASE_LIQUID_LAKE =
            key("phase_liquid_lake");

    /** 1.12.2 ACWorldGen: {reso 9/8, constraint_metal 12/8, crystal_ore 12/12, imagsil_ore 11/8}. */
    public static void bootstrapConfiguredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> ctx) {
        ctx.register(ORE_RESO, ore(ctx, AcademyFeatures.ORE_RESO.get(), AcademyBlocks.RESO_ORE, 9));
        ctx.register(ORE_CONSTRAINT_METAL, ore(ctx, AcademyFeatures.ORE_CONSTRAINT_METAL.get(),
                AcademyBlocks.CONSTRAIN_METAL, 12));
        ctx.register(ORE_CRYSTAL, ore(ctx, AcademyFeatures.ORE_CRYSTAL.get(), AcademyBlocks.CRYSTAL_ORE, 12));
        ctx.register(ORE_IMAGSIL, ore(ctx, AcademyFeatures.ORE_IMAGSIL.get(), AcademyBlocks.IMAGSIL_ORE, 11));
        ctx.register(PHASE_LIQUID_LAKE, new ConfiguredFeature<>(
                AcademyFeatures.PHASE_LIQUID_LAKE.get(), NoneFeatureConfiguration.INSTANCE));
    }

    private static ConfiguredFeature<?, ?> ore(BootstrapContext<ConfiguredFeature<?, ?>> ctx,
                                               Feature<OreConfiguration> feature,
                                               DeferredBlock<? extends Block> block,
                                               int size) {
        return new ConfiguredFeature<>(feature, new OreConfiguration(
                new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES),
                block.get().defaultBlockState(), size, 0f));
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> key(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, name));
    }
}
