package dev.glyph2u.lowui.gui;

import dev.glyph2u.lowui.config.LowUIConfig;
import dev.glyph2u.lowui.media.BackgroundAudioPlayer;
import dev.glyph2u.lowui.media.FFmpegBridge;
import dev.glyph2u.lowui.media.HighFpsVideoPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.nio.file.Path;
import java.util.List;

public class LowUITitleScreen extends Screen {
    private float smoothMouseX = 0.0f;
    private float smoothMouseY = 0.0f;

    private float topEdgeAnim = 0.0f;
    private float bottomEdgeAnim = 0.0f;
    private float leftEdgeAnim = 0.0f;
    private float rightEdgeAnim = 0.0f;

    private String statusBanner = "";
    private long statusBannerExpire = 0L;

    public LowUITitleScreen() {
        super(Component.literal("LowUI"));
    }

    @Override
    protected void init() {
        BackgroundAudioPlayer.setPaused(false);

        int leftX = 24;
        int startY = this.height / 2 - 44;
        int btnW = 112;
        int btnH = 20;
        int gap = 24;

        this.addRenderableWidget(new MinimalButton(
                leftX, startY, btnW, btnH, "▶", Component.literal("Play"), false,
                btn -> this.minecraft.setScreen(new SelectWorldScreen(this))
        ));

        this.addRenderableWidget(new MinimalButton(
                leftX, startY + gap, btnW, btnH, "⇄", Component.literal("Multiplayer"), false,
                btn -> this.minecraft.setScreen(new JoinMultiplayerScreen(this))
        ));

        this.addRenderableWidget(new MinimalButton(
                leftX, startY + gap * 2, btnW, btnH, "⚙", Component.literal("Options"), false,
                btn -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options))
        ));

        this.addRenderableWidget(new MinimalButton(
                leftX, startY + gap * 3, btnW, btnH, "✦", Component.literal("LowUI"), false,
                btn -> this.minecraft.setScreen(new LowUIConfigScreen(this))
        ));

        int topY = 14;
        this.addRenderableWidget(new MinimalButton(
                this.width - 42, topY, 26, 18, "✕", Component.empty(), false,
                btn -> this.minecraft.stop()
        ));

        this.addRenderableWidget(new MinimalButton(
                this.width - 116, topY, 70, 18, "♫", Component.literal("Media"), false,
                btn -> this.minecraft.setScreen(new LowUIConfigScreen(this))
        ));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (LowUIConfig.INSTANCE.muteVanillaMusic) {
            this.minecraft.getMusicManager().stopPlaying();
        }

        float normX = ((mouseX / (float) Math.max(1, this.width)) - 0.5f) * 2.0f;
        float normY = ((mouseY / (float) Math.max(1, this.height)) - 0.5f) * 2.0f;
        this.smoothMouseX = Mth.lerp(0.12f, this.smoothMouseX, normX);
        this.smoothMouseY = Mth.lerp(0.12f, this.smoothMouseY, normY);

        float edgeThreshold = 0.22f;
        float targetLeft = mouseX < this.width * edgeThreshold ? 1.0f : 0.0f;
        float targetRight = mouseX > this.width * (1.0f - edgeThreshold) ? 1.0f : 0.0f;
        float targetTop = mouseY < this.height * edgeThreshold ? 1.0f : 0.0f;
        float targetBottom = mouseY > this.height * (1.0f - edgeThreshold) ? 1.0f : 0.0f;

        this.leftEdgeAnim = Mth.lerp(0.15f, this.leftEdgeAnim, targetLeft);
        this.rightEdgeAnim = Mth.lerp(0.15f, this.rightEdgeAnim, targetRight);
        this.topEdgeAnim = Mth.lerp(0.15f, this.topEdgeAnim, targetTop);
        this.bottomEdgeAnim = Mth.lerp(0.15f, this.bottomEdgeAnim, targetBottom);

        HighFpsVideoPlayer.uploadFrameIfNeeded();
        if (HighFpsVideoPlayer.hasMedia()) {
            float strength = LowUIConfig.INSTANCE.parallaxStrength;
            int pad = (int) Math.ceil(strength) + 4;
            int offsetX = (int) (-smoothMouseX * strength);
            int offsetY = (int) (-smoothMouseY * strength);

            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    HighFpsVideoPlayer.BG_TEXTURE_ID,
                    -pad + offsetX, -pad + offsetY,
                    0.0f, 0.0f,
                    this.width + pad * 2, this.height + pad * 2,
                    this.width + pad * 2, this.height + pad * 2
            );
        } else {
            graphics.fill(0, 0, this.width, this.height, 0xFF09090C);
        }

        int overlayAlpha = (int) (LowUIConfig.INSTANCE.darkOverlayOpacity * 255.0f);
        graphics.fill(0, 0, this.width, this.height, (overlayAlpha << 24));

        renderEdgeAnimations(graphics);

        if (LowUIConfig.INSTANCE.showCustomLogo) {
            int logoX = 24 + (int) (smoothMouseX * 4.0f) + (int) (leftEdgeAnim * 4.0f);
            int logoY = 18 + (int) (smoothMouseY * 4.0f) + (int) (topEdgeAnim * 3.0f);
            int accent = LowUIConfig.INSTANCE.accentColor;

            graphics.renderOutline(logoX, logoY, 16, 16, accent);
            graphics.drawString(this.font, LowUIConfig.INSTANCE.customTitleText, logoX + 22, logoY + 2, 0xFFFFFFFF, true);
            graphics.drawString(this.font, LowUIConfig.INSTANCE.customSubtitleText, logoX + 22, logoY + 12, accent, false);
        }

        int bottomY = this.height - 24 - (int) (bottomEdgeAnim * 4.0f);
        graphics.drawString(this.font, "Minecraft 26.3", 24, bottomY, 0xCCFFFFFF, true);
        graphics.drawString(this.font, "LowUI Client • Drag & Drop Media Anywhere", 24, bottomY + 10, 0x88CCCCCC, false);

        if (!statusBanner.isEmpty() && System.currentTimeMillis() < statusBannerExpire) {
            int bannerW = this.font.width(statusBanner) + 16;
            int bx = (this.width - bannerW) / 2;
            graphics.fill(bx, 14, bx + bannerW, 30, 0xCC0A0A0D);
            graphics.renderOutline(bx, 14, bannerW, 16, LowUIConfig.INSTANCE.accentColor);
            graphics.drawString(this.font, statusBanner, bx + 8, 18, 0xFFFFFFFF, true);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderEdgeAnimations(GuiGraphics graphics) {
        int accentRGB = LowUIConfig.INSTANCE.accentColor & 0x00FFFFFF;

        if (topEdgeAnim > 0.02f) {
            int a = (int) (140 * topEdgeAnim);
            int barW = (int) (this.width * 0.35f * topEdgeAnim);
            int cx = this.width / 2;
            graphics.fill(cx - barW, 0, cx + barW, 2, (a << 24) | accentRGB);
        }
        if (bottomEdgeAnim > 0.02f) {
            int a = (int) (140 * bottomEdgeAnim);
            int barW = (int) (this.width * 0.35f * bottomEdgeAnim);
            int cx = this.width / 2;
            graphics.fill(cx - barW, this.height - 2, cx + barW, this.height, (a << 24) | accentRGB);
        }
        if (leftEdgeAnim > 0.02f) {
            int a = (int) (140 * leftEdgeAnim);
            int barH = (int) (this.height * 0.35f * leftEdgeAnim);
            int cy = this.height / 2;
            graphics.fill(0, cy - barH, 2, cy + barH, (a << 24) | accentRGB);
        }
        if (rightEdgeAnim > 0.02f) {
            int a = (int) (140 * rightEdgeAnim);
            int barH = (int) (this.height * 0.35f * rightEdgeAnim);
            int cy = this.height / 2;
            graphics.fill(this.width - 2, cy - barH, this.width, cy + barH, (a << 24) | accentRGB);
        }
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        if (files == null || files.isEmpty()) return;
        for (Path file : files) {
            FFmpegBridge.handleDroppedFile(file);
            this.statusBanner = "Loaded: " + file.getFileName();
            this.statusBannerExpire = System.currentTimeMillis() + 3500L;
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
