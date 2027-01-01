package com.mohistmc.academy.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/** 1.12.2 透明通道（shouldRenderInPass(1)）统一绘制所需的上下文。 */
public record EffectDrawCtx(float pt, Vec3 cam, PoseStack pose, MultiBufferSource.BufferSource buffers) {
}
