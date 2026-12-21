package org.telegram.messenger.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import org.telegram.ui.ActionBar.Theme;

/**
 * Zero-allocation-per-frame Liquid Glass surface renderer for VelvetGram cards and floating controls.
 * Renders a translucent frosted body, a top-to-bottom specular light sheen, and a crisp
 * 1dp top-lit hairline rim using fixed local-space {@link LinearGradient} shaders drawn under
 * {@code canvas.translate(...)}. Never mutates {@code Shader.setLocalMatrix(...)} per draw call,
 * avoiding HWUI native SkShader disposal/reallocation and display-list matrix aliasing.
 */
public final class VelvetGlassHelper {

    private static final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path tempPath = new Path();
    private static final RectF localRect = new RectF();
    private static final RectF tempRimRect = new RectF();
    private static final float[] tempRadii = new float[8];

    private static LinearGradient cachedCardSheenShader;
    private static int cachedCardSheenTopColor;
    private static float cachedCardSheenHeight;

    private static LinearGradient cachedCardRimShader;
    private static int cachedCardRimTopColor;
    private static int cachedCardRimBottomColor;
    private static float cachedCardRimHeight;

    private static LinearGradient cachedOverlaySheenShader;
    private static int cachedOverlaySheenTopColor;
    private static float cachedOverlaySheenHeight;

    private static LinearGradient cachedOverlayRimShader;
    private static int cachedOverlayRimTopColor;
    private static int cachedOverlayRimBottomColor;
    private static float cachedOverlayRimHeight;

    static {
        rimPaint.setStyle(Paint.Style.STROKE);
    }

    private VelvetGlassHelper() {
    }

    private static LinearGradient getCardSheenShader(int topColor, float heightPx) {
        if (cachedCardSheenShader == null
                || cachedCardSheenTopColor != topColor
                || Math.abs(cachedCardSheenHeight - heightPx) > 0.5f) {
            cachedCardSheenTopColor = topColor;
            cachedCardSheenHeight = heightPx;
            cachedCardSheenShader = new LinearGradient(0f, 0f, 0f, heightPx, topColor, 0x00FFFFFF, Shader.TileMode.CLAMP);
        }
        return cachedCardSheenShader;
    }

    private static LinearGradient getCardRimShader(int topColor, int bottomColor, float heightPx) {
        if (cachedCardRimShader == null
                || cachedCardRimTopColor != topColor
                || cachedCardRimBottomColor != bottomColor
                || Math.abs(cachedCardRimHeight - heightPx) > 0.5f) {
            cachedCardRimTopColor = topColor;
            cachedCardRimBottomColor = bottomColor;
            cachedCardRimHeight = heightPx;
            cachedCardRimShader = new LinearGradient(0f, 0f, 0f, heightPx, topColor, bottomColor, Shader.TileMode.CLAMP);
        }
        return cachedCardRimShader;
    }

    private static LinearGradient getOverlaySheenShader(int topColor, float heightPx) {
        if (cachedOverlaySheenShader == null
                || cachedOverlaySheenTopColor != topColor
                || Math.abs(cachedOverlaySheenHeight - heightPx) > 1f) {
            cachedOverlaySheenTopColor = topColor;
            cachedOverlaySheenHeight = heightPx;
            cachedOverlaySheenShader = new LinearGradient(0f, 0f, 0f, heightPx, topColor, 0x00FFFFFF, Shader.TileMode.CLAMP);
        }
        return cachedOverlaySheenShader;
    }

    private static LinearGradient getOverlayRimShader(int topColor, int bottomColor, float heightPx) {
        if (cachedOverlayRimShader == null
                || cachedOverlayRimTopColor != topColor
                || cachedOverlayRimBottomColor != bottomColor
                || Math.abs(cachedOverlayRimHeight - heightPx) > 1f) {
            cachedOverlayRimTopColor = topColor;
            cachedOverlayRimBottomColor = bottomColor;
            cachedOverlayRimHeight = heightPx;
            cachedOverlayRimShader = new LinearGradient(0f, 0f, 0f, heightPx, topColor, bottomColor, Shader.TileMode.CLAMP);
        }
        return cachedOverlayRimShader;
    }

