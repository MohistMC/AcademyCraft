package com.mohistmc.academy.worldgen;

import com.mohistmc.academy.config.ACConfig;
import com.mohistmc.academy.world.AcademyBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 1.12.2 cn.academy.worldgen.WorldGenPhaseLiq + PhaseLiquidGenerator.
 *
 * <p>Creates underground ellipsoidal phase liquid lakes with a 30% per-chunk chance
 * in the overworld, matching the original 16x16x8 voxel buffer algorithm.</p>
 */
public final class PhaseLiquidLakeFeature extends Feature<NoneFeatureConfiguration> {

    public static final PhaseLiquidLakeFeature INSTANCE = new PhaseLiquidLakeFeature();

    private static final int BUFFER_SIZE = 2048;
    private static final double LAKE_CHANCE = 0.3;

    public PhaseLiquidLakeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!ACConfig.Server.generatePhaseLiquid()) return false;
        RandomSource random = ctx.random();
        if (random.nextDouble() >= LAKE_CHANCE) return false;
        return generate(ctx.level(), random, ctx.origin());
    }

    /** 1:1 port of WorldGenPhaseLiq.generate(World, Random, BlockPos). */
    public static boolean generate(WorldGenLevel level, RandomSource random, BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        for (x -= 8, z -= 8; y > 5 && level.getBlockState(new BlockPos(x, y, z)).isAir(); --y) {
            // Find a non-air block as the origin to generate from.
        }
        if (y <= 4) return false;
        y -= 4;

        boolean[] buffer = new boolean[BUFFER_SIZE];
        for (int i = 0, loops = random.nextInt(4) + 4; i < loops; ++i) {
            double d0 = random.nextDouble() * 6.0D + 3.0D;
            double d1 = random.nextDouble() * 4.0D + 2.0D;
            double d2 = random.nextDouble() * 6.0D + 3.0D;

            double d3 = random.nextDouble() * (14.0D - d0) + 1.0D + d0 / 2.0D;
            double d4 = random.nextDouble() * (4.0D - d1) + 2.0D + d1 / 2.0D;
            double d5 = random.nextDouble() * (14.0D - d2) + 1.0D + d2 / 2.0D;

            for (int j = 1; j < 15; ++j) {
                for (int k = 1; k < 15; ++k) {
                    for (int l = 1; l < 7; ++l) {
                        double d6 = (j - d3) / (d0 / 2.0D);
                        double d7 = (l - d4) / (d1 / 2.0D);
                        double d8 = (k - d5) / (d2 / 2.0D);
                        if (d6 * d6 + d7 * d7 + d8 * d8 < 0.6D) {
                            buffer[idx(j, k, l)] = true;
                        }
                    }
                }
            }
        }

        for (int i = 0; i < 16; ++i) {
            for (int j2 = 0; j2 < 16; ++j2) {
                for (int j1 = 0; j1 < 8; ++j1) {
                    boolean flag = !buffer[idx(i, j2, j1)] && (
                            (i < 15 && buffer[idx(i + 1, j2, j1)])
                                    || (i > 0 && buffer[idx(i - 1, j2, j1)])
                                    || (j2 < 15 && buffer[idx(i, j2 + 1, j1)])
                                    || (j2 > 0 && buffer[idx(i, j2 - 1, j1)])
                                    || (j1 < 7 && buffer[idx(i, j2, j1 + 1)])
                                    || (j1 > 0 && buffer[idx(i, j2, j1 - 1)]));

                    if (flag) {
                        BlockPos bpos = new BlockPos(x + i, y + j1, z + j2);
                        BlockState ibs = level.getBlockState(bpos);
                        if (j1 >= 4 && !ibs.getFluidState().isEmpty()) return false;
                        if (j1 < 4 && !ibs.isSolid() && !ibs.is(AcademyBlocks.PHASE_LIQUID.get())) return false;
                    }
                }
            }
        }

        BlockState phaseLiquid = AcademyBlocks.PHASE_LIQUID.get().defaultBlockState();
        for (int i1 = 0; i1 < 16; ++i1) {
            for (int j2 = 0; j2 < 16; ++j2) {
                for (int j1 = 0; j1 < 8; ++j1) {
                    if (buffer[idx(i1, j2, j1)]) {
                        level.setBlock(new BlockPos(x + i1, y + j1, z + j2),
                                j1 >= 4 ? Blocks.AIR.defaultBlockState() : phaseLiquid, 2);
                    }
                }
            }
        }

        for (int i1 = 0; i1 < 16; ++i1) {
            for (int j2 = 0; j2 < 16; ++j2) {
                for (int j1 = 4; j1 < 8; ++j1) {
                    BlockPos bPos = new BlockPos(x + i1, y + j1 - 1, z + j2);
                    BlockState ibs = level.getBlockState(bPos);
                    if (buffer[idx(i1, j2, j1)] && ibs.is(Blocks.DIRT)
                            && ibs.getLightEmission(level, bPos) > 0) {
                        boolean mycelium = level.getBiome(bPos).is(Biomes.MUSHROOM_FIELDS);
                        level.setBlock(bPos, (mycelium ? Blocks.MYCELIUM : Blocks.GRASS_BLOCK).defaultBlockState(), 2);
                    }
                }
            }
        }

        for (int i1 = 0; i1 < 16; ++i1) {
            for (int j2 = 0; j2 < 16; ++j2) {
                BlockPos bPos = new BlockPos(x + i1, y + 4, z + j2);
                if (level.getBlockState(bPos).is(Blocks.WATER)
                        && level.getBiome(bPos).value().coldEnoughToSnow(bPos)) {
                    level.setBlock(bPos, Blocks.ICE.defaultBlockState(), 2);
                }
            }
        }

        return true;
    }

    private static int idx(int x, int z, int y) {
        return (x * 16 + z) * 8 + y;
    }
}
