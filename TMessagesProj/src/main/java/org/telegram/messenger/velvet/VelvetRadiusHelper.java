package org.telegram.messenger.velvet;

import org.telegram.messenger.AndroidUtilities;

/**
 * Computes consistent corner radii across VelvetGram surfaces:
 * avatars, message bubbles, cards, input islands, and floating action buttons.
 */
public final class VelvetRadiusHelper {

    private VelvetRadiusHelper() {
    }

    /**
     * Pure proportional avatar radius calculation (unit-testable without Android density).
     * When {@code avatarRadiusDp >= VelvetConfig.MAX_AVATAR_RADIUS_DP}, returns {@code defaultRadiusPx}
     * (stock circle). Otherwise scales proportionally so small and large avatars share the exact same
     * squircle/rounded silhouette.
     */
    public static int computeProportionalAvatarRadius(int avatarRadiusDp, int defaultRadiusPx) {
        if (defaultRadiusPx <= 0) {
            return 0;
        }
        int clamped = VelvetConfig.clamp(
                avatarRadiusDp,
                VelvetConfig.MIN_AVATAR_RADIUS_DP,
                VelvetConfig.MAX_AVATAR_RADIUS_DP
        );
        if (clamped >= VelvetConfig.MAX_AVATAR_RADIUS_DP) {
            return defaultRadiusPx;
        }
        if (clamped == 0) {
            return 0;
        }
        float ratio = clamped / (float) VelvetConfig.MAX_AVATAR_RADIUS_DP;
        return Math.max(1, Math.round(defaultRadiusPx * ratio));
    }

    /**
     * Returns avatar corner radius in pixels scaled to the caller's stock circular radius.
     */
    public static int getAvatarRadiusPx(int defaultRadiusPx) {
        return computeProportionalAvatarRadius(VelvetConfig.avatarRadiusDp, defaultRadiusPx);
    }

    /**
     * Returns avatar corner radius in pixels for an {@link org.telegram.ui.Components.AvatarDrawable}
     * of the given {@code sizePx}. Returns {@code -1} when stock circle drawing should be used.
     */
    public static int getAvatarDrawableRadiusPx(int sizePx) {
        if (!VelvetConfig.isCustomAvatarRadiusActive() || sizePx <= 0) {
            return -1;
        }
        return computeProportionalAvatarRadius(VelvetConfig.avatarRadiusDp, Math.round(sizePx / 2.0f));
    }

    public static int getBubbleRadiusDp() {
        return VelvetConfig.bubbleRadiusDp;
    }

    public static int getInputIslandRadiusPx() {
        return AndroidUtilities.dp(VelvetConfig.inputBarRadiusDp);
    }

    public static int getCardRadiusPx() {
        return AndroidUtilities.dp(VelvetConfig.cardRadiusDp);
    }

    public static int getFabRadiusPx() {
        return AndroidUtilities.dp(VelvetConfig.fabRadiusDp);
    }

    public static boolean isFabCircular() {
        return VelvetConfig.fabRadiusDp >= VelvetConfig.MAX_FAB_RADIUS_DP;
    }

    /**
     * Returns normalized frosted blur intensity in [0.15f, 1.0f] for glass surfaces.
     */
    public static float getBlurIntensityFraction() {
        if (!VelvetConfig.frostedBlurEnabled) {
            return 0f;
        }
        int clamped = VelvetConfig.clamp(
                VelvetConfig.blurIntensity,
                VelvetConfig.MIN_BLUR_INTENSITY,
                VelvetConfig.MAX_BLUR_INTENSITY
        );
        return 0.15f + (clamped / 100.0f) * 0.85f;
    }

    /**
     * Scales RenderEffect Gaussian blur radius smoothly based on {@link VelvetConfig#blurIntensity}.
     * Range is [0.55f, 1.25f] when frosted blur is enabled (~1.14f at default 84%), 1.0f when disabled.
     */
    public static float getBlurRadiusMultiplier() {
        if (!VelvetConfig.frostedBlurEnabled) {
            return 1.0f;
        }
        int clamped = VelvetConfig.clamp(
                VelvetConfig.blurIntensity,
                VelvetConfig.MIN_BLUR_INTENSITY,
                VelvetConfig.MAX_BLUR_INTENSITY
        );
        return 0.55f + (clamped / 100.0f) * 0.70f;
    }

