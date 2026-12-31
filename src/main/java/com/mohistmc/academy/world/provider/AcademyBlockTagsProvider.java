package com.mohistmc.academy.world.provider;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.AcademyBlocks;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

/** Tags mirror 1.12.2 setHarvestLevel("pickaxe", level): level 1 -> needs_stone_tool, level 2 -> needs_iron_tool. */
public class AcademyBlockTagsProvider extends BlockTagsProvider {
    public AcademyBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, AcademyCraft.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider p_256380_) {
        this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                AcademyBlocks.CAT_ENGINE.get(), AcademyBlocks.ABILITY_INTERFERER.get(),
                AcademyBlocks.CONSTRAIN_METAL.get(), AcademyBlocks.CRYSTAL_ORE.get(),
                AcademyBlocks.RESO_ORE.get(), AcademyBlocks.IMAGSIL_ORE.get(),
                AcademyBlocks.IMAG_FUSOR.get(), AcademyBlocks.MACHINE_FRAME.get(),
                AcademyBlocks.MATRIX.get(), AcademyBlocks.MATRIX_SUB.get(),
                AcademyBlocks.METAL_FORMER.get(),
                AcademyBlocks.NODE_BASIC.get(), AcademyBlocks.NODE_STANDARD.get(), AcademyBlocks.NODE_ADVANCED.get(),
                AcademyBlocks.DEV_NORMAL.get(), AcademyBlocks.DEV_ADVANCED.get(),
                AcademyBlocks.DEV_NORMAL_SUB.get(), AcademyBlocks.DEV_ADVANCED_SUB.get(),
                AcademyBlocks.PHASE_GEN.get(), AcademyBlocks.SOLAR_GEN.get(),
                AcademyBlocks.WINDGEN_BASE.get(), AcademyBlocks.WINDGEN_MAIN.get(), AcademyBlocks.WINDGEN_PILLAR.get(),
                AcademyBlocks.WIND_GEN_BASE_SUB.get(), AcademyBlocks.WINDGEN_FAN.get());

        this.tag(BlockTags.NEEDS_STONE_TOOL).add(
                AcademyBlocks.CONSTRAIN_METAL.get(), AcademyBlocks.IMAG_FUSOR.get(), AcademyBlocks.METAL_FORMER.get(),
                AcademyBlocks.NODE_BASIC.get(), AcademyBlocks.NODE_STANDARD.get(), AcademyBlocks.NODE_ADVANCED.get(),
                AcademyBlocks.PHASE_GEN.get(), AcademyBlocks.SOLAR_GEN.get());

        this.tag(BlockTags.NEEDS_IRON_TOOL).add(
                AcademyBlocks.CRYSTAL_ORE.get(), AcademyBlocks.RESO_ORE.get(), AcademyBlocks.IMAGSIL_ORE.get(),
                AcademyBlocks.DEV_NORMAL.get(), AcademyBlocks.DEV_ADVANCED.get(),
                AcademyBlocks.DEV_NORMAL_SUB.get(), AcademyBlocks.DEV_ADVANCED_SUB.get(),
                AcademyBlocks.WINDGEN_BASE.get(), AcademyBlocks.WINDGEN_MAIN.get(), AcademyBlocks.WINDGEN_PILLAR.get(),
                AcademyBlocks.WIND_GEN_BASE_SUB.get());
    }
}
