package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.velvet.VelvetAnimationEngine;
import org.telegram.messenger.velvet.VelvetColorMath;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.messenger.velvet.VelvetRadiusHelper;
import org.telegram.messenger.velvet.VelvetThemeEngine;
import org.telegram.ui.ActionBar.Theme;

/**
 * Live interactive Telegram x iPhone Liquid Glass preview card displayed at the top of
 * VelvetGram Design settings. Mirrors the detached 3-island glass chat header, frosted date pill,
 * translucent glass incoming bubble, Velvet gradient outgoing bubble with top specular highlight,
 * floating glass composer pill, and detached gradient send button in real time.
 */
public class VelvetPreviewView extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint islandRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glassFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint onlineDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inputPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fabPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint headerTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint headerSubPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint datePillPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint subTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarLetterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cardRect = new RectF();
    private final RectF backIslandRect = new RectF();
    private final RectF profileIslandRect = new RectF();
    private final RectF menuIslandRect = new RectF();
    private final RectF avatarRect = new RectF();
    private final RectF datePillRect = new RectF();
    private final RectF inBubbleRect = new RectF();
    private final RectF outBubbleRect = new RectF();
    private final RectF inputRect = new RectF();
    private final RectF fabRect = new RectF();
    private final Path cardClipPath = new Path();
    private final Path sendArrowPath = new Path();
    private final Path backArrowPath = new Path();

    private String previewIncoming = "";
    private String previewOutgoing = "";
    private String previewHint = "";
    private String previewDateLabel = "";
    private String previewStatusLabel = "";

    private CharSequence ellipsizedIncoming = "";
    private CharSequence ellipsizedOutgoing = "";
    private CharSequence ellipsizedHint = "";
    private int cachedLayoutW = -1;
    private int cachedLayoutH = -1;

    private int cachedW = -1;
    private int cachedH = -1;
    private int cachedAccent;
    private int cachedOut1;
    private int cachedOut2;
    private boolean cachedDark;
    private boolean cachedAmoled;
    private boolean cachedBlur;
    private boolean cachedLiquidGlass;
    private int cachedBlurIntensity = -1;
    private RadialGradient cachedOrb1;
    private RadialGradient cachedOrb2;
    private LinearGradient cachedCardRim;
    private LinearGradient cachedIslandRim;
    private LinearGradient cachedInBubbleRim;
    private LinearGradient cachedOutBubbleRim;
    private LinearGradient cachedAvatarGradient;
    private LinearGradient cachedOutGradient;
    private LinearGradient cachedOutGlossGradient;
    private LinearGradient cachedFabGradient;

    public VelvetPreviewView(Context context) {
        super(context);
        setWillNotDraw(false);
        setClickable(true);
        setFocusable(true);

        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(dpf2(1.1f));

        islandRimPaint.setStyle(Paint.Style.STROKE);
        islandRimPaint.setStrokeWidth(dpf2(1f));

        iconStrokePaint.setStyle(Paint.Style.STROKE);
        iconStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        iconStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        iconStrokePaint.setStrokeWidth(dpf2(1.6f));

        headerTitlePaint.setTextSize(dp(12.5f));
        headerTitlePaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        headerSubPaint.setTextSize(dp(10f));

        datePillPaint.setTextSize(dp(10.5f));
        datePillPaint.setTextAlign(Paint.Align.CENTER);
        datePillPaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        textPaint.setTextSize(dp(12.5f));
        textPaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        subTextPaint.setTextSize(dp(11.5f));

        avatarLetterPaint.setTextSize(dp(11.5f));
        avatarLetterPaint.setTextAlign(Paint.Align.CENTER);
        avatarLetterPaint.setTypeface(Typeface.DEFAULT_BOLD);

        refreshLocalizedStrings();

        setOnClickListener(v -> VelvetAnimationEngine.animateSendBounce(this, null));
    }

    private void refreshLocalizedStrings() {
        String incoming = nonNull(LocaleController.getString(R.string.VelvetPreviewIncoming));
        String outgoing = nonNull(LocaleController.getString(R.string.VelvetPreviewOutgoing));
        String hint = nonNull(LocaleController.getString(R.string.VelvetPreviewTapHint));
        String dateLabel = nonNull(LocaleController.getString(R.string.VelvetPreviewToday));
        if (dateLabel.isEmpty()) {
            dateLabel = "Today";
        }
        String statusLabel = nonNull(LocaleController.getString(R.string.Lately));
        if (statusLabel.isEmpty()) {
            statusLabel = "last seen recently";
        }
        if (!incoming.equals(previewIncoming)
                || !outgoing.equals(previewOutgoing)
                || !hint.equals(previewHint)
                || !dateLabel.equals(previewDateLabel)
                || !statusLabel.equals(previewStatusLabel)) {
            previewIncoming = incoming;
            previewOutgoing = outgoing;
            previewHint = hint;
            previewDateLabel = dateLabel;
            previewStatusLabel = statusLabel;
            cachedLayoutW = -1;
            cachedLayoutH = -1;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        refreshLocalizedStrings();
    }

    @Override
    protected void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        refreshLocalizedStrings();
        cachedLayoutW = -1;
        cachedLayoutH = -1;
        invalidate();
    }

    private static String nonNull(String value) {
        return value != null ? value : "";
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(dp(266), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getMeasuredWidth();
        int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        boolean isDark = Theme.isCurrentThemeDark();
        boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
        boolean glassActive = VelvetConfig.isLiquidGlassActive();
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        int effectiveAccent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.resolveEffectiveAccent(getContext(), isDark)
                : Theme.getColor(Theme.key_chats_actionBackground);
        VelvetColorMath.VelvetPalette palette = VelvetColorMath.computePalette(effectiveAccent, isDark, amoled);

        int padX = dp(12);
        int padTop = dp(10);
        int padBottom = dp(6);
        cardRect.set(padX, padTop, Math.max(padX, w - padX), Math.max(padTop, h - padBottom));
        float cardRadius = Math.min(Math.min(cardRect.width(), cardRect.height()) / 2f, dp(VelvetConfig.cardRadiusDp));

        float cardInnerPad = dp(12);
        float bubbleTextPadX = dp(13);
        float hintPadX = dp(14);
        float headerH = dp(34);
        float avatarSize = dp(24);
        float fabSize = dp(38);

        if (cachedLayoutW != w || cachedLayoutH != h) {
            cachedLayoutW = w;
            cachedLayoutH = h;

            float headerTop = cardRect.top + cardInnerPad;
            float backW = headerH;
            backIslandRect.set(cardRect.left + cardInnerPad, headerTop, cardRect.left + cardInnerPad + backW, headerTop + headerH);

            float menuW = dp(52);
            menuIslandRect.set(cardRect.right - cardInnerPad - menuW, headerTop, cardRect.right - cardInnerPad, headerTop + headerH);

            float profLeft = backIslandRect.right + dp(8);
            float profRight = Math.max(profLeft + dp(96), menuIslandRect.left - dp(8));
            profileIslandRect.set(profLeft, headerTop, profRight, headerTop + headerH);

            float avLeft = profileIslandRect.left + dp(6);
            float avTop = profileIslandRect.centerY() - avatarSize / 2f;
            avatarRect.set(avLeft, avTop, avLeft + avatarSize, avTop + avatarSize);

            // Floating date pill centered beneath header
            float dateW = Math.max(dp(58), datePillPaint.measureText(previewDateLabel) + dp(22));
            float dateTop = backIslandRect.bottom + dp(10);
            float dateH = dp(21);
            datePillRect.set(cardRect.centerX() - dateW / 2f, dateTop, cardRect.centerX() + dateW / 2f, dateTop + dateH);

            // Incoming bubble
            float inLeft = cardRect.left + cardInnerPad;
            float inTop = datePillRect.bottom + dp(10);
            float inHeight = dp(36);
            float inMaxWidth = Math.max(0f, cardRect.width() - cardInnerPad * 2f - dp(28));
            float inWidth = VelvetRadiusHelper.computeClampedBubbleWidth(
                    textPaint.measureText(previewIncoming),
                    bubbleTextPadX,
                    dp(96),
                    inMaxWidth
            );
            inBubbleRect.set(inLeft, inTop, inLeft + inWidth, inTop + inHeight);
            float inTextAvail = VelvetRadiusHelper.computeAvailableTextWidth(inBubbleRect.width(), bubbleTextPadX);
            ellipsizedIncoming = TextUtils.ellipsize(previewIncoming, textPaint, inTextAvail, TextUtils.TruncateAt.END);

            // Outgoing bubble
            float outHeight = dp(36);
            float outRight = cardRect.right - cardInnerPad;
            float outTop = inBubbleRect.bottom + dp(8);
            float outMaxWidth = Math.max(0f, cardRect.width() - cardInnerPad * 2f - dp(24));
            float outWidth = VelvetRadiusHelper.computeClampedBubbleWidth(
                    textPaint.measureText(previewOutgoing),
                    bubbleTextPadX,
                    dp(96),
                    outMaxWidth
            );
            outBubbleRect.set(outRight - outWidth, outTop, outRight, outTop + outHeight);
            float outTextAvail = VelvetRadiusHelper.computeAvailableTextWidth(outBubbleRect.width(), bubbleTextPadX);
            ellipsizedOutgoing = TextUtils.ellipsize(previewOutgoing, textPaint, outTextAvail, TextUtils.TruncateAt.END);

            // Bottom composer row
            float bottomY = cardRect.bottom - cardInnerPad;
            fabRect.set(cardRect.right - cardInnerPad - fabSize, bottomY - fabSize, cardRect.right - cardInnerPad, bottomY);
            float inputRight = Math.max(cardRect.left + cardInnerPad, fabRect.left - dp(8));
            inputRect.set(cardRect.left + cardInnerPad, bottomY - fabSize, inputRight, bottomY);
            float hintAvail = VelvetRadiusHelper.computeAvailableTextWidth(inputRect.width(), hintPadX);
            ellipsizedHint = TextUtils.ellipsize(previewHint, subTextPaint, hintAvail, TextUtils.TruncateAt.END);
        }

        boolean needShaders = cachedW != w || cachedH != h
                || cachedAccent != palette.accent
                || cachedOut1 != palette.outBubble1
                || cachedOut2 != palette.outBubble2
                || cachedDark != isDark
                || cachedAmoled != amoled
                || cachedBlur != VelvetConfig.frostedBlurEnabled
                || cachedLiquidGlass != VelvetConfig.liquidGlassEnabled
                || cachedBlurIntensity != VelvetConfig.blurIntensity;

        if (needShaders) {
            cachedW = w;
            cachedH = h;
            cachedAccent = palette.accent;
            cachedOut1 = palette.outBubble1;
            cachedOut2 = palette.outBubble2;
            cachedDark = isDark;
            cachedAmoled = amoled;
            cachedBlur = VelvetConfig.frostedBlurEnabled;
            cachedLiquidGlass = VelvetConfig.liquidGlassEnabled;
            cachedBlurIntensity = VelvetConfig.blurIntensity;

            if (VelvetConfig.frostedBlurEnabled) {
                boolean mono = VelvetColorMath.isMonochrome(palette.accent);
                int orb1Alpha = Math.round((isDark ? (amoled ? (mono ? 22 : 34) : 64) : 40) * intensity);
                cachedOrb1 = new RadialGradient(
                        cardRect.left + cardRect.width() * 0.24f,
                        cardRect.top + cardRect.height() * 0.22f,
                        Math.max(1f, cardRect.width() * 0.48f),
                        VelvetColorMath.withAlpha(palette.accent, orb1Alpha),
                        VelvetColorMath.withAlpha(palette.accent, 0),
                        Shader.TileMode.CLAMP
                );
                int secondaryOrb = mono
                        ? (isDark ? 0xFFCBD5E1 : 0xFF94A3B8)
                        : VelvetColorMath.shiftGradientTone(palette.accent, false);
                int orb2Alpha = Math.round((isDark ? (amoled ? (mono ? 16 : 26) : 52) : 30) * intensity);
                cachedOrb2 = new RadialGradient(
                        cardRect.right - cardRect.width() * 0.16f,
                        cardRect.bottom - cardRect.height() * 0.20f,
                        Math.max(1f, cardRect.width() * 0.46f),
                        VelvetColorMath.withAlpha(secondaryOrb, orb2Alpha),
                        VelvetColorMath.withAlpha(secondaryOrb, 0),
                        Shader.TileMode.CLAMP
                );
            } else {
                cachedOrb1 = null;
                cachedOrb2 = null;
            }

            int rimTop = glassActive
                    ? VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(52 + 44 * intensity) : 180)
                    : VelvetColorMath.withAlpha(isDark ? 0xFFFFFFFF : palette.accent, 34);
            int rimBot = VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 14 : 50);
            cachedCardRim = new LinearGradient(0f, cardRect.top, 0f, cardRect.bottom, rimTop, rimBot, Shader.TileMode.CLAMP);

            int islandTop = VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(58 + 44 * intensity) : 210);
            int islandBot = VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 16 : 64);
            cachedIslandRim = new LinearGradient(0f, backIslandRect.top, 0f, backIslandRect.bottom, islandTop, islandBot, Shader.TileMode.CLAMP);

            cachedInBubbleRim = new LinearGradient(
                    0f, inBubbleRect.top, 0f, inBubbleRect.bottom,
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(58 + 38 * intensity) : 185),
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 14 : 45),
                    Shader.TileMode.CLAMP
            );
            cachedOutBubbleRim = new LinearGradient(
                    0f, outBubbleRect.top, 0f, outBubbleRect.bottom,
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(72 + 40 * intensity) : 130),
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 12 : 24),
                    Shader.TileMode.CLAMP
            );

            int fabSecond = VelvetColorMath.isMonochrome(palette.accent)
                    ? VelvetColorMath.blend(palette.accent, isDark ? 0xFF94A3B8 : 0xFFCBD5E1, 0.24f)
                    : VelvetColorMath.shiftGradientTone(palette.accent, false);
            cachedAvatarGradient = new LinearGradient(
                    avatarRect.left, avatarRect.top,
                    avatarRect.right, avatarRect.bottom,
                    palette.accent,
                    fabSecond,
                    Shader.TileMode.CLAMP
            );
            int outTopStop;
            int outBotStop;
            if (glassActive) {
                int[] glassOut = VelvetColorMath.computeGlassBubbleOutStops(palette.accent, isDark, amoled, intensity);
                outTopStop = glassOut[0];
                outBotStop = glassOut[1];
            } else {
                outTopStop = palette.outBubble1;
                outBotStop = palette.outBubble2;
            }
            cachedOutGradient = new LinearGradient(
                    outBubbleRect.left, outBubbleRect.top,
                    outBubbleRect.right, outBubbleRect.bottom,
                    outTopStop,
                    outBotStop,
                    Shader.TileMode.CLAMP
            );
            int outGlossAlpha = Math.round(isDark ? 30 + 26 * intensity : 52 + 28 * intensity);
            cachedOutGlossGradient = new LinearGradient(
                    0f, outBubbleRect.top,
                    0f, outBubbleRect.top + outBubbleRect.height() * 0.56f,
                    VelvetColorMath.withAlpha(0xFFFFFFFF, outGlossAlpha),
                    0x00FFFFFF,
                    Shader.TileMode.CLAMP
            );
            cachedFabGradient = new LinearGradient(
                    fabRect.left, fabRect.top,
                    fabRect.right, fabRect.bottom,
                    palette.accent,
                    fabSecond,
                    Shader.TileMode.CLAMP
            );
        }

        // 1. Obsidian wallpaper preview card with ambient nebula glow
        int cardBg = amoled ? VelvetColorMath.COLOR_AMOLED_BG : (isDark ? 0xFF0C0D16 : 0xFFECEFF8);
        cardPaint.setColor(cardBg);
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint);

        canvas.save();
        cardClipPath.rewind();
        cardClipPath.addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW);
        canvas.clipPath(cardClipPath);
        if (cachedOrb1 != null) {
            auraPaint.setShader(cachedOrb1);
            canvas.drawRect(cardRect, auraPaint);
        }
        if (cachedOrb2 != null) {
            auraPaint.setShader(cachedOrb2);
            canvas.drawRect(cardRect, auraPaint);
        }
        auraPaint.setShader(null);
        canvas.restore();

        rimPaint.setShader(cachedCardRim);
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, rimPaint);

        // 2. Detached 3-island Liquid Glass chat header
        int islandFill = isDark
                ? VelvetColorMath.withAlpha(amoled ? 0xFF131420 : 0xFF1D1E2E, glassActive ? Math.round(170 + 36 * (1f - intensity)) : 225)
                : VelvetColorMath.withAlpha(0xFFFFFFFF, glassActive ? 205 : 240);
        glassFillPaint.setColor(islandFill);
        islandRimPaint.setShader(cachedIslandRim);
        float pillRad = headerH / 2f;

        // Left back glass circle
        canvas.drawRoundRect(backIslandRect, pillRad, pillRad, glassFillPaint);
        canvas.drawRoundRect(backIslandRect, pillRad, pillRad, islandRimPaint);
        iconStrokePaint.setColor(isDark ? 0xFFEAEBF4 : 0xFF1E2230);
        float bcx = backIslandRect.centerX();
        float bcy = backIslandRect.centerY();
        backArrowPath.rewind();
        backArrowPath.moveTo(bcx + dp(1.5f), bcy - dp(4.5f));
        backArrowPath.lineTo(bcx - dp(3.5f), bcy);
        backArrowPath.lineTo(bcx + dp(1.5f), bcy + dp(4.5f));
        canvas.drawPath(backArrowPath, iconStrokePaint);
        canvas.drawLine(bcx - dp(3f), bcy, bcx + dp(5f), bcy, iconStrokePaint);

        // Center floating profile glass pill
        canvas.drawRoundRect(profileIslandRect, pillRad, pillRad, glassFillPaint);
        canvas.drawRoundRect(profileIslandRect, pillRad, pillRad, islandRimPaint);

        float avatarRad = VelvetRadiusHelper.computeProportionalAvatarRadius(
                VelvetConfig.avatarRadiusDp,
                Math.round(avatarSize / 2f)
        );
        avatarPaint.setShader(cachedAvatarGradient);
        canvas.drawRoundRect(avatarRect, avatarRad, avatarRad, avatarPaint);
        avatarLetterPaint.setColor(palette.textOnAccent);
        float avBaseline = avatarRect.centerY() - (avatarLetterPaint.descent() + avatarLetterPaint.ascent()) / 2f;
        canvas.drawText("VG", avatarRect.centerX(), avBaseline, avatarLetterPaint);

        // Tiny online green dot on avatar corner
        onlineDotPaint.setColor(0xFF10B981);
        canvas.drawCircle(avatarRect.right - dp(2), avatarRect.bottom - dp(2), dp(3.2f), onlineDotPaint);

        // Header name + status
        float textX = avatarRect.right + dp(8);
        headerTitlePaint.setColor(isDark ? 0xFFF5F5FA : 0xFF161822);
        headerSubPaint.setColor(isDark ? 0xFF8E92A8 : 0xFF646980);
        canvas.drawText("VelvetGram", textX, profileIslandRect.centerY() - dp(1.5f), headerTitlePaint);
        float subAvail = Math.max(0f, profileIslandRect.right - dp(10) - textX);
        CharSequence subText = TextUtils.ellipsize(previewStatusLabel, headerSubPaint, subAvail, TextUtils.TruncateAt.END);
        canvas.drawText(subText, 0, subText.length(), textX, profileIslandRect.centerY() + dp(9.5f), headerSubPaint);

        // Right floating menu glass pill (3 dots + mini accent sparkle)
        canvas.drawRoundRect(menuIslandRect, pillRad, pillRad, glassFillPaint);
        canvas.drawRoundRect(menuIslandRect, pillRad, pillRad, islandRimPaint);
        onlineDotPaint.setColor(isDark ? 0xFFDDE0F0 : 0xFF2B2F42);
        float mx1 = menuIslandRect.left + dp(17);
        float mcy = menuIslandRect.centerY();
        canvas.drawCircle(mx1, mcy, dp(2.2f), onlineDotPaint);
        canvas.drawCircle(mx1 + dp(14), mcy - dp(4.5f), dp(1.4f), onlineDotPaint);
        canvas.drawCircle(mx1 + dp(14), mcy, dp(1.4f), onlineDotPaint);
        canvas.drawCircle(mx1 + dp(14), mcy + dp(4.5f), dp(1.4f), onlineDotPaint);

        // 3. Floating Liquid Glass date pill
        glassFillPaint.setColor(isDark ? 0x24FFFFFF : 0x22101524);
        canvas.drawRoundRect(datePillRect, datePillRect.height() / 2f, datePillRect.height() / 2f, glassFillPaint);
        rimPaint.setShader(null);
        rimPaint.setColor(isDark ? 0x2EFFFFFF : 0x38FFFFFF);
        canvas.drawRoundRect(datePillRect, datePillRect.height() / 2f, datePillRect.height() / 2f, rimPaint);
        datePillPaint.setColor(isDark ? 0xDDE6E8F6 : 0xDD222638);
        canvas.drawText(previewDateLabel, datePillRect.centerX(), datePillRect.centerY() - (datePillPaint.descent() + datePillPaint.ascent()) / 2f, datePillPaint);

        // 4. Frosted Liquid Glass incoming bubble (live bubbleRadiusDp)
        float bubbleRad = dp(VelvetConfig.bubbleRadiusDp);
        float inBubbleRad = Math.min(inBubbleRect.height() / 2f, bubbleRad);
        int inFill = glassActive
                ? VelvetColorMath.computeGlassBubbleInFill(isDark ? 0xFF1A1B28 : 0xFFFFFFFF, palette.accent, isDark, amoled, intensity)
                : (amoled ? VelvetColorMath.COLOR_AMOLED_IN_BUBBLE : (isDark ? 0xFF222433 : 0xFFFFFFFF));
        inBubblePaint.setColor(inFill);
        canvas.drawRoundRect(inBubbleRect, inBubbleRad, inBubbleRad, inBubblePaint);
        if (glassActive) {
            rimPaint.setShader(cachedInBubbleRim);
            canvas.drawRoundRect(inBubbleRect, inBubbleRad, inBubbleRad, rimPaint);
            rimPaint.setShader(null);
        }
        textPaint.setColor(isDark ? 0xFFF2F3FA : 0xFF181924);
        if (ellipsizedIncoming.length() > 0) {
            canvas.drawText(
                    ellipsizedIncoming, 0, ellipsizedIncoming.length(),
                    inBubbleRect.left + bubbleTextPadX,
                    inBubbleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
                    textPaint
            );
        }

        // 5. True Liquid Glass outgoing bubble with crisp top caustic sheen & luminous rim
        float outBubbleRad = Math.min(outBubbleRect.height() / 2f, bubbleRad);
        outBubblePaint.setShader(cachedOutGradient);
        canvas.drawRoundRect(outBubbleRect, outBubbleRad, outBubbleRad, outBubblePaint);
        if (glassActive) {
            // Smooth top inner caustic glass sheen inside outgoing bubble (no hard cutoff seam)
            glassFillPaint.setShader(cachedOutGlossGradient);
            canvas.drawRoundRect(outBubbleRect, outBubbleRad, outBubbleRad, glassFillPaint);
            glassFillPaint.setShader(null);

            rimPaint.setShader(cachedOutBubbleRim);
            canvas.drawRoundRect(outBubbleRect, outBubbleRad, outBubbleRad, rimPaint);
            rimPaint.setShader(null);
        }
        textPaint.setColor(palette.outTextColor);
        if (ellipsizedOutgoing.length() > 0) {
            canvas.drawText(
                    ellipsizedOutgoing, 0, ellipsizedOutgoing.length(),
                    outBubbleRect.left + bubbleTextPadX,
                    outBubbleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
                    textPaint
            );
        }

        // 6. Floating Liquid Glass composer island + detached gradient Send button
        float fabRad = VelvetRadiusHelper.isFabCircular()
                ? fabSize / 2f
                : Math.min(fabSize / 2f, dp(VelvetConfig.fabRadiusDp) * (fabSize / dp(48)));
        fabPaint.setShader(cachedFabGradient);
        canvas.drawRoundRect(fabRect, fabRad, fabRad, fabPaint);
        if (glassActive) {
            rimPaint.setColor(0x52FFFFFF);
            canvas.drawRoundRect(fabRect, fabRad, fabRad, rimPaint);
        }

        float fcx = fabRect.centerX();
        float fcy = fabRect.centerY();
        sendArrowPath.rewind();
        sendArrowPath.moveTo(fcx - dp(5.5f), fcy - dp(5f));
        sendArrowPath.lineTo(fcx + dp(7f), fcy);
        sendArrowPath.lineTo(fcx - dp(5.5f), fcy + dp(5f));
        sendArrowPath.lineTo(fcx - dp(3f), fcy);
        sendArrowPath.close();
        avatarLetterPaint.setColor(palette.textOnAccent);
        canvas.drawPath(sendArrowPath, avatarLetterPaint);

        if (inputRect.width() > 0f) {
            float inputRad = Math.min(Math.min(inputRect.width(), fabSize) / 2f, dp(VelvetConfig.inputBarRadiusDp));
            int inputAlpha = glassActive ? Math.round(170 + 36 * (1f - intensity)) : 235;
            int inputBase = amoled ? 0xFF101018 : (isDark ? 0xFF191A28 : 0xFFFFFFFF);
            inputPaint.setColor(VelvetColorMath.withAlpha(inputBase, inputAlpha));
            canvas.drawRoundRect(inputRect, inputRad, inputRad, inputPaint);
            rimPaint.setColor(glassActive
                    ? VelvetColorMath.withAlpha(palette.accent, isDark ? 115 : 90)
                    : VelvetColorMath.withAlpha(isDark ? 0xFFFFFFFF : palette.accent, 34));
            canvas.drawRoundRect(inputRect, inputRad, inputRad, rimPaint);

            subTextPaint.setColor(isDark ? 0x99E2E6F5 : 0x88333A52);
            if (ellipsizedHint.length() > 0) {
                canvas.drawText(
                        ellipsizedHint, 0, ellipsizedHint.length(),
                        inputRect.left + hintPadX,
                        inputRect.centerY() - (subTextPaint.descent() + subTextPaint.ascent()) / 2f,
                        subTextPaint
                );
            }
        }
    }
}
