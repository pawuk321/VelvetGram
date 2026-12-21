package org.telegram.messenger.velvet;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.SharedConfig;

/**
 * High-performance configuration store for VelvetGram's native Design module.
 * All hot-path fields are cached as static primitives so drawing/scrolling reads
 * perform zero allocations and zero SharedPreferences lookups.
 */
public final class VelvetConfig {

    private static final String PREFS_NAME = "velvet_config";

    // Design presets
    public static final int PRESET_CUSTOM = -1;
    public static final int PRESET_VELVET_NOIR = 0;
    public static final int PRESET_AMETHYST_GLASS = 1;
    public static final int PRESET_PURE_OLED_NEON = 2;
    public static final int PRESET_MATERIAL_YOU = 3;
    public static final int PRESET_MINIMAL_SOFT = 4;
    public static final int PRESET_STOCK = 5;

    // Animation physics styles
    public static final int ANIM_OFF = 0;
    public static final int ANIM_SUBTLE = 1;
    public static final int ANIM_VELVET_SPRING = 2;
    public static final int ANIM_BOUNCY = 3;

    // Curated designer accent palette
    public static final int[] ACCENT_SWATCHES = new int[] {
            0xFF8B5CF6, // Velvet Amethyst (signature)
            0xFFA855F7, // Orchid Glow
            0xFFEC4899, // Velvet Rose
            0xFFF43F5E, // Crimson Silk
            0xFFF59E0B, // Amber Gold
            0xFF10B981, // Emerald Glass
            0xFF06B6D4, // Arctic Cyan
            0xFF3B82F6, // Sapphire Blue
            0xFF6366F1, // Indigo Neon
            0xFFE2E8F0  // Pearl Monochrome
    };

    // Bounds
    public static final int MIN_AVATAR_RADIUS_DP = 0;
    public static final int MAX_AVATAR_RADIUS_DP = 28;
    public static final int MIN_BUBBLE_RADIUS_DP = 2;
    public static final int MAX_BUBBLE_RADIUS_DP = 24;
    public static final int MIN_CARD_RADIUS_DP = 0;
    public static final int MAX_CARD_RADIUS_DP = 28;
    public static final int MIN_INPUT_RADIUS_DP = 4;
    public static final int MAX_INPUT_RADIUS_DP = 28;
    public static final int MIN_FAB_RADIUS_DP = 6;
    public static final int MAX_FAB_RADIUS_DP = 24;
    public static final int MIN_BLUR_INTENSITY = 0;
    public static final int MAX_BLUR_INTENSITY = 100;

    // Cached hot-path state (Velvet Noir defaults out of the box)
    public static volatile int designPreset = PRESET_VELVET_NOIR;
    public static volatile boolean customAccentEnabled = true;
    public static volatile int customAccentColor = 0xFF8B5CF6;
    public static volatile boolean materialYouEnabled = false;
    public static volatile boolean pureAmoledEnabled = false;
    public static volatile boolean frostedBlurEnabled = true;
    public static volatile boolean liquidGlassEnabled = true;
    public static volatile int blurIntensity = 78;

    public static volatile int avatarRadiusDp = 16;
    public static volatile int bubbleRadiusDp = 18;
    public static volatile int cardRadiusDp = 20;
    public static volatile int inputBarRadiusDp = 24;
    public static volatile int fabRadiusDp = 16;

    public static volatile boolean typingSpringAnimation = true;
    public static volatile boolean sendBounceAnimation = true;
    public static volatile boolean listEntranceAnimation = true;
    public static volatile int animationStyle = ANIM_VELVET_SPRING;

    // Local Premium & Power Features
    public static volatile boolean localPremiumEnabled = true;
    public static volatile boolean localPremiumBadge = true;
    public static volatile boolean hideSponsoredMessages = true;
    public static volatile boolean unlockAllAppIcons = true;
    public static volatile boolean hidePremiumUpsells = false;
    public static volatile boolean allowSaveRestricted = true;
    public static volatile boolean hidePhoneNumber = false;
    public static volatile boolean showSecondsInTime = false;
    public static volatile boolean confirmBeforeCall = true;
    public static volatile boolean hideStories = false;

