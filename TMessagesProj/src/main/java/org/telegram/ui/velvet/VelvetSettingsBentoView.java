package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.velvet.VelvetColorMath;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.messenger.velvet.VelvetGlassHelper;
import org.telegram.messenger.velvet.VelvetThemeEngine;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * VelvetGram Studio Pro Glass Bento Card rendered at the top of SettingsActivity.
 * Shows the VelvetGram wordmark, active theme preset badge, 1-tap Ghost Mode status pill,
 * and 3 crisp monochrome/accent quick-entry glass tiles (Design, Ghost Mode, Local Premium).
 */
public class VelvetSettingsBentoView extends FrameLayout implements Theme.Colorable {

    public interface Callbacks {
        void onOpenDesign();
        void onOpenGhost();
        void onOpenFeatures();
        void onToggleGhost();
    }

    private final Callbacks callbacks;
    private final LinearLayout cardContainer;
    private final TextView brandTitle;
    private final TextView presetPill;
    private final LinearLayout ghostSwitchPill;
    private final ImageView ghostPillIcon;
    private final TextView ghostPillLabel;

    private final LinearLayout designTile;
    private final ImageView designTileIcon;
    private final TextView designTileLabel;

    private final LinearLayout ghostTile;
    private final ImageView ghostTileIcon;
    private final TextView ghostTileLabel;

    private final LinearLayout premiumTile;
    private final ImageView premiumTileIcon;
    private final TextView premiumTileLabel;

    public VelvetSettingsBentoView(Context context, Callbacks callbacks) {
        super(context);
        this.callbacks = callbacks;
        setPadding(dp(12), dp(6), dp(12), dp(6));

        cardContainer = new LinearLayout(context) {
            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                boolean isDark = Theme.isCurrentThemeDark();
                boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
                int accent = VelvetConfig.isThemeOverrideActive()
                        ? VelvetThemeEngine.resolveEffectiveAccent(getContext(), isDark)
                        : Theme.getColor(Theme.key_chats_actionBackground);
                int fill = VelvetColorMath.computeGlassCardFill(
                        amoled ? VelvetColorMath.COLOR_AMOLED_SURFACE : (isDark ? 0xFF161822 : 0xFFFFFFFF),
                        accent, isDark, amoled, 0.82f
                );
                float r = dp(Math.min(24, Math.max(16, VelvetConfig.cardRadiusDp)));
                VelvetGlassHelper.drawGlassLensPill(canvas, 0f, 0f, getWidth(), getHeight(), r, fill, isDark, 0.90f);
            }
        };
        cardContainer.setWillNotDraw(false);
        cardContainer.setOrientation(LinearLayout.VERTICAL);
        cardContainer.setPadding(dp(14), dp(14), dp(14), dp(14));
        addView(cardContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // Top row: VelvetGram title + active preset badge + 1-tap Ghost Mode status pill
        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        cardContainer.addView(topRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        LinearLayout titleCol = new LinearLayout(context);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        topRow.addView(titleCol, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));

        brandTitle = new TextView(context);
        brandTitle.setText("VelvetGram");
        brandTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        brandTitle.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        brandTitle.setSingleLine(true);
        brandTitle.setEllipsize(TextUtils.TruncateAt.END);
        titleCol.addView(brandTitle, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        presetPill = new TextView(context);
        presetPill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        presetPill.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        presetPill.setPadding(dp(8), dp(2), dp(8), dp(2));
        presetPill.setSingleLine(true);
        presetPill.setEllipsize(TextUtils.TruncateAt.END);
        titleCol.addView(presetPill, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));

        ghostSwitchPill = new LinearLayout(context);
        ghostSwitchPill.setOrientation(LinearLayout.HORIZONTAL);
        ghostSwitchPill.setGravity(Gravity.CENTER_VERTICAL);
        ghostSwitchPill.setPadding(dp(10), dp(7), dp(12), dp(7));
        ghostSwitchPill.setOnClickListener(v -> {
            if (this.callbacks != null) {
                this.callbacks.onToggleGhost();
            }
            updateColors();
        });
        topRow.addView(ghostSwitchPill, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 8, 0, 0, 0));

