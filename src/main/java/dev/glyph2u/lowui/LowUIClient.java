package dev.glyph2u.lowui;

import dev.glyph2u.lowui.config.LowUIConfig;
import dev.glyph2u.lowui.media.BackgroundAudioPlayer;
import dev.glyph2u.lowui.media.FFmpegBridge;
import dev.glyph2u.lowui.media.HighFpsVideoPlayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

public class LowUIClient implements ClientModInitializer {
    public static final String MOD_ID = "lowui";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Path LOWUI_DIR;
    public static Path BIN_DIR;
    public static Path MEDIA_DIR;
    public static Path CACHE_DIR;

    @Override
    public void onInitializeClient() {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        LOWUI_DIR = gameDir.resolve("lowui");
        BIN_DIR = LOWUI_DIR.resolve("bin");
        MEDIA_DIR = LOWUI_DIR.resolve("media");
        CACHE_DIR = LOWUI_DIR.resolve("cache");

        try {
            Files.createDirectories(BIN_DIR);
            Files.createDirectories(MEDIA_DIR);
            Files.createDirectories(CACHE_DIR);
        } catch (Exception e) {
            LOGGER.error("Failed to create LowUI directories", e);
        }

        LowUIConfig.load();
        FFmpegBridge.detectFFmpeg();
        HighFpsVideoPlayer.init();
        BackgroundAudioPlayer.init();

        LOGGER.info("LowUI initialized! Drop ffmpeg.exe into: {}", BIN_DIR.toAbsolutePath());
    }
}
