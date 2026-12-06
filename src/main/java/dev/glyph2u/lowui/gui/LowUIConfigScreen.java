package dev.glyph2u.lowui.gui;

import dev.glyph2u.lowui.LowUIClient;
import dev.glyph2u.lowui.config.LowUIConfig;
import dev.glyph2u.lowui.media.BackgroundAudioPlayer;
import dev.glyph2u.lowui.media.FFmpegBridge;
import dev.glyph2u.lowui.media.HighFpsVideoPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.List;

public class LowUIConfigScreen extends Screen {
    private final Screen parent;
    private static final int[] ACCENTS = {0xFFFFD400, 0xFFFF4D94, 0xFF00E5FF, 0xFF7CFF6B, 0xFFFFFFFF};
    private int accentIndex = 0;

    public LowUIConfigScreen(Screen parent) {
        super(Component.literal("LowUI Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2 - 110;
        int y = 52;
        int w = 220;
        int h = 20;
        int step = 25;

        this.addRenderableWidget(new MinimalButton(
                cx, y, w, h, "⚡",
                Component.literal("Target Framerate: " + LowUIConfig.INSTANCE.targetFps + " FPS"), false,
                btn -> {
                    LowUIConfig.INSTANCE.targetFps = (LowUIConfig.INSTANCE.targetFps == 120) ? 60 : 120;
                    LowUIConfig.save();
                    btn.setMessage(Component.literal("Target Framerate: " + LowUIConfig.INSTANCE.targetFps + " FPS"));
                    HighFpsVideoPlayer.init();
                }
        ));

        this.addRenderableWidget(new MinimalButton(
                cx, y + step, w, h, "♫",
                Component.literal("Audio Volume: " + Math.round(LowUIConfig.INSTANCE.audioVolume * 100) + "%"), false,
                btn -> {
                    float next = LowUIConfig.INSTANCE.audioVolume + 0.15f;
                    if (next > 1.05f) next = 0.0f;
                    LowUIConfig.INSTANCE.audioVolume = Math.round(next * 100f) / 100f;
                    LowUIConfig.save();
                    BackgroundAudioPlayer.setVolume(LowUIConfig.INSTANCE.audioVolume);
                    btn.setMessage(Component.literal("Audio Volume: " + Math.round(LowUIConfig.INSTANCE.audioVolume * 100) + "%"));
                }
        ));

        this.addRenderableWidget(new MinimalButton(
                cx, y + step * 2, w, h, "✥",
                Component.literal("Mouse Hover Parallax: " + (int) LowUIConfig.INSTANCE.parallaxStrength + "px"), false,
                btn -> {
                    float next = LowUIConfig.INSTANCE.parallaxStrength + 6.0f;
                    if (next > 36.0f) next = 0.0f;
                    LowUIConfig.INSTANCE.parallaxStrength = next;
                    LowUIConfig.save();
                    btn.setMessage(Component.literal("Mouse Hover Parallax: " + (int) LowUIConfig.INSTANCE.parallaxStrength + "px"));
                }
        ));

        this.addRenderableWidget(new MinimalButton(
                cx, y + step * 3, w, h, "◈",
                Component.literal("Cycle Accent Theme"), false,
                btn -> {
                    accentIndex = (accentIndex + 1) % ACCENTS.length;
                    LowUIConfig.INSTANCE.accentColor = ACCENTS[accentIndex];
                    LowUIConfig.save();
                }
        ));

        this.addRenderableWidget(new MinimalButton(
                cx, y + step * 4, w, h, "◐",
                Component.literal("Dark Overlay: " + Math.round(LowUIConfig.INSTANCE.darkOverlayOpacity * 100) + "%"), false,
                btn -> {
                    float next = LowUIConfig.INSTANCE.darkOverlayOpacity + 0.10f;
                    if (next > 0.65f) next = 0.0f;
                    LowUIConfig.INSTANCE.darkOverlayOpacity = Math.round(next * 100f) / 100f;
                    LowUIConfig.save();
                    btn.setMessage(Component.literal("Dark Overlay: " + Math.round(LowUIConfig.INSTANCE.darkOverlayOpacity * 100) + "%"));
                }
        ));

        this.addRenderableWidget(new MinimalButton(
                cx, y + step * 6, w, h, "←",
                Component.literal("Back to Menu"), false,
                btn -> this.minecraft.setScreen(this.parent)
        ));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xEE09090C);
        int cx = this.width / 2;

        graphics.drawCenteredString(this.font, "LowUI Customization", cx, 22, LowUIConfig.INSTANCE.accentColor);

        String ffmpegStatus = FFmpegBridge.isAvailable()
                ? "FFmpeg: READY (Drag & Drop GIF, MP4, PNG, MP3, WAV, OGG)"
                : "FFmpeg: MISSING — Drop ffmpeg.exe into .minecraft/lowui/bin/";
        int statusColor = FFmpegBridge.isAvailable() ? 0xFF7CFF6B : 0xFFFF5555;
        graphics.drawCenteredString(this.font, ffmpegStatus, cx, 35, statusColor);

        graphics.drawCenteredString(
                this.font,
                "Media Folder: " + LowUIClient.MEDIA_DIR.toAbsolutePath(),
                cx, this.height - 22, 0x88CCCCCC
        );

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        for (Path file : files) {
            FFmpegBridge.handleDroppedFile(file);
        }
    }
}
