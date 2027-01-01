package com.mohistmc.academy.config;

import java.util.List;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * AcademyCraft 配置系统(基于 NeoForge ModConfigSpec)
 */
@EventBusSubscriber(modid = "academy", bus = EventBusSubscriber.Bus.MOD)
public final class ACConfig {

    private ACConfig() {}

    // ==================== 服务端配置 ====================

    public static final class Server {
        public static final ModConfigSpec SPEC;
        public static final ModConfigSpec.DoubleValue ENERGY_MULTIPLIER;
        public static final ModConfigSpec.DoubleValue SKILL_RANGE_MULTIPLIER;
        public static final ModConfigSpec.BooleanValue PVP_ENABLED;
        public static final ModConfigSpec.DoubleValue DAMAGE_SCALE;
        public static final ModConfigSpec.IntValue CP_RECOVER_COOLDOWN;
        public static final ModConfigSpec.DoubleValue CP_RECOVER_SPEED;
        public static final ModConfigSpec.IntValue OVERLOAD_RECOVER_COOLDOWN;
        public static final ModConfigSpec.DoubleValue OVERLOAD_RECOVER_SPEED;
        public static final ModConfigSpec.DoubleValue MAX_CP_INCR_RATE;
        public static final ModConfigSpec.DoubleValue MAX_OVERLOAD_INCR_RATE;
        public static final ModConfigSpec.DoubleValue PROG_INCR_RATE;
        public static final ModConfigSpec.BooleanValue GENERATE_ORES;
        public static final ModConfigSpec.BooleanValue GENERATE_PHASE_LIQUID;
        public static final ModConfigSpec.ConfigValue<List<? extends String>> ORES_WHITELISTED;

        static {
            ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

            builder.push("energy");
            ENERGY_MULTIPLIER = builder
                    .comment("Global energy production multiplier. 1.0 = default.")
                    .defineInRange("energyMultiplier", 1.0, 0.1, 10.0);
            builder.pop();

            builder.push("skill");
            SKILL_RANGE_MULTIPLIER = builder
                    .comment("Global skill range multiplier. 1.0 = default.")
                    .defineInRange("skillRangeMultiplier", 1.0, 0.5, 5.0);
            PVP_ENABLED = builder
                    .comment("Whether skills can damage other players.")
                    .define("pvpEnabled", true);
            // 1.12.2 default.conf ac.ability.calc_global.damage_scale
            DAMAGE_SCALE = builder
                    .comment("Global skill damage scale (1.12.2 ac.ability.calc_global.damage_scale).")
                    .defineInRange("damageScale", 1.0, 0.1, 10.0);
            builder.pop();

            // 1.12.2 default.conf ac.ability.data
            builder.push("ability").push("data");
            CP_RECOVER_COOLDOWN = builder
                    .comment("Ticks before CP starts recovering after consumption (cp_recover_cooldown).")
                    .defineInRange("cpRecoverCooldown", 15, 0, 1000);
            CP_RECOVER_SPEED = builder
                    .comment("Global CP recovery speed multiplier (cp_recover_speed).")
                    .defineInRange("cpRecoverSpeed", 1.0, 0.0, 10.0);
            OVERLOAD_RECOVER_COOLDOWN = builder
                    .comment("Ticks before overload starts recovering (overload_recover_cooldown).")
                    .defineInRange("overloadRecoverCooldown", 32, 0, 1000);
            OVERLOAD_RECOVER_SPEED = builder
                    .comment("Global overload recovery speed multiplier (overload_recover_speed).")
                    .defineInRange("overloadRecoverSpeed", 1.0, 0.0, 10.0);
            MAX_CP_INCR_RATE = builder
                    .comment("Max CP increase per CP consumed (maxcp_incr_rate).")
                    .defineInRange("maxCpIncrRate", 0.0025, 0.0, 1.0);
            MAX_OVERLOAD_INCR_RATE = builder
                    .comment("Max overload increase per overload consumed (maxo_incr_rate).")
                    .defineInRange("maxOverloadIncrRate", 0.0058, 0.0, 1.0);
            PROG_INCR_RATE = builder
                    .comment("Global skill proficiency growth multiplier (prog_incr_rate).")
                    .defineInRange("progIncrRate", 1.0, 0.0, 10.0);
            builder.pop().pop();

            builder.push("generic");
            GENERATE_ORES = builder
                    .comment("Whether the ores will be generated in overworld.")
                    .define("genOres", true);
            GENERATE_PHASE_LIQUID = builder
                    .comment("Whether phase liquid will be generated in overworld.")
                    .define("genPhaseLiquid", true);
            ORES_WHITELISTED = builder
                    .comment("Ore generation whitelist, after deleting the specified mineral, it will no longer be generated.")
                    .defineList("genOresWhitelisted",
                            List.of("reso_ore", "constraint_metal", "crystal_ore", "imagsil_ore"),
                            o -> o instanceof String);
            builder.pop();

            SPEC = builder.build();
        }

