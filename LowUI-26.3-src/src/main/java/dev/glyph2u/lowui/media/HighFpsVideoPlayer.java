package dev.glyph2u.lowui.media;

import com.mojang.blaze3d.platform.NativeImage;
import dev.glyph2u.lowui.LowUIClient;
import dev.glyph2u.lowui.config.LowUIConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

public class HighFpsVideoPlayer {
    public static final Identifier BG_TEXTURE_ID = Identifier.fromNamespaceAndPath(LowUIClient.MOD_ID, "dynamic_bg");
    private static DynamicTexture dynamicTexture;
    private static NativeImage nativeImage;
    private static Process ffmpegProcess;
    private static Thread streamThread;
    private static final AtomicBoolean running = new AtomicBoolean(false);
    private static final AtomicBoolean dirtyFrame = new AtomicBoolean(false);
    private static byte[] latestFrameBytes;

    private static int texWidth = 1280;
    private static int texHeight = 720;
    private static boolean hasMedia = false;

    public static void init() {
        String saved = LowUIConfig.INSTANCE.activeBackground;
        if (saved != null && !saved.isEmpty() && Files.exists(Path.of(saved))) {
            Path p = Path.of(saved);
            String lower = p.toString().toLowerCase();
            if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                loadStaticImage(p);
            } else {
                loadAnimatedMedia(p, LowUIConfig.INSTANCE.targetFps);
            }
        }
    }

    public static synchronized void stopStream() {
        running.set(false);
        if (ffmpegProcess != null && ffmpegProcess.isAlive()) {
            ffmpegProcess.destroyForcibly();
        }
        if (streamThread != null) {
            streamThread.interrupt();
        }
    }

    public static void loadStaticImage(Path imagePath) {
        stopStream();
        try {
            BufferedImage img = ImageIO.read(imagePath.toFile());
            if (img == null) return;
            int w = img.getWidth();
            int h = img.getHeight();
            byte[] rgba = new byte[w * h * 4];
            int idx = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(x, y);
                    rgba[idx++] = (byte) ((argb >> 16) & 0xFF);
                    rgba[idx++] = (byte) ((argb >> 8) & 0xFF);
                    rgba[idx++] = (byte) (argb & 0xFF);
                    rgba[idx++] = (byte) ((argb >> 24) & 0xFF);
                }
            }
            texWidth = w;
            texHeight = h;
            latestFrameBytes = rgba;
            dirtyFrame.set(true);
            hasMedia = true;
        } catch (Exception e) {
            LowUIClient.LOGGER.error("Failed to load static image", e);
        }
    }

    public static void loadAnimatedMedia(Path mediaPath, int targetFps) {
        stopStream();
        texWidth = 1280;
        texHeight = 720;
        int frameSize = texWidth * texHeight * 4;
        latestFrameBytes = new byte[frameSize];

        running.set(true);
        streamThread = new Thread(() -> {
            try {
                ffmpegProcess = FFmpegBridge.startRawFrameStream(mediaPath, texWidth, texHeight, targetFps);
                InputStream in = ffmpegProcess.getInputStream();
                byte[] buffer = new byte[frameSize];

                while (running.get() && ffmpegProcess.isAlive()) {
                    int readTotal = 0;
                    while (readTotal < frameSize) {
                        int r = in.read(buffer, readTotal, frameSize - readTotal);
                        if (r < 0) break;
                        readTotal += r;
                    }
                    if (readTotal == frameSize) {
                        System.arraycopy(buffer, 0, latestFrameBytes, 0, frameSize);
                        dirtyFrame.set(true);
                        hasMedia = true;
                    }
                }
            } catch (Exception e) {
                if (running.get()) {
                    LowUIClient.LOGGER.error("FFmpeg video stream error", e);
                }
            }
        }, "LowUI-FFmpeg-Stream");
        streamThread.setDaemon(true);
        streamThread.start();
    }

    public static void uploadFrameIfNeeded() {
        if (!hasMedia || !dirtyFrame.compareAndSet(true, false)) return;

        if (nativeImage == null || nativeImage.getWidth() != texWidth || nativeImage.getHeight() != texHeight) {
            if (dynamicTexture != null) dynamicTexture.close();
            nativeImage = new NativeImage(NativeImage.Format.RGBA, texWidth, texHeight, false);
            dynamicTexture = new DynamicTexture(() -> "lowui_bg", nativeImage);
            Minecraft.getInstance().getTextureManager().register(BG_TEXTURE_ID, dynamicTexture);
        }

        byte[] data = latestFrameBytes;
        if (data == null || data.length < texWidth * texHeight * 4) return;

        int idx = 0;
        for (int y = 0; y < texHeight; y++) {
            for (int x = 0; x < texWidth; x++) {
                int r = data[idx++] & 0xFF;
                int g = data[idx++] & 0xFF;
                int b = data[idx++] & 0xFF;
                int a = data[idx++] & 0xFF;
                int abgr = (a << 24) | (b << 16) | (g << 8) | r;
                nativeImage.setPixelABGR(x, y, abgr);
            }
        }
        dynamicTexture.upload();
    }

    public static boolean hasMedia() {
        return hasMedia;
    }
}
