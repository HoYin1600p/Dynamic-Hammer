package dev.hoyin1600p.dynamichammer.client.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.FormattedCharSequence;

/**
 * Vault Hunters-aligned visual theme and drawing helpers with reflective Vault 3.22+ support.
 *
 * <p>Live palette lookup and {@code GuiStyleColours.drawWithOwnColours(Runnable)} bridging are
 * delegated to {@link VaultStyleBridge}.</p>
 */
public final class VaultUiTheme {
    private static final int TOOLTIP_PAD_X = 7;
    private static final int TOOLTIP_PAD_Y = 6;
    private static final int TOOLTIP_LINE_HEIGHT = 10;
    private static final int MIN_SCROLLBAR_THUMB_HEIGHT = 20;

    /** Vanilla light palette used when Vault's {@code GuiStyle.NORMAL} is active ({@code palette == null}). */
    public static final Palette VANILLA_LIGHT = new Palette(
            0xC6C6C6, 0x8B8B8B, 0xFFFFFF, 0x555555, 0x373737, 0x000000,
            0x3F3F3F, 0x555555, true
    );

    /** Fallback Vault Dark/Slate palette used when {@code the_vault} is absent or older than 3.22. */
    public static final Palette FALLBACK_DARK = new Palette(
            0x3C3C3C, 0x262626, 0x5A5A5A, 0x1C1C1C, 0x141414, 0x000000,
            0xE0E0E0, 0xA8A8A8, false
    );

    private VaultUiTheme() {
    }

    public record Palette(
            int panel, int slot, int lightEdge, int shadow, int slotShadow,
            int outline, int titleText, int mutedText, boolean light
    ) {
        public int backdropArgb() { return light ? 0xFF28282C : 0xFF101014; }
        public int panelArgb() { return opaque(panel); }
        public int slotArgb() { return opaque(slot); }
        public int lightEdgeArgb() { return opaque(lightEdge); }
        public int shadowArgb() { return opaque(shadow); }
        public int slotShadowArgb() { return opaque(slotShadow); }
        public int outlineArgb() { return opaque(outline); }
        public int titleTextRgb() { return titleText & 0xFFFFFF; }
        public int labelRgb() { return light ? 0x1F1F1F : 0xFFFFFF; }
        public int summaryRgb() { return light ? 0x4A4A4A : (mutedText & 0xFFFFFF); }
        public int sectionAccentRgb() { return light ? 0x8C5300 : 0xFFAA00; }
        public int versionAccentRgb() { return light ? 0x3A5A8C : 0x7FB3FF; }
        public int linkHintRgb() { return light ? 0x1A6B8A : 0x55FFFF; }
        public int rowHoverArgb() { return light ? 0x1F000000 : 0x22FFFFFF; }
        public int ruleArgb() { return light ? 0x55555555 : 0x55AAAAAA; }

        public int buttonFillArgb(boolean hovered, boolean disabled) {
            if (disabled) {
                return blend(shadow, slot, 0.5f);
            }
            return hovered ? blend(panel, lightEdge, 0.32f) : blend(panel, slot, 0.22f);
        }

        public int toggleTrackArgb(boolean on, boolean hovered) {
            if (on) {
                return hovered ? 0xFF4FB858 : 0xFF3DA346;
            }
            return hovered ? blend(slot, lightEdge, 0.25f) : opaque(slotShadow);
        }
    }

    private record TooltipBounds(int x, int y, int width, int height) {
    }

    /** Resolves the live Vault Hunters palette if available, otherwise falls back cleanly. */
    public static Palette currentPalette() {
        return VaultStyleBridge.currentPalette();
    }

    /**
     * Runs {@code drawAction} inside Vault's {@code GuiStyleColours.drawWithOwnColours(Runnable)}
     * when present so Vault's global screen hooks never double-recolour text or fills.
     */
    public static void drawWithOwnColours(Runnable drawAction) {
        VaultStyleBridge.drawWithOwnColours(drawAction);
    }

