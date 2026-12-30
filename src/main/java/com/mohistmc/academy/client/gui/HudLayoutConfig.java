package com.mohistmc.academy.client.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.loading.FMLPaths;

/** Client-side HUD layout overrides (old CustomizeUI / ui_edit.xml). */
@OnlyIn(Dist.CLIENT)
public final class HudLayoutConfig {

    public static final String[] ELEMENTS = {"cpbar", "ability", "notify", "mask", "charging"};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, Element> ELEMENT_MAP = new LinkedHashMap<>();
    private static boolean loaded = false;

    private HudLayoutConfig() {}

    public static final class Element {
        public boolean enabled = true;
        public int offsetX = 0;
        public int offsetY = 0;
    }

    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        for (String id : ELEMENTS) ELEMENT_MAP.put(id, new Element());
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, Element> parsed = GSON.fromJson(json, new TypeToken<Map<String, Element>>() {}.getType());
            if (parsed == null) return;
            for (String id : ELEMENTS) {
                Element src = parsed.get(id);
                if (src != null) {
                    Element dst = ELEMENT_MAP.get(id);
                    dst.enabled = src.enabled;
                    dst.offsetX = src.offsetX;
                    dst.offsetY = src.offsetY;
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("academy_hud_layout.json");
    }

    public static Element get(String id) {
        ensureLoaded();
        return ELEMENT_MAP.getOrDefault(id, new Element());
    }

    public static void set(String id, boolean enabled, int offsetX, int offsetY) {
        ensureLoaded();
        Element e = ELEMENT_MAP.computeIfAbsent(id, k -> new Element());
        e.enabled = enabled;
        e.offsetX = offsetX;
        e.offsetY = offsetY;
        save();
    }

    public static void resetAll() {
        ELEMENT_MAP.clear();
        for (String id : ELEMENTS) ELEMENT_MAP.put(id, new Element());
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(ELEMENT_MAP), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
