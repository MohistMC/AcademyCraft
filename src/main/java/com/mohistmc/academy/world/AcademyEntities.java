package com.mohistmc.academy.world;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.client.effect.MdBallEntity;
import com.mohistmc.academy.client.effect.ParabolaEffectEntity;
import com.mohistmc.academy.client.effect.PlasmaBodyEffectEntity;
import com.mohistmc.academy.client.effect.MdRayBarrageEntity;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.client.effect.MdShieldEntity;
import com.mohistmc.academy.client.effect.MeltdownBeamEntity;
import com.mohistmc.academy.client.effect.RippleMarkEntity;
import com.mohistmc.academy.client.effect.ShieldEffectEntity;
import com.mohistmc.academy.client.effect.SpriteEffectEntity;
import com.mohistmc.academy.client.effect.TornadoVisualEntity;
import com.mohistmc.academy.client.effect.WaveEffectEntity;
import com.mohistmc.academy.entity.RailgunBeamEntity;
import com.mohistmc.academy.world.entity.CoinEntity;
import com.mohistmc.academy.world.entity.MagHookEntity;
import com.mohistmc.academy.world.entity.MagHookProjectileEntity;
import com.mohistmc.academy.world.entity.MagManipEntityBlock;
import com.mohistmc.academy.world.entity.SilbarnEntity;
import com.mohistmc.academy.world.entity.TPMarkEntity;
import com.mohistmc.academy.world.entity.MarkerEffectEntity;
import com.mohistmc.academy.world.entity.BloodSplashEffectEntity;
import com.mohistmc.academy.world.entity.BloodSprayEffectEntity;
import com.mohistmc.academy.world.entity.SmokeEffectEntity;
import cn.lambdalib2.particle.Particle;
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

    /** 1.12.2 EntityMarker：传送者蓄力角标线框（客户端本地实体）。 */
    public static final DeferredHolder<EntityType<?>, EntityType<MarkerEffectEntity>> TP_MARKER =
            ENTITIES.register("tp_marker",
                    () -> EntityType.Builder.of(MarkerEffectEntity::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("tp_marker"));

    /** 1.12.2 EntityBloodSplash：撕裂/血逆流 10 帧血花（客户端本地实体）。 */
    public static final DeferredHolder<EntityType<?>, EntityType<BloodSplashEffectEntity>> BLOOD_SPLASH =
            ENTITIES.register("blood_splash",
                    () -> EntityType.Builder.of(BloodSplashEffectEntity::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("blood_splash"));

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

    /** 1.12.2 MagManipEntityBlock: magnetically manipulated block. */
    public static final DeferredHolder<EntityType<?>, EntityType<MagManipEntityBlock>> MAG_MANIP_BLOCK =
            ENTITIES.register("mag_manip_block",
                    () -> EntityType.Builder.of(MagManipEntityBlock::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("mag_manip_block"));

    /** 1.12.2 EntityMdBall: floating energy ball following its spawner. */
    public static final DeferredHolder<EntityType<?>, EntityType<MdBallEntity>> MD_BALL =
            ENTITIES.register("md_ball",
                    () -> EntityType.Builder.of(MdBallEntity::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("md_ball"));

    /** 1.12.2 EntityRayBase family: composite colored ray. */
    public static final DeferredHolder<EntityType<?>, EntityType<MdRayEntity>> MD_RAY =
            ENTITIES.register("md_ray",
                    () -> EntityType.Builder.of(MdRayEntity::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("md_ray"));

    /** 1.12.2 EntityMdRayBarrage: scattered ray fan. */
    public static final DeferredHolder<EntityType<?>, EntityType<MdRayBarrageEntity>> MD_RAY_BARRAGE =
            ENTITIES.register("md_ray_barrage",
                    () -> EntityType.Builder.of(MdRayBarrageEntity::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("md_ray_barrage"));

    /** 1.12.2 EntityMdShield / EntityDiamondShield: billboard shield following the player. */
    public static final DeferredHolder<EntityType<?>, EntityType<MdShieldEntity>> MD_SHIELD =
            ENTITIES.register("md_shield",
                    () -> EntityType.Builder.of(MdShieldEntity::new, MobCategory.MISC)
                            .sized(1.8f, 1.8f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("md_shield"));

    /** 1.12.2 EntitySilbarn: thrown projectile used by RayBarrage marking. */
    public static final DeferredHolder<EntityType<?>, EntityType<SilbarnEntity>> SILBARN =
            ENTITIES.register("silbarn",
                    () -> EntityType.Builder.of(SilbarnEntity::new, MobCategory.MISC)
                            .sized(0.4f, 0.4f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .build("silbarn"));

    /** 1.12.2 ParabolaEffect: first-person vec_accel trajectory preview. */
    public static final DeferredHolder<EntityType<?>, EntityType<ParabolaEffectEntity>> PARABOLA_EFFECT =
            ENTITIES.register("parabola_effect",
                    () -> EntityType.Builder.of(ParabolaEffectEntity::new, MobCategory.MISC)
                            .sized(0.1f, 0.1f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("parabola_effect"));

    /** 1.12.2 TornadoEffect: storm wing / plasma cannon vortex. */
    public static final DeferredHolder<EntityType<?>, EntityType<TornadoVisualEntity>> TORNADO_VISUAL =
            ENTITIES.register("tornado_visual",
                    () -> EntityType.Builder.of(TornadoVisualEntity::new, MobCategory.MISC)
                            .sized(0.1f, 0.1f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("tornado_visual"));

    /** 1.12.2 PlasmaBodyEffect: raymarched plasma cannon ball field. */
    public static final DeferredHolder<EntityType<?>, EntityType<PlasmaBodyEffectEntity>> PLASMA_BODY_EFFECT =
            ENTITIES.register("plasma_body_effect",
                    () -> EntityType.Builder.of(PlasmaBodyEffectEntity::new, MobCategory.MISC)
                            .sized(10.0f, 10.0f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("plasma_body_effect"));

    /** 1.12.2 BloodSprayEffect: static blood splatter on hit block face. */
    public static final DeferredHolder<EntityType<?>, EntityType<BloodSprayEffectEntity>> BLOOD_SPRAY_EFFECT =
            ENTITIES.register("blood_spray_effect",
                    () -> EntityType.Builder.of(BloodSprayEffectEntity::new, MobCategory.MISC)
                            .sized(1.5f, 2.2f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("blood_spray_effect"));

    /** 1.12.2 SmokeEffect: 4-frame smoke puff raised by Groundshock. */
    public static final DeferredHolder<EntityType<?>, EntityType<SmokeEffectEntity>> SMOKE_EFFECT =
            ENTITIES.register("smoke_effect",
                    () -> EntityType.Builder.of(SmokeEffectEntity::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("smoke_effect"));

    /** 1.12.2 LambdaLib2 Particle: client-only billboard particle spawned by ParticleFactory. */
    public static final DeferredHolder<EntityType<?>, EntityType<Particle>> PARTICLE =
            ENTITIES.register("particle",
                    () -> EntityType.Builder.of(Particle::new, MobCategory.MISC)
                            .sized(0.1f, 0.1f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("particle"));
}
