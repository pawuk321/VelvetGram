package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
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
import org.telegram.messenger.velvet.VelvetGlassHelper;
import org.telegram.messenger.velvet.VelvetRadiusHelper;
import org.telegram.messenger.velvet.VelvetThemeEngine;
import org.telegram.ui.ActionBar.Theme;

/**
 * Live interactive iPhone / iOS 26 Liquid Glass Pro stage displayed at the top of
 * VelvetGram Design Studio. Strictly zero nebula blobs — renders on pure Plane 0 canvas
 * (true #000000 AMOLED with optional 0x07FFFFFF optical micro-mesh), showing:
 * - Mini 3-island glass chat header
 * - Frosted incoming glass bubble + Liquid Glass reaction pills
 * - Outgoing Liquid Glass bubble with frosted inner reply quote
 * - Detached floating glass composer pill + sculpted Send orb
 */
public class VelvetPreviewView extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint islandRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glassFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inputPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fabPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint quoteBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint headerTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint headerSubPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint reactionPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint quoteTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint quoteBodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint subTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarLetterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cardRect = new RectF();
    private final RectF backIslandRect = new RectF();
    private final RectF profileIslandRect = new RectF();
    private final RectF menuIslandRect = new RectF();
    private final RectF avatarRect = new RectF();
    private final RectF inBubbleRect = new RectF();
    private final RectF react1Rect = new RectF();
    private final RectF react2Rect = new RectF();
    private final RectF outBubbleRect = new RectF();
    private final RectF quoteRect = new RectF();
    private final RectF quoteBarRect = new RectF();
    private final RectF inputRect = new RectF();
    private final RectF fabRect = new RectF();
    private final Path cardClipPath = new Path();
    private final Path sendArrowPath = new Path();
    private final Path backArrowPath = new Path();
    private final Path starPath = new Path();

    private String previewIncoming = "";
    private String previewOutgoing = "";
    private String previewHint = "";
    private String previewStatusLabel = "";
    private String previewQuoteAuthor = "";
    private String previewQuoteText = "";

    private CharSequence ellipsizedIncoming = "";
    private CharSequence ellipsizedOutgoing = "";
    private CharSequence ellipsizedQuote = "";
    private CharSequence ellipsizedHint = "";
    private CharSequence ellipsizedStatus = "";
    private int cachedLayoutW = -1;
    private int cachedLayoutH = -1;

    private VelvetColorMath.VelvetPalette cachedPalette;
    private int cachedPaletteRawAccent;
    private boolean cachedPaletteDark;
    private boolean cachedPaletteAmoled;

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
        rimPaint.setStrokeWidth(dpf2(1f));

        islandRimPaint.setStyle(Paint.Style.STROKE);
        islandRimPaint.setStrokeWidth(dpf2(0.95f));

        iconStrokePaint.setStyle(Paint.Style.STROKE);
        iconStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        iconStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        iconStrokePaint.setStrokeWidth(dpf2(1.55f));

        headerTitlePaint.setTextSize(dp(12.5f));
        headerTitlePaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        headerSubPaint.setTextSize(dp(10f));

        reactionPaint.setTextSize(dp(10.5f));
        reactionPaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        quoteTitlePaint.setTextSize(dp(10f));
        quoteTitlePaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        quoteBodyPaint.setTextSize(dp(10f));

        textPaint.setTextSize(dp(12.2f));
        textPaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        subTextPaint.setTextSize(dp(11.5f));

        avatarLetterPaint.setTextSize(dp(11f));
        avatarLetterPaint.setTextAlign(Paint.Align.CENTER);
        avatarLetterPaint.setTypeface(Typeface.DEFAULT_BOLD);

        refreshLocalizedStrings();

        setOnClickListener(v -> VelvetAnimationEngine.animateSendBounce(this, null));
    }

    private void refreshLocalizedStrings() {
        String incoming = nonNull(LocaleController.getString(R.string.VelvetPreviewIncoming));
        String outgoing = nonNull(LocaleController.getString(R.string.VelvetPreviewOutgoing));
        String hint = nonNull(LocaleController.getString(R.string.VelvetPreviewTapHint));
        String statusLabel = nonNull(LocaleController.getString(R.string.Lately));
        if (statusLabel.isEmpty()) {
            statusLabel = "last seen recently";
        }
        String qAuthor = nonNull(LocaleController.getString(R.string.VelvetPreviewQuoteAuthor));
        if (qAuthor.isEmpty()) {
            qAuthor = "VelvetGram";
        }
        String qBody = nonNull(LocaleController.getString(R.string.VelvetPreviewQuoteText));
        if (qBody.isEmpty()) {
            qBody = "Optical refraction active";
        }
        if (!incoming.equals(previewIncoming)
                || !outgoing.equals(previewOutgoing)
                || !hint.equals(previewHint)
                || !statusLabel.equals(previewStatusLabel)
                || !qAuthor.equals(previewQuoteAuthor)
                || !qBody.equals(previewQuoteText)) {
            previewIncoming = incoming;
            previewOutgoing = outgoing;
            previewHint = hint;
            previewStatusLabel = statusLabel;
            previewQuoteAuthor = qAuthor;
            previewQuoteText = qBody;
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
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(dp(286), MeasureSpec.EXACTLY));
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
        if (cachedPalette == null
                || cachedPaletteRawAccent != effectiveAccent
                || cachedPaletteDark != isDark
                || cachedPaletteAmoled != amoled) {
            cachedPaletteRawAccent = effectiveAccent;
            cachedPaletteDark = isDark;
            cachedPaletteAmoled = amoled;
            cachedPalette = VelvetColorMath.computePalette(effectiveAccent, isDark, amoled);
        }
        VelvetColorMath.VelvetPalette palette = cachedPalette;

        int padX = dp(12);
        int padTop = dp(8);
        int padBottom = dp(6);
        cardRect.set(padX, padTop, Math.max(padX, w - padX), Math.max(padTop, h - padBottom));
        float cardRadius = Math.min(Math.min(cardRect.width(), cardRect.height()) / 2f, dp(VelvetConfig.cardRadiusDp));

        float cardInnerPad = dp(12);
        float bubbleTextPadX = dp(12);
        float hintPadX = dp(14);
        float headerH = dp(34);
        float avatarSize = dp(24);
        float fabSize = dp(38);

        if (cachedLayoutW != w || cachedLayoutH != h) {
            cachedLayoutW = w;
            cachedLayoutH = h;

            float headerTop = cardRect.top + cardInnerPad;
            backIslandRect.set(cardRect.left + cardInnerPad, headerTop, cardRect.left + cardInnerPad + headerH, headerTop + headerH);

            float menuW = dp(52);
            menuIslandRect.set(cardRect.right - cardInnerPad - menuW, headerTop, cardRect.right - cardInnerPad, headerTop + headerH);

            float profLeft = backIslandRect.right + dp(8);
            float profRight = Math.max(profLeft + dp(96), menuIslandRect.left - dp(8));
            profileIslandRect.set(profLeft, headerTop, profRight, headerTop + headerH);

            float avLeft = profileIslandRect.left + dp(6);
            float avTop = profileIslandRect.centerY() - avatarSize / 2f;
            avatarRect.set(avLeft, avTop, avLeft + avatarSize, avTop + avatarSize);

            float subAvail = Math.max(0f, profileIslandRect.right - dp(10) - (avatarRect.right + dp(8)));
            ellipsizedStatus = TextUtils.ellipsize(previewStatusLabel, headerSubPaint, subAvail, TextUtils.TruncateAt.END);

            // Incoming bubble
            float inLeft = cardRect.left + cardInnerPad;
            float inTop = backIslandRect.bottom + dp(12);
            float inHeight = dp(34);
            float inMaxWidth = Math.max(0f, cardRect.width() - cardInnerPad * 2f - dp(32));
            float inWidth = VelvetRadiusHelper.computeClampedBubbleWidth(
                    textPaint.measureText(previewIncoming),
                    bubbleTextPadX,
                    dp(96),
                    inMaxWidth
            );
            inBubbleRect.set(inLeft, inTop, inLeft + inWidth, inTop + inHeight);
            float inTextAvail = VelvetRadiusHelper.computeAvailableTextWidth(inBubbleRect.width(), bubbleTextPadX);
            ellipsizedIncoming = TextUtils.ellipsize(previewIncoming, textPaint, inTextAvail, TextUtils.TruncateAt.END);

            // Mini Liquid Glass reaction pills beneath incoming bubble
            float reactTop = inBubbleRect.bottom + dp(5);
            float reactH = dp(20);
            react1Rect.set(inLeft + dp(2), reactTop, inLeft + dp(40), reactTop + reactH);
            react2Rect.set(react1Rect.right + dp(6), reactTop, react1Rect.right + dp(40), reactTop + reactH);

            // Outgoing bubble with embedded frosted reply quote
            float outHeight = dp(64);
            float outRight = cardRect.right - cardInnerPad;
            float outTop = react1Rect.bottom + dp(8);
            float outMaxWidth = Math.max(0f, cardRect.width() - cardInnerPad * 2f - dp(20));
            float textNeed = Math.max(textPaint.measureText(previewOutgoing), quoteBodyPaint.measureText(previewQuoteText) + dp(22));
            float outWidth = VelvetRadiusHelper.computeClampedBubbleWidth(textNeed, bubbleTextPadX, dp(140), outMaxWidth);
            outBubbleRect.set(outRight - outWidth, outTop, outRight, outTop + outHeight);

            quoteRect.set(outBubbleRect.left + dp(8), outBubbleRect.top + dp(7), outBubbleRect.right - dp(8), outBubbleRect.top + dp(35));
            quoteBarRect.set(quoteRect.left + dp(1), quoteRect.top + dp(3), quoteRect.left + dp(3.5f), quoteRect.bottom - dp(3));
            float qAvail = Math.max(0f, quoteRect.width() - dp(16));
            ellipsizedQuote = TextUtils.ellipsize(previewQuoteText, quoteBodyPaint, qAvail, TextUtils.TruncateAt.END);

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

            int rimTop = glassActive
                    ? VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(52 + 44 * intensity) : 180)
                    : VelvetColorMath.withAlpha(isDark ? 0xFFFFFFFF : palette.accent, 34);
            int rimBot = VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 16 : 50);
            cachedCardRim = new LinearGradient(0f, cardRect.top, 0f, cardRect.bottom, rimTop, rimBot, Shader.TileMode.CLAMP);

            int islandTop = VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(58 + 44 * intensity) : 210);
            int islandBot = VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 18 : 64);
            cachedIslandRim = new LinearGradient(0f, backIslandRect.top, 0f, backIslandRect.bottom, islandTop, islandBot, Shader.TileMode.CLAMP);

            cachedInBubbleRim = new LinearGradient(
                    0f, inBubbleRect.top, 0f, inBubbleRect.bottom,
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(58 + 38 * intensity) : 185),
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 16 : 45),
                    Shader.TileMode.CLAMP
            );
            cachedOutBubbleRim = new LinearGradient(
                    0f, outBubbleRect.top, 0f, outBubbleRect.bottom,
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? Math.round(78 + 40 * intensity) : 135),
                    VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 16 : 26),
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
            int outGlossAlpha = Math.round(isDark ? 18 + 16 * intensity : 38 + 24 * intensity);
            cachedOutGlossGradient = new LinearGradient(
                    0f, outBubbleRect.top,
                    0f, outBubbleRect.top + dp(10),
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

        // 1. Pure Plane 0 stage canvas (pure #000000 AMOLED / #07080D Obsidian / #F2F4F8 Alabaster — zero nebula blobs!)
        int cardBg = VelvetGlassHelper.resolveCanvasBackgroundColor(isDark, amoled);
        cardPaint.setColor(cardBg);
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint);

        if (isDark && amoled && VelvetConfig.chatMicroMesh && glassActive) {
            canvas.save();
            cardClipPath.rewind();
            cardClipPath.addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW);
            canvas.clipPath(cardClipPath);
            VelvetGlassHelper.drawAmoledMicroMesh(canvas, w, h);
            canvas.restore();
        }

        rimPaint.setShader(cachedCardRim);
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, rimPaint);

        // 2. Detached 3-island Liquid Glass chat header
        int islandFill = isDark
                ? VelvetColorMath.withAlpha(amoled ? 0xFF14161D : 0xFF1B1E2A, glassActive ? Math.round(166 + 26 * (1f - intensity)) : 225)
                : VelvetColorMath.withAlpha(0xFFFFFFFF, glassActive ? 210 : 242);
        glassFillPaint.setColor(islandFill);
        islandRimPaint.setShader(cachedIslandRim);
        float pillRad = headerH / 2f;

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

        dotPaint.setColor(0xFF10B981);
        canvas.drawCircle(avatarRect.right - dp(2), avatarRect.bottom - dp(2), dp(3f), dotPaint);

        float textX = avatarRect.right + dp(8);
        headerTitlePaint.setColor(isDark ? 0xFFF5F5FA : 0xFF161822);
        headerSubPaint.setColor(isDark ? 0xFF8E92A8 : 0xFF646980);
        canvas.drawText("VelvetGram", textX, profileIslandRect.centerY() - dp(1.5f), headerTitlePaint);
        if (ellipsizedStatus.length() > 0) {
            canvas.drawText(ellipsizedStatus, 0, ellipsizedStatus.length(), textX, profileIslandRect.centerY() + dp(9.5f), headerSubPaint);
        }

        canvas.drawRoundRect(menuIslandRect, pillRad, pillRad, glassFillPaint);
        canvas.drawRoundRect(menuIslandRect, pillRad, pillRad, islandRimPaint);
        dotPaint.setColor(isDark ? 0xFFDDE0F0 : 0xFF2B2F42);
        float mx1 = menuIslandRect.left + dp(17);
        float mcy = menuIslandRect.centerY();
        canvas.drawCircle(mx1, mcy, dp(2.1f), dotPaint);
        canvas.drawCircle(mx1 + dp(14), mcy - dp(4.2f), dp(1.3f), dotPaint);
        canvas.drawCircle(mx1 + dp(14), mcy, dp(1.3f), dotPaint);
        canvas.drawCircle(mx1 + dp(14), mcy + dp(4.2f), dp(1.3f), dotPaint);

        // 3. Frosted Liquid Glass incoming bubble
        float bubbleRad = dp(VelvetConfig.bubbleRadiusDp);
        float inBubbleRad = Math.min(inBubbleRect.height() / 2f, bubbleRad);
        int inFill = glassActive
                ? VelvetColorMath.computeGlassBubbleInFill(isDark ? 0xFF161822 : 0xFFFFFFFF, palette.accent, isDark, amoled, intensity)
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

        // 4. Mini Liquid Glass reaction pills (chosen accent pill + frosted neutral pill, vector star glyph — zero emoji!)
        int chosenFill = VelvetColorMath.withAlpha(palette.accent, isDark ? 210 : 225);
        int chosenFg = VelvetColorMath.deriveTextOnAccent(palette.accent);
        VelvetGlassHelper.drawGlassLensPill(canvas, react1Rect.left, react1Rect.top, react1Rect.right, react1Rect.bottom,
                react1Rect.height() * 0.5f, chosenFill, isDark, 0.90f);
        drawMiniStar(canvas, react1Rect.left + dp(11), react1Rect.centerY(), dp(4.2f), chosenFg);
        reactionPaint.setColor(chosenFg);
        canvas.drawText("3", react1Rect.left + dp(20), react1Rect.centerY() - (reactionPaint.descent() + reactionPaint.ascent()) / 2f, reactionPaint);

        int neutralFill = isDark ? 0x24FFFFFF : 0xCCFFFFFF;
        int neutralFg = isDark ? 0xFFE2E8F0 : 0xFF334155;
        VelvetGlassHelper.drawGlassLensPill(canvas, react2Rect.left, react2Rect.top, react2Rect.right, react2Rect.bottom,
                react2Rect.height() * 0.5f, neutralFill, isDark, 0.65f);
        dotPaint.setColor(palette.accent);
        canvas.drawCircle(react2Rect.left + dp(11), react2Rect.centerY(), dp(3f), dotPaint);
        reactionPaint.setColor(neutralFg);
        canvas.drawText("2", react2Rect.left + dp(19), react2Rect.centerY() - (reactionPaint.descent() + reactionPaint.ascent()) / 2f, reactionPaint);

        // 5. Outgoing Liquid Glass bubble with frosted inner reply quote
        float outBubbleRad = Math.min(outBubbleRect.height() / 2f, bubbleRad);
        outBubblePaint.setShader(cachedOutGradient);
        canvas.drawRoundRect(outBubbleRect, outBubbleRad, outBubbleRad, outBubblePaint);
        if (glassActive) {
            glassFillPaint.setShader(cachedOutGlossGradient);
            canvas.drawRoundRect(outBubbleRect, outBubbleRad, outBubbleRad, glassFillPaint);
            glassFillPaint.setShader(null);

            rimPaint.setShader(cachedOutBubbleRim);
            canvas.drawRoundRect(outBubbleRect, outBubbleRad, outBubbleRad, rimPaint);
            rimPaint.setShader(null);
        }

        // Frosted inner reply quote inside outgoing bubble
        int qFill = isDark ? 0x20FFFFFF : 0x1A000000;
        VelvetGlassHelper.drawGlassLensPill(canvas, quoteRect.left, quoteRect.top, quoteRect.right, quoteRect.bottom,
                dp(8), qFill, isDark, 0.45f);
        quoteBarPaint.setColor(palette.outLinkColor);
        canvas.drawRoundRect(quoteBarRect, dp(1.5f), dp(1.5f), quoteBarPaint);
        quoteTitlePaint.setColor(palette.outLinkColor);
        canvas.drawText(previewQuoteAuthor, quoteRect.left + dp(9), quoteRect.top + dp(11.5f), quoteTitlePaint);
        quoteBodyPaint.setColor(VelvetColorMath.withAlpha(palette.outTextColor, 205));
        if (ellipsizedQuote.length() > 0) {
            canvas.drawText(ellipsizedQuote, 0, ellipsizedQuote.length(), quoteRect.left + dp(9), quoteRect.bottom - dp(5.5f), quoteBodyPaint);
        }

        textPaint.setColor(palette.outTextColor);
        if (ellipsizedOutgoing.length() > 0) {
            canvas.drawText(
                    ellipsizedOutgoing, 0, ellipsizedOutgoing.length(),
                    outBubbleRect.left + bubbleTextPadX,
                    outBubbleRect.bottom - dp(10.5f),
                    textPaint
            );
        }

        // 6. Floating Liquid Glass composer island + detached sculpted Send orb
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
        sendArrowPath.moveTo(fcx - dp(5.2f), fcy - dp(4.8f));
        sendArrowPath.lineTo(fcx + dp(6.8f), fcy);
        sendArrowPath.lineTo(fcx - dp(5.2f), fcy + dp(4.8f));
        sendArrowPath.lineTo(fcx - dp(2.8f), fcy);
        sendArrowPath.close();
        avatarLetterPaint.setColor(palette.textOnAccent);
        canvas.drawPath(sendArrowPath, avatarLetterPaint);

        if (inputRect.width() > 0f) {
            float inputRad = Math.min(Math.min(inputRect.width(), fabSize) / 2f, dp(VelvetConfig.inputBarRadiusDp));
            int inputAlpha = glassActive ? Math.round(166 + 26 * (1f - intensity)) : 235;
            int inputBase = amoled ? 0xFF14161D : (isDark ? 0xFF1B1E2A : 0xFFFFFFFF);
            inputPaint.setColor(VelvetColorMath.withAlpha(inputBase, inputAlpha));
            canvas.drawRoundRect(inputRect, inputRad, inputRad, inputPaint);
            rimPaint.setColor(glassActive
                    ? VelvetColorMath.withAlpha(0xFFFFFFFF, isDark ? 56 : 120)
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

    private void drawMiniStar(Canvas canvas, float cx, float cy, float r, int color) {
        starPath.rewind();
        float innerR = r * 0.44f;
        for (int i = 0; i < 10; i++) {
            double angle = Math.toRadians(-90 + i * 36);
            float rad = (i % 2 == 0) ? r : innerR;
            float px = cx + (float) (Math.cos(angle) * rad);
            float py = cy + (float) (Math.sin(angle) * rad);
            if (i == 0) {
                starPath.moveTo(px, py);
            } else {
                starPath.lineTo(px, py);
            }
        }
        starPath.close();
        dotPaint.setColor(color);
        canvas.drawPath(starPath, dotPaint);
    }
}
