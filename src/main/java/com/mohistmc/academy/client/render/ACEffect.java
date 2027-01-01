package com.mohistmc.academy.client.render;

import net.minecraft.world.phys.Vec3;

/**
 * 客户端专用非持久特效实体的生命周期契约，对应 1.12.2 LocalEntity 的
 * "只在客户端生成、不存档、不参与网络同步" 语义。
 */
public interface ACEffect {

    /** 按 1.12.2 GameTimer 时间判定特效是否已到期，到期后由渲染阶段回收。 */
    boolean effectExpired(double now);

    /** 透明渲染通道内的排序权重，数值越小越先绘制。 */
    default int effectOrder(Vec3 camera) {
        return 0;
    }
}