        ghostPillIcon = new ImageView(context);
        ghostPillIcon.setImageResource(R.drawable.msg_stories_stealth);
        ghostSwitchPill.addView(ghostPillIcon, LayoutHelper.createLinear(16, 16, 0, 0, 6, 0));

        ghostPillLabel = new TextView(context);
        ghostPillLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        ghostPillLabel.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        ghostPillLabel.setSingleLine(true);
        ghostSwitchPill.addView(ghostPillLabel, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        // Bottom row: 3 tactile glass quick-entry tiles
        LinearLayout tilesRow = new LinearLayout(context);
        tilesRow.setOrientation(LinearLayout.HORIZONTAL);
        cardContainer.addView(tilesRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        designTile = createTile(context, R.drawable.settings_chat, v -> {
            if (this.callbacks != null) this.callbacks.onOpenDesign();
        });
        designTileIcon = (ImageView) designTile.getChildAt(0);
        designTileLabel = (TextView) designTile.getChildAt(1);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(8);
        tilesRow.addView(designTile, lp1);

        ghostTile = createTile(context, R.drawable.msg_stories_stealth, v -> {
            if (this.callbacks != null) this.callbacks.onOpenGhost();
        });
        ghostTileIcon = (ImageView) ghostTile.getChildAt(0);
        ghostTileLabel = (TextView) ghostTile.getChildAt(1);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
        lp2.rightMargin = dp(8);
        tilesRow.addView(ghostTile, lp2);

        premiumTile = createTile(context, R.drawable.settings_premium, v -> {
            if (this.callbacks != null) this.callbacks.onOpenFeatures();
        });
        premiumTileIcon = (ImageView) premiumTile.getChildAt(0);
        premiumTileLabel = (TextView) premiumTile.getChildAt(1);
        tilesRow.addView(premiumTile, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));

        updateColors();
    }

