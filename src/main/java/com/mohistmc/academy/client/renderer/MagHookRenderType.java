package com.mohistmc.academy.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.12.2 ObjLegacyRender equivalent: solid entity shader with NO alphaTest and NO backface culling,
 * so RGB OBJ textures (maghook.png) render fully opaque from every angle.
 */
public final class MagHookRenderType {

    private static final Map<ResourceLocation, RenderType> CACHE = new HashMap<>();

    private MagHookRenderType() {}

    public static RenderType opaqueTwoSided(ResourceLocation texture) {
        return CACHE.computeIfAbsent(texture, tex -> RenderType.create(
                "academy_obj_opaque",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.TRIANGLES,
                1536,
                true,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_SOLID_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
                        .setCullState(new RenderStateShard.CullStateShard(false))
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setOverlayState(RenderStateShard.OVERLAY)
                        .createCompositeState(true)));
    }
}
