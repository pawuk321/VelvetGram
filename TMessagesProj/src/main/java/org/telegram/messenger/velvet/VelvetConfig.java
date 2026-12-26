package org.telegram.messenger.velvet;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.SharedConfig;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.util.concurrent.ConcurrentHashMap;

/**
 * High-performance configuration store for VelvetGram's native Design module.
 * All hot-path fields are cached as static primitives so drawing/scrolling reads
 * perform zero allocations and zero SharedPreferences lookups.
 */
public final class VelvetConfig {

    private static final String PREFS_NAME = "velvet_config";

    // Design presets
    public static final int PRESET_CUSTOM = -1;
    public static final int PRESET_VELVET_NOIR = 0;        // Velvet Titanium (Obsidian + Amethyst)
    public static final int PRESET_AMETHYST_GLASS = 1;
    public static final int PRESET_PURE_OLED_NEON = 2;
    public static final int PRESET_MATERIAL_YOU = 3;
    public static final int PRESET_MINIMAL_SOFT = 4;
    public static final int PRESET_STOCK = 5;
    public static final int PRESET_AMOLED_PEARL = 6;      // Obsidian Pearl (Flagship AMOLED + White/Pearl)
    public static final int PRESET_MIDNIGHT_SAPPHIRE = 7; // Midnight Sapphire (Deep OLED + Ice Blue)
    public static final int PRESET_EMERALD_OBSIDIAN = 8;  // Emerald Obsidian (AMOLED + Emerald)
    public static final int PRESET_FROST_GLASS = 9;       // Frost Glass (Light Mode iOS 26 Glass)
    private static final int MAX_PRESET = PRESET_FROST_GLASS;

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
            0xFFE2E8F0, // Pearl Monochrome
            0xFFFFFFFF  // Pure White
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

    // Cached hot-path state (Obsidian Pearl flagship defaults out of the box)
    public static volatile int designPreset = PRESET_AMOLED_PEARL;
    public static volatile boolean customAccentEnabled = true;
    public static volatile int customAccentColor = 0xFFE2E8F0;
    public static volatile boolean materialYouEnabled = false;
    public static volatile boolean pureAmoledEnabled = true;
    public static volatile boolean frostedBlurEnabled = true;
    public static volatile boolean liquidGlassEnabled = true;
    public static volatile int blurIntensity = 84;
    public static volatile boolean taillessBubbles = false;
    public static volatile boolean chatMicroMesh = true;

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

    // Per-account persisted local emoji status & peer/profile colors (for Local Premium across restarts)
    private static final ConcurrentHashMap<Long, Long> localEmojiStatusDocIds = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Integer> localEmojiStatusUntils = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, int[]> localPeerColors = new ConcurrentHashMap<>(); // [hasName, nameColor, hasProfile, profileColor]
    private static final ConcurrentHashMap<Long, long[]> localPeerBgEmojis = new ConcurrentHashMap<>(); // [nameBgEmojiId, profileBgEmojiId]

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
        designPreset = clamp(prefs.getInt("designPreset", PRESET_AMOLED_PEARL), PRESET_CUSTOM, MAX_PRESET);
        customAccentEnabled = prefs.getBoolean("customAccentEnabled", true);
        customAccentColor = VelvetColorMath.opaque(prefs.getInt("customAccentColor", 0xFFE2E8F0));
        materialYouEnabled = prefs.getBoolean("materialYouEnabled", false);
        pureAmoledEnabled = prefs.getBoolean("pureAmoledEnabled", true);
        frostedBlurEnabled = prefs.getBoolean("frostedBlurEnabled", true);
        liquidGlassEnabled = prefs.getBoolean("liquidGlassEnabled", true);
        blurIntensity = clamp(prefs.getInt("blurIntensity", 84), MIN_BLUR_INTENSITY, MAX_BLUR_INTENSITY);
        taillessBubbles = prefs.getBoolean("taillessBubbles", false);
        chatMicroMesh = prefs.getBoolean("chatMicroMesh", true);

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
                .putBoolean("taillessBubbles", taillessBubbles)
                .putBoolean("chatMicroMesh", chatMicroMesh)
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
        designPreset = clamp(preset, PRESET_VELVET_NOIR, MAX_PRESET);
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

            case PRESET_AMOLED_PEARL:
                customAccentEnabled = true;
                customAccentColor = 0xFFE2E8F0;
                materialYouEnabled = false;
                pureAmoledEnabled = true;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 84;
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

            case PRESET_MIDNIGHT_SAPPHIRE:
                customAccentEnabled = true;
                customAccentColor = 0xFF38BDF8;
                materialYouEnabled = false;
                pureAmoledEnabled = true;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 82;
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

            case PRESET_EMERALD_OBSIDIAN:
                customAccentEnabled = true;
                customAccentColor = 0xFF10B981;
                materialYouEnabled = false;
                pureAmoledEnabled = true;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 80;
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

