package org.telegram.messenger.velvet;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.utils.glass.GlassEngine;

/**
 * Zero-allocation O(1) color override engine for VelvetGram.
 *
 * Instead of running plugin scripts or hash-map lookups on every frame,
 * {@link #rebuildColorTable(Context)} precomputes two flat primitive arrays
 * indexed directly by {@code Theme.key_*} integers. Reads in
 * {@link #overrideColor(int, int)} cost a single volatile load and array read.
 */
public final class VelvetThemeEngine {

    private static final class OverrideTable {
        final int[] colors;
        final boolean[] mask;

        OverrideTable(int[] colors, boolean[] mask) {
            this.colors = colors;
            this.mask = mask;
        }
    }

    private static volatile OverrideTable overrideTable;
    private static volatile boolean lastBuiltDark;
    private static volatile int lastResolvedAccent = 0xFF8B5CF6;

    private VelvetThemeEngine() {
    }

    /**
     * Ultra-fast hot-path color override called from {@link Theme#getColor}.
     */
    public static int overrideColor(int key, int baseColor) {
        if (!VelvetConfig.isThemeOverrideActive()) {
            return baseColor;
        }
        OverrideTable table = overrideTable;
        if (table == null) {
            return baseColor;
        }
        if (key >= 0 && key < table.colors.length && table.mask[key]) {
            return table.colors[key];
        }
        return baseColor;
    }

    /**
     * Resolves the active accent color (Material You system accent on Android 12+ when enabled,
     * otherwise {@link VelvetConfig#customAccentColor}).
     */
    public static int resolveEffectiveAccent(Context context, boolean isDark) {
        if (VelvetConfig.materialYouEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && context != null) {
            try {
                int resId = isDark
                        ? android.R.color.system_accent1_200
                        : android.R.color.system_accent1_600;
                return VelvetColorMath.opaque(context.getResources().getColor(resId, context.getTheme()));
            } catch (Throwable ignored) {
                // Fall back gracefully to custom accent color
            }
        }
        return VelvetColorMath.opaque(VelvetConfig.customAccentColor);
    }

    public static boolean isMaterialYouSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    public static int getLastResolvedAccent() {
        return lastResolvedAccent;
    }

    /**
     * Rebuilds the flat override table for the current theme polarity and VelvetConfig state.
     */
    public static synchronized void rebuildColorTable(Context context) {
        Context appCtx = context != null ? context : ApplicationLoader.applicationContext;
        if (!VelvetConfig.isThemeOverrideActive()) {
            overrideTable = null;
            return;
        }
        int count = Theme.colorsCount;
        if (count <= 0) {
            return;
        }

        boolean isDark = Theme.getActiveTheme() != null && Theme.isCurrentThemeDark();
        boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
        boolean accentActive = VelvetConfig.customAccentEnabled || VelvetConfig.materialYouEnabled;

        int[] colors = new int[count];
        boolean[] mask = new boolean[count];

        if (accentActive) {
            int rawAccent = resolveEffectiveAccent(appCtx, isDark);
            VelvetColorMath.VelvetPalette palette = VelvetColorMath.computePalette(rawAccent, isDark, amoled);
            lastResolvedAccent = palette.accent;

            // Primary UI accent surfaces & text
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueHeader, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText2, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText4, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteValueText, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueButton, palette.accent);
            put(colors, mask, Theme.key_dialogTextBlue2, palette.accent);

            // Tabs, FABs, buttons, counters, switches, checkboxes
            put(colors, mask, Theme.key_actionBarTabActiveText, palette.accent);
            put(colors, mask, Theme.key_actionBarTabLine, palette.accent);
            put(colors, mask, Theme.key_chats_actionBackground, palette.accent);
            put(colors, mask, Theme.key_chats_actionPressedBackground, palette.accentPressed);
            put(colors, mask, Theme.key_chats_actionIcon, palette.textOnAccent);
            put(colors, mask, Theme.key_chats_unreadCounter, palette.accent);
            put(colors, mask, Theme.key_chats_unreadCounterText, palette.textOnAccent);
            put(colors, mask, Theme.key_chats_pinnedIcon, palette.accent);
            put(colors, mask, Theme.key_switchTrackChecked, palette.accent);
            put(colors, mask, Theme.key_switch2TrackChecked, palette.accent);
            put(colors, mask, Theme.key_checkboxSquareBackground, palette.accent);
            put(colors, mask, Theme.key_checkbox, palette.accent);
            put(colors, mask, Theme.key_radioBackgroundChecked, palette.accent);
            put(colors, mask, Theme.key_featuredStickers_addButton, palette.accent);
            put(colors, mask, Theme.key_featuredStickers_addButtonPressed, palette.accentPressed);
            put(colors, mask, Theme.key_featuredStickers_buttonText, palette.textOnAccent);
            put(colors, mask, Theme.key_profile_actionBackground, palette.accent);
            put(colors, mask, Theme.key_profile_actionIcon, palette.textOnAccent);
            put(colors, mask, Theme.key_avatar_backgroundActionBarBlue, palette.accent);
            put(colors, mask, Theme.key_player_progress, palette.accent);
            put(colors, mask, Theme.key_chat_goDownButtonCounterBackground, palette.accent);
            put(colors, mask, Theme.key_chat_goDownButtonCounter, palette.textOnAccent);

            // Chat accents & outgoing gradient bubbles
            put(colors, mask, Theme.key_chat_messagePanelSend, palette.accent);
            put(colors, mask, Theme.key_chat_replyPanelLine, palette.accent);
            put(colors, mask, Theme.key_chat_replyPanelName, palette.accent);
            put(colors, mask, Theme.key_chat_messageLinkIn, palette.accent);
            put(colors, mask, Theme.key_chat_messageLinkOut, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outBubble, palette.outBubble1);
            put(colors, mask, Theme.key_chat_outBubbleSelected, palette.outBubbleSelected);
            put(colors, mask, Theme.key_chat_outBubbleGradient1, palette.outBubble1);
            put(colors, mask, Theme.key_chat_outBubbleGradient2, palette.outBubble2);
            put(colors, mask, Theme.key_chat_outBubbleGradient3, palette.outBubble3);
            put(colors, mask, Theme.key_chat_messageTextOut, palette.outTextColor);
        }

