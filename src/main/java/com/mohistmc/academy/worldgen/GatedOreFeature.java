package com.mohistmc.academy.worldgen;

import com.mohistmc.academy.config.ACConfig;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

/**
 * 1.12.2 cn.academy.worldgen.ACWorldGen ore whitelist / genOres config gate,
 * delegating the actual vein placement to vanilla's ore feature.
 */
public final class GatedOreFeature extends Feature<OreConfiguration> {

    private final String oreKey;

    public GatedOreFeature(String oreKey) {
        super(OreConfiguration.CODEC);
        this.oreKey = oreKey;
    }

    public String oreKey() {
        return oreKey;
    }

    @Override
    public boolean place(FeaturePlaceContext<OreConfiguration> ctx) {
        if (!ACConfig.Server.generateOres()) return false;
        if (!ACConfig.Server.oresWhitelisted().contains(oreKey)) return false;
        return Feature.ORE.place(ctx);
    }
}
