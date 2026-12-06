package dev.glyph2u.lowui.media;

import dev.glyph2u.lowui.LowUIClient;
import dev.glyph2u.lowui.config.LowUIConfig;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public class FFmpegBridge {
    private static Path resolvedFFmpeg = null;

    public static void detectFFmpeg() {
        String exeName = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win") ? "ffmpeg.exe" : "ffmpeg";
        Path localBin = LowUIClient.BIN_DIR.resolve(exeName);

        if (!Files.exists(localBin)) {
            try (InputStream in = FFmpegBridge.class.getResourceAsStream("/ffmpeg/" + exeName)) {
                if (in != null) {
                    Files.copy(in, localBin, StandardCopyOption.REPLACE_EXISTING);
                    localBin.toFile().setExecutable(true);
                }
            } catch (Exception ignored) {}
        }

        if (Files.exists(localBin)) {
            resolvedFFmpeg = localBin;
            LowUIClient.LOGGER.info("Using LowUI FFmpeg binary: {}", localBin);
            return;
        }

        try {
            Process p = new ProcessBuilder(exeName, "-version").start();
            if (p.waitFor() == 0) {
                resolvedFFmpeg = Path.of(exeName);
                LowUIClient.LOGGER.info("Using system PATH FFmpeg");
            }
        } catch (Exception e) {
            LowUIClient.LOGGER.warn("FFmpeg not found! Place ffmpeg.exe in .minecraft/lowui/bin/");
        }
    }

    public static boolean isAvailable() {
        return resolvedFFmpeg != null;
    }

    public static CompletableFuture<Void> handleDroppedFile(Path droppedFile) {
        return CompletableFuture.runAsync(() -> {
            try {
                String fileName = droppedFile.getFileName().toString();
                String lower = fileName.toLowerCase(Locale.ROOT);
                Path copied = LowUIClient.MEDIA_DIR.resolve(fileName);
                Files.copy(droppedFile, copied, StandardCopyOption.REPLACE_EXISTING);

                if (lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".ogg")
                        || lower.endsWith(".flac") || lower.endsWith(".m4a")) {
                    Path outWav = LowUIClient.CACHE_DIR.resolve("bg_audio.wav");
                    extractHighQualityAudio(copied, outWav);
                    LowUIConfig.INSTANCE.activeAudio = outWav.toString();
                    LowUIConfig.save();
                    BackgroundAudioPlayer.loadAndPlay(outWav);
                } else if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")) {
                    LowUIConfig.INSTANCE.activeBackground = copied.toString();
                    LowUIConfig.save();
                    HighFpsVideoPlayer.loadStaticImage(copied);
                } else if (lower.endsWith(".mp4") || lower.endsWith(".gif") || lower.endsWith(".webm")
                        || lower.endsWith(".mov") || lower.endsWith(".mkv")) {
                    LowUIConfig.INSTANCE.activeBackground = copied.toString();
                    LowUIConfig.save();
                    HighFpsVideoPlayer.loadAnimatedMedia(copied, LowUIConfig.INSTANCE.targetFps);

                    if (lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm")) {
                        Path extractedAudio = LowUIClient.CACHE_DIR.resolve("video_audio.wav");
                        if (extractHighQualityAudio(copied, extractedAudio)) {
                            LowUIConfig.INSTANCE.activeAudio = extractedAudio.toString();
                            LowUIConfig.save();
                            BackgroundAudioPlayer.loadAndPlay(extractedAudio);
                        }
                    }
                }
            } catch (Exception e) {
                LowUIClient.LOGGER.error("Error processing dropped file", e);
            }
        });
    }

    public static Process startRawFrameStream(Path input, int width, int height, int fps) throws Exception {
        if (!isAvailable()) throw new IllegalStateException("FFmpeg executable missing!");
        List<String> cmd = List.of(
                resolvedFFmpeg.toString(),
                "-stream_loop", "-1",
                "-re",
                "-i", input.toAbsolutePath().toString(),
                "-vf", "fps=" + fps + ",scale=" + width + ":" + height + ":flags=lanczos",
                "-pix_fmt", "rgba",
                "-f", "rawvideo",
                "pipe:1"
        );
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectError(ProcessBuilder.Redirect.DISCARD);
        return pb.start();
    }

    public static boolean extractHighQualityAudio(Path input, Path outputWav) {
        if (!isAvailable()) return false;
        try {
            List<String> cmd = List.of(
                    resolvedFFmpeg.toString(),
                    "-y",
                    "-i", input.toAbsolutePath().toString(),
                    "-vn",
                    "-acodec", "pcm_s16le",
                    "-ar", "48000",
                    "-ac", "2",
                    outputWav.toAbsolutePath().toString()
            );
            Process p = new ProcessBuilder(cmd)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            return p.waitFor() == 0 && Files.exists(outputWav) && Files.size(outputWav) > 44;
        } catch (Exception e) {
            return false;
        }
    }
}
