package com.mohistmc.academy.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 以负实体 ID 在客户端本地生成非持久特效实体，对应 1.12.2 LocalEntity 的生成方式。
 * 这些实体不经过服务端同步，由 EffectRenderStage 负责推进与回收。
 */
public final class LocalEffectSpawner {

    private static final AtomicInteger NEXT_ID = new AtomicInteger(-1);
    private static final List<Entity> LOCAL = new CopyOnWriteArrayList<>();

    private LocalEffectSpawner() {}

    public static void spawn(Entity effect) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        effect.setId(NEXT_ID.getAndDecrement());
        level.addEntity(effect);
        LOCAL.add(effect);
    }

    public static List<Entity> localEffects() {
        return LOCAL;
    }

    public static void clear() {
        LOCAL.clear();
        NEXT_ID.set(-1);
    }
}
