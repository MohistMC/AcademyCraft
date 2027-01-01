package com.mohistmc.academy.listener;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.ChargingHudOverlay;
import com.mohistmc.academy.config.ClientSettings;
import com.mohistmc.academy.client.KeyInputHandler;
import com.mohistmc.academy.client.TerminalInstallProgress;
import com.mohistmc.academy.client.gui.AbilityHudOverlay;
import com.mohistmc.academy.client.gui.CPBarOverlay;
import com.mohistmc.academy.client.gui.IntensifyHudOverlay;
import com.mohistmc.academy.client.gui.NotifyOverlay;
import com.mohistmc.academy.client.gui.ScreenMaskOverlay;
import com.mohistmc.academy.client.gui.VecWaveHudOverlay;
import com.mohistmc.academy.client.block.entity.render.CatEngineRender;
import com.mohistmc.academy.client.block.entity.render.PhaseLiquidRender;
import com.mohistmc.academy.client.block.entity.render.WindGenFanRender;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.client.effect.MdBallEntity;
import com.mohistmc.academy.client.effect.MdRayBarrageEntity;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.client.effect.MdShieldEntity;
import com.mohistmc.academy.client.effect.ParabolaEffectEntity;
import com.mohistmc.academy.client.effect.TornadoVisualEntity;
import com.mohistmc.academy.client.effect.RippleMarkEntity;
import com.mohistmc.academy.client.effect.SpriteEffectEntity;
import com.mohistmc.academy.client.effect.WaveEffectEntity;
import com.mohistmc.academy.client.entity.CoinRenderer;
import com.mohistmc.academy.client.renderer.MagHookProjectileRenderer;
import com.mohistmc.academy.client.renderer.MeltdownBeamRenderer;
import com.mohistmc.academy.client.renderer.RailgunBeamRenderer;
import com.mohistmc.academy.client.renderer.ShieldEffectRenderer;
import com.mohistmc.academy.tutorial.TutorialInit;
import com.mohistmc.academy.world.AcademyBlockEntities;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.block.IDevMachine;
import com.mohistmc.academy.world.entity.MagHookEntity;
import com.mohistmc.academy.world.entity.MagManipEntityBlock;
import com.mohistmc.academy.world.entity.SilbarnEntity;
import com.mohistmc.academy.world.entity.TPMarkEntity;
import com.mojang.logging.LogUtils;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.slf4j.Logger;

/**
 * 客户端事件监听器
 */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public class ClientListener {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * AuxGui overlays self-register in static initializers, so their classes must be
     * force-loaded here; otherwise the HUD never renders (CP bar, ability HUD, mask, notify).
     */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            AbilityHudOverlay.INSTANCE.getClass();
            CPBarOverlay.INSTANCE.getClass();
            ScreenMaskOverlay.INSTANCE.getClass();
            NotifyOverlay.INSTANCE.getClass();
            ChargingHudOverlay.INSTANCE.getClass();
            VecWaveHudOverlay.INSTANCE.getClass();
            IntensifyHudOverlay.INSTANCE.getClass();
            TerminalInstallProgress.INSTANCE.getClass();
            ClientSettings.load();
            // 1.12.2 TutorialInit (client-only FMLPostInitializationEvent): register tutorials + preview ViewGroups.
            TutorialInit.init();
        });
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        KeyInputHandler.register(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AcademyBlockEntities.CAT_ENGINE.get(), CatEngineRender::new);
        event.registerBlockEntityRenderer(AcademyBlockEntities.PHASE_LIQUID.get(), PhaseLiquidRender::new);
        event.registerBlockEntityRenderer(AcademyBlockEntities.WINDGEN_MAIN.get(), WindGenFanRender::new);

        event.registerEntityRenderer(AcademyEntities.COIN_ENTITY.get(), CoinRenderer::new);
        event.registerEntityRenderer(AcademyEntities.RAILGUN_BEAM.get(), RailgunBeamRenderer::new);
        event.registerEntityRenderer(AcademyEntities.WAVE_EFFECT.get(), WaveEffectEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.PARABOLA_EFFECT.get(), ParabolaEffectEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.TORNADO_VISUAL.get(), TornadoVisualEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.ELECTRO_ARC.get(), ElectroArcEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.RIPPLE_MARK.get(), RippleMarkEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.SPRITE_EFFECT.get(), SpriteEffectEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.MELTDOWN_BEAM.get(), MeltdownBeamRenderer::new);
        event.registerEntityRenderer(AcademyEntities.SHIELD_EFFECT.get(), ShieldEffectRenderer::new);
        event.registerEntityRenderer(AcademyEntities.TP_MARK.get(), TPMarkEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.MAG_HOOK.get(), MagHookEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.MAG_HOOK_PROJECTILE.get(), MagHookProjectileRenderer::new);
        event.registerEntityRenderer(AcademyEntities.MAG_MANIP_BLOCK.get(), MagManipEntityBlock.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.MD_BALL.get(), MdBallEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.MD_RAY.get(), MdRayEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.MD_RAY_BARRAGE.get(), MdRayBarrageEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.MD_SHIELD.get(), MdShieldEntity.Renderer::new);
        event.registerEntityRenderer(AcademyEntities.SILBARN.get(), SilbarnEntity.Renderer::new);
    }

    @SubscribeEvent
    public static void onBlockHighlight(RenderHighlightEvent.Block event) {
        BlockHitResult hitResult = event.getTarget();

        var level = event.getCamera().getEntity().level();
        BlockState state = level.getBlockState(hitResult.getBlockPos());
        if (state.getBlock() instanceof IDevMachine) {
          event.setCanceled(true);
        }
    }
}
