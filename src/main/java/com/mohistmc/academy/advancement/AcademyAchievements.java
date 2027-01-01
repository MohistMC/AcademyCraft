package com.mohistmc.academy.advancement;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * 1.12.2 ACAdvancements/ACTrigger 等价：由服务端事件主动授予 academy:* 成就标准。
 * 1.21.1 的 TRIGGER_TYPES 为内建冻结注册表，自定义 criterion trigger 不可在 mod 期注册，
 * 因此 JSON 中 criteria 使用 minecraft:impossible 并由本类按旧 DispatcherAch 规则授予。
 */
public final class AcademyAchievements {

    private AcademyAchievements() {}

    public static void trigger(ServerPlayer player, String id) {
        if (id == null || player == null) return;
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath("academy", id);
        var holder = player.server.getAdvancements().get(key);
        if (holder == null) return;
        var progress = player.getAdvancements().getOrStartProgress(holder);
        if (progress.isDone()) return;
        List<String> remaining = new ArrayList<>();
        progress.getRemainingCriteria().forEach(remaining::add);
        for (String criterion : remaining) {
            player.getAdvancements().award(holder, criterion);
        }
    }
}
