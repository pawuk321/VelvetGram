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
     * Returns {@code true} when {@code color} has very low saturation (white, pearl, silver, gray, black)
     * so gradient and glass derivations stay strictly monochrome without injecting cyan or pink tints.
     * Strictly zero-allocation for hot-path {@code onDraw}/{@code dispatchDraw} usage.
     */
    public static boolean isMonochrome(int color) {
        int r = red(color);
        int g = green(color);
        int b = blue(color);
        int max = Math.max(r, Math.max(g, b));
        if (max == 0) {
            return true;
        }
        int min = Math.min(r, Math.min(g, b));
        return (max - min) < max * 0.14f;
    }

    /**
     * Shifts hue/vibrancy slightly by mixing a subtle cool/warm tint to create smooth multi-stop gradients.
     * Preserves pure silver/graphite neutrality for monochrome/white accents.
     */
    public static int shiftGradientTone(int color, boolean warmer) {
        int base = opaque(color);
        if (isMonochrome(base)) {
            int target = warmer ? 0xFFF8FAFC : 0xFF64748B;
            return blend(base, target, 0.22f);
        }
        int target = warmer ? 0xFFF472B6 : 0xFF38BDF8;
        return blend(base, target, 0.24f);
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
     * Composites a semi-transparent ARGB {@code foreground} over an opaque {@code background}
     * using standard Porter-Duff SRC_OVER alpha blending.
     */
    public static int compositeOver(int foreground, int background) {
        float fa = alpha(foreground) / 255f;
        float inv = 1f - fa;
        int r = Math.round(red(foreground) * fa + red(background) * inv);
        int g = Math.round(green(foreground) * fa + green(background) * inv);
        int b = Math.round(blue(foreground) * fa + blue(background) * inv);
        return argb(255, r, g, b);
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
        if (contrastRatio(start, bg) >= 5.2) {
            return start;
        }
        for (int step = 1; step <= 7; step++) {
            float ratio = Math.min(1.0f, 0.35f + step * 0.10f);
            int candidate = blend(base, target, ratio);
            if (contrastRatio(candidate, bg) >= 5.2) {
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
        boolean mono = isMonochrome(accent);

        int out1;
        int out2;
        int out3;
        if (isDark) {
            if (mono) {
                // Monochrome / white accent on Dark or AMOLED: keep accent luminous white/pearl,
                // while outgoing bubbles use deep smoked-silver glass instead of blindingly bright slabs.
                out1 = amoled ? 0xFF222530 : 0xFF2B2F3D;
                out2 = amoled ? 0xFF171A23 : 0xFF1F232F;
                out3 = amoled ? 0xFF1D202B : 0xFF262A37;
            } else {
                int darkAnchor = amoled ? 0xFF0A0A12 : 0xFF151324;
                out1 = blend(accent, darkAnchor, amoled ? 0.42f : 0.30f);
                // Ensure dark-mode outgoing jewel glass always has >= 4.5:1 contrast with pure white text
                // (prevents bright accents like cyan/amber from flipping to unreadable dark text on dark glass).
                for (int step = 1; step <= 6 && contrastRatio(0xFFFFFFFF, out1) < 4.8; step++) {
                    out1 = blend(out1, darkAnchor, 0.16f);
                }
                out2 = blend(shiftGradientTone(accent, false), darkAnchor, amoled ? 0.52f : 0.42f);
                out3 = blend(shiftGradientTone(accent, true), darkAnchor, amoled ? 0.46f : 0.36f);
            }
        } else {
            if (mono) {
                out1 = 0xFFE8ECF4;
                out2 = 0xFFDCE2EE;
                out3 = 0xFFE2E8F2;
            } else {
                out1 = blend(accent, 0xFFFFFFFF, 0.78f);
                out2 = blend(shiftGradientTone(accent, true), 0xFFFFFFFF, 0.76f);
                out3 = blend(shiftGradientTone(accent, false), 0xFFFFFFFF, 0.80f);
            }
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

    /**
     * Pure-Java RGB-to-HSV conversion (zero Android dependency).
     * {@code out[0]} = hue in [0, 360), {@code out[1]} = saturation in [0, 1], {@code out[2]} = value in [0, 1].
     */
    public static void rgbToHsv(int color, float[] out) {
        float r = red(color) / 255f;
        float g = green(color) / 255f;
        float b = blue(color) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;

        float h;
        if (delta < 1e-5f) {
            h = 0f;
        } else if (max == r) {
            h = 60f * (((g - b) / delta) % 6f);
        } else if (max == g) {
            h = 60f * (((b - r) / delta) + 2f);
        } else {
            h = 60f * (((r - g) / delta) + 4f);
        }
        if (h < 0f) {
            h += 360f;
        }
        float s = max < 1e-5f ? 0f : (delta / max);
        out[0] = h;
        out[1] = s;
        out[2] = max;
    }

    /**
     * Pure-Java HSV-to-ARGB conversion.
     */
    public static int hsvToArgb(int alpha, float hue, float sat, float val) {
        float h = ((hue % 360f) + 360f) % 360f;
        float s = Math.max(0f, Math.min(1f, sat));
        float v = Math.max(0f, Math.min(1f, val));
        float c = v * s;
        float x = c * (1f - Math.abs(((h / 60f) % 2f) - 1f));
        float m = v - c;

        float rf;
        float gf;
        float bf;
        if (h < 60f) {
            rf = c; gf = x; bf = 0f;
        } else if (h < 120f) {
            rf = x; gf = c; bf = 0f;
        } else if (h < 180f) {
            rf = 0f; gf = c; bf = x;
        } else if (h < 240f) {
            rf = 0f; gf = x; bf = c;
        } else if (h < 300f) {
            rf = x; gf = 0f; bf = c;
        } else {
            rf = c; gf = 0f; bf = x;
        }
        return argb(
                alpha,
                Math.round((rf + m) * 255f),
                Math.round((gf + m) * 255f),
                Math.round((bf + m) * 255f)
        );
    }

    /**
     * Detects Telegram's signature blue/cyan-blue theme hues (both bright accents like #2481CC / #64B5EF
     * and dark-blue Night surfaces like #1D2733 / #212D3B) and smoothly shifts them to {@code targetAccent},
     * leaving reds, greens, oranges, yellows, neutrals, and exact alpha untouched.
     */
    public static int recolorBlueAccent(int baseColor, int targetAccent, boolean isDark) {
        int a = alpha(baseColor);
        if (a == 0) {
            return baseColor;
        }
        float[] baseHsv = new float[3];
        rgbToHsv(baseColor, baseHsv);
        float h = baseHsv[0];
        float s = baseHsv[1];
        float v = baseHsv[2];

        // Only shift colors inside Telegram's blue accent band (hue 185..238) with meaningful chroma
        // Also catch bright pastel sky-blue fields (e.g. #EBF3FC, #E5F4FF) where v >= 0.85 and s >= 0.06
        boolean inBlueHue = h >= 185f && h <= 238f;
        boolean hasBlueChroma = (s >= 0.13f && v >= 0.08f) || (v >= 0.85f && s >= 0.06f);
        if (!inBlueHue || !hasBlueChroma) {
            return baseColor;
        }

        float[] targetHsv = new float[3];
        rgbToHsv(opaque(targetAccent), targetHsv);
        float th = targetHsv[0];
        float ts = targetHsv[1];
        float tv = targetHsv[2];

        float nh = th;
        float ns;
        float nv = v;

        if (ts < 0.12f) {
            // Monochrome accent (e.g. Pearl): desaturate blue cleanly into neutral slate/silver
            ns = Math.min(s, ts);
        } else if (isDark && v < 0.30f) {
            // Dark-blue Night surfaces (#151E27, #1D2733, #212D3B): subtle, refined accent tint
            ns = Math.min(s * 0.65f, Math.max(0.16f, ts * 0.45f));
        } else if (s >= 0.40f && v >= 0.35f) {
            // Vibrant interactive accents (buttons, icons, links, headers, FABs)
            float satScale = Math.max(0.55f, Math.min(1.25f, ts / 0.72f));
            ns = Math.max(0.12f, Math.min(1.0f, s * satScale));
            nv = v * 0.75f + tv * 0.25f;
            if (isDark && v >= 0.55f) {
                nv = Math.max(nv, 0.52f);
            } else if (!isDark && v <= 0.85f) {
                nv = Math.min(nv, 0.84f);
            }
        } else {
            // Soft pastel/tinted backgrounds (e.g. light blue selections/badges)
            ns = Math.max(0.08f, Math.min(0.45f, s * Math.min(1.15f, ts / 0.65f)));
        }

        return hsvToArgb(a, nh, ns, nv);
    }

    /**
     * Computes Liquid Glass card fill color by subtly tinting the base surface toward obsidian glass
     * and the active accent, adjusting translucency according to {@code intensityFraction} in [0, 1].
     */
    public static int computeGlassCardFill(int baseSurface, int accent, boolean isDark, boolean amoled, float intensityFraction) {
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        int base = opaque(baseSurface);
        boolean mono = isMonochrome(accent);
        int tinted;
        if (amoled) {
            tinted = blend(0xFF12141B, opaque(accent), (mono ? 0.045f : 0.055f) * t);
        } else if (isDark) {
            int glassDark = blend(base, 0xFF161722, 0.65f);
            tinted = blend(glassDark, opaque(accent), 0.055f * t);
        } else {
            tinted = blend(base, 0xFFFFFFFF, 0.32f * t);
            tinted = blend(tinted, opaque(accent), (mono ? 0.02f : 0.04f) * t);
        }
        int alpha = amoled
                ? Math.round(218 - 34 * t)
                : (isDark ? Math.round(214 - 40 * t) : Math.round(236 - 34 * t));
        return withAlpha(tinted, alpha);
    }

    /**
     * Top specular highlight color for Liquid Glass surfaces (crisp iOS glass gloss, never muddy).
     */
    public static int computeGlassSpecularTop(boolean isDark, float intensityFraction) {
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        int alpha = isDark ? Math.round(14 + 18 * t) : Math.round(54 + 48 * t);
        return withAlpha(0xFFFFFFFF, alpha);
    }

    /**
     * Rim border color for Liquid Glass surfaces (crisp top-lit hairline matching iOS 26 glass).
     */
    public static int computeGlassRimColor(int accent, boolean isDark, float intensityFraction) {
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        if (isDark) {
            int mixed = isMonochrome(accent) ? 0xFFFFFFFF : blend(0xFFFFFFFF, opaque(accent), 0.14f);
            return withAlpha(mixed, Math.round(44 + 42 * t));
        } else {
            int mixed = isMonochrome(accent) ? 0xFFFFFFFF : blend(0xFFFFFFFF, opaque(accent), 0.22f);
            return withAlpha(mixed, Math.round(82 + 70 * t));
        }
    }

    /**
     * Frosted Liquid Glass fill for incoming chat message bubbles.
     */
    public static int computeGlassBubbleInFill(int baseBubble, int accent, boolean isDark, boolean amoled, float intensityFraction) {
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        if (isDark) {
            int glassBase = amoled ? 0xFF0D0E15 : 0xFF171925;
            int blended = amoled
                    ? blend(opaque(baseBubble), glassBase, 0.78f)
                    : blend(opaque(baseBubble), glassBase, 0.62f);
            int tinted = blend(blended, opaque(accent), (amoled ? 0.035f : 0.05f) * t);
            int alpha = Math.round((amoled ? 216 : 220) - 38 * t);
            return withAlpha(tinted, alpha);
        } else {
            int tinted = blend(opaque(baseBubble), 0xFFFFFFFF, 0.26f * t);
            int alpha = Math.round(234 - 30 * t);
            return withAlpha(tinted, alpha);
        }
    }

    /**
     * True translucent Liquid Glass gradient stops ({@code [topFill, bottomFill]}) for outgoing
     * personal chat message bubbles, tinted by {@code accent} with crystal translucency so the
     * wallpaper softly refracts through instead of looking like an opaque solid gradient block.
     */
    public static int[] computeGlassBubbleOutStops(int accent, boolean isDark, boolean amoled, float intensityFraction) {
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        int resolved = ensureReadableAccent(accent, isDark);
        boolean mono = isMonochrome(resolved);

        int topRgb;
        int botRgb;
        int topAlpha;
        int botAlpha;

        if (isDark) {
            if (mono) {
                // Smoked crystal-pearl Liquid Glass on dark / AMOLED (crisp separation from dark incoming glass)
                topRgb = amoled ? 0xFF2D3140 : 0xFF363B4D;
                botRgb = amoled ? 0xFF1A1D27 : 0xFF232736;
                topAlpha = Math.round((amoled ? 202 : 208) - 40 * t);
                botAlpha = Math.round((amoled ? 214 : 218) - 36 * t);
            } else {
                int glassAnchor = amoled ? 0xFF0B0C14 : 0xFF151726;
                int topBase = blend(resolved, glassAnchor, amoled ? 0.44f : 0.34f);
                for (int step = 1; step <= 6 && contrastRatio(0xFFFFFFFF, topBase) < 4.8; step++) {
                    topBase = blend(topBase, glassAnchor, 0.16f);
                }
                int shifted = shiftGradientTone(resolved, false);
                int botBase = blend(shifted, glassAnchor, amoled ? 0.56f : 0.46f);
                for (int step = 1; step <= 6 && contrastRatio(0xFFFFFFFF, botBase) < 5.2; step++) {
                    botBase = blend(botBase, glassAnchor, 0.16f);
                }
                topRgb = blend(topBase, 0xFFFFFFFF, 0.06f * t);
                botRgb = botBase;
                topAlpha = Math.round((amoled ? 194 : 204) - 44 * t);
                botAlpha = Math.round((amoled ? 208 : 216) - 38 * t);
            }
        } else {
            if (mono) {
                topRgb = 0xFFEDF1F8;
                botRgb = 0xFFDCE3F0;
            } else {
                topRgb = blend(resolved, 0xFFFFFFFF, 0.72f);
                botRgb = blend(shiftGradientTone(resolved, false), 0xFFFFFFFF, 0.76f);
            }
            topAlpha = Math.round(224 - 38 * t);
            botAlpha = Math.round(234 - 32 * t);
        }

        return new int[] {
                withAlpha(topRgb, clampByte(topAlpha)),
                withAlpha(botRgb, clampByte(botAlpha))
        };
    }

    /**
     * Computes translucent Liquid Glass fill for floating popup menus, dialogs, and bottom sheets.
     */
    public static int computeGlassPopupFill(int baseSurface, int accent, boolean isDark, boolean amoled, float intensityFraction) {
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        int base = opaque(baseSurface);
        boolean mono = isMonochrome(accent);
        int rgb;
        int alpha;
        if (isDark) {
            int anchor = amoled ? 0xFF0B0C12 : 0xFF161824;
            rgb = blend(base, anchor, 0.70f);
            rgb = blend(rgb, opaque(accent), (mono ? 0.04f : 0.055f) * t);
            alpha = Math.round((amoled ? 228 : 224) - 34 * t);
        } else {
            rgb = blend(base, 0xFFFFFFFF, 0.40f * t);
            rgb = blend(rgb, opaque(accent), (mono ? 0.015f : 0.03f) * t);
            alpha = Math.round(240 - 28 * t);
        }
        return withAlpha(rgb, clampByte(alpha));
    }

    /**
     * Enhances floating Telegram glass island fills (top chat header, composer pill, bottom dock, search bar)
     * with authentic iPhone Liquid Glass translucency and deep obsidian/frosted tone.
     */
    public static int computeFloatingGlassBackground(int baseBg, int accent, boolean isDark, boolean amoled, float intensityFraction) {
        int baseAlpha = alpha(baseBg);
        if (baseAlpha <= 0 || baseAlpha >= 255) {
            return baseBg;
        }
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        int rgb;
        int targetAlpha;
        if (isDark) {
            int glassAnchor = amoled ? 0xFF0E0F18 : 0xFF171824;
            rgb = blend(opaque(baseBg), glassAnchor, 0.45f * t);
            rgb = blend(rgb, opaque(accent), 0.05f * t);
            // AMOLED stays within 0.58-0.68 opacity; faint overlays are never lifted to the floor
            float scale = (amoled ? 1.00f : 1.06f) - 0.30f * t;
            targetAlpha = clampByte(Math.round(baseAlpha * scale));
            targetAlpha = Math.max(Math.min(baseAlpha, amoled ? 148 : 128), Math.min(amoled ? 173 : 220, targetAlpha));
        } else {
            // dark surfaces in light themes carry white text, so they are not whitened
            int brightness = (299 * ((baseBg >> 16) & 0xFF) + 587 * ((baseBg >> 8) & 0xFF) + 114 * (baseBg & 0xFF)) / 1000;
            rgb = brightness < 128 ? opaque(baseBg) : blend(opaque(baseBg), 0xFFFFFFFF, 0.18f * t);
            float scale = 1.08f - 0.22f * t;
            targetAlpha = clampByte(Math.round(baseAlpha * scale));
            targetAlpha = Math.max(Math.min(baseAlpha, 152), Math.min(236, targetAlpha));
        }
        return withAlpha(rgb, targetAlpha);
    }

    /**
     * Luminous top-lit specular border color for floating iPhone Liquid Glass islands.
     */
    public static int computeFloatingGlassStrokeTop(int baseStrokeTop, int accent, boolean isDark, float intensityFraction) {
        if (baseStrokeTop == 0) {
            return 0;
        }
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        if (isDark) {
            int mixed = blend(0xFFFFFFFF, opaque(accent), 0.12f);
            int boostedAlpha = Math.max(alpha(baseStrokeTop), Math.round(48 + 44 * t));
            return withAlpha(mixed, boostedAlpha);
        } else {
            int boostedAlpha = Math.max(alpha(baseStrokeTop), Math.round(180 + 75 * t));
            return withAlpha(0xFFFFFFFF, boostedAlpha);
        }
    }

    /**
     * Subtle bottom reflection border color for floating iPhone Liquid Glass islands.
     */
    public static int computeFloatingGlassStrokeBottom(int baseStrokeBottom, boolean isDark, float intensityFraction) {
        if (baseStrokeBottom == 0) {
            return 0;
        }
        float t = Math.max(0f, Math.min(1f, intensityFraction));
        if (isDark) {
            int boostedAlpha = Math.max(alpha(baseStrokeBottom), Math.round(16 + 22 * t));
            return withAlpha(0xFFFFFFFF, boostedAlpha);
        } else {
            int boostedAlpha = Math.max(alpha(baseStrokeBottom), Math.round(110 + 70 * t));
            return withAlpha(0xFFFFFFFF, boostedAlpha);
        }
    }
}
