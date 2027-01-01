package com.mohistmc.academy.skill.ability.vecmanip;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.Map;
import java.util.Set;

/**
 * 1.12.2 EntityAffection 1:1：VecDeviation / VecReflection 的实体受影响与标记判定。
 * 默认配置来自 1.12.2 default.conf：difficulties(arrow 1.0 / potion 1.4 / snowball 0.1,
 * 其余 1.0)；excluded(item, xp_bottle, living, mob)。
 */
public final class EntityAffection {

    public sealed interface AffectInfo permits Excluded, Affected {
    }

    public record Excluded() implements AffectInfo {
    }

    public record Affected(float difficulty) implements AffectInfo {
    }

    private static final Map<String, Float> DIFFICULTIES = Map.of(
            "minecraft:arrow", 1.0f,
            "minecraft:potion", 1.4f,
            "minecraft:snowball", 0.1f);

    private static final Set<String> EXCLUDED_TYPES = Set.of(
            "minecraft:item", "minecraft:experience_bottle");

    private static final String DEVIATED_KEY = "ac_vm_deviated";

    private EntityAffection() {
    }

    public static AffectInfo getAffectInfo(Entity entity) {
        if (entity instanceof LivingEntity || entity instanceof Mob
                || EXCLUDED_TYPES.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString())) {
            return new Excluded();
        }
        String key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        return new Affected(DIFFICULTIES.getOrDefault(key, 1.0f));
    }

    public static void mark(Entity target) {
        target.getPersistentData().putBoolean(DEVIATED_KEY, true);
    }

    public static boolean isMarked(Entity target) {
        return target.getPersistentData().getBoolean(DEVIATED_KEY);
    }
}