    // Ghost Mode (AyuGram-style stealth)
    public static volatile boolean ghostModeEnabled = false;
    public static volatile boolean ghostDontReadMessages = true;
    public static volatile boolean ghostDontReadStories = true;
    public static volatile boolean ghostDontSendOnline = true;
    public static volatile boolean ghostDontSendTyping = true;
    public static volatile boolean ghostOfflineAfterSend = true;
    public static volatile boolean ghostReadOnSend = false;

    /**
     * Monotonic revision bumped whenever geometry, blur, or theme settings mutate.
     * Allows hot-path views ({@code DialogCell}, {@code ChatMessageCell}, {@code RecyclerListView},
     * {@code GlassEngine}) to sync live changes with a single volatile int comparison.
     */
    public static volatile int configRevision = 1;

    private static volatile boolean loaded = false;

    private VelvetConfig() {
    }

    public static int clamp(int value, int min, int max) {
        if (value < min) {
            return min;
        }
        return Math.min(value, max);
    }

    public static boolean isThemeOverrideActive() {
        return customAccentEnabled || materialYouEnabled || pureAmoledEnabled;
    }

    public static boolean isCustomAvatarRadiusActive() {
        return avatarRadiusDp < MAX_AVATAR_RADIUS_DP;
    }

    public static boolean isLiquidGlassActive() {
        return frostedBlurEnabled && liquidGlassEnabled;
    }

    public static boolean isAnyGhostProtectionActive() {
        return ghostModeEnabled && (ghostDontReadMessages
                || ghostDontReadStories
                || ghostDontSendOnline
                || ghostDontSendTyping
                || ghostOfflineAfterSend);
    }

    public static synchronized void loadConfig() {
        if (loaded) {
            return;
        }
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) {
            return;
        }
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        designPreset = clamp(prefs.getInt("designPreset", PRESET_VELVET_NOIR), PRESET_CUSTOM, PRESET_STOCK);
        customAccentEnabled = prefs.getBoolean("customAccentEnabled", true);
        customAccentColor = VelvetColorMath.opaque(prefs.getInt("customAccentColor", 0xFF8B5CF6));
        materialYouEnabled = prefs.getBoolean("materialYouEnabled", false);
        pureAmoledEnabled = prefs.getBoolean("pureAmoledEnabled", false);
        frostedBlurEnabled = prefs.getBoolean("frostedBlurEnabled", true);
        liquidGlassEnabled = prefs.getBoolean("liquidGlassEnabled", true);
        blurIntensity = clamp(prefs.getInt("blurIntensity", 78), MIN_BLUR_INTENSITY, MAX_BLUR_INTENSITY);

        avatarRadiusDp = clamp(prefs.getInt("avatarRadiusDp", 16), MIN_AVATAR_RADIUS_DP, MAX_AVATAR_RADIUS_DP);
        bubbleRadiusDp = clamp(prefs.getInt("bubbleRadiusDp", 18), MIN_BUBBLE_RADIUS_DP, MAX_BUBBLE_RADIUS_DP);
        cardRadiusDp = clamp(prefs.getInt("cardRadiusDp", 20), MIN_CARD_RADIUS_DP, MAX_CARD_RADIUS_DP);
        inputBarRadiusDp = clamp(prefs.getInt("inputBarRadiusDp", 24), MIN_INPUT_RADIUS_DP, MAX_INPUT_RADIUS_DP);
        fabRadiusDp = clamp(prefs.getInt("fabRadiusDp", 16), MIN_FAB_RADIUS_DP, MAX_FAB_RADIUS_DP);

