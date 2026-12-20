package org.telegram.messenger.velvet;

/**
 * Pure-Java color mathematics for VelvetGram's theme engine.
 * Designed with zero Android framework dependencies so every color derivation,
 * luminance calculation, and WCAG contrast check can be deterministically unit-tested.
 */
public final class VelvetColorMath {

    public static final int COLOR_AMOLED_BG = 0xFF000000;
    public static final int COLOR_AMOLED_SURFACE = 0xFF0C0C12;
    public static final int COLOR_AMOLED_PANEL = 0xFF050508;
    public static final int COLOR_AMOLED_IN_BUBBLE = 0xFF121218;
    public static final int COLOR_AMOLED_IN_BUBBLE_SELECTED = 0xFF1E1E28;
    public static final int COLOR_AMOLED_DIVIDER = 0xFF171720;
    public static final int COLOR_AMOLED_SECTION = 0xFF0B0B11;

    private VelvetColorMath() {
    }

    public static final class VelvetPalette {
        public final int accent;
        public final int accentPressed;
        public final int accentSoft;
        public final int outBubble1;
        public final int outBubble2;
        public final int outBubble3;
        public final int outBubbleSelected;
        public final int textOnAccent;
        public final int outTextColor;
        public final int outLinkColor;
        public final boolean isDark;
        public final boolean isAmoled;

        public VelvetPalette(
                int accent,
                int accentPressed,
                int accentSoft,
                int outBubble1,
                int outBubble2,
                int outBubble3,
                int outBubbleSelected,
                int textOnAccent,
                int outTextColor,
                int outLinkColor,
                boolean isDark,
                boolean isAmoled) {
            this.accent = accent;
            this.accentPressed = accentPressed;
            this.accentSoft = accentSoft;
            this.outBubble1 = outBubble1;
            this.outBubble2 = outBubble2;
            this.outBubble3 = outBubble3;
            this.outBubbleSelected = outBubbleSelected;
            this.textOnAccent = textOnAccent;
            this.outTextColor = outTextColor;
            this.outLinkColor = outLinkColor;
            this.isDark = isDark;
            this.isAmoled = isAmoled;
        }
    }

    public static int red(int color) {
        return (color >> 16) & 0xFF;
    }

    public static int green(int color) {
        return (color >> 8) & 0xFF;
    }

    public static int blue(int color) {
        return color & 0xFF;
    }

    public static int alpha(int color) {
        return (color >>> 24) & 0xFF;
    }

    public static int argb(int a, int r, int g, int b) {
        return (clampByte(a) << 24)
                | (clampByte(r) << 16)
                | (clampByte(g) << 8)
                | clampByte(b);
    }

    public static int withAlpha(int color, int alpha) {
        return (clampByte(alpha) << 24) | (color & 0x00FFFFFF);
    }

    public static int opaque(int color) {
        return 0xFF000000 | (color & 0x00FFFFFF);
    }

    public static int clampByte(int value) {
        if (value < 0) {
            return 0;
        }
        return Math.min(value, 255);
    }

    /**
     * Linearly blends {@code colorA} toward {@code colorB} by {@code ratio} in [0, 1].
     */
    public static int blend(int colorA, int colorB, float ratio) {
        float t = Math.max(0f, Math.min(1f, ratio));
        float inv = 1f - t;
        int a = Math.round(alpha(colorA) * inv + alpha(colorB) * t);
        int r = Math.round(red(colorA) * inv + red(colorB) * t);
        int g = Math.round(green(colorA) * inv + green(colorB) * t);
        int b = Math.round(blue(colorA) * inv + blue(colorB) * t);
        return argb(a, r, g, b);
    }

    /**
     * Scales RGB channels by {@code factor} (>1 brightens, <1 darkens), preserving alpha.
     */
    public static int adjustBrightness(int color, float factor) {
        float safeFactor = Math.max(0f, factor);
        int a = alpha(color);
        int r = Math.round(red(color) * safeFactor);
        int g = Math.round(green(color) * safeFactor);
        int b = Math.round(blue(color) * safeFactor);
        return argb(a, r, g, b);
    }

    /**
     * Shifts hue/vibrancy slightly by mixing a subtle cool/warm tint to create smooth multi-stop gradients.
     */
    public static int shiftGradientTone(int color, boolean warmer) {
        int target = warmer ? 0xFFF472B6 : 0xFF38BDF8;
        return blend(opaque(color), target, 0.24f);
    }

