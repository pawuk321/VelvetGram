package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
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
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarLetterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cardRect = new RectF();
    private final RectF avatarRect = new RectF();
    private final RectF inBubbleRect = new RectF();
    private final RectF outBubbleRect = new RectF();
    private final RectF inputRect = new RectF();
    private final RectF fabRect = new RectF();
    private final Path sendArrowPath = new Path();

    private String previewIncoming;
    private String previewOutgoing;
    private String previewHint;

    private int cachedW = -1;
    private int cachedH = -1;
    private int cachedAccent;
    private int cachedOut1;
    private int cachedOut2;
    private boolean cachedDark;
    private boolean cachedBlur;
    private int cachedBlurIntensity = -1;
    private LinearGradient cachedAuraGradient;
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

        previewIncoming = LocaleController.getString(R.string.VelvetPreviewIncoming);
        previewOutgoing = LocaleController.getString(R.string.VelvetPreviewOutgoing);
        previewHint = LocaleController.getString(R.string.VelvetPreviewTapHint);

        setOnClickListener(v -> VelvetAnimationEngine.animateSendBounce(this, null));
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

        int padX = dp(16);
        int padY = dp(12);
        cardRect.set(padX, padY, w - padX, h - padY);
        float cardRadius = dp(VelvetConfig.cardRadiusDp);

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

        // Soft velvet ambient aura glow inside the card
        boolean needShaders = cachedW != w || cachedH != h
                || cachedAccent != palette.accent
                || cachedOut1 != palette.outBubble1
                || cachedOut2 != palette.outBubble2
                || cachedDark != isDark
                || cachedBlur != VelvetConfig.frostedBlurEnabled
                || cachedBlurIntensity != VelvetConfig.blurIntensity;

        // Precompute geometry rectangles before shader rebuild
        float avatarSize = dp(40);
        float avatarLeft = cardRect.left + dp(14);
        float avatarTop = cardRect.top + dp(14);
        avatarRect.set(avatarLeft, avatarTop, avatarLeft + avatarSize, avatarTop + avatarSize);

        float bubbleRad = dp(VelvetConfig.bubbleRadiusDp);
        float inLeft = avatarRect.right + dp(10);
        float inTop = avatarTop;
        float inWidth = Math.min(cardRect.width() * 0.56f, dp(195));
        float inHeight = dp(38);
        inBubbleRect.set(inLeft, inTop, inLeft + inWidth, inTop + inHeight);

        float outWidth = Math.min(cardRect.width() * 0.62f, dp(212));
        float outHeight = dp(40);
        float outRight = cardRect.right - dp(14);
        float outTop = inBubbleRect.bottom + dp(10);
        outBubbleRect.set(outRight - outWidth, outTop, outRight, outTop + outHeight);

        if (needShaders) {
            cachedW = w;
            cachedH = h;
            cachedAccent = palette.accent;
            cachedOut1 = palette.outBubble1;
            cachedOut2 = palette.outBubble2;
            cachedDark = isDark;
            cachedBlur = VelvetConfig.frostedBlurEnabled;
            cachedBlurIntensity = VelvetConfig.blurIntensity;

            if (VelvetConfig.frostedBlurEnabled) {
                float blurStrength = VelvetRadiusHelper.getBlurIntensityFraction();
                int auraAlpha = Math.round((isDark ? 48 : 34) * blurStrength);
                cachedAuraGradient = new LinearGradient(
                        cardRect.left, cardRect.top,
                        cardRect.right, cardRect.bottom,
                        VelvetColorMath.withAlpha(palette.accent, auraAlpha),
                        VelvetColorMath.withAlpha(palette.outBubble2, Math.max(8, auraAlpha / 3)),
                        Shader.TileMode.CLAMP
                );
            } else {
                cachedAuraGradient = null;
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

        // Subtle glass rim border
        int rimAlpha = VelvetConfig.frostedBlurEnabled
                ? Math.round(42 + 48 * VelvetRadiusHelper.getBlurIntensityFraction())
                : 26;
        rimPaint.setColor(VelvetColorMath.withAlpha(isDark ? 0xFFFFFFFF : palette.accent, rimAlpha));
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
        inBubblePaint.setColor(amoled ? VelvetColorMath.COLOR_AMOLED_IN_BUBBLE : (isDark ? 0xFF222433 : 0xFFFFFFFF));
        canvas.drawRoundRect(inBubbleRect, bubbleRad, bubbleRad, inBubblePaint);

        textPaint.setColor(isDark ? 0xFFF2F3F8 : 0xFF181924);
        canvas.drawText(
                previewIncoming,
                inBubbleRect.left + dp(13),
                inBubbleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
                textPaint
        );

        // Outgoing bubble with live accent gradient (live bubbleRadiusDp)
        outBubblePaint.setShader(cachedOutGradient);
        canvas.drawRoundRect(outBubbleRect, bubbleRad, bubbleRad, outBubblePaint);

        textPaint.setColor(palette.outTextColor);
        canvas.drawText(
                previewOutgoing,
                outBubbleRect.left + dp(13),
                outBubbleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
                textPaint
        );

        // Bottom row: Glass Input Island (live inputBarRadiusDp) + Mini FAB (live fabRadiusDp)
        float fabSize = dp(40);
        float bottomY = cardRect.bottom - dp(14);
        fabRect.set(cardRect.right - dp(14) - fabSize, bottomY - fabSize, cardRect.right - dp(14), bottomY);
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
        float inputTop = bottomY - fabSize;
        inputRect.set(cardRect.left + dp(14), inputTop, fabRect.left - dp(10), bottomY);
        float inputRad = Math.min(fabSize / 2f, dp(VelvetConfig.inputBarRadiusDp));
        int inputAlpha = VelvetConfig.frostedBlurEnabled
                ? Math.round(145 + 75 * VelvetRadiusHelper.getBlurIntensityFraction())
                : 235;
        int inputBase = amoled ? 0xFF101018 : (isDark ? 0xFF212334 : 0xFFFFFFFF);
        inputPaint.setColor(VelvetColorMath.withAlpha(inputBase, inputAlpha));
        canvas.drawRoundRect(inputRect, inputRad, inputRad, inputPaint);
        canvas.drawRoundRect(inputRect, inputRad, inputRad, rimPaint);

        subTextPaint.setColor(isDark ? 0x99E2E6F5 : 0x88333A52);
        canvas.drawText(
                previewHint,
                inputRect.left + dp(14),
                inputRect.centerY() - (subTextPaint.descent() + subTextPaint.ascent()) / 2f,
                subTextPaint
        );
    }
}