    private LinearLayout createTile(Context context, int iconRes, OnClickListener listener) {
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(dp(8), dp(12), dp(8), dp(11));
        tile.setOnClickListener(listener);

        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        tile.addView(icon, LayoutHelper.createLinear(22, 22, 0, 0, 0, 6));

        TextView label = new TextView(context);
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        label.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER);
        tile.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return tile;
    }

    private String resolvePresetName() {
        switch (VelvetConfig.designPreset) {
            case VelvetConfig.PRESET_AMOLED_PEARL:
                return LocaleController.getString(R.string.VelvetPresetAmoledPearl);
            case VelvetConfig.PRESET_VELVET_NOIR:
                return LocaleController.getString(R.string.VelvetPresetNoir);
            case VelvetConfig.PRESET_MIDNIGHT_SAPPHIRE:
                return LocaleController.getString(R.string.VelvetPresetSapphire);
            case VelvetConfig.PRESET_EMERALD_OBSIDIAN:
                return LocaleController.getString(R.string.VelvetPresetEmerald);
            case VelvetConfig.PRESET_FROST_GLASS:
                return LocaleController.getString(R.string.VelvetPresetFrost);
            case VelvetConfig.PRESET_MATERIAL_YOU:
                return LocaleController.getString(R.string.VelvetPresetMaterialYou);
            case VelvetConfig.PRESET_STOCK:
                return LocaleController.getString(R.string.VelvetPresetStock);
            case VelvetConfig.PRESET_AMETHYST_GLASS:
                return LocaleController.getString(R.string.VelvetPresetAmethyst);
            case VelvetConfig.PRESET_PURE_OLED_NEON:
                return LocaleController.getString(R.string.VelvetPresetOled);
            case VelvetConfig.PRESET_MINIMAL_SOFT:
                return LocaleController.getString(R.string.VelvetPresetMinimal);
            default:
                return VelvetColorMath.toHexString(VelvetConfig.customAccentColor);
        }
    }

    @Override
    public void updateColors() {
        boolean isDark = Theme.isCurrentThemeDark();
        int primaryText = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int accent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.resolveEffectiveAccent(getContext(), isDark)
                : Theme.getColor(Theme.key_chats_actionBackground);
        int onAccent = VelvetColorMath.deriveTextOnAccent(accent);

        brandTitle.setTextColor(primaryText);
        presetPill.setText(resolvePresetName());
        presetPill.setTextColor(accent);
        GradientDrawable presetBg = new GradientDrawable();
        presetBg.setCornerRadius(dp(9));
        presetBg.setColor(VelvetColorMath.withAlpha(accent, isDark ? 34 : 24));
        presetBg.setStroke(dp(0.8f), VelvetColorMath.withAlpha(accent, isDark ? 76 : 56));
        presetPill.setBackground(presetBg);

        boolean ghostOn = VelvetConfig.ghostModeEnabled;
        ghostPillLabel.setText(LocaleController.getString(ghostOn ? R.string.VelvetBentoGhostOn : R.string.VelvetBentoGhostOff));
        GradientDrawable ghostBg = new GradientDrawable();
        ghostBg.setCornerRadius(dp(16));
        if (ghostOn) {
            ghostBg.setColor(accent);
            ghostBg.setStroke(dp(1), 0x48FFFFFF);
            ghostPillLabel.setTextColor(onAccent);
            ghostPillIcon.setColorFilter(new PorterDuffColorFilter(onAccent, PorterDuff.Mode.SRC_IN));
        } else {
            ghostBg.setColor(isDark ? 0x16FFFFFF : 0x10000000);
            ghostBg.setStroke(dp(0.9f), isDark ? 0x2CFFFFFF : 0x1E000000);
            ghostPillLabel.setTextColor(primaryText);
            ghostPillIcon.setColorFilter(new PorterDuffColorFilter(primaryText, PorterDuff.Mode.SRC_IN));
        }
        ghostSwitchPill.setBackground(ghostBg);

        designTileLabel.setText(LocaleController.getString(R.string.VelvetBentoDesign));
        ghostTileLabel.setText(LocaleController.getString(R.string.VelvetBentoGhost));
        premiumTileLabel.setText(LocaleController.getString(R.string.VelvetBentoPremium));

        styleTile(designTile, designTileIcon, designTileLabel, accent, primaryText, isDark, false);
        styleTile(ghostTile, ghostTileIcon, ghostTileLabel, accent, primaryText, isDark, ghostOn);
        styleTile(premiumTile, premiumTileIcon, premiumTileLabel, accent, primaryText, isDark, false);

        cardContainer.invalidate();
    }

    private void styleTile(LinearLayout tile, ImageView icon, TextView label, int accent, int primaryText, boolean isDark, boolean highlight) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        if (highlight) {
            bg.setColor(VelvetColorMath.withAlpha(accent, isDark ? 36 : 26));
            bg.setStroke(dp(0.95f), VelvetColorMath.withAlpha(accent, isDark ? 120 : 90));
        } else {
            bg.setColor(isDark ? 0x14FFFFFF : 0x0D000000);
            bg.setStroke(dp(0.85f), isDark ? 0x24FFFFFF : 0x18000000);
        }
        tile.setBackground(bg);

        int glyphColor = highlight ? accent : (VelvetColorMath.isMonochrome(accent)
                ? (isDark ? 0xFFE8ECF4 : 0xFF1E2230)
                : VelvetColorMath.blend(primaryText, accent, 0.35f));
        icon.setColorFilter(new PorterDuffColorFilter(glyphColor, PorterDuff.Mode.SRC_IN));
        label.setTextColor(primaryText);
    }
}
