package dev.glyph2u.lowui.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.glyph2u.lowui.LowUIClient;

import java.nio.file.Files;
import java.nio.file.Path;

public class LowUIConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path configPath;

    public static Data INSTANCE = new Data();

    public static class Data {
        public String activeBackground = "";
        public String activeAudio = "";
        public int targetFps = 120;
        public float audioVolume = 0.65f;
        public boolean muteVanillaMusic = true;
        public float parallaxStrength = 18.0f;
        public int accentColor = 0xFFFFD400;
        public float darkOverlayOpacity = 0.25f;
        public String customTitleText = "LowUI";
        public String customSubtitleText = "26.3 Client";
        public boolean showCustomLogo = true;
        public boolean buttonSlideAnimations = true;
    }

    public static void load() {
        configPath = LowUIClient.LOWUI_DIR.resolve("config.json");
        if (Files.exists(configPath)) {
            try {
                INSTANCE = GSON.fromJson(Files.readString(configPath), Data.class);
                if (INSTANCE == null) INSTANCE = new Data();
            } catch (Exception e) {
                LowUIClient.LOGGER.error("Failed to load LowUI config, using defaults", e);
                INSTANCE = new Data();
            }
        } else {
            save();
        }
    }

    public static void save() {
        try {
            Files.writeString(configPath, GSON.toJson(INSTANCE));
        } catch (Exception e) {
            LowUIClient.LOGGER.error("Failed to save LowUI config", e);
        }
    }
}