    /**
     * Computes WCAG 2.1 relative luminance in [0.0, 1.0].
     */
    public static double relativeLuminance(int color) {
        double r = linearizeChannel(red(color) / 255.0);
        double g = linearizeChannel(green(color) / 255.0);
        double b = linearizeChannel(blue(color) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    /**
     * Computes WCAG 2.1 contrast ratio in [1.0, 21.0].
     */
    public static double contrastRatio(int foreground, int background) {
        double l1 = relativeLuminance(foreground);
        double l2 = relativeLuminance(background);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    /**
     * Returns high-contrast text color (white or deep charcoal) for any accent color.
     */
    public static int deriveTextOnAccent(int accent) {
        int white = 0xFFFFFFFF;
        int dark = 0xFF111116;
        return contrastRatio(white, accent) >= contrastRatio(dark, accent) ? white : dark;
    }

    /**
     * Ensures accent has reasonable legibility against dark or light surfaces.
     */
    public static int ensureReadableAccent(int accent, boolean isDark) {
        int base = opaque(accent);
        int bg = isDark ? 0xFF0E0E14 : 0xFFFFFFFF;
        if (contrastRatio(base, bg) >= 3.0) {
            return base;
        }
        int target = isDark ? 0xFFFFFFFF : 0xFF14141C;
        int adjusted = base;
        for (int step = 1; step <= 6; step++) {
            adjusted = blend(base, target, step * 0.12f);
            if (contrastRatio(adjusted, bg) >= 3.0) {
                return adjusted;
            }
        }
        return adjusted;
    }

    /**
     * Derives a tinted link color from {@code accent} that maintains WCAG AA text contrast
     * against {@code surface} (whether the bubble surface is dark or light).
     */
    public static int deriveLinkColorOnSurface(int accent, int surface) {
        int base = opaque(accent);
        int bg = opaque(surface);
        int target = deriveTextOnAccent(bg);
        int start = blend(base, target, 0.35f);
        if (contrastRatio(start, bg) >= 4.5) {
            return start;
        }
        for (int step = 1; step <= 6; step++) {
            float ratio = Math.min(1.0f, 0.35f + step * 0.11f);
            int candidate = blend(base, target, ratio);
            if (contrastRatio(candidate, bg) >= 4.5) {
                return candidate;
            }
        }
        return target;
    }

    public static int derivePressedColor(int accent, boolean isDark) {
        return isDark ? blend(opaque(accent), 0xFFFFFFFF, 0.16f)
                : blend(opaque(accent), 0xFF000000, 0.16f);
    }

    public static VelvetPalette computePalette(int rawAccent, boolean isDark, boolean amoled) {
        int accent = ensureReadableAccent(rawAccent, isDark);
        int pressed = derivePressedColor(accent, isDark);
        int soft = withAlpha(accent, isDark ? 0x30 : 0x22);

        int out1;
        int out2;
        int out3;
        if (isDark) {
            int darkAnchor = amoled ? 0xFF12101A : 0xFF1A1826;
            out1 = blend(accent, darkAnchor, amoled ? 0.34f : 0.28f);
            out2 = blend(shiftGradientTone(accent, true), darkAnchor, amoled ? 0.30f : 0.24f);
            out3 = blend(shiftGradientTone(accent, false), darkAnchor, amoled ? 0.36f : 0.30f);
        } else {
            out1 = blend(accent, 0xFFFFFFFF, 0.78f);
            out2 = blend(shiftGradientTone(accent, true), 0xFFFFFFFF, 0.76f);
            out3 = blend(shiftGradientTone(accent, false), 0xFFFFFFFF, 0.80f);
        }
        int outSelected = isDark ? blend(out1, 0xFFFFFFFF, 0.14f) : blend(out1, 0xFF000000, 0.08f);
        int textOnAccent = deriveTextOnAccent(accent);
        int outTextColor = deriveTextOnAccent(out1);
        int outLinkColor = deriveLinkColorOnSurface(accent, out1);

        return new VelvetPalette(
                accent,
                pressed,
                soft,
                out1,
                out2,
                out3,
                outSelected,
                textOnAccent,
                outTextColor,
                outLinkColor,
                isDark,
                amoled
        );
    }

    /**
     * Parses a hex color string like "#8B5CF6", "8B5CF6", or "#FF8B5CF6".
     * Returns {@code null} on invalid input (safe for pure white {@code #FFFFFF == -1}).
     */
    public static Integer parseHexColorOrNull(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.startsWith("#")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.length() != 6 && trimmed.length() != 8) {
            return null;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            boolean hex = (c >= '0' && c <= '9')
                    || (c >= 'a' && c <= 'f')
                    || (c >= 'A' && c <= 'F');
            if (!hex) {
                return null;
            }
        }
        try {
            long parsed = Long.parseLong(trimmed, 16);
            if (trimmed.length() == 6) {
                return (int) (0xFF000000L | parsed);
            }
            return (int) parsed;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Parses a hex color string like "#8B5CF6", "8B5CF6", or "#FF8B5CF6".
     * Returns {@code fallback} on invalid input.
     */
    public static int parseHexColor(String input, int fallback) {
        Integer parsed = parseHexColorOrNull(input);
        return parsed != null ? parsed : fallback;
    }

    public static String toHexString(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }
}
