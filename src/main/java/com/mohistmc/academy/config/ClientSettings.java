package com.mohistmc.academy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mohistmc.academy.world.entity.CoinEntity;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.fml.loading.FMLPaths;

/**
 * 1.12.2 SettingsUI "generic" section properties persisted to config/academy_client_settings.json.
 */
public final class ClientSettings {

    public static final String ATTACK_PLAYER = "attackPlayer";
    public static final String DESTROY_BLOCKS = "destroyBlocks";
    public static final String HEADS_OR_TAILS = "headsOrTails";
    public static final String USE_MOUSE_WHEEL = "useMouseWheel";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, Boolean>>() {}.getType();
    private static final Map<String, Boolean> VALUES = defaultValues();
    private static boolean loaded = false;

    private ClientSettings() {}

    private static Map<String, Boolean> defaultValues() {
        Map<String, Boolean> map = new LinkedHashMap<>();
        // 1.12.2 SettingsUI static defaults
        map.put(ATTACK_PLAYER, true);
        map.put(DESTROY_BLOCKS, true);
        map.put(HEADS_OR_TAILS, false);
        map.put(USE_MOUSE_WHEEL, false);
        return map;
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("academy_client_settings.json");
    }

    public static void load() {
        if (loaded) return;
        loaded = true;
        Path file = file();
        if (!Files.exists(file)) {
            apply();
            return;
        }
        try {
            Map<String, Boolean> parsed = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), MAP_TYPE);
            if (parsed != null) {
                for (String key : VALUES.keySet()) {
                    Boolean value = parsed.get(key);
                    if (value != null) VALUES.put(key, value);
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
        apply();
    }

    public static boolean get(String id) {
        load();
        return VALUES.getOrDefault(id, false);
    }

    public static void set(String id, boolean value) {
        load();
        VALUES.put(id, value);
        save();
        apply();
    }

    private static void apply() {
        CoinEntity.PLAY_HEADS_OR_TAILS = get(HEADS_OR_TAILS);
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(VALUES), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static boolean attackPlayer() { return get(ATTACK_PLAYER); }
    public static boolean destroyBlocks() { return get(DESTROY_BLOCKS); }
    public static boolean headsOrTails() { return get(HEADS_OR_TAILS); }
    public static boolean useMouseWheel() { return get(USE_MOUSE_WHEEL); }
}
