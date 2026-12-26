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
 * {@link #rebuildColorTable(Context)} performs:
 * 1. A universal HSV hue-shift pass across ALL {@code Theme.key_*} entries (excluding Telegram's
 *    semantic rainbow/chart/code exclusions) so zero lingering blue fields remain anywhere in the app.
 * 2. Curated high-contrast Velvet palette overrides for primary surfaces, buttons, switches,
 *    outgoing gradient bubbles, and Pure AMOLED black dark themes.
 *
 * Reads in {@link #overrideColor(int, int)} cost a single volatile load and primitive array read.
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
    private static volatile int lastResolvedAccent = 0xFFE2E8F0;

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
     * Recolors an arbitrary Telegram blue color on the fly when Velvet custom accent is active
     * (used by {@link Theme#changeColorAccent(int)} and dynamic avatar/drawable helpers).
     */
    public static int recolorIfActive(int color) {
        if (!VelvetConfig.customAccentEnabled && !VelvetConfig.materialYouEnabled) {
            return color;
        }
        boolean isDark = Theme.getActiveTheme() != null && Theme.isCurrentThemeDark();
        return VelvetColorMath.recolorBlueAccent(color, lastResolvedAccent, isDark);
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

            // Pass 1: Universal blue-hue shift across EVERY Telegram Theme.key_* so no blue field is missed
            for (int key = 0; key < count; key++) {
                if (Theme.isVelvetAccentExcluded(key)) {
                    continue;
                }
                int baseColor = Theme.getBaseColorForVelvet(key);
                int shifted = VelvetColorMath.recolorBlueAccent(baseColor, palette.accent, isDark);
                if (shifted != baseColor) {
                    colors[key] = shifted;
                    mask[key] = true;
                }
            }

            // Pass 2: Curated high-contrast overrides for primary UI controls, text, buttons & chat bubbles
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueHeader, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText2, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText3, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText4, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText5, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText6, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueText7, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueIcon, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteValueText, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteBlueButton, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteLinkText, palette.accent);
            put(colors, mask, Theme.key_windowBackgroundWhiteInputFieldActivated, palette.accent);
            put(colors, mask, Theme.key_dialogTextBlue, palette.accent);
            put(colors, mask, Theme.key_dialogTextBlue2, palette.accent);
            put(colors, mask, Theme.key_dialogTextBlue4, palette.accent);
            put(colors, mask, Theme.key_dialogTextLink, palette.accent);
            put(colors, mask, Theme.key_dialogButton, palette.accent);
            put(colors, mask, Theme.key_dialogCheckboxSquareBackground, palette.accent);
            put(colors, mask, Theme.key_dialogCheckboxSquareCheck, palette.textOnAccent);
            put(colors, mask, Theme.key_dialogRoundCheckBox, palette.accent);
            put(colors, mask, Theme.key_dialogRoundCheckBoxCheck, palette.textOnAccent);
            put(colors, mask, Theme.key_dialogRadioBackgroundChecked, palette.accent);
            put(colors, mask, Theme.key_dialogFloatingButton, palette.accent);
            put(colors, mask, Theme.key_dialogFloatingButtonPressed, palette.accentPressed);
            put(colors, mask, Theme.key_dialogFloatingIcon, palette.textOnAccent);
            put(colors, mask, Theme.key_groupcreate_cursor, palette.accent);
            put(colors, mask, Theme.key_contacts_inviteBackground, palette.accent);
            put(colors, mask, Theme.key_contacts_inviteText, palette.textOnAccent);

            // Tabs, glass bar tabs, FABs, buttons, counters, switches, checkboxes, progress
            put(colors, mask, Theme.key_actionBarTabActiveText, palette.accent);
            put(colors, mask, Theme.key_actionBarTabLine, palette.accent);
            put(colors, mask, Theme.key_glass_tabSelected, palette.accent);
            put(colors, mask, Theme.key_glass_tabSelectedText, palette.accent);
            put(colors, mask, Theme.key_profile_tabSelectedText, palette.accent);
            put(colors, mask, Theme.key_profile_tabSelectedLine, palette.accent);
            put(colors, mask, Theme.key_chats_tabUnreadActiveBackground, palette.accent);
            put(colors, mask, Theme.key_chats_actionBackground, palette.accent);
            put(colors, mask, Theme.key_chats_actionPressedBackground, palette.accentPressed);
            put(colors, mask, Theme.key_chats_actionIcon, palette.textOnAccent);
            put(colors, mask, Theme.key_chats_unreadCounter, palette.accent);
            put(colors, mask, Theme.key_chats_unreadCounterText, palette.textOnAccent);
            put(colors, mask, Theme.key_chats_pinnedIcon, palette.accent);
            put(colors, mask, Theme.key_chats_verifiedBackground, palette.accent);
            put(colors, mask, Theme.key_chats_verifiedCheck, palette.textOnAccent);
            put(colors, mask, Theme.key_profile_verifiedBackground, palette.accent);
            put(colors, mask, Theme.key_profile_verifiedCheck, palette.textOnAccent);
            put(colors, mask, Theme.key_chats_sentCheck, palette.accent);
            put(colors, mask, Theme.key_chats_sentReadCheck, palette.accent);
            put(colors, mask, Theme.key_switchTrackChecked, palette.accent);
            put(colors, mask, Theme.key_switch2TrackChecked, palette.accent);
            put(colors, mask, Theme.key_switchTrackBlue, palette.accentSoft);
            put(colors, mask, Theme.key_switchTrackBlueChecked, palette.accent);
            put(colors, mask, Theme.key_switchTrackBlueSelector, palette.accentSoft);
            put(colors, mask, Theme.key_switchTrackBlueSelectorChecked, palette.accentSoft);
            put(colors, mask, Theme.key_checkboxSquareBackground, palette.accent);
            put(colors, mask, Theme.key_checkboxSquareCheck, palette.textOnAccent);
            put(colors, mask, Theme.key_checkbox, palette.accent);
            put(colors, mask, Theme.key_checkboxCheck, palette.textOnAccent);
            put(colors, mask, Theme.key_radioBackgroundChecked, palette.accent);
            put(colors, mask, Theme.key_featuredStickers_addButton, palette.accent);
            put(colors, mask, Theme.key_featuredStickers_addButton2, palette.accent);
            put(colors, mask, Theme.key_featuredStickers_addButtonPressed, palette.accentPressed);
            put(colors, mask, Theme.key_featuredStickers_buttonText, palette.textOnAccent);
            put(colors, mask, Theme.key_profile_actionBackground, palette.accent);
            put(colors, mask, Theme.key_profile_actionPressedBackground, palette.accentPressed);
            put(colors, mask, Theme.key_profile_actionIcon, palette.textOnAccent);
            put(colors, mask, Theme.key_avatar_backgroundActionBarBlue, palette.accent);
            put(colors, mask, Theme.key_avatar_actionBarIconBlue, palette.textOnAccent);
            put(colors, mask, Theme.key_player_progress, palette.accent);
            put(colors, mask, Theme.key_player_buttonActive, palette.accent);
            put(colors, mask, Theme.key_progressCircle, palette.accent);
            put(colors, mask, Theme.key_fastScrollActive, palette.accent);
            put(colors, mask, Theme.key_undo_cancelColor, palette.accent);
            put(colors, mask, Theme.key_chat_goDownButtonCounterBackground, palette.accent);
            put(colors, mask, Theme.key_chat_goDownButtonCounter, palette.textOnAccent);

            // Stories gradient rings tinted to Velvet accent
            put(colors, mask, Theme.key_stories_circle1, palette.accent);
            put(colors, mask, Theme.key_stories_circle2, VelvetColorMath.shiftGradientTone(palette.accent, true));
            put(colors, mask, Theme.key_stories_circle_dialog1, palette.accent);
            put(colors, mask, Theme.key_stories_circle_dialog2, VelvetColorMath.shiftGradientTone(palette.accent, true));

            // Chat accents & outgoing gradient bubbles (including Classic-theme green sub-keys)
            put(colors, mask, Theme.key_chat_messagePanelSend, palette.accent);
            put(colors, mask, Theme.key_chat_messagePanelVoiceBackground, palette.accent);
            put(colors, mask, Theme.key_chat_messagePanelVoicePressed, palette.textOnAccent);
            put(colors, mask, Theme.key_chat_messagePanelCursor, palette.accent);
            put(colors, mask, Theme.key_chat_replyPanelLine, palette.accent);
            put(colors, mask, Theme.key_chat_replyPanelName, palette.accent);
            put(colors, mask, Theme.key_chat_messageLinkIn, palette.accent);
            put(colors, mask, Theme.key_chat_messageLinkOut, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_inLoader, palette.accent);
            put(colors, mask, Theme.key_chat_inLoaderSelected, palette.accentPressed);
            put(colors, mask, Theme.key_chat_inMediaIcon, palette.textOnAccent);
            put(colors, mask, Theme.key_chat_inMediaIconSelected, palette.textOnAccent);
            put(colors, mask, Theme.key_chat_outBubble, palette.outBubble1);
            put(colors, mask, Theme.key_chat_outBubbleSelected, palette.outBubbleSelected);
            put(colors, mask, Theme.key_chat_outBubbleGradient1, palette.outBubble1);
            put(colors, mask, Theme.key_chat_outBubbleGradient2, palette.outBubble2);
            put(colors, mask, Theme.key_chat_outBubbleGradient3, palette.outBubble3);
            put(colors, mask, Theme.key_chat_messageTextOut, palette.outTextColor);
            put(colors, mask, Theme.key_chat_outSentCheck, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outSentCheckRead, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outTimeText, VelvetColorMath.withAlpha(palette.outLinkColor, 200));
            put(colors, mask, Theme.key_chat_outTimeSelectedText, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outReplyLine, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outReplyNameText, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outFileNameText, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outLoader, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outLoaderSelected, palette.outLinkColor);
            int outMediaIcon = VelvetColorMath.deriveTextOnAccent(palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outMediaIcon, outMediaIcon);
            put(colors, mask, Theme.key_chat_outMediaIconSelected, outMediaIcon);
            put(colors, mask, Theme.key_chat_outVoiceSeekbarFill, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_outAudioSeekbarFill, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_compact_outAccent, palette.outLinkColor);
            put(colors, mask, Theme.key_chat_compact_outAccentFill, palette.outLinkColor);

            // Ensure ActionBar text & icons always maintain WCAG contrast if ActionBar was recolored from blue
            if (Theme.key_actionBarDefault >= 0 && Theme.key_actionBarDefault < mask.length && mask[Theme.key_actionBarDefault]) {
                int abColor = colors[Theme.key_actionBarDefault];
                int abText = VelvetColorMath.deriveTextOnAccent(abColor);
                put(colors, mask, Theme.key_actionBarDefaultTitle, abText);
                put(colors, mask, Theme.key_actionBarDefaultIcon, abText);
                put(colors, mask, Theme.key_actionBarDefaultSubtitle, VelvetColorMath.withAlpha(abText, 190));
            }
        }

        if (amoled) {
            put(colors, mask, Theme.key_windowBackgroundWhite, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_windowBackgroundGray, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_actionBarDefault, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_actionBarDefaultArchived, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_actionBarDefaultSubmenuBackground, 0xFF0C0D14);
            put(colors, mask, Theme.key_dialogBackground, 0xFF090A10);
            put(colors, mask, Theme.key_dialogBackgroundGray, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_chats_menuBackground, 0xFF08090E);
            put(colors, mask, Theme.key_chats_menuTopBackground, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_chat_messagePanelBackground, VelvetColorMath.COLOR_AMOLED_PANEL);
            put(colors, mask, Theme.key_chat_messagePanelShadow, 0xFF14151E);
            put(colors, mask, Theme.key_chat_inBubble, 0xFF0E0F15);
            put(colors, mask, Theme.key_chat_inBubbleSelected, 0xFF191B24);
            put(colors, mask, Theme.key_chat_wallpaper, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_chat_wallpaper_gradient_to1, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_chat_wallpaper_gradient_to2, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_chat_wallpaper_gradient_to3, VelvetColorMath.COLOR_AMOLED_BG);
            put(colors, mask, Theme.key_chat_serviceBackground, 0x9911121A);
            put(colors, mask, Theme.key_chat_serviceBackgroundSelected, 0xBB1C1E2A);
            put(colors, mask, Theme.key_graySection, VelvetColorMath.COLOR_AMOLED_SECTION);
            put(colors, mask, Theme.key_divider, VelvetColorMath.COLOR_AMOLED_DIVIDER);
            put(colors, mask, Theme.key_chat_goDownButton, VelvetColorMath.COLOR_AMOLED_SURFACE);
            put(colors, mask, Theme.key_chat_topPanelBackground, VelvetColorMath.COLOR_AMOLED_PANEL);
            put(colors, mask, Theme.key_glass_targetMainTabs, VelvetColorMath.COLOR_AMOLED_SURFACE);
            put(colors, mask, Theme.key_glass_targetMainTopPanel, VelvetColorMath.COLOR_AMOLED_SURFACE);
        }

        // Pass 4: Propagate overrides through Theme.fallbackKeys so alias keys inherit Velvet colors
        for (int key = 0; key < count; key++) {
            if (!mask[key] && !Theme.isVelvetAccentExcluded(key)) {
                int fallbackKey = Theme.getFallbackKeyForVelvet(key);
                if (fallbackKey >= 0 && fallbackKey < count && mask[fallbackKey]) {
                    colors[key] = colors[fallbackKey];
                    mask[key] = true;
                }
            }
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
        VelvetConfig.loadConfig();
        if (VelvetConfig.isThemeOverrideActive()) {
            rebuildColorTable(context);
        } else {
            overrideTable = null;
        }
    }

    /**
     * Switches Telegram's active theme polarity (Dark <-> Light) when a curated preset requests a
     * specific polarity (e.g. {@code Frost Glass} -> Light Mode, {@code Obsidian Pearl} -> Dark Mode).
     * Returns {@code true} if a full theme switch was triggered (which itself rebuilds Velvet colors).
     */
    public static boolean switchThemePolarityIfNeeded(Boolean wantDark, android.view.View anchorView) {
        if (wantDark == null) {
            return false;
        }
        try {
            boolean currentlyDark = Theme.isCurrentThemeDark();
            if (currentlyDark == wantDark) {
                return false;
            }
            Theme.ThemeInfo target = wantDark ? Theme.getCurrentNightTheme() : Theme.getCurrentTheme();
            if (target == null || target.isDark() != wantDark) {
                target = Theme.getTheme(wantDark ? "Dark Blue" : "Blue");
            }
            if (target != null && target.isDark() == wantDark) {
                syncBubbleRadiusToTelegramPrefs();
                VelvetConfig.bumpRevision();
                try {
                    GlassEngine.invalidateVelvetGlass();
                } catch (Throwable ignored) {
                }
                if (anchorView != null) {
                    Theme.switchThemeWithReveal(target, false, -1, anchorView);
                } else {
                    Theme.applyTheme(target, true, wantDark);
                }
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * Applies current VelvetConfig theme, blur, and geometry settings and refreshes all visible UI live.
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
            Theme.applyChatServiceMessageColor();
            ThemeBind.updateAll();
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewWallpapper);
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
