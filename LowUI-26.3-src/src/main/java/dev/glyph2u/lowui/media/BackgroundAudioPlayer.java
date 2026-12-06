package dev.glyph2u.lowui.media;

import dev.glyph2u.lowui.LowUIClient;
import dev.glyph2u.lowui.config.LowUIConfig;

import javax.sound.sampled.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class BackgroundAudioPlayer {
    private static Clip activeClip;

    public static void init() {
        String savedAudio = LowUIConfig.INSTANCE.activeAudio;
        if (savedAudio != null && !savedAudio.isEmpty() && Files.exists(Path.of(savedAudio))) {
            loadAndPlay(Path.of(savedAudio));
        }
    }

    public static synchronized void loadAndPlay(Path wavFile) {
        stop();
        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(wavFile.toFile());
            activeClip = AudioSystem.getClip();
            activeClip.open(ais);
            setVolume(LowUIConfig.INSTANCE.audioVolume);
            activeClip.loop(Clip.LOOP_CONTINUOUSLY);
            activeClip.start();
        } catch (Exception e) {
            LowUIClient.LOGGER.error("Failed to play background audio", e);
        }
    }

    public static synchronized void setVolume(float volume) {
        if (activeClip != null && activeClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) activeClip.getControl(FloatControl.Type.MASTER_GAIN);
            float clamped = Math.max(0.0001f, Math.min(1.0f, volume));
            float dB = (float) (20.0 * Math.log10(clamped));
            gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
        }
    }

    public static synchronized void setPaused(boolean paused) {
        if (activeClip == null) return;
        if (paused && activeClip.isRunning()) {
            activeClip.stop();
        } else if (!paused && !activeClip.isRunning()) {
            activeClip.loop(Clip.LOOP_CONTINUOUSLY);
            activeClip.start();
        }
    }

    public static synchronized void stop() {
        if (activeClip != null) {
            activeClip.stop();
            activeClip.close();
            activeClip = null;
        }
    }
}
