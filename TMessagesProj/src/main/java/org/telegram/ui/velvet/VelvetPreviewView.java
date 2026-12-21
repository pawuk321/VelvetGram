package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;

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
import org.telegram.messenger.velvet.VelvetRadiusHelper;
import org.telegram.messenger.velvet.VelvetThemeEngine;
import org.telegram.ui.ActionBar.Theme;

/**
 * Live interactive preview card displayed at the top of VelvetGram Design settings.
 * Reflects avatar radius, message bubble radius, card radius, input island radius,
 * FAB radius, frosted blur rim, Pure AMOLED background, custom accent / Material You colors,
 * and plays a live spring demo when tapped.
 */
public class VelvetPreviewView extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inputPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fabPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint subTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarLetterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cardRect = new RectF();
    private final RectF avatarRect = new RectF();
    private final RectF inBubbleRect = new RectF();
    private final RectF outBubbleRect = new RectF();
    private final RectF inputRect = new RectF();
    private final RectF fabRect = new RectF();
    private final Path sendArrowPath = new Path();

    private String previewIncoming = "";
    private String previewOutgoing = "";
    private String previewHint = "";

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
    private boolean cachedBlur;
    private boolean cachedLiquidGlass;
    private int cachedBlurIntensity = -1;
    private LinearGradient cachedAuraGradient;
    private LinearGradient cachedSheenGradient;
    private LinearGradient cachedAvatarGradient;
    private LinearGradient cachedOutGradient;

    public VelvetPreviewView(Context context) {
        super(context);
        setWillNotDraw(false);
        setClickable(true);
        setFocusable(true);

        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(dp(1.2f));

        textPaint.setTextSize(dp(13));
        textPaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));

        subTextPaint.setTextSize(dp(11.5f));

        avatarLetterPaint.setTextSize(dp(15));
        avatarLetterPaint.setTextAlign(Paint.Align.CENTER);
        avatarLetterPaint.setTypeface(Typeface.DEFAULT_BOLD);

        refreshLocalizedStrings();

        setOnClickListener(v -> VelvetAnimationEngine.animateSendBounce(this, null));
    }

    private void refreshLocalizedStrings() {
        String incoming = nonNull(LocaleController.getString(R.string.VelvetPreviewIncoming));
        String outgoing = nonNull(LocaleController.getString(R.string.VelvetPreviewOutgoing));
        String hint = nonNull(LocaleController.getString(R.string.VelvetPreviewTapHint));
        if (!incoming.equals(previewIncoming)
                || !outgoing.equals(previewOutgoing)
                || !hint.equals(previewHint)) {
            previewIncoming = incoming;
            previewOutgoing = outgoing;
            previewHint = hint;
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
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(dp(218), MeasureSpec.EXACTLY));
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
        int effectiveAccent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.resolveEffectiveAccent(getContext(), isDark)
                : Theme.getColor(Theme.key_chats_actionBackground);
        VelvetColorMath.VelvetPalette palette = VelvetColorMath.computePalette(effectiveAccent, isDark, amoled);

        int padX = dp(12);
        int padTop = dp(12);
        int padBottom = dp(6);
        cardRect.set(padX, padTop, Math.max(padX, w - padX), Math.max(padTop, h - padBottom));
        float cardRadius = Math.min(Math.min(cardRect.width(), cardRect.height()) / 2f, dp(VelvetConfig.cardRadiusDp));

        // Card background
        int cardBg;
        if (amoled) {
            cardBg = VelvetColorMath.COLOR_AMOLED_BG;
        } else if (isDark) {
            cardBg = 0xFF151621;
        } else {
            cardBg = 0xFFF5F6FA;
        }
        cardPaint.setColor(cardBg);
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint);

        // Precompute geometry & ellipsized strings when dimensions change (zero per-frame allocations)
        float cardInnerPad = dp(14);
        float bubbleTextPadX = dp(13);
        float hintPadX = dp(14);
        float avatarSize = dp(40);
        float fabSize = dp(40);
        if (cachedLayoutW != w || cachedLayoutH != h) {
            cachedLayoutW = w;
            cachedLayoutH = h;

            float avatarLeft = cardRect.left + cardInnerPad;
            float avatarTop = cardRect.top + cardInnerPad;
            avatarRect.set(avatarLeft, avatarTop, avatarLeft + avatarSize, avatarTop + avatarSize);

            float inLeft = avatarRect.right + dp(10);
            float inTop = avatarTop;
            float inHeight = dp(38);
            float inMaxWidth = Math.max(0f, cardRect.right - cardInnerPad - inLeft);
            float inWidth = VelvetRadiusHelper.computeClampedBubbleWidth(
                    textPaint.measureText(previewIncoming),
                    bubbleTextPadX,
                    dp(96),
                    inMaxWidth
            );
            inBubbleRect.set(inLeft, inTop, inLeft + inWidth, inTop + inHeight);
            float inTextAvail = VelvetRadiusHelper.computeAvailableTextWidth(inBubbleRect.width(), bubbleTextPadX);
            ellipsizedIncoming = TextUtils.ellipsize(previewIncoming, textPaint, inTextAvail, TextUtils.TruncateAt.END);

            float outHeight = dp(40);
            float outRight = cardRect.right - cardInnerPad;
            float outTop = inBubbleRect.bottom + dp(10);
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

            float bottomY = cardRect.bottom - cardInnerPad;
            fabRect.set(cardRect.right - cardInnerPad - fabSize, bottomY - fabSize, cardRect.right - cardInnerPad, bottomY);
            float inputTop = bottomY - fabSize;
            float inputRight = Math.max(cardRect.left + cardInnerPad, fabRect.left - dp(10));
            inputRect.set(cardRect.left + cardInnerPad, inputTop, inputRight, bottomY);
            float hintAvail = VelvetRadiusHelper.computeAvailableTextWidth(inputRect.width(), hintPadX);
            ellipsizedHint = TextUtils.ellipsize(previewHint, subTextPaint, hintAvail, TextUtils.TruncateAt.END);
        }

        // Soft velvet ambient aura glow inside the card
        boolean needShaders = cachedW != w || cachedH != h
                || cachedAccent != palette.accent
                || cachedOut1 != palette.outBubble1
                || cachedOut2 != palette.outBubble2
                || cachedDark != isDark
                || cachedBlur != VelvetConfig.frostedBlurEnabled
                || cachedLiquidGlass != VelvetConfig.liquidGlassEnabled
                || cachedBlurIntensity != VelvetConfig.blurIntensity;

        float bubbleRad = dp(VelvetConfig.bubbleRadiusDp);

        if (needShaders) {
            cachedW = w;
            cachedH = h;
            cachedAccent = palette.accent;
            cachedOut1 = palette.outBubble1;
            cachedOut2 = palette.outBubble2;
            cachedDark = isDark;
            cachedBlur = VelvetConfig.frostedBlurEnabled;
            cachedLiquidGlass = VelvetConfig.liquidGlassEnabled;
            cachedBlurIntensity = VelvetConfig.blurIntensity;

            if (VelvetConfig.frostedBlurEnabled) {
                float blurStrength = VelvetRadiusHelper.getBlurIntensityFraction();
                int auraAlpha = Math.round((isDark ? 56 : 40) * blurStrength);
                cachedAuraGradient = new LinearGradient(
                        cardRect.left, cardRect.top,
                        cardRect.right, cardRect.bottom,
                        VelvetColorMath.withAlpha(palette.accent, auraAlpha),
                        VelvetColorMath.withAlpha(palette.outBubble2, Math.max(12, auraAlpha / 2)),
                        Shader.TileMode.CLAMP
                );
                if (VelvetConfig.liquidGlassEnabled) {
                    int topGloss = VelvetColorMath.computeGlassSpecularTop(isDark, blurStrength);
                    cachedSheenGradient = new LinearGradient(
                            cardRect.left, cardRect.top,
                            cardRect.left, cardRect.top + dp(72),
                            topGloss,
                            0x00FFFFFF,
                            Shader.TileMode.CLAMP
                    );
                } else {
                    cachedSheenGradient = null;
                }
            } else {
                cachedAuraGradient = null;
                cachedSheenGradient = null;
            }
            cachedAvatarGradient = new LinearGradient(
                    avatarRect.left, avatarRect.top,
                    avatarRect.right, avatarRect.bottom,
                    palette.accent,
                    palette.outBubble2,
                    Shader.TileMode.CLAMP
            );
            cachedOutGradient = new LinearGradient(
                    outBubbleRect.left, outBubbleRect.top,
                    outBubbleRect.right, outBubbleRect.bottom,
                    palette.outBubble1,
                    palette.outBubble2,
                    Shader.TileMode.CLAMP
            );
        }

        if (VelvetConfig.frostedBlurEnabled && cachedAuraGradient != null) {
            auraPaint.setShader(cachedAuraGradient);
            canvas.drawRoundRect(cardRect, cardRadius, cardRadius, auraPaint);
        }
        if (VelvetConfig.isLiquidGlassActive() && cachedSheenGradient != null) {
            auraPaint.setShader(cachedSheenGradient);
            canvas.drawRoundRect(cardRect, cardRadius, cardRadius, auraPaint);
        }

        // Specular Liquid Glass rim border
        if (VelvetConfig.isLiquidGlassActive()) {
            rimPaint.setColor(VelvetColorMath.computeGlassRimColor(palette.accent, isDark, VelvetRadiusHelper.getBlurIntensityFraction()));
        } else {
            int rimAlpha = VelvetConfig.frostedBlurEnabled
                    ? Math.round(42 + 48 * VelvetRadiusHelper.getBlurIntensityFraction())
                    : 26;
            rimPaint.setColor(VelvetColorMath.withAlpha(isDark ? 0xFFFFFFFF : palette.accent, rimAlpha));
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, rimPaint);

        // Mini Avatar (live avatarRadiusDp)
        float avatarRad = VelvetRadiusHelper.computeProportionalAvatarRadius(
                VelvetConfig.avatarRadiusDp,
                Math.round(avatarSize / 2f)
        );
        avatarPaint.setShader(cachedAvatarGradient);
        canvas.drawRoundRect(avatarRect, avatarRad, avatarRad, avatarPaint);

        avatarLetterPaint.setColor(palette.textOnAccent);
        float textBaseline = avatarRect.centerY() - (avatarLetterPaint.descent() + avatarLetterPaint.ascent()) / 2f;
        canvas.drawText("VG", avatarRect.centerX(), textBaseline, avatarLetterPaint);

        // Incoming bubble (live bubbleRadiusDp)
        float inBubbleRad = Math.min(inBubbleRect.height() / 2f, bubbleRad);
        inBubblePaint.setColor(amoled ? VelvetColorMath.COLOR_AMOLED_IN_BUBBLE : (isDark ? 0xFF222433 : 0xFFFFFFFF));
        canvas.drawRoundRect(inBubbleRect, inBubbleRad, inBubbleRad, inBubblePaint);

        textPaint.setColor(isDark ? 0xFFF2F3F8 : 0xFF181924);
        if (ellipsizedIncoming.length() > 0) {
            canvas.drawText(
                    ellipsizedIncoming,
                    0,
                    ellipsizedIncoming.length(),
                    inBubbleRect.left + bubbleTextPadX,
                    inBubbleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
                    textPaint
            );
        }

        // Outgoing bubble with live accent gradient (live bubbleRadiusDp)
        float outBubbleRad = Math.min(outBubbleRect.height() / 2f, bubbleRad);
        outBubblePaint.setShader(cachedOutGradient);
        canvas.drawRoundRect(outBubbleRect, outBubbleRad, outBubbleRad, outBubblePaint);

        textPaint.setColor(palette.outTextColor);
        if (ellipsizedOutgoing.length() > 0) {
            canvas.drawText(
                    ellipsizedOutgoing,
                    0,
                    ellipsizedOutgoing.length(),
                    outBubbleRect.left + bubbleTextPadX,
                    outBubbleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
                    textPaint
            );
        }

        // Bottom row: Glass Input Island (live inputBarRadiusDp) + Mini FAB (live fabRadiusDp)
        float fabRad = VelvetRadiusHelper.isFabCircular()
                ? fabSize / 2f
                : Math.min(fabSize / 2f, dp(VelvetConfig.fabRadiusDp) * (fabSize / dp(48)));
        fabPaint.setColor(palette.accent);
        canvas.drawRoundRect(fabRect, fabRad, fabRad, fabPaint);

        // Crisp paper-plane / send arrow inside mini FAB
        float fcx = fabRect.centerX();
        float fcy = fabRect.centerY();
        sendArrowPath.rewind();
        sendArrowPath.moveTo(fcx - dp(6), fcy - dp(5.5f));
        sendArrowPath.lineTo(fcx + dp(7.5f), fcy);
        sendArrowPath.lineTo(fcx - dp(6), fcy + dp(5.5f));
        sendArrowPath.lineTo(fcx - dp(3.5f), fcy);
        sendArrowPath.close();
        avatarLetterPaint.setColor(palette.textOnAccent);
        canvas.drawPath(sendArrowPath, avatarLetterPaint);

        // Input pill
        if (inputRect.width() > 0f) {
            float inputRad = Math.min(Math.min(inputRect.width(), fabSize) / 2f, dp(VelvetConfig.inputBarRadiusDp));
            int inputAlpha = VelvetConfig.frostedBlurEnabled
                    ? Math.round(145 + 75 * VelvetRadiusHelper.getBlurIntensityFraction())
                    : 235;
            int inputBase = amoled ? 0xFF101018 : (isDark ? 0xFF212334 : 0xFFFFFFFF);
            inputPaint.setColor(VelvetColorMath.withAlpha(inputBase, inputAlpha));
            canvas.drawRoundRect(inputRect, inputRad, inputRad, inputPaint);
            canvas.drawRoundRect(inputRect, inputRad, inputRad, rimPaint);

            subTextPaint.setColor(isDark ? 0x99E2E6F5 : 0x88333A52);
            if (ellipsizedHint.length() > 0) {
                canvas.drawText(
                        ellipsizedHint,
                        0,
                        ellipsizedHint.length(),
                        inputRect.left + hintPadX,
                        inputRect.centerY() - (subTextPaint.descent() + subTextPaint.ascent()) / 2f,
                        subTextPaint
                );
            }
        }
    }
}