    public static void drawText(PoseStack pose, Font font, String text, int x, int y, int rgb, Palette p) {
        if (p.light()) {
            font.draw(pose, text, x, y, rgb);
        } else {
            font.drawShadow(pose, text, x, y, rgb);
        }
    }

    public static void drawSeq(PoseStack pose, Font font, FormattedCharSequence seq, int x, int y, int rgb, Palette p) {
        if (p.light()) {
            font.draw(pose, seq, x, y, rgb);
        } else {
            font.drawShadow(pose, seq, x, y, rgb);
        }
    }

    public static void drawBeveledPanel(PoseStack pose, int x, int y, int w, int h, Palette p) {
        GuiComponent.fill(pose, x, y, x + w, y + h, p.outlineArgb());
        GuiComponent.fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, p.panelArgb());
        GuiComponent.fill(pose, x + 1, y + 1, x + w - 2, y + 2, p.lightEdgeArgb());
        GuiComponent.fill(pose, x + 1, y + 1, x + 2, y + h - 2, p.lightEdgeArgb());
        GuiComponent.fill(pose, x + 2, y + h - 2, x + w - 1, y + h - 1, p.shadowArgb());
        GuiComponent.fill(pose, x + w - 2, y + 2, x + w - 1, y + h - 1, p.shadowArgb());
    }

    public static void drawInsetPanel(PoseStack pose, int x, int y, int w, int h, Palette p) {
        GuiComponent.fill(pose, x, y, x + w, y + h, p.slotShadowArgb());
        GuiComponent.fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, p.slotArgb());
        GuiComponent.fill(pose, x + 1, y + h - 1, x + w, y + h, p.lightEdgeArgb());
        GuiComponent.fill(pose, x + w - 1, y + 1, x + w, y + h, p.lightEdgeArgb());
    }

    public static void drawCardFrame(PoseStack pose, int x, int y, int w, int h, boolean hovered, Palette p) {
        GuiComponent.fill(pose, x, y, x + w, y + h, p.outlineArgb());
        GuiComponent.fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, p.panelArgb());
        GuiComponent.fill(pose, x + 1, y + 1, x + w - 2, y + 2, p.lightEdgeArgb());
        GuiComponent.fill(pose, x + 2, y + h - 2, x + w - 1, y + h - 1, p.shadowArgb());
        if (hovered) {
            GuiComponent.fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, p.rowHoverArgb());
        }
    }

    public static void drawVaultButton(
            PoseStack pose, Font font, int x, int y, int w, int h,
            String text, boolean hovered, boolean disabled, Palette p
    ) {
        GuiComponent.fill(pose, x, y, x + w, y + h, p.outlineArgb());
        GuiComponent.fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, p.buttonFillArgb(hovered, disabled));
        if (!disabled) {
            GuiComponent.fill(pose, x + 1, y + 1, x + w - 2, y + 2, hovered ? 0x55FFFFFF : p.lightEdgeArgb());
            GuiComponent.fill(pose, x + 1, y + 1, x + 2, y + h - 2, hovered ? 0x44FFFFFF : p.lightEdgeArgb());
            GuiComponent.fill(pose, x + 2, y + h - 2, x + w - 1, y + h - 1, p.shadowArgb());
            GuiComponent.fill(pose, x + w - 2, y + 2, x + w - 1, y + h - 1, p.shadowArgb());
        }
        String trimmed = font.plainSubstrByWidth(text, Math.max(8, w - 8));
        int tx = x + (w - font.width(trimmed)) / 2;
        int ty = y + (h - 8) / 2;
        int color = disabled ? p.summaryRgb() : (hovered && !p.light() ? 0xFFFFA0 : p.labelRgb());
        drawText(pose, font, trimmed, tx, ty, color, p);
    }

    public static void drawPillToggle(
            PoseStack pose, Font font, int x, int y, int w, int h,
            boolean value, boolean hovered, Palette p
    ) {
        int trackW = 24;
        int trackH = 11;
        int tx = x + 4;
        int ty = y + (h - trackH) / 2;
        GuiComponent.fill(pose, tx, ty, tx + trackW, ty + trackH, p.outlineArgb());
        GuiComponent.fill(pose, tx + 1, ty + 1, tx + trackW - 1, ty + trackH - 1, p.toggleTrackArgb(value, hovered));
        int knobW = 9;
        int knobX = value ? tx + trackW - knobW - 1 : tx + 1;
        GuiComponent.fill(pose, knobX, ty + 1, knobX + knobW, ty + trackH - 1, 0xFFF2F2F2);
        GuiComponent.fill(pose, knobX, ty + trackH - 2, knobX + knobW, ty + trackH - 1, 0xFFA0A0A0);

        String stateText = I18n.get(value ? "options.on" : "options.off");
        int stateColor = value ? (p.light() ? 0x1E7826 : 0x55FF55) : p.summaryRgb();
        drawText(pose, font, stateText, tx + trackW + 6, y + (h - 8) / 2, stateColor, p);
    }

    public static int scrollbarThumbHeight(int trackH, int viewportH, int contentH) {
        if (trackH <= 0) {
            return 0;
        }
        int safeContent = Math.max(1, contentH);
        int scaled = (int) Math.round(trackH * (Math.max(0, viewportH) / (double) safeContent));
        return Math.min(trackH, Math.max(MIN_SCROLLBAR_THUMB_HEIGHT, scaled));
    }

    public static void drawSlimScrollbar(
            PoseStack pose, int x, int y, int h, double scrollOffset, double maxScroll,
            int viewportHeight, int contentHeight, boolean hovered, Palette p
    ) {
        int barW = 7;
        GuiComponent.fill(pose, x, y, x + barW, y + h, p.slotShadowArgb());
        if (maxScroll <= 0 || contentHeight <= viewportHeight) {
            return;
        }
        int thumbH = scrollbarThumbHeight(h, viewportHeight, contentHeight);
        int travel = Math.max(1, h - thumbH);
        int thumbY = y + (int) Math.round(travel * (scrollOffset / maxScroll));
        int thumbColor = hovered ? p.lightEdgeArgb() : blend(p.panel(), p.lightEdge(), 0.45f);
        GuiComponent.fill(pose, x + 1, thumbY, x + barW - 1, thumbY + thumbH, thumbColor);
    }

    public static void drawSectionHeader(PoseStack pose, Font font, int x, int y, int w, String title, Palette p) {
        drawText(pose, font, title, x, y, p.sectionAccentRgb(), p);
        int lineX = x + font.width(title) + 6;
        if (lineX < x + w) {
            GuiComponent.fill(pose, lineX, y + 4, x + w, y + 5, p.ruleArgb());
        }
    }

    public static int drawPillBadge(PoseStack pose, Font font, int x, int y, String text, int accentRgb, Palette p) {
        return drawInteractivePillBadge(pose, font, x, y, text, accentRgb, false, p);
    }

    public static int drawInteractivePillBadge(
            PoseStack pose, Font font, int x, int y, String text, int accentRgb, boolean hovered, Palette p
    ) {
        int w = font.width(text) + 8;
        int h = 11;
        int border = hovered
                ? (p.light() ? opaque(accentRgb) : blend(accentRgb, 0xFFFFFF, 0.35f))
                : opaque(accentRgb);
        int bg = p.light()
                ? blend(p.panel(), accentRgb, hovered ? 0.28f : 0.16f)
                : blend(p.slotShadow(), accentRgb, hovered ? 0.38f : 0.24f);
        GuiComponent.fill(pose, x, y, x + w, y + h, border);
        GuiComponent.fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, bg);
        int textRgb = hovered && !p.light()
                ? (blend(accentRgb, 0xFFFFFF, 0.20f) & 0xFFFFFF)
                : (accentRgb & 0xFFFFFF);
        drawText(pose, font, text, x + 4, y + 2, textRgb, p);
        return w;
    }

    public static int updateAccentRgb(boolean critical, Palette p) {
        if (critical) {
            return p.light() ? 0xB82424 : 0xFF5555;
        }
        return p.light() ? 0x9E5800 : 0xFFAA00;
    }

    public static void drawTooltipBox(
            PoseStack pose, Font font, int mouseX, int mouseY,
            int boundsX, int boundsY, int boundsW, int boundsH,
            String header, int headerRgb, List<FormattedCharSequence> bodyLines,
            String hint, int hintRgb, Palette p
    ) {
        TooltipBounds box = computeTooltipBounds(
                font, mouseX, mouseY, boundsX, boundsY, boundsW, boundsH, header, bodyLines, hint
        );
        int bg = p.light() ? 0xF5EFECE4 : 0xF514141A;
        GuiComponent.fill(pose, box.x - 1, box.y - 1, box.x + box.width + 1, box.y + box.height + 1, p.outlineArgb());
        GuiComponent.fill(pose, box.x, box.y, box.x + box.width, box.y + box.height, opaque(headerRgb));
        GuiComponent.fill(pose, box.x + 1, box.y + 1, box.x + box.width - 1, box.y + box.height - 1, bg);
        drawTooltipContent(pose, font, box, header, headerRgb, bodyLines, hint, hintRgb, p);
    }

    private static TooltipBounds computeTooltipBounds(
            Font font, int mouseX, int mouseY, int boundsX, int boundsY, int boundsW, int boundsH,
            String header, List<FormattedCharSequence> bodyLines, String hint
    ) {
        boolean hasHint = hint != null && !hint.isEmpty();
        int maxW = font.width(header);
        for (FormattedCharSequence line : bodyLines) {
            maxW = Math.max(maxW, font.width(line));
        }
        if (hasHint) {
            maxW = Math.max(maxW, font.width(hint));
        }
        int boxW = maxW + TOOLTIP_PAD_X * 2;
        int lineCount = 1 + bodyLines.size() + (hasHint ? 1 : 0);
        int gapExtras = (!bodyLines.isEmpty() ? 3 : 0) + (hasHint ? 3 : 0);
        int boxH = TOOLTIP_PAD_Y * 2 + lineCount * TOOLTIP_LINE_HEIGHT + gapExtras - 2;

        int bx = Math.max(boundsX + 4, Math.min(mouseX + 8, boundsX + boundsW - 4 - boxW));
        int by = mouseY + 12;
        if (by + boxH > boundsY + boundsH - 4) {
            by = mouseY - boxH - 8;
        }
        by = Math.max(boundsY + 4, by);
        return new TooltipBounds(bx, by, boxW, boxH);
    }

    private static void drawTooltipContent(
            PoseStack pose, Font font, TooltipBounds box, String header, int headerRgb,
            List<FormattedCharSequence> bodyLines, String hint, int hintRgb, Palette p
    ) {
        int textX = box.x + TOOLTIP_PAD_X;
        int y = box.y + TOOLTIP_PAD_Y;
        drawText(pose, font, header, textX, y, headerRgb & 0xFFFFFF, p);
        y += TOOLTIP_LINE_HEIGHT;
        if (!bodyLines.isEmpty()) {
            y += 3;
            for (FormattedCharSequence line : bodyLines) {
                drawSeq(pose, font, line, textX, y, p.labelRgb(), p);
                y += TOOLTIP_LINE_HEIGHT;
            }
        }
        if (hint != null && !hint.isEmpty()) {
            y += 3;
            drawText(pose, font, hint, textX, y, hintRgb & 0xFFFFFF, p);
        }
    }

    static int opaque(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    static int blend(int rgbA, int rgbB, float t) {
        int ra = (rgbA >> 16) & 0xFF;
        int ga = (rgbA >> 8) & 0xFF;
        int ba = rgbA & 0xFF;
        int rb = (rgbB >> 16) & 0xFF;
        int gb = (rgbB >> 8) & 0xFF;
        int bb = rgbB & 0xFF;
        int r = Math.round(ra + (rb - ra) * t);
        int g = Math.round(ga + (gb - ga) * t);
        int b = Math.round(ba + (bb - ba) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
