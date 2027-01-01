package com.mohistmc.academy.client.render;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 按实体类型分发特效绘制器；同一类型可叠加多个绘制器，
 * 对应 1.12.2 RendererList 依次调用多个 Render 的组合方式
 * （例如射线先绘 glow 纹理带，再绘内/外两层圆柱）。
 */
public final class EffectDrawers {

    private static final Logger LOGGER = LogUtils.getLogger();

    @FunctionalInterface
    public interface Drawer {
        void draw(Entity entity, EffectDrawCtx ctx);
    }

    private static final Map<Class<?>, List<Drawer>> REG = new IdentityHashMap<>();
    private static final Map<Class<?>, List<Drawer>> CACHE = new IdentityHashMap<>();
    private static final Set<Class<?>> WARNED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Set<Class<?>> BROKEN = Collections.newSetFromMap(new IdentityHashMap<>());

    private EffectDrawers() {}

    /** 追加一个绘制层；同类型可多次调用以组合多层效果。 */
    public static synchronized void append(Class<? extends Entity> cls, Drawer drawer) {
        Objects.requireNonNull(cls, "cls");
        Objects.requireNonNull(drawer, "drawer");
        REG.computeIfAbsent(cls, k -> new ArrayList<>()).add(drawer);
        CACHE.clear();
    }

    /** 替换某类型的绘制器列表。 */
    public static synchronized void register(Class<? extends Entity> cls, Drawer... drawers) {
        Objects.requireNonNull(cls, "cls");
        List<Drawer> list = new ArrayList<>();
        Collections.addAll(list, drawers);
        REG.put(cls, list);
        CACHE.clear();
    }

    public static synchronized List<Drawer> find(Class<?> cls) {
        List<Drawer> cached = CACHE.get(cls);
        if (cached != null) return cached;
        for (Class<?> k = cls; k != null && Entity.class.isAssignableFrom(k); k = k.getSuperclass()) {
            List<Drawer> found = REG.get(k);
            if (found != null) {
                List<Drawer> snapshot = List.copyOf(found);
                CACHE.put(cls, snapshot);
                return snapshot;
            }
        }
        return List.of();
    }

    public static void draw(Entity entity, EffectDrawCtx ctx) {
        Class<?> cls = entity.getClass();
        if (BROKEN.contains(cls)) return;
        List<Drawer> drawers = find(cls);
        if (drawers.isEmpty()) {
            if (WARNED.add(cls)) {
                LOGGER.error("[AC] {} implements ACEffect but has no drawer registered.", cls.getName());
            }
            return;
        }
        try {
            for (Drawer drawer : drawers) {
                drawer.draw(entity, ctx);
            }
        } catch (Throwable t) {
            BROKEN.add(cls);
            LOGGER.error("[AC] Effect drawer for {} failed; disabling this effect type for this session.",
                    cls.getName(), t);
        }
    }
}
