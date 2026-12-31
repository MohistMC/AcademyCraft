package com.mohistmc.academy.world;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.client.effect.MeltdownBeamEntity;
import com.mohistmc.academy.client.effect.RippleMarkEntity;
import com.mohistmc.academy.client.effect.ShieldEffectEntity;
import com.mohistmc.academy.client.effect.SpriteEffectEntity;
import com.mohistmc.academy.client.effect.WaveEffectEntity;
import com.mohistmc.academy.entity.RailgunBeamEntity;
import com.mohistmc.academy.world.entity.CoinEntity;
import com.mohistmc.academy.world.entity.MagHookEntity;
import com.mohistmc.academy.world.entity.MagHookProjectileEntity;
import com.mohistmc.academy.world.entity.OreHighlightEntity;
import com.mohistmc.academy.world.entity.TPMarkEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class AcademyEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, AcademyCraft.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<CoinEntity>> COIN_ENTITY = ENTITIES.register("coin_entity",
            () -> EntityType.Builder.of(CoinEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.1F) // 硬币的大小
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("coin_entity"));

    public static final DeferredHolder<EntityType<?>, EntityType<OreHighlightEntity>> ORE_HIGHLIGHT = ENTITIES.register("ore_highlight",
            () -> EntityType.Builder.of(OreHighlightEntity::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build("ore_highlight"));

    public static final DeferredHolder<EntityType<?>, EntityType<RailgunBeamEntity>> RAILGUN_BEAM = ENTITIES.register("railgun_beam",
            () -> EntityType.Builder.of(RailgunBeamEntity::new, MobCategory.MISC)
            .sized(0.5f, 0.5f)
            .clientTrackingRange(64)
            .updateInterval(1)
            .noSummon()
            .build("railgun_beam"));

    public static final DeferredHolder<EntityType<?>, EntityType<WaveEffectEntity>> WAVE_EFFECT = ENTITIES.register("wave_effect",
            () -> EntityType.Builder.of(WaveEffectEntity::new, MobCategory.MISC)
            .sized(3.0f, 3.0f)
            .clientTrackingRange(64)
            .updateInterval(1)
            .noSummon()
            .build("wave_effect"));

    public static final DeferredHolder<EntityType<?>, EntityType<ElectroArcEntity>> ELECTRO_ARC = ENTITIES.register("electro_arc",
            () -> EntityType.Builder.of(ElectroArcEntity::new, MobCategory.MISC)
            .sized(1.0f, 1.0f)
            .clientTrackingRange(64)
            .updateInterval(1)
            .noSummon()
            .build("electro_arc"));

    public static final DeferredHolder<EntityType<?>, EntityType<RippleMarkEntity>> RIPPLE_MARK = ENTITIES.register("ripple_mark",
            () -> EntityType.Builder.of(RippleMarkEntity::new, MobCategory.MISC)
            .sized(3.0f, 0.1f)
            .clientTrackingRange(64)
            .updateInterval(1)
            .noSummon()
            .build("ripple_mark"));

    public static final DeferredHolder<EntityType<?>, EntityType<SpriteEffectEntity>> SPRITE_EFFECT = ENTITIES.register("sprite_effect",
            () -> EntityType.Builder.of(SpriteEffectEntity::new, MobCategory.MISC)
            .sized(0.5f, 0.5f)
            .clientTrackingRange(64)
            .updateInterval(1)
            .noSummon()
            .build("sprite_effect"));

    public static final DeferredHolder<EntityType<?>, EntityType<MeltdownBeamEntity>> MELTDOWN_BEAM = ENTITIES.register("meltdown_beam",
            () -> EntityType.Builder.of(MeltdownBeamEntity::new, MobCategory.MISC)
            .sized(0.5f, 0.5f)
            .clientTrackingRange(64)
            .updateInterval(1)
            .noSummon()
            .build("meltdown_beam"));

    public static final DeferredHolder<EntityType<?>, EntityType<ShieldEffectEntity>> SHIELD_EFFECT = ENTITIES.register("shield_effect",
            () -> EntityType.Builder.of(ShieldEffectEntity::new, MobCategory.MISC)
            .sized(2.0f, 2.0f)
            .clientTrackingRange(64)
            .updateInterval(1)
                    .noSummon()
                    .build("shield_effect"));

    public static final DeferredHolder<EntityType<?>, EntityType<TPMarkEntity>> TP_MARK = ENTITIES.register("tp_mark",
            () -> EntityType.Builder.of(TPMarkEntity::new, MobCategory.MISC)
                    .sized(1.0f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(10)
                    .build("tp_mark"));

    public static final DeferredHolder<EntityType<?>, EntityType<MagHookEntity>> MAG_HOOK = ENTITIES.register("mag_hook",
            () -> EntityType.Builder.of(MagHookEntity::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .noSummon()
                    .build("mag_hook"));

    /** 1.12.2 EntityMagHook: thrown magnetic hook. */
    public static final DeferredHolder<EntityType<?>, EntityType<MagHookProjectileEntity>> MAG_HOOK_PROJECTILE =
            ENTITIES.register("mag_hook_projectile",
                    () -> EntityType.Builder.of(MagHookProjectileEntity::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("mag_hook_projectile"));
}