        typingSpringAnimation = prefs.getBoolean("typingSpringAnimation", true);
        sendBounceAnimation = prefs.getBoolean("sendBounceAnimation", true);
        listEntranceAnimation = prefs.getBoolean("listEntranceAnimation", true);
        animationStyle = clamp(prefs.getInt("animationStyle", ANIM_VELVET_SPRING), ANIM_OFF, ANIM_BOUNCY);

        localPremiumEnabled = prefs.getBoolean("localPremiumEnabled", true);
        localPremiumBadge = prefs.getBoolean("localPremiumBadge", true);
        hideSponsoredMessages = prefs.getBoolean("hideSponsoredMessages", true);
        unlockAllAppIcons = prefs.getBoolean("unlockAllAppIcons", true);
        hidePremiumUpsells = prefs.getBoolean("hidePremiumUpsells", false);
        allowSaveRestricted = prefs.getBoolean("allowSaveRestricted", true);
        hidePhoneNumber = prefs.getBoolean("hidePhoneNumber", false);
        showSecondsInTime = prefs.getBoolean("showSecondsInTime", false);
        confirmBeforeCall = prefs.getBoolean("confirmBeforeCall", true);
        hideStories = prefs.getBoolean("hideStories", false);

        ghostModeEnabled = prefs.getBoolean("ghostModeEnabled", false);
        ghostDontReadMessages = prefs.getBoolean("ghostDontReadMessages", true);
        ghostDontReadStories = prefs.getBoolean("ghostDontReadStories", true);
        ghostDontSendOnline = prefs.getBoolean("ghostDontSendOnline", true);
        ghostDontSendTyping = prefs.getBoolean("ghostDontSendTyping", true);
        ghostOfflineAfterSend = prefs.getBoolean("ghostOfflineAfterSend", true);
        ghostReadOnSend = prefs.getBoolean("ghostReadOnSend", false);