    /**
     * Draws a Liquid Glass rounded section card (used by {@code RecyclerListView.drawBackgroundRect}).
     */
    public static void drawGlassSectionCard(
            Canvas canvas,
            RectF rect,
            float topRadius,
            float bottomRadius,
            float alpha,
            int baseSurfaceColor) {
        if (rect == null || rect.width() <= 0f || rect.height() <= 0f || alpha <= 0.001f) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
        int accent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.getLastResolvedAccent()
                : Theme.getColor(Theme.key_chats_actionBackground);
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float clampedAlpha = Math.max(0f, Math.min(1f, alpha));

        int fillColor = VelvetColorMath.computeGlassCardFill(baseSurfaceColor, accent, isDark, amoled, intensity);
        int fillAlpha = Math.round(VelvetColorMath.alpha(fillColor) * clampedAlpha);
        fillPaint.setColor(VelvetColorMath.withAlpha(fillColor, fillAlpha));

        boolean uniformRadii = Math.abs(topRadius - bottomRadius) < 0.01f;
        boolean sharp = topRadius <= 0f && bottomRadius <= 0f;

        // Translate to rect.top so fixed local-space LinearGradients need zero setLocalMatrix calls
        canvas.save();
        canvas.translate(0f, rect.top);
        localRect.set(rect.left, 0f, rect.right, rect.height());

        if (!sharp && !uniformRadii) {
            tempPath.rewind();
            tempRadii[0] = tempRadii[1] = tempRadii[2] = tempRadii[3] = topRadius;
            tempRadii[4] = tempRadii[5] = tempRadii[6] = tempRadii[7] = bottomRadius;
            tempPath.addRoundRect(localRect, tempRadii, Path.Direction.CW);
        }

        // 1. Translucent tinted glass body
        drawShape(canvas, localRect, topRadius, uniformRadii, sharp, fillPaint);

        // 2. Top-to-bottom specular gloss sheen (fixed dp(64) local gradient — zero shader churn)
        int sheenTop = VelvetColorMath.computeGlassSpecularTop(isDark, intensity);
        int sheenTopAlpha = Math.round(VelvetColorMath.alpha(sheenTop) * clampedAlpha);
        float sheenHeight = Math.max(2f, dp(64));
        if (sheenTopAlpha > 1 && localRect.height() > 2f) {
            sheenPaint.setShader(getCardSheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenTopAlpha), sheenHeight));
            drawShape(canvas, localRect, topRadius, uniformRadii, sharp, sheenPaint);
        }

        // 3. Crisp top-lit glass rim border (fixed dp(96) top-lit falloff)
        int rimColor = VelvetColorMath.computeGlassRimColor(accent, isDark, intensity);
        int rimTopAlpha = Math.round(VelvetColorMath.alpha(rimColor) * clampedAlpha);
        int rimBottomAlpha = Math.max(6, Math.round(rimTopAlpha * 0.35f));
        if (rimTopAlpha > 2) {
            float strokeW = Math.max(1f, dp(1f));
            rimPaint.setStrokeWidth(strokeW);
            rimPaint.setShader(getCardRimShader(
                    VelvetColorMath.withAlpha(rimColor, rimTopAlpha),
                    VelvetColorMath.withAlpha(rimColor, rimBottomAlpha),
                    Math.max(4f, dp(96))
            ));

            float inset = strokeW * 0.5f;
            tempRimRect.set(
                    localRect.left + inset,
                    localRect.top + inset,
                    localRect.right - inset,
                    localRect.bottom - inset
            );
            if (sharp) {
                canvas.drawRect(tempRimRect, rimPaint);
            } else if (uniformRadii) {
                float r = Math.max(0f, topRadius - inset);
                canvas.drawRoundRect(tempRimRect, r, r, rimPaint);
            } else {
                tempPath.rewind();
                float tr = Math.max(0f, topRadius - inset);
                float br = Math.max(0f, bottomRadius - inset);
                tempRadii[0] = tempRadii[1] = tempRadii[2] = tempRadii[3] = tr;
                tempRadii[4] = tempRadii[5] = tempRadii[6] = tempRadii[7] = br;
                tempPath.addRoundRect(tempRimRect, tempRadii, Path.Direction.CW);
                canvas.drawPath(tempPath, rimPaint);
            }
        }
        canvas.restore();
    }

    /**
     * Draws a subtle glossy specular rim over a rounded Liquid Glass FAB or pill button.
     */
    public static void drawGlassOverlayOnBounds(Canvas canvas, float width, float height, float cornerRadiusPx) {
        if (!VelvetConfig.isLiquidGlassActive() || width <= 2f || height <= 2f) {
            return;
        }
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float inset = Math.max(1f, dp(0.75f));
        tempRimRect.set(inset, inset, width - inset, height - inset);
        float r = Math.max(0f, Math.min(Math.min(tempRimRect.width(), tempRimRect.height()) / 2f, cornerRadiusPx - inset));

        // Top gloss highlight
        int topAlpha = Math.round(42 + 44 * intensity);
        float sheenH = Math.max(2f, tempRimRect.height() * 0.55f);
        sheenPaint.setShader(getOverlaySheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, topAlpha), sheenH));
        canvas.drawRoundRect(tempRimRect, r, r, sheenPaint);

        // Specular rim
        rimPaint.setStrokeWidth(Math.max(1f, dp(1f)));
        int rimTop = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round(70 + 60 * intensity));
        int rimBottom = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round(18 + 20 * intensity));
        rimPaint.setShader(getOverlayRimShader(rimTop, rimBottom, Math.max(2f, tempRimRect.height())));
        canvas.drawRoundRect(tempRimRect, r, r, rimPaint);
    }

    private static void drawShape(
            Canvas canvas,
            RectF rect,
            float uniformRadius,
            boolean uniformRadii,
            boolean sharp,
            Paint paint) {
        if (sharp) {
            canvas.drawRect(rect, paint);
        } else if (uniformRadii) {
            canvas.drawRoundRect(rect, uniformRadius, uniformRadius, paint);
        } else {
            canvas.drawPath(tempPath, paint);
        }
    }
}