            case PRESET_FROST_GLASS:
                customAccentEnabled = true;
                customAccentColor = 0xFF3B82F6;
                materialYouEnabled = false;
                pureAmoledEnabled = false;
                frostedBlurEnabled = true;
                liquidGlassEnabled = true;
                blurIntensity = 88;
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

    /**
     * Returns the preferred theme polarity for a curated preset:
     * {@code Boolean.TRUE} for dark/AMOLED presets, {@code Boolean.FALSE} for Light Mode presets
     * ({@link #PRESET_FROST_GLASS}), or {@code null} when the preset should preserve current polarity.
     */
    public static Boolean getPreferredDarkPolarityForPreset(int preset) {
        switch (preset) {
            case PRESET_FROST_GLASS:
                return Boolean.FALSE;
            case PRESET_AMOLED_PEARL:
            case PRESET_VELVET_NOIR:
            case PRESET_MIDNIGHT_SAPPHIRE:
            case PRESET_EMERALD_OBSIDIAN:
            case PRESET_PURE_OLED_NEON:
                return Boolean.TRUE;
            default:
                return null;
        }
    }

    public static void resetDefaults() {
        applyPresetValues(PRESET_AMOLED_PEARL);
        taillessBubbles = false;
        chatMicroMesh = true;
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

    /**
     * Persists a local animated emoji status for {@code userId} so it survives app restarts
     * and server user syncs when using Local Telegram Premium.
     */
    public static void saveLocalEmojiStatus(long userId, long documentId, int untilSec) {
        if (userId == 0L) {
            return;
        }
        if (documentId == 0L) {
            clearLocalEmojiStatus(userId);
            return;
        }
        int safeUntil = Math.max(0, untilSec);
        localEmojiStatusDocIds.put(userId, documentId);
        localEmojiStatusUntils.put(userId, safeUntil);
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            try {
                SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit()
                        .putLong("localEmojiStatusDoc_" + userId, documentId)
                        .putInt("localEmojiStatusUntil_" + userId, safeUntil)
                        .apply();
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Clears any saved local emoji status for {@code userId} (restoring default Premium star).
     */
    public static void clearLocalEmojiStatus(long userId) {
        if (userId == 0L) {
            return;
        }
        localEmojiStatusDocIds.put(userId, 0L);
        localEmojiStatusUntils.put(userId, 0);
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            try {
                SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit()
                        .remove("localEmojiStatusDoc_" + userId)
                        .remove("localEmojiStatusUntil_" + userId)
                        .apply();
            } catch (Throwable ignored) {
            }
        }
    }

    public static long getLocalEmojiStatusDocumentId(long userId) {
        if (userId == 0L) {
            return 0L;
        }
        Long cached = localEmojiStatusDocIds.get(userId);
        if (cached != null) {
            return cached;
        }
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            try {
                SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                long docId = prefs.getLong("localEmojiStatusDoc_" + userId, 0L);
                int until = prefs.getInt("localEmojiStatusUntil_" + userId, 0);
                localEmojiStatusDocIds.put(userId, docId);
                localEmojiStatusUntils.put(userId, until);
                return docId;
            } catch (Throwable ignored) {
            }
        }
        return 0L;
    }

    public static int getLocalEmojiStatusUntil(long userId) {
        if (userId == 0L) {
            return 0;
        }
        Integer cached = localEmojiStatusUntils.get(userId);
        if (cached != null) {
            return cached;
        }
        getLocalEmojiStatusDocumentId(userId);
        Integer loadedUntil = localEmojiStatusUntils.get(userId);
        return loadedUntil != null ? loadedUntil : 0;
    }

    /**
     * Builds a {@link TLRPC.TL_emojiStatus} for {@code userId} if a non-expired local emoji status
     * is saved; returns {@code null} otherwise (and auto-clears expired statuses).
     */
    public static TLRPC.TL_emojiStatus buildLocalEmojiStatus(long userId, int nowSec) {
        long docId = getLocalEmojiStatusDocumentId(userId);
        if (docId == 0L) {
            return null;
        }
        int until = getLocalEmojiStatusUntil(userId);
        if (until > 0 && nowSec > 0 && until <= nowSec) {
            clearLocalEmojiStatus(userId);
            return null;
        }
        TLRPC.TL_emojiStatus status = new TLRPC.TL_emojiStatus();
        status.document_id = docId;
        if (until > 0) {
            status.flags |= 1;
            status.until = until;
        }
        return status;
    }

    /**
     * Persists local name/reply color + background emoji and profile color + background emoji for
     * {@code userId} when using Local Telegram Premium so they survive app restarts and server syncs.
     */
    public static void saveLocalPeerColors(
            long userId,
            boolean hasNameColor,
            int nameColorId,
            long nameBgEmojiId,
            boolean hasProfileColor,
            int profileColorId,
            long profileBgEmojiId) {
        if (userId == 0L) {
            return;
        }
        int[] colors = new int[] {
                hasNameColor ? 1 : 0,
                nameColorId,
                hasProfileColor ? 1 : 0,
                profileColorId
        };
        long[] emojis = new long[] { nameBgEmojiId, profileBgEmojiId };
        localPeerColors.put(userId, colors);
        localPeerBgEmojis.put(userId, emojis);
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            try {
                SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit()
                        .putBoolean("localPeerHasName_" + userId, hasNameColor)
                        .putInt("localPeerNameColor_" + userId, nameColorId)
                        .putLong("localPeerNameEmoji_" + userId, nameBgEmojiId)
                        .putBoolean("localPeerHasProf_" + userId, hasProfileColor)
                        .putInt("localPeerProfColor_" + userId, profileColorId)
                        .putLong("localPeerProfEmoji_" + userId, profileBgEmojiId)
                        .apply();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void ensureLocalPeerColorsLoaded(long userId) {
        if (userId == 0L || localPeerColors.containsKey(userId)) {
            return;
        }
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) {
            return;
        }
        try {
            SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            boolean hasName = prefs.getBoolean("localPeerHasName_" + userId, false);
            int nameColor = prefs.getInt("localPeerNameColor_" + userId, -1);
            long nameEmoji = prefs.getLong("localPeerNameEmoji_" + userId, 0L);
            boolean hasProf = prefs.getBoolean("localPeerHasProf_" + userId, false);
            int profColor = prefs.getInt("localPeerProfColor_" + userId, -1);
            long profEmoji = prefs.getLong("localPeerProfEmoji_" + userId, 0L);
            localPeerColors.put(userId, new int[] { hasName ? 1 : 0, nameColor, hasProf ? 1 : 0, profColor });
            localPeerBgEmojis.put(userId, new long[] { nameEmoji, profEmoji });
        } catch (Throwable ignored) {
        }
    }

    /**
     * Restores saved local peer/profile colors and background emojis onto {@code user} when Local
     * Premium is active and the account does not have real server-side Telegram Premium.
     */
    public static boolean applyLocalPeerColorsIfNeeded(TLRPC.User user, boolean isRealPremium) {
        if (user == null || user.id == 0L || !localPremiumEnabled || isRealPremium) {
            return false;
        }
        ensureLocalPeerColorsLoaded(user.id);
        int[] colors = localPeerColors.get(user.id);
        long[] emojis = localPeerBgEmojis.get(user.id);
        if (colors == null || emojis == null) {
            return false;
        }
        boolean applied = false;
        if (colors[0] != 0) {
            TLRPC.TL_peerColor peerColor = new TLRPC.TL_peerColor();
            if (colors[1] >= 0) {
                peerColor.flags |= 1;
                peerColor.color = colors[1];
            }
            if (emojis[0] != 0L) {
                peerColor.flags |= 2;
                peerColor.background_emoji_id = emojis[0];
            }
            user.color = peerColor;
            user.flags2 |= 256;
            applied = true;
        }
        if (colors[2] != 0) {
            TLRPC.TL_peerColor profColor = new TLRPC.TL_peerColor();
            if (colors[3] >= 0) {
                profColor.flags |= 1;
                profColor.color = colors[3];
            }
            if (emojis[1] != 0L) {
                profColor.flags |= 2;
                profColor.background_emoji_id = emojis[1];
            }
            user.profile_color = profColor;
            user.flags2 |= 512;
            applied = true;
        }
        return applied;
    }

    /**
     * Restores the saved local emoji status (and local peer/profile colors) onto {@code user} when
     * Local Premium is active and the account does not have real server-side Telegram Premium (so
     * restarts and server user syncs never wipe the user's chosen emoji status).
     */
    public static boolean applyLocalEmojiStatusIfNeeded(TLRPC.User user, boolean isRealPremium, int nowSec) {
        if (user == null || user.id == 0L || isRealPremium) {
            return false;
        }
        if (!loaded && ApplicationLoader.applicationContext != null) {
            loadConfig();
        }
        if (!localPremiumEnabled) {
            return false;
        }
        boolean applied = applyLocalPeerColorsIfNeeded(user, false);
        TLRPC.TL_emojiStatus localStatus = buildLocalEmojiStatus(user.id, nowSec);
        if (localStatus != null) {
            user.emoji_status = localStatus;
            user.flags |= TLObject.FLAG_30;
            applied = true;
        }
        return applied;
    }

    /**
     * Synchronizes {@code user.emoji_status} immediately when the user toggles Local Premium ON/OFF.
     */
    public static void syncLocalEmojiStatusOnToggle(TLRPC.User user, boolean isRealPremium, int nowSec) {
        if (user == null || user.id == 0L || isRealPremium) {
            return;
        }
        if (localPremiumEnabled) {
            applyLocalEmojiStatusIfNeeded(user, false, nowSec);
        } else {
            user.emoji_status = null;
            user.flags &= ~TLObject.FLAG_30;
        }
    }

    public static void clearLocalEmojiStatusMemoryCache() {
        localEmojiStatusDocIds.clear();
        localEmojiStatusUntils.clear();
        localPeerColors.clear();
        localPeerBgEmojis.clear();
    }
}