        SharedConfig.bubbleRadius = bubbleRadiusDp;
        configRevision++;
        loaded = true;
        try {
            VelvetThemeEngine.onThemeApplied(ctx);
        } catch (Throwable ignored) {
        }
    }

    public static void bumpRevision() {
        configRevision++;
    }

    public static void saveConfig() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) {
            return;
        }
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putInt("designPreset", designPreset)
                .putBoolean("customAccentEnabled", customAccentEnabled)
                .putInt("customAccentColor", customAccentColor)
                .putBoolean("materialYouEnabled", materialYouEnabled)
                .putBoolean("pureAmoledEnabled", pureAmoledEnabled)
                .putBoolean("frostedBlurEnabled", frostedBlurEnabled)
                .putBoolean("liquidGlassEnabled", liquidGlassEnabled)
                .putInt("blurIntensity", blurIntensity)
                .putInt("avatarRadiusDp", avatarRadiusDp)
                .putInt("bubbleRadiusDp", bubbleRadiusDp)
                .putInt("cardRadiusDp", cardRadiusDp)
                .putInt("inputBarRadiusDp", inputBarRadiusDp)
                .putInt("fabRadiusDp", fabRadiusDp)
                .putBoolean("typingSpringAnimation", typingSpringAnimation)
                .putBoolean("sendBounceAnimation", sendBounceAnimation)
                .putBoolean("listEntranceAnimation", listEntranceAnimation)
                .putInt("animationStyle", animationStyle)
                .putBoolean("localPremiumEnabled", localPremiumEnabled)
                .putBoolean("localPremiumBadge", localPremiumBadge)
                .putBoolean("hideSponsoredMessages", hideSponsoredMessages)
                .putBoolean("unlockAllAppIcons", unlockAllAppIcons)
                .putBoolean("hidePremiumUpsells", hidePremiumUpsells)
                .putBoolean("allowSaveRestricted", allowSaveRestricted)
                .putBoolean("hidePhoneNumber", hidePhoneNumber)
                .putBoolean("showSecondsInTime", showSecondsInTime)
                .putBoolean("confirmBeforeCall", confirmBeforeCall)
                .putBoolean("hideStories", hideStories)
                .putBoolean("ghostModeEnabled", ghostModeEnabled)
                .putBoolean("ghostDontReadMessages", ghostDontReadMessages)
                .putBoolean("ghostDontReadStories", ghostDontReadStories)
                .putBoolean("ghostDontSendOnline", ghostDontSendOnline)
                .putBoolean("ghostDontSendTyping", ghostDontSendTyping)
                .putBoolean("ghostOfflineAfterSend", ghostOfflineAfterSend)
                .putBoolean("ghostReadOnSend", ghostReadOnSend)
                .apply();
    }

    /**
     * Applies one of the curated VelvetGram presets in memory.
     * Call {@link #saveConfig()} and {@link VelvetThemeEngine#applyAndRefresh(Context)} afterwards.
     */
    public static void applyPresetValues(int preset) {
        designPreset = clamp(preset, PRESET_VELVET_NOIR, PRESET_STOCK);
        switch (designPreset) {
            case PRESET_VELVET_NOIR:
                customAccentEnabled = true;
                customAccentColor = 0xFF8B5CF6;
                materialYouEnabled = false;
                pureAmoledEnabled = false;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 78;
                avatarRadiusDp = 16;
                bubbleRadiusDp = 18;
                cardRadiusDp = 20;
                inputBarRadiusDp = 24;
                fabRadiusDp = 16;
                typingSpringAnimation = true;
                sendBounceAnimation = true;
                listEntranceAnimation = true;
                animationStyle = ANIM_VELVET_SPRING;
                break;

            case PRESET_AMETHYST_GLASS:
                customAccentEnabled = true;
                customAccentColor = 0xFFA855F7;
                materialYouEnabled = false;
                pureAmoledEnabled = false;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 95;
                avatarRadiusDp = 18;
                bubbleRadiusDp = 20;
                cardRadiusDp = 24;
                inputBarRadiusDp = 26;
                fabRadiusDp = 18;
                typingSpringAnimation = true;
                sendBounceAnimation = true;
                listEntranceAnimation = true;
                animationStyle = ANIM_BOUNCY;
                break;

            case PRESET_PURE_OLED_NEON:
                customAccentEnabled = true;
                customAccentColor = 0xFF6366F1;
                materialYouEnabled = false;
                pureAmoledEnabled = true;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 65;
                avatarRadiusDp = 14;
                bubbleRadiusDp = 16;
                cardRadiusDp = 18;
                inputBarRadiusDp = 22;
                fabRadiusDp = 14;
                typingSpringAnimation = true;
                sendBounceAnimation = true;
                listEntranceAnimation = true;
                animationStyle = ANIM_VELVET_SPRING;
                break;

            case PRESET_MATERIAL_YOU:
                customAccentEnabled = true;
                materialYouEnabled = true;
                pureAmoledEnabled = false;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 75;
                avatarRadiusDp = 18;
                bubbleRadiusDp = 20;
                cardRadiusDp = 22;
                inputBarRadiusDp = 24;
                fabRadiusDp = 18;
                typingSpringAnimation = true;
                sendBounceAnimation = true;
                listEntranceAnimation = true;
                animationStyle = ANIM_VELVET_SPRING;
                break;

            case PRESET_MINIMAL_SOFT:
                customAccentEnabled = true;
                customAccentColor = 0xFFEC4899;
                materialYouEnabled = false;
                pureAmoledEnabled = false;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 68;
                avatarRadiusDp = 22;
                bubbleRadiusDp = 22;
                cardRadiusDp = 24;
                inputBarRadiusDp = 26;
                fabRadiusDp = 20;
                typingSpringAnimation = true;
                sendBounceAnimation = true;
                listEntranceAnimation = false;
                animationStyle = ANIM_SUBTLE;
                break;

            case PRESET_STOCK:
            default:
                customAccentEnabled = false;
                materialYouEnabled = false;
                pureAmoledEnabled = false;
                frostedBlurEnabled = true;
                liquidGlassEnabled = false;
                blurIntensity = 50;
                avatarRadiusDp = MAX_AVATAR_RADIUS_DP;
                bubbleRadiusDp = 17;
                cardRadiusDp = 12;
                inputBarRadiusDp = 22;
                fabRadiusDp = MAX_FAB_RADIUS_DP;
                typingSpringAnimation = false;
                sendBounceAnimation = false;
                listEntranceAnimation = false;
                animationStyle = ANIM_OFF;
                break;
        }
        SharedConfig.bubbleRadius = bubbleRadiusDp;
        configRevision++;
    }

    public static void setAvatarRadiusDp(int dp) {
        int clamped = clamp(dp, MIN_AVATAR_RADIUS_DP, MAX_AVATAR_RADIUS_DP);
        if (avatarRadiusDp != clamped) {
            avatarRadiusDp = clamped;
            designPreset = PRESET_CUSTOM;
            configRevision++;
        }
    }

    public static void setBubbleRadiusDp(int dp) {
        int clamped = clamp(dp, MIN_BUBBLE_RADIUS_DP, MAX_BUBBLE_RADIUS_DP);
        if (bubbleRadiusDp != clamped) {
            bubbleRadiusDp = clamped;
            SharedConfig.bubbleRadius = clamped;
            designPreset = PRESET_CUSTOM;
            configRevision++;
        } else {
            SharedConfig.bubbleRadius = clamped;
        }
    }

    public static void setCardRadiusDp(int dp) {
        int clamped = clamp(dp, MIN_CARD_RADIUS_DP, MAX_CARD_RADIUS_DP);
        if (cardRadiusDp != clamped) {
            cardRadiusDp = clamped;
            designPreset = PRESET_CUSTOM;
            configRevision++;
        }
    }

    public static void setInputBarRadiusDp(int dp) {
        int clamped = clamp(dp, MIN_INPUT_RADIUS_DP, MAX_INPUT_RADIUS_DP);
        if (inputBarRadiusDp != clamped) {
            inputBarRadiusDp = clamped;
            designPreset = PRESET_CUSTOM;
            configRevision++;
        }
    }

    public static void setFabRadiusDp(int dp) {
        int clamped = clamp(dp, MIN_FAB_RADIUS_DP, MAX_FAB_RADIUS_DP);
        if (fabRadiusDp != clamped) {
            fabRadiusDp = clamped;
            designPreset = PRESET_CUSTOM;
            configRevision++;
        }
    }

    public static void setBlurIntensity(int intensity) {
        int clamped = clamp(intensity, MIN_BLUR_INTENSITY, MAX_BLUR_INTENSITY);
        if (blurIntensity != clamped) {
            blurIntensity = clamped;
            designPreset = PRESET_CUSTOM;
            configRevision++;
        }
    }

    public static void setCustomAccentColor(int color) {
        customAccentColor = VelvetColorMath.opaque(color);
        customAccentEnabled = true;
        materialYouEnabled = false;
        designPreset = PRESET_CUSTOM;
        configRevision++;
    }

    public static void resetDefaults() {
        applyPresetValues(PRESET_VELVET_NOIR);
        localPremiumEnabled = true;
        localPremiumBadge = true;
        hideSponsoredMessages = true;
        unlockAllAppIcons = true;
        hidePremiumUpsells = false;
        allowSaveRestricted = true;
        hidePhoneNumber = false;
        showSecondsInTime = false;
        confirmBeforeCall = true;
        hideStories = false;
        saveConfig();
    }

    public static void resetGhostDefaults() {
        ghostModeEnabled = false;
        ghostDontReadMessages = true;
        ghostDontReadStories = true;
        ghostDontSendOnline = true;
        ghostDontSendTyping = true;
        ghostOfflineAfterSend = true;
        ghostReadOnSend = false;
        saveConfig();
    }
}