        /** Falls back to the spec default when running outside a loaded mod (offline tests). */
        private static <T> T value(ModConfigSpec.ConfigValue<T> v) {
            return SPEC.isLoaded() ? v.get() : v.getDefault();
        }

        public static double energyMul() { return value(ENERGY_MULTIPLIER); }
        public static double damageMul() { return value(DAMAGE_SCALE); }
        public static double rangeMul() { return value(SKILL_RANGE_MULTIPLIER); }
        public static boolean pvpEnabled() { return value(PVP_ENABLED); }
        public static int cpRecoverCooldown() { return value(CP_RECOVER_COOLDOWN); }
        public static float cpRecoverSpeed() { return value(CP_RECOVER_SPEED).floatValue(); }
        public static int overloadRecoverCooldown() { return value(OVERLOAD_RECOVER_COOLDOWN); }
        public static float overloadRecoverSpeed() { return value(OVERLOAD_RECOVER_SPEED).floatValue(); }
        public static float maxCpIncrRate() { return value(MAX_CP_INCR_RATE).floatValue(); }
        public static float maxOverloadIncrRate() { return value(MAX_OVERLOAD_INCR_RATE).floatValue(); }
        public static float progIncrRate() { return value(PROG_INCR_RATE).floatValue(); }
        public static boolean generateOres() { return value(GENERATE_ORES); }
        public static boolean generatePhaseLiquid() { return value(GENERATE_PHASE_LIQUID); }
        public static List<? extends String> oresWhitelisted() { return value(ORES_WHITELISTED); }
    }

    // ==================== 客户端配置 ====================

    public static final class Client {
        public static final ModConfigSpec SPEC;
        public static final ModConfigSpec.BooleanValue SHOW_HUD;
        public static final ModConfigSpec.BooleanValue SHOW_CP_BAR;
        public static final ModConfigSpec.IntValue CP_BAR_X;
        public static final ModConfigSpec.IntValue CP_BAR_Y;
        public static final ModConfigSpec.BooleanValue SHOW_CHARGING_HUD;
        public static final ModConfigSpec.BooleanValue SHOW_KEY_HINTS;
        public static final ModConfigSpec.BooleanValue ENABLE_SKILL_SOUNDS;

        static {
            ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

            builder.push("hud");
            SHOW_HUD = builder
                    .comment("Show main HUD overlay.")
                    .define("showHud", true);
            SHOW_CP_BAR = builder
                    .comment("Show CP bar overlay.")
                    .define("showCpBar", true);
            CP_BAR_X = builder
                    .comment("CP bar X position (from screen center).")
                    .defineInRange("cpBarX", 0, -1000, 1000);
            CP_BAR_Y = builder
                    .comment("CP bar Y position (from screen bottom).")
                    .defineInRange("cpBarY", 30, 0, 500);
            SHOW_CHARGING_HUD = builder
                    .comment("Show charging progress HUD.")
                    .define("showChargingHud", true);
            SHOW_KEY_HINTS = builder
                    .comment("Show key binding hints.")
                    .define("showKeyHints", true);
            builder.pop();

            builder.push("audio");
            ENABLE_SKILL_SOUNDS = builder
                    .comment("Enable skill sound effects.")
                    .define("enableSkillSounds", true);
            builder.pop();

            SPEC = builder.build();
        }

        public static boolean showHud() { return SHOW_HUD.get(); }
        public static boolean showCpBar() { return SHOW_CP_BAR.get(); }
        public static boolean showChargingHud() { return SHOW_CHARGING_HUD.get(); }
        public static boolean showKeyHints() { return SHOW_KEY_HINTS.get(); }
        public static boolean enableSkillSounds() { return ENABLE_SKILL_SOUNDS.get(); }
    }

    // ==================== 事件处理 ====================

    @SubscribeEvent
    public static void onLoad(final ModConfigEvent.Loading event) {
    }

    @SubscribeEvent
    public static void onReload(final ModConfigEvent.Reloading event) {
    }
}