        if (amoled) {
            put(colors, mask, Theme.key_windowBackgroundWhite, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_windowBackgroundGray, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_actionBarDefault, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_actionBarDefaultArchived, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_dialogBackground, VelvetColorMath.COLOR_AMOLED_SURFACE);
            put(colors, mask, Theme.key_dialogBackgroundGray, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_chat_messagePanelBackground, VelvetColorMath.COLOR_AMOLED_PANEL);
            put(colors, mask, Theme.key_chat_inBubble, VelvetColorMath.COLOR_AMOLED_IN_BUBBLE);
            put(colors, mask, Theme.key_chat_inBubbleSelected, VelvetColorMath.COLOR_AMOLED_IN_BUBBLE_SELECTED);
            put(colors, mask, Theme.key_chat_wallpaper, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_graySection, VelvetColorMath.COLOR_AMOLED_SECTION);
            put(colors, mask, Theme.key_divider, VelvetColorMath.COLOR_AMOLED_DIVIDER);
            put(colors, mask, Theme.key_chat_goDownButton, VelvetColorMath.COLOR_AMOLED_SURFACE);
        }

        lastBuiltDark = isDark;
        overrideTable = new OverrideTable(colors, mask);
    }

    private static void put(int[] colors, boolean[] mask, int key, int value) {
        if (key >= 0 && key < colors.length) {
            colors[key] = value;
            mask[key] = true;
        }
    }

    /**
     * Rebuilds color tables if theme dark/light polarity changed.
     */
    public static void onThemeApplied(Context context) {
        if (VelvetConfig.isThemeOverrideActive()) {
            rebuildColorTable(context);
        } else {
            overrideTable = null;
        }
    }

    /**
     * Applies current VelvetConfig theme, blur, and geometry settings and refreshes all visible UI live.
     * Delegates to {@link Theme#refreshThemeColors(boolean, boolean)} once to avoid duplicate rebuilds
     * and redundant {@code didSetNewTheme} broadcasts.
     */
    public static void applyAndRefresh(Context context) {
        syncBubbleRadiusToTelegramPrefs();
        VelvetConfig.bumpRevision();
        try {
            GlassEngine.invalidateVelvetGlass();
        } catch (Throwable ignored) {
        }
        try {
            Theme.refreshThemeColors(true, true);
        } catch (Throwable ignored) {
            rebuildColorTable(context);
        }
    }

    /**
     * Lightweight live refresh for corner-radius and glass-blur slider adjustments without
     * rebuilding the full theme color table or reloading wallpapers.
     */
    public static void applyGeometryAndBlur(Context context) {
        syncBubbleRadiusToTelegramPrefs();
        VelvetConfig.bumpRevision();
        try {
            GlassEngine.invalidateVelvetGlass();
        } catch (Throwable ignored) {
        }
        try {
            ThemeBind.updateAll();
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, false, false);
        } catch (Throwable ignored) {
        }
    }

    private static void syncBubbleRadiusToTelegramPrefs() {
        SharedConfig.bubbleRadius = VelvetConfig.bubbleRadiusDp;
        try {
            SharedPreferences prefs = MessagesController.getGlobalMainSettings();
            if (prefs != null) {
                prefs.edit().putInt("bubbleRadius", SharedConfig.bubbleRadius).apply();
            }
        } catch (Throwable ignored) {
        }
    }
}
