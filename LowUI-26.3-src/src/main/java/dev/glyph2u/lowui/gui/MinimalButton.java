package dev.glyph2u.lowui.gui;

import dev.glyph2u.lowui.config.LowUIConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class MinimalButton extends Button {
    private float hoverProgress = 0.0f;
    private float pressScale = 0.0f;
    private final String glyphIcon;
    private final boolean alignRight;

    public MinimalButton(int x, int y, int width, int height, String glyphIcon, Component message, boolean alignRight, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.glyphIcon = glyphIcon;
        this.alignRight = alignRight;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float targetHover = this.isHovered() ? 1.0f : 0.0f;
        this.hoverProgress = Mth.lerp(0.22f, this.hoverProgress, targetHover);
        this.pressScale = Mth.lerp(0.25f, this.pressScale, 0.0f);

        int accent = LowUIConfig.INSTANCE.accentColor;
        int slideOffset = LowUIConfig.INSTANCE.buttonSlideAnimations
                ? (int) ((alignRight ? -8 : 8) * easeOutCubic(hoverProgress))
                : 0;

        int drawX = this.getX() + slideOffset;
        int drawY = this.getY();

        int bgAlpha = (int) (110 + (75 * hoverProgress));
        int bgColor = (bgAlpha << 24) | 0x0A0A0D;
        graphics.fill(drawX, drawY, drawX + this.width, drawY + this.height, bgColor);

        if (hoverProgress > 0.02f) {
            int barWidth = Math.max(1, (int) (2 * hoverProgress));
            int barX = alignRight ? (drawX + this.width - barWidth) : drawX;
            graphics.fill(barX, drawY, barX + barWidth, drawY + this.height, accent);
        }

        int borderColor = this.isHovered() ? ((0xAA << 24) | (accent & 0x00FFFFFF)) : 0x33FFFFFF;
        graphics.renderOutline(drawX, drawY, this.width, this.height, borderColor);

        var font = Minecraft.getInstance().font;
        String label = (glyphIcon != null && !glyphIcon.isEmpty() ? glyphIcon + "  " : "") + this.getMessage().getString();
        int textColor = this.isHovered() ? 0xFFFFFFFF : 0xFFCCCCCC;
        int textY = drawY + (this.height - 8) / 2;
        int textX = alignRight
                ? (drawX + this.width - font.width(label) - 8)
                : (drawX + 8);

        graphics.drawString(font, label, textX, textY, textColor, true);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        this.pressScale = 1.0f;
        super.onClick(mouseX, mouseY);
    }

    private static float easeOutCubic(float x) {
        return 1.0f - (float) Math.pow(1.0f - x, 3);
    }
}
