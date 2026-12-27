package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.velvet.VelvetColorMath;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.messenger.velvet.VelvetGlassHelper;

/**
 * Reusable zero-allocation-per-draw detached circular iOS 26 Liquid Glass pill background
 * for Chats Hub top-bar chrome buttons (Ghost toggle, Story quick-create, Overflow options).
 */
public class VelvetTopBarPillDrawable extends Drawable {

    public static final float STEALTH_DOT_RADIUS_DP = 2.6f;
    public static final float STEALTH_DOT_HALO_EXTRA_DP = 1.2f;
    public static final float STEALTH_DOT_INSET_DP = 9.5f;

    /**
     * Pure-Java helper computing the stealth indicator dot center inside a circular pill
     * with RTL mirroring support (unit-testable without Android density).
     */
    public static float computeStealthDotCenterX(float left, float right, float insetPx, boolean isRtl) {
        return isRtl ? (left + insetPx) : (right - insetPx);
    }

    /**
     * Pure-Java geometry check verifying that the stealth indicator dot plus cutout halo
     * remains strictly inside a circular pill of {@code pillDiameterDp} (and inside its specular ring).
     */
    public static boolean isStealthDotContainedInPill(float pillDiameterDp, float insetDp, float cutoutRadiusDp) {
        float radius = pillDiameterDp * 0.5f;
        float dx = radius - insetDp;
        float dy = radius - insetDp;
        double distFromCenter = Math.hypot(dx, dy);
        return (distFromCenter + cutoutRadiusDp) <= (radius - 1.0f);
    }

    private final Paint activeRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressOverlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotCutoutPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ringRect = new RectF();

    private boolean isDark;
    private boolean amoled;
    private int accentColor;
    private int fillColor;
    private boolean active;
    private boolean showStealthDot;
    private boolean pressed;
    private int lastBlurIntensity = -1;
    private int alpha = 255;

    public VelvetTopBarPillDrawable() {
        activeRingPaint.setStyle(Paint.Style.STROKE);
    }

    /**
     * Updates pill appearance parameters; only invalidates when visual state actually changes.
     */
    public void configure(boolean isDark, boolean amoled, int accentColor, boolean active, boolean showStealthDot) {
        int readableAccent = VelvetColorMath.ensureReadableAccent(accentColor, isDark);
        int nextFill;
        if (active) {
            int baseGlass = amoled ? 0xB8141720 : (isDark ? 0xB81A1D28 : 0xDCEEF2F9);
            int tinted = VelvetColorMath.blend(
                    VelvetColorMath.opaque(baseGlass),
                    VelvetColorMath.opaque(readableAccent),
                    isDark ? 0.24f : 0.18f
            );
            nextFill = VelvetColorMath.withAlpha(tinted, isDark ? 196 : 226);
        } else {
            nextFill = amoled ? 0xA8141720 : (isDark ? 0xA41B1F2B : 0xD8FFFFFF);
        }

        int currentBlurIntensity = VelvetConfig.blurIntensity;
        if (this.isDark == isDark
                && this.amoled == amoled
                && this.accentColor == readableAccent
                && this.fillColor == nextFill
                && this.active == active
                && this.showStealthDot == showStealthDot
                && this.lastBlurIntensity == currentBlurIntensity) {
            return;
        }
        this.isDark = isDark;
        this.amoled = amoled;
        this.accentColor = readableAccent;
        this.fillColor = nextFill;
        this.active = active;
        this.showStealthDot = showStealthDot;
        this.lastBlurIntensity = currentBlurIntensity;
        invalidateSelf();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect b = getBounds();
        int w = b.width();
        int h = b.height();
        if (w <= 2 || h <= 2 || alpha <= 2) {
            return;
        }
        float alphaFrac = alpha / 255f;
        float radius = Math.min(w, h) * 0.5f;
        int effectiveFill = VelvetColorMath.withAlpha(
                fillColor,
                Math.round(VelvetColorMath.alpha(fillColor) * alphaFrac)
        );

        VelvetGlassHelper.drawGlassLensPill(
                canvas,
                b.left,
                b.top,
                b.right,
                b.bottom,
                radius,
                effectiveFill,
                isDark,
                active ? 1.16f : 0.92f
        );

        // Illuminated specular border when Ghost Mode is ON
        if (active) {
            float strokeW = Math.max(1f, dpf2(1.15f));
            float inset = strokeW * 0.5f;
            ringRect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
            activeRingPaint.setStrokeWidth(strokeW);
            int ringAlpha = Math.round((isDark ? 176 : 156) * alphaFrac);
            activeRingPaint.setColor(VelvetColorMath.withAlpha(accentColor, ringAlpha));
            float rr = Math.max(0f, radius - inset);
            canvas.drawRoundRect(ringRect, rr, rr, activeRingPaint);
        }

        // Tactile press feedback
        if (pressed) {
            int pressColor = isDark ? 0x24FFFFFF : 0x16000000;
            pressOverlayPaint.setColor(VelvetColorMath.withAlpha(
                    pressColor,
                    Math.round(VelvetColorMath.alpha(pressColor) * alphaFrac)
            ));
            ringRect.set(b.left, b.top, b.right, b.bottom);
            canvas.drawRoundRect(ringRect, radius, radius, pressOverlayPaint);
        }

        // Subtle stealth indicator dot inside the top-end corner when Ghost Mode is ON
        if (active && showStealthDot && VelvetConfig.isLiquidGlassActive()) {
            float dotR = dpf2(STEALTH_DOT_RADIUS_DP);
            float cutoutR = dotR + dpf2(STEALTH_DOT_HALO_EXTRA_DP);
            float inset = dpf2(STEALTH_DOT_INSET_DP);
            float cx = computeStealthDotCenterX(b.left, b.right, inset, LocaleController.isRTL);
            float cy = b.top + inset;
            int haloBase = amoled ? 0xFF0A0C12 : (isDark ? 0xFF131620 : 0xFFF2F4F8);
            dotCutoutPaint.setColor(VelvetColorMath.withAlpha(haloBase, Math.round(235 * alphaFrac)));
            canvas.drawCircle(cx, cy, cutoutR, dotCutoutPaint);

            dotPaint.setColor(VelvetColorMath.withAlpha(accentColor, Math.round(255 * alphaFrac)));
            canvas.drawCircle(cx, cy, dotR, dotPaint);
        }
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(@NonNull int[] state) {
        boolean isPressed = false;
        for (int s : state) {
            if (s == android.R.attr.state_pressed) {
                isPressed = true;
                break;
            }
        }
        if (pressed != isPressed) {
            pressed = isPressed;
            invalidateSelf();
            return true;
        }
        return false;
    }

    @Override
    public void setAlpha(int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        if (this.alpha != clamped) {
            this.alpha = clamped;
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        // Not used; colors are managed directly via configure(...)
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
