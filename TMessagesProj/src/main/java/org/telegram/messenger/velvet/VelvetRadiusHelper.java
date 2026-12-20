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
}