    /**
     * Scales Telegram's Liquid Glass refraction intensity smoothly based on {@link VelvetConfig#blurIntensity}.
     * At default 75%, returns ~1.0f; range is [0.20f, 1.35f] when enabled, 0f when blur is disabled.
     */
    public static float getLiquidGlassIntensityMultiplier() {
        if (!VelvetConfig.isLiquidGlassActive()) {
            return 0f;
        }
        int clamped = VelvetConfig.clamp(
                VelvetConfig.blurIntensity,
                VelvetConfig.MIN_BLUR_INTENSITY,
                VelvetConfig.MAX_BLUR_INTENSITY
        );
        return 0.25f + (clamped / 100.0f) * 1.15f;
    }

    /**
     * Modulates translucent glass background alpha according to {@link VelvetConfig#blurIntensity}.
     * Higher blur intensity makes the glass tint cleaner/clearer so more frosted backdrop shows through;
     * lower intensity makes the tint denser/more opaque. Fully opaque (255) and fully transparent (0)
     * colors are preserved unchanged.
     */
    public static int adjustGlassBackgroundAlpha(int baseColor) {
        if (!VelvetConfig.frostedBlurEnabled) {
            return baseColor;
        }
        int baseAlpha = VelvetColorMath.alpha(baseColor);
        if (baseAlpha <= 0 || baseAlpha >= 255) {
            return baseColor;
        }
        int clamped = VelvetConfig.clamp(
                VelvetConfig.blurIntensity,
                VelvetConfig.MIN_BLUR_INTENSITY,
                VelvetConfig.MAX_BLUR_INTENSITY
        );
        // At 75% (default), scale is ~1.0; at 0% -> 1.24x denser tint; at 100% -> 0.88x clearer glass.
        float scale = 1.24f - (clamped / 100.0f) * 0.36f;
        int adjustedAlpha = VelvetConfig.clamp(Math.round(baseAlpha * scale), 32, 248);
        return VelvetColorMath.withAlpha(baseColor, adjustedAlpha);
    }

    /**
     * Pure-Java width calculation for preview chat bubbles so measured text fits with symmetric
     * horizontal padding while never overflowing {@code maxWidthPx} on narrow screens or long locales.
     */
    public static float computeClampedBubbleWidth(
            float measuredTextPx,
            float horizontalPaddingPx,
            float minWidthPx,
            float maxWidthPx) {
        if (!Float.isFinite(maxWidthPx) || maxWidthPx <= 0f) {
            return 0f;
        }
        float safeText = (!Float.isFinite(measuredTextPx) || measuredTextPx < 0f) ? 0f : measuredTextPx;
        float safePadding = (!Float.isFinite(horizontalPaddingPx) || horizontalPaddingPx < 0f) ? 0f : horizontalPaddingPx;
        float safeMin = (!Float.isFinite(minWidthPx) || minWidthPx < 0f) ? 0f : minWidthPx;
        float clampedMin = Math.min(safeMin, maxWidthPx);
        float desired = (float) Math.ceil(safeText) + safePadding * 2f;
        return Math.max(clampedMin, Math.min(desired, maxWidthPx));
    }

    /**
     * Computes inner text width inside a rounded container after subtracting symmetric horizontal padding.
     */
    public static float computeAvailableTextWidth(float containerWidthPx, float horizontalPaddingPx) {
        if (!Float.isFinite(containerWidthPx) || containerWidthPx <= 0f) {
            return 0f;
        }
        float safePadding = (!Float.isFinite(horizontalPaddingPx) || horizontalPaddingPx < 0f) ? 0f : horizontalPaddingPx;
        return Math.max(0f, containerWidthPx - safePadding * 2f);
    }
}
