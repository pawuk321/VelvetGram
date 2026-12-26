package org.telegram.messenger.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;

import org.telegram.ui.ActionBar.Theme;

/**
 * Zero-allocation-per-frame iPhone / iOS 26 Liquid Glass surface renderer for VelvetGram.
 * Renders translucent frosted bodies, crisp micro-rim specular light catches, dynamic-height
 * 3-stop Fresnel hairline rims, chat bubble glass accents, floating pill lenses, and iOS 26
 * pill switches using fixed local-space shaders drawn under {@code canvas.translate(...)}.
 * Never allocates Paint/Shader/Path/RectF per frame and never mutates Shader.setLocalMatrix.
 */
public final class VelvetGlassHelper {

    private static final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint switchTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint switchRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint switchThumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint switchShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint switchThumbRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint popupShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint outBubbleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint typingGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint microMeshPaint = new Paint();

    private static BitmapShader cachedMicroMeshShader;
    private static int cachedMicroMeshTilePx;

    private static final Path tempPath = new Path();
    private static final RectF localRect = new RectF();
    private static final RectF tempRimRect = new RectF();
    private static final RectF tempBoundsRect = new RectF();
    private static final float[] tempRadii = new float[8];

    private static final long TYPING_GLOW_DURATION_MS = 460L;
    private static final long TYPING_GLOW_SWEEP_PERIOD_MS = 960L;
    private static volatile long lastTypingGlowTriggerMs = 0L;

    private static LinearGradient cachedOutBubbleFillShader;
    private static int cachedOutBubbleTopColor;
    private static int cachedOutBubbleBotColor;
    private static float cachedOutBubbleFillW;
    private static float cachedOutBubbleFillH;

    private static LinearGradient cachedBubbleBottomSheenShader;
    private static int cachedBubbleBottomSheenColor;
    private static float cachedBubbleBottomSheenHeight;

    private static LinearGradient cachedTypingGlowShader;
    private static int cachedTypingGlowBaseColor;
    private static float cachedTypingGlowBandWidth;

    private static LinearGradient cachedCardSheenShader;
    private static int cachedCardSheenTopColor;
    private static float cachedCardSheenHeight;

    private static LinearGradient cachedCardRimShader;
    private static int cachedCardRimTopColor;
    private static int cachedCardRimMidColor;
    private static int cachedCardRimBottomColor;
    private static float cachedCardRimHeight;

    private static LinearGradient cachedOverlaySheenShader;
    private static int cachedOverlaySheenTopColor;
    private static float cachedOverlaySheenHeight;

    private static LinearGradient cachedOverlayRimShader;
    private static int cachedOverlayRimTopColor;
    private static int cachedOverlayRimBottomColor;
    private static float cachedOverlayRimHeight;

    private static LinearGradient cachedBubbleRimShader;
    private static int cachedBubbleRimTopColor;
    private static int cachedBubbleRimMidColor;
    private static int cachedBubbleRimBottomColor;
    private static float cachedBubbleRimHeight;

    private static LinearGradient cachedBubbleSheenShader;
    private static int cachedBubbleSheenTopColor;
    private static float cachedBubbleSheenHeight;

    private static LinearGradient cachedSwitchOnShader;
    private static int cachedSwitchOnColor1;
    private static int cachedSwitchOnColor2;
    private static float cachedSwitchOnWidth;

    private static int cachedPopupShadowColor;
    private static float cachedPopupShadowRadius;

    static {
        rimPaint.setStyle(Paint.Style.STROKE);
        switchRimPaint.setStyle(Paint.Style.STROKE);
        switchThumbRingPaint.setStyle(Paint.Style.STROKE);
        typingGlowPaint.setStyle(Paint.Style.STROKE);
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

    private static LinearGradient getCardRimShader(int topColor, int midColor, int bottomColor, float heightPx) {
        if (cachedCardRimShader == null
                || cachedCardRimTopColor != topColor
                || cachedCardRimMidColor != midColor
                || cachedCardRimBottomColor != bottomColor
                || Math.abs(cachedCardRimHeight - heightPx) > 1f) {
            cachedCardRimTopColor = topColor;
            cachedCardRimMidColor = midColor;
            cachedCardRimBottomColor = bottomColor;
            cachedCardRimHeight = heightPx;
            cachedCardRimShader = new LinearGradient(
                    0f, 0f, 0f, heightPx,
                    new int[] { topColor, midColor, bottomColor },
                    new float[] { 0f, 0.52f, 1f },
                    Shader.TileMode.CLAMP
            );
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

    private static LinearGradient getBubbleRimShader(int topColor, int midColor, int bottomColor, float heightPx) {
        if (cachedBubbleRimShader == null
                || cachedBubbleRimTopColor != topColor
                || cachedBubbleRimMidColor != midColor
                || cachedBubbleRimBottomColor != bottomColor
                || Math.abs(cachedBubbleRimHeight - heightPx) > 1f) {
            cachedBubbleRimTopColor = topColor;
            cachedBubbleRimMidColor = midColor;
            cachedBubbleRimBottomColor = bottomColor;
            cachedBubbleRimHeight = heightPx;
            cachedBubbleRimShader = new LinearGradient(
                    0f, 0f, 0f, heightPx,
                    new int[] { topColor, midColor, bottomColor },
                    new float[] { 0f, 0.54f, 1f },
                    Shader.TileMode.CLAMP
            );
        }
        return cachedBubbleRimShader;
    }

    private static LinearGradient getBubbleSheenShader(int topColor, float heightPx) {
        if (cachedBubbleSheenShader == null
                || cachedBubbleSheenTopColor != topColor
                || Math.abs(cachedBubbleSheenHeight - heightPx) > 1f) {
            cachedBubbleSheenTopColor = topColor;
            cachedBubbleSheenHeight = heightPx;
            cachedBubbleSheenShader = new LinearGradient(0f, 0f, 0f, heightPx, topColor, 0x00FFFFFF, Shader.TileMode.CLAMP);
        }
        return cachedBubbleSheenShader;
    }

    private static LinearGradient getBubbleBottomSheenShader(int bottomColor, float heightPx) {
        if (cachedBubbleBottomSheenShader == null
                || cachedBubbleBottomSheenColor != bottomColor
                || Math.abs(cachedBubbleBottomSheenHeight - heightPx) > 1f) {
            cachedBubbleBottomSheenColor = bottomColor;
            cachedBubbleBottomSheenHeight = heightPx;
            cachedBubbleBottomSheenShader = new LinearGradient(0f, 0f, 0f, heightPx, 0x00FFFFFF, bottomColor, Shader.TileMode.CLAMP);
        }
        return cachedBubbleBottomSheenShader;
    }

    private static LinearGradient getOutBubbleFillShader(int topColor, int botColor, float w, float h) {
        if (cachedOutBubbleFillShader == null
                || cachedOutBubbleTopColor != topColor
                || cachedOutBubbleBotColor != botColor
                || Math.abs(cachedOutBubbleFillW - w) > 4f
                || Math.abs(cachedOutBubbleFillH - h) > 4f) {
            cachedOutBubbleTopColor = topColor;
            cachedOutBubbleBotColor = botColor;
            cachedOutBubbleFillW = w;
            cachedOutBubbleFillH = h;
            cachedOutBubbleFillShader = new LinearGradient(0f, 0f, w * 0.35f, h, topColor, botColor, Shader.TileMode.CLAMP);
        }
        return cachedOutBubbleFillShader;
    }

    /**
     * Triggers the Liquid Glass specular rim shimmer on the floating chat composer island while typing.
     */
    public static void triggerComposerTypingGlow() {
        lastTypingGlowTriggerMs = SystemClock.uptimeMillis();
    }

    /**
     * Returns normalized typing glow strength in {@code [0, 1]} for deterministic testing and rendering.
     */
    public static float computeTypingGlowStrength(long triggerMs, long nowMs) {
        if (triggerMs <= 0L || nowMs < triggerMs) {
            return 0f;
        }
        long elapsed = nowMs - triggerMs;
        if (elapsed >= TYPING_GLOW_DURATION_MS) {
            return 0f;
        }
        float t = elapsed / (float) TYPING_GLOW_DURATION_MS;
        // Smooth ease-out curve (1 - t)^2
        float inv = 1f - t;
        return inv * inv;
    }

    /**
     * Returns continuous smooth horizontal sweep position in {@code [0.12, 0.88]} driven by a
     * monotonic clock so rapid typing never teleports/resets the glass shimmer back to the left edge.
     */
    public static float computeTypingGlowPhase(long nowMs) {
        double angle = ((nowMs % TYPING_GLOW_SWEEP_PERIOD_MS) / (double) TYPING_GLOW_SWEEP_PERIOD_MS) * Math.PI * 2.0;
        float wave = 0.5f - 0.5f * (float) Math.cos(angle); // smooth 0 -> 1 -> 0
        return 0.12f + wave * 0.76f;
    }

    /**
     * Draws a silky accent-tinted specular shimmer gliding across a floating composer glass island
     * while the user types. Returns {@code true} if animation is still active and needs another frame.
     */
    public static boolean drawComposerTypingGlow(Canvas canvas, Rect bounds, float[] radii) {
        if (!VelvetConfig.typingSpringAnimation
                || VelvetConfig.animationStyle == VelvetConfig.ANIM_OFF
                || !VelvetConfig.isLiquidGlassActive()
                || bounds == null || bounds.width() <= 8 || bounds.height() <= 8) {
            return false;
        }
        long now = SystemClock.uptimeMillis();
        float strength = computeTypingGlowStrength(lastTypingGlowTriggerMs, now);
        if (strength <= 0.01f) {
            return false;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        int accent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.getLastResolvedAccent()
                : Theme.getColor(Theme.key_chats_actionBackground);
        int shimmerBase = VelvetColorMath.isMonochrome(accent)
                ? (isDark ? 0xFFFFFFFF : 0xFF64748B)
                : VelvetColorMath.blend(VelvetColorMath.opaque(accent), 0xFFFFFFFF, isDark ? 0.35f : 0.15f);

        float w = bounds.width();
        float h = bounds.height();
        int paintAlpha = Math.max(0, Math.min(255, Math.round((isDark ? 140 : 104) * strength)));
        float bandHalf = Math.max(dp(24), w * 0.28f);
        float bandWidth = bandHalf * 2f;

        // Zero-allocation per frame: shader is cached solely by base color & band width,
        // and translated smoothly via canvas.translate(...) + path/rect offset!
        if (cachedTypingGlowShader == null
                || cachedTypingGlowBaseColor != shimmerBase
                || Math.abs(cachedTypingGlowBandWidth - bandWidth) > 4f) {
            cachedTypingGlowBaseColor = shimmerBase;
            cachedTypingGlowBandWidth = bandWidth;
            int peakUnit = VelvetColorMath.withAlpha(shimmerBase, 255);
            int edgeUnit = VelvetColorMath.withAlpha(shimmerBase, 46);
            cachedTypingGlowShader = new LinearGradient(
                    -bandHalf, 0f, bandHalf, 0f,
                    new int[] { edgeUnit, peakUnit, edgeUnit },
                    new float[] { 0f, 0.5f, 1f },
                    Shader.TileMode.CLAMP
            );
        }

        float centerPx = computeTypingGlowPhase(now) * w;
        float strokeW = Math.max(1.2f, dpf2(1.45f));
        float inset = strokeW * 0.5f;

        canvas.save();
        canvas.translate(bounds.left + centerPx, bounds.top);
        tempRimRect.set(inset - centerPx, inset, w - inset - centerPx, h - inset);
        typingGlowPaint.setStrokeWidth(strokeW);
        typingGlowPaint.setShader(cachedTypingGlowShader);
        typingGlowPaint.setAlpha(paintAlpha);
        if (radii != null && radii.length == 8) {
            tempPath.rewind();
            for (int i = 0; i < 8; i++) {
                tempRadii[i] = Math.max(0f, radii[i] - inset);
            }
            tempPath.addRoundRect(tempRimRect, tempRadii, Path.Direction.CW);
            canvas.drawPath(tempPath, typingGlowPaint);
        } else {
            float desiredR = VelvetRadiusHelper.getInputIslandRadiusPx();
            float r = Math.max(0f, Math.min(h / 2f, desiredR) - inset);
            canvas.drawRoundRect(tempRimRect, r, r, typingGlowPaint);
        }
        typingGlowPaint.setShader(null);
        typingGlowPaint.setAlpha(255);
        canvas.restore();
        return true;
    }

    private static LinearGradient getSwitchOnShader(int c1, int c2, float widthPx) {
        if (cachedSwitchOnShader == null
                || cachedSwitchOnColor1 != c1
                || cachedSwitchOnColor2 != c2
                || Math.abs(cachedSwitchOnWidth - widthPx) > 0.5f) {
            cachedSwitchOnColor1 = c1;
            cachedSwitchOnColor2 = c2;
            cachedSwitchOnWidth = widthPx;
            cachedSwitchOnShader = new LinearGradient(0f, 0f, widthPx, 0f, c1, c2, Shader.TileMode.CLAMP);
        }
        return cachedSwitchOnShader;
    }

    /**
     * Returns the clean Plane 0 canvas background color (pure #000000 AMOLED, Obsidian Graphite,
     * or Cool Alabaster) — strictly zero painted blobs or nebula artifacts.
     */
    public static int resolveCanvasBackgroundColor(boolean isDark, boolean amoled) {
        if (amoled) {
            return VelvetColorMath.COLOR_AMOLED_BG;
        }
        return isDark ? 0xFF07080D : 0xFFF2F4F8;
    }

    /**
     * Draws an ultra-subtle geometric micro-mesh (0x07FFFFFF — >99.5% pure OLED black) onto dark/AMOLED
     * chat canvases so GPU AGSL refraction has crisp hairline geometry to bend optically without
     * brightening the OLED screen. Zero per-frame allocations (uses a single cached tile BitmapShader).
     */
    public static void drawAmoledMicroMesh(Canvas canvas, int width, int height) {
        if (width <= 0 || height <= 0 || !VelvetConfig.chatMicroMesh || !VelvetConfig.isLiquidGlassActive()) {
            return;
        }
        int tilePx = Math.max(16, dp(24));
        if (cachedMicroMeshShader == null || cachedMicroMeshTilePx != tilePx) {
            cachedMicroMeshTilePx = tilePx;
            Bitmap tile = Bitmap.createBitmap(tilePx, tilePx, Bitmap.Config.ARGB_8888);
            Canvas tileCanvas = new Canvas(tile);
            Paint p = new Paint();
            p.setColor(0x07FFFFFF);
            p.setStrokeWidth(1f);
            tileCanvas.drawLine(0f, 0.5f, tilePx, 0.5f, p);
            tileCanvas.drawLine(0.5f, 0f, 0.5f, tilePx, p);
            cachedMicroMeshShader = new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            microMeshPaint.setShader(cachedMicroMeshShader);
        }
        canvas.drawRect(0f, 0f, width, height, microMeshPaint);
    }

    /**
     * Draws a crisp iOS 26 Liquid Glass rounded section card (used by {@code RecyclerListView.drawBackgroundRect}).
     * Uses smoked translucent glass fill, a tight 9dp micro-rim top light catch (no washed-out fog),
     * and a dynamic-height 3-stop Fresnel hairline border matching the exact card height.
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

        canvas.save();
        canvas.translate(0f, rect.top);
        localRect.set(rect.left, 0f, rect.right, rect.height());

        if (!sharp && !uniformRadii) {
            tempPath.rewind();
            tempRadii[0] = tempRadii[1] = tempRadii[2] = tempRadii[3] = topRadius;
            tempRadii[4] = tempRadii[5] = tempRadii[6] = tempRadii[7] = bottomRadius;
            tempPath.addRoundRect(localRect, tempRadii, Path.Direction.CW);
        }

        // 1. Smoked obsidian / alabaster translucent glass body
        drawShape(canvas, localRect, topRadius, uniformRadii, sharp, fillPaint);

        // 2. Subtle 9dp micro-rim light catch (strictly tight specular edge, never a 26dp white fog band)
        int sheenTop = VelvetColorMath.computeGlassSpecularTop(isDark, intensity);
        int sheenTopAlpha = Math.round(VelvetColorMath.alpha(sheenTop) * 0.62f * clampedAlpha);
        float sheenHeight = Math.max(2f, Math.min(dp(9), localRect.height() * 0.25f));
        if (sheenTopAlpha > 1 && localRect.height() > 2f) {
            sheenPaint.setShader(getCardSheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenTopAlpha), sheenHeight));
            drawShape(canvas, localRect, topRadius, uniformRadii, sharp, sheenPaint);
        }

        // 3. Razor-sharp dynamic-height 3-stop Fresnel rim (top highlight -> subtle mid -> faint bottom bounce)
        int rimColor = VelvetColorMath.computeGlassRimColor(accent, isDark, intensity);
        int rimTopAlpha = Math.round(VelvetColorMath.alpha(rimColor) * clampedAlpha);
        int rimMidAlpha = Math.max(5, Math.round(rimTopAlpha * 0.20f));
        int rimBottomAlpha = Math.max(10, Math.round(rimTopAlpha * 0.36f));
        if (rimTopAlpha > 2) {
            float strokeW = Math.max(1f, dpf2(0.95f));
            rimPaint.setStrokeWidth(strokeW);
            rimPaint.setShader(getCardRimShader(
                    VelvetColorMath.withAlpha(rimColor, rimTopAlpha),
                    VelvetColorMath.withAlpha(rimColor, rimMidAlpha),
                    VelvetColorMath.withAlpha(rimColor, rimBottomAlpha),
                    Math.max(4f, localRect.height())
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
     * Draws true translucent Liquid Glass fill for outgoing personal chat message bubbles,
     * replacing flat opaque solid gradients with accent-tinted frosted crystal glass.
     */
    public static void drawGlassOutBubbleFill(Canvas canvas, Path bubblePath, Rect bounds, boolean isSelected, int alpha) {
        if (bubblePath == null || bounds == null || bounds.width() <= 2 || bounds.height() <= 2 || alpha <= 2) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
        int accent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.getLastResolvedAccent()
                : Theme.getColor(Theme.key_chats_actionBackground);
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float alphaFrac = Math.max(0f, Math.min(1f, alpha / 255f));

        int[] stops = VelvetColorMath.computeGlassBubbleOutStops(accent, isDark, amoled, intensity);
        int topFill = stops[0];
        int botFill = stops[1];
        if (isSelected) {
            int selTarget = isDark ? 0xFFFFFFFF : 0xFF000000;
            topFill = VelvetColorMath.withAlpha(
                    VelvetColorMath.blend(VelvetColorMath.opaque(topFill), selTarget, 0.16f),
                    Math.min(255, VelvetColorMath.alpha(topFill) + 28)
            );
            botFill = VelvetColorMath.withAlpha(
                    VelvetColorMath.blend(VelvetColorMath.opaque(botFill), selTarget, 0.16f),
                    Math.min(255, VelvetColorMath.alpha(botFill) + 28)
            );
        }
        topFill = VelvetColorMath.withAlpha(topFill, Math.round(VelvetColorMath.alpha(topFill) * alphaFrac));
        botFill = VelvetColorMath.withAlpha(botFill, Math.round(VelvetColorMath.alpha(botFill) * alphaFrac));

        float w = Math.max(4f, bounds.width());
        float h = Math.max(4f, bounds.height());

        tempPath.rewind();
        bubblePath.offset(-bounds.left, -bounds.top, tempPath);

        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        outBubbleFillPaint.setShader(getOutBubbleFillShader(topFill, botFill, w, h));
        canvas.drawPath(tempPath, outBubbleFillPaint);
        outBubbleFillPaint.setShader(null);
        canvas.restore();
    }

    /**
     * Draws a crisp iPhone Liquid Glass specular rim, top inner caustic highlight, and delicate
     * bottom curved-glass inner bounce over a Telegram chat bubble ({@code MessageDrawable}),
     * preserving Telegram's exact bubble path, tail, and grouped corners.
     */
    public static void drawGlassBubbleOverlay(Canvas canvas, Path bubblePath, Rect bounds, boolean isOut, int alpha) {
        if (!VelvetConfig.isLiquidGlassActive() || bubblePath == null || bounds == null
                || bounds.width() <= 4 || bounds.height() <= 4 || alpha <= 4) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float alphaFrac = Math.max(0f, Math.min(1f, alpha / 255f));
        float h = Math.max(4f, bounds.height());

        tempPath.rewind();
        bubblePath.offset(0f, -bounds.top, tempPath);

        canvas.save();
        canvas.translate(0f, bounds.top);
        canvas.clipPath(tempPath);

        // 1. Crisp top inner glass caustic sheen clipped strictly inside the bubble
        int sheenAlpha = isOut
                ? Math.round((isDark ? 30 + 28 * intensity : 48 + 30 * intensity) * alphaFrac)
                : Math.round((isDark ? 14 + 14 * intensity : 38 + 28 * intensity) * alphaFrac);
        float sheenH = Math.max(2f, Math.min(dp(26), h * 0.44f));
        if (sheenAlpha > 2) {
            sheenPaint.setShader(getBubbleSheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenAlpha), sheenH));
            canvas.drawRect(bounds.left, 0f, bounds.right, sheenH, sheenPaint);
        }

        // 2. Delicate bottom inner-bounce caustic reflection (creates authentic 3D Liquid Glass thickness)
        int botSheenAlpha = isOut
                ? Math.round((isDark ? 12 + 12 * intensity : 24 + 18 * intensity) * alphaFrac)
                : Math.round((isDark ? 7 + 8 * intensity : 18 + 14 * intensity) * alphaFrac);
        float botSheenH = Math.max(2f, Math.min(dp(12), h * 0.22f));
        if (botSheenAlpha > 2 && h > dp(24)) {
            canvas.save();
            canvas.translate(0f, h - botSheenH);
            sheenPaint.setShader(getBubbleBottomSheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, botSheenAlpha), botSheenH));
            canvas.drawRect(bounds.left, 0f, bounds.right, botSheenH, sheenPaint);
            canvas.restore();
        }

        // 3. Crisp 1dp top-lit refracting specular border along the exact bubble path
        //    (drawn inside clipPath with 2x stroke width -> exact 1dp clean inner hairline!)
        int accent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.getLastResolvedAccent()
                : Theme.getColor(Theme.key_chats_actionBackground);
        int topRimAlpha;
        int midRimAlpha;
        int bottomRimAlpha;
        int rimBase;
        if (isOut) {
            rimBase = VelvetColorMath.isMonochrome(accent)
                    ? 0xFFFFFFFF
                    : VelvetColorMath.blend(0xFFFFFFFF, VelvetColorMath.opaque(accent), isDark ? 0.16f : 0.10f);
            topRimAlpha = Math.round((isDark ? 94 + 54 * intensity : 118 + 54 * intensity) * alphaFrac);
            midRimAlpha = Math.round((isDark ? 22 + 16 * intensity : 32 + 20 * intensity) * alphaFrac);
            bottomRimAlpha = Math.round((isDark ? 42 + 28 * intensity : 54 + 28 * intensity) * alphaFrac);
        } else {
            rimBase = (isDark && !VelvetColorMath.isMonochrome(accent))
                    ? VelvetColorMath.blend(0xFFFFFFFF, VelvetColorMath.opaque(accent), 0.10f)
                    : 0xFFFFFFFF;
            topRimAlpha = Math.round((isDark ? 62 + 46 * intensity : 124 + 70 * intensity) * alphaFrac);
            midRimAlpha = Math.round((isDark ? 14 + 12 * intensity : 28 + 18 * intensity) * alphaFrac);
            bottomRimAlpha = Math.round((isDark ? 28 + 20 * intensity : 44 + 24 * intensity) * alphaFrac);
        }

        if (topRimAlpha > 2) {
            rimPaint.setStrokeWidth(Math.max(1.6f, dpf2(1.9f)));
            rimPaint.setShader(getBubbleRimShader(
                    VelvetColorMath.withAlpha(rimBase, topRimAlpha),
                    VelvetColorMath.withAlpha(rimBase, midRimAlpha),
                    VelvetColorMath.withAlpha(rimBase, bottomRimAlpha),
                    Math.max(4f, h)
            ));
            canvas.drawPath(tempPath, rimPaint);
        }
        canvas.restore();
    }

    /**
     * Draws a translucent Liquid Glass popup card for classic non-blur3 context menus and AlertDialogs,
     * respecting shadow paddings, translucent glass body, top specular sheen, and 1dp luminous rim.
     */
    public static void drawGlassPopupCard(
            Canvas canvas,
            Rect bounds,
            Rect paddings,
            float cornerRadiusPx,
            float alpha,
            int baseColor) {
        if (bounds == null || bounds.width() <= 4 || bounds.height() <= 4 || alpha <= 0.01f) {
            return;
        }
        float l = bounds.left + (paddings != null ? paddings.left : 0);
        float t = bounds.top + (paddings != null ? paddings.top : 0);
        float r = bounds.right - (paddings != null ? paddings.right : 0);
        float b = bounds.bottom - (paddings != null ? paddings.bottom : 0);
        if (r - l <= 4f || b - t <= 4f) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
        int accent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.getLastResolvedAccent()
                : Theme.getColor(Theme.key_chats_actionBackground);
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float clampedAlpha = Math.max(0f, Math.min(1f, alpha));

        int fillColor = VelvetColorMath.computeGlassPopupFill(baseColor, accent, isDark, amoled, intensity);
        int fillAlpha = Math.round(VelvetColorMath.alpha(fillColor) * clampedAlpha);
        float w = r - l;
        float h = b - t;
        float rad = Math.min(cornerRadiusPx, Math.min(w, h) / 2f);

        canvas.save();
        canvas.translate(l, t);
        localRect.set(0f, 0f, w, h);

        // 1. Soft hardware-accelerated outer ambient elevation shadow (clip interior out on API 28+
        //    so full-opacity shadow source casts a real blurred drop shadow without muddying the translucent glass)
        if (paddings != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            int shadowColor = VelvetColorMath.withAlpha(0xFF000000, Math.round((isDark ? 116 : 52) * clampedAlpha));
            float shadowRadius = dp(8f);
            if (cachedPopupShadowColor != shadowColor || Math.abs(cachedPopupShadowRadius - shadowRadius) > 0.5f) {
                cachedPopupShadowColor = shadowColor;
                cachedPopupShadowRadius = shadowRadius;
                popupShadowPaint.setColor(0xFF000000);
                popupShadowPaint.setShadowLayer(shadowRadius, 0f, dp(2.5f), shadowColor);
            }
            tempPath.rewind();
            tempPath.addRoundRect(localRect, rad, rad, Path.Direction.CW);
            canvas.save();
            canvas.clipOutPath(tempPath);
            canvas.drawRoundRect(localRect, rad, rad, popupShadowPaint);
            canvas.restore();
        }

        // 2. Translucent frosted glass fill
        fillPaint.setColor(VelvetColorMath.withAlpha(fillColor, fillAlpha));
        canvas.drawRoundRect(localRect, rad, rad, fillPaint);

        // 3. Subtle 9dp top micro-rim light catch (crisp edge reflection, no fog band)
        int sheenTop = VelvetColorMath.computeGlassSpecularTop(isDark, intensity);
        int sheenAlpha = Math.round(VelvetColorMath.alpha(sheenTop) * 0.60f * clampedAlpha);
        float sheenH = Math.max(2f, Math.min(dp(9), h * 0.28f));
        if (sheenAlpha > 2) {
            sheenPaint.setShader(getCardSheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenAlpha), sheenH));
            canvas.drawRoundRect(localRect, rad, rad, sheenPaint);
        }

        // 4. Crisp 1dp dynamic-height 3-stop Fresnel rim
        int rimColor = VelvetColorMath.computeGlassRimColor(accent, isDark, intensity);
        int rimTopAlpha = Math.round(Math.min(255, VelvetColorMath.alpha(rimColor) * 1.15f) * clampedAlpha);
        int rimMidAlpha = Math.max(6, Math.round(rimTopAlpha * 0.22f));
        int rimBotAlpha = Math.max(12, Math.round(rimTopAlpha * 0.36f));
        if (rimTopAlpha > 2) {
            float strokeW = Math.max(1f, dpf2(0.95f));
            float inset = strokeW * 0.5f;
            rimPaint.setStrokeWidth(strokeW);
            rimPaint.setShader(getCardRimShader(
                    VelvetColorMath.withAlpha(rimColor, rimTopAlpha),
                    VelvetColorMath.withAlpha(rimColor, rimMidAlpha),
                    VelvetColorMath.withAlpha(rimColor, rimBotAlpha),
                    Math.max(4f, h)
            ));
            tempRimRect.set(inset, inset, w - inset, h - inset);
            canvas.drawRoundRect(tempRimRect, Math.max(0f, rad - inset), Math.max(0f, rad - inset), rimPaint);
        }
        canvas.restore();
    }

    /**
     * Draws a crisp iPhone Liquid Glass top specular rim and inner gloss sheen along the rounded
     * top corners of a {@code BottomSheet}.
     */
    public static void drawGlassTopSheetRim(Canvas canvas, float left, float top, float right, float cornerRadiusPx, float alpha) {
        if (!VelvetConfig.isLiquidGlassActive() || right - left <= dp(24) || alpha <= 0.02f) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        int accent = VelvetConfig.isThemeOverrideActive()
                ? VelvetThemeEngine.getLastResolvedAccent()
                : Theme.getColor(Theme.key_chats_actionBackground);
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float clampedAlpha = Math.max(0f, Math.min(1f, alpha));
        float w = right - left;
        float rad = Math.min(cornerRadiusPx, w / 2f);
        float bandH = Math.max(rad + dp(8), dp(26));

        canvas.save();
        canvas.translate(left, top);
        canvas.clipRect(0f, 0f, w, bandH);

        // Top rounded rect extending below clip so only the top rounded edge & gloss appear
        localRect.set(0f, 0f, w, bandH + rad * 2f);
        int sheenAlpha = Math.round((isDark ? 16 + 16 * intensity : 42 + 32 * intensity) * clampedAlpha);
        if (sheenAlpha > 2) {
            sheenPaint.setShader(getOverlaySheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenAlpha), dp(22)));
            canvas.drawRoundRect(localRect, rad, rad, sheenPaint);
        }

        int rimColor = VelvetColorMath.computeGlassRimColor(accent, isDark, intensity);
        int rimTopAlpha = Math.round(VelvetColorMath.alpha(rimColor) * clampedAlpha);
        if (rimTopAlpha > 2) {
            float strokeW = Math.max(1f, dpf2(1f));
            float inset = strokeW * 0.5f;
            tempRimRect.set(inset, inset, w - inset, bandH + rad * 2f);
            rimPaint.setStrokeWidth(strokeW);
            rimPaint.setShader(getOverlayRimShader(
                    VelvetColorMath.withAlpha(rimColor, rimTopAlpha),
                    VelvetColorMath.withAlpha(rimColor, 0),
                    bandH
            ));
            canvas.drawRoundRect(tempRimRect, Math.max(0f, rad - inset), Math.max(0f, rad - inset), rimPaint);
        }
        canvas.restore();
    }

    /**
     * Draws a crisp iPhone Liquid Glass specular rim around floating chat date & service pills,
     * computing exact path bounds so single-line dates and multi-line service cards align cleanly.
     */
    public static void drawGlassPillRim(Canvas canvas, Path pillPath, float alpha) {
        if (!VelvetConfig.isLiquidGlassActive() || pillPath == null || alpha <= 0.02f) {
            return;
        }
        pillPath.computeBounds(tempBoundsRect, true);
        if (tempBoundsRect.width() <= 2f || tempBoundsRect.height() <= 2f) {
            return;
        }
        drawGlassPillRim(canvas, pillPath, tempBoundsRect.top, tempBoundsRect.height(), alpha);
    }

    /**
     * Draws a crisp iPhone Liquid Glass specular rim around floating chat date & service pills.
     */
    public static void drawGlassPillRim(Canvas canvas, Path pillPath, float topY, float heightPx, float alpha) {
        if (!VelvetConfig.isLiquidGlassActive() || pillPath == null || alpha <= 0.02f) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float clampedAlpha = Math.max(0f, Math.min(1f, alpha));
        int topAlpha = Math.round((isDark ? 66 + 44 * intensity : 130 + 60 * intensity) * clampedAlpha);
        int midAlpha = Math.round((isDark ? 16 + 12 * intensity : 32 + 20 * intensity) * clampedAlpha);
        int bottomAlpha = Math.round((isDark ? 32 + 22 * intensity : 54 + 28 * intensity) * clampedAlpha);
        float h = Math.max(dp(18), heightPx);

        tempPath.rewind();
        pillPath.offset(0f, -topY, tempPath);

        canvas.save();
        canvas.translate(0f, topY);
        canvas.clipPath(tempPath);
        rimPaint.setStrokeWidth(Math.max(1.5f, dpf2(1.7f)));
        rimPaint.setShader(getBubbleRimShader(
                VelvetColorMath.withAlpha(0xFFFFFFFF, topAlpha),
                VelvetColorMath.withAlpha(0xFFFFFFFF, midAlpha),
                VelvetColorMath.withAlpha(0xFFFFFFFF, bottomAlpha),
                h
        ));
        canvas.drawPath(tempPath, rimPaint);
        canvas.restore();
    }

    /**
     * Draws a delicate top inner glass sheen inside floating {@code BlurredBackgroundDrawable} islands
     * (chat 3-island header, bottom composer pill, dialogs bottom dock, search bar).
     */
    public static void drawFloatingIslandSheen(Canvas canvas, Rect bounds, float[] radii, float alpha) {
        if (!VelvetConfig.isLiquidGlassActive() || bounds == null
                || bounds.width() <= 4 || bounds.height() <= 4 || alpha <= 0.02f) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        float clampedAlpha = Math.max(0f, Math.min(1f, alpha));
        int topAlpha = Math.round((isDark ? 12 + 12 * intensity : 32 + 24 * intensity) * clampedAlpha);
        if (topAlpha <= 2) {
            return;
        }
        float h = bounds.height();
        float sheenH = Math.max(2f, Math.min(dp(9), h * 0.30f));

        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        localRect.set(0f, 0f, bounds.width(), h);
        sheenPaint.setShader(getOverlaySheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, topAlpha), sheenH));
        if (radii != null && radii.length == 8) {
            tempPath.rewind();
            tempPath.addRoundRect(localRect, radii, Path.Direction.CW);
            canvas.drawPath(tempPath, sheenPaint);
        } else {
            float r = h / 2f;
            canvas.drawRoundRect(localRect, r, r, sheenPaint);
        }
        canvas.restore();
    }

    /**
     * Draws an authentic iOS 26 Liquid Glass pill switch (50x30dp capsule with frosted translucent
     * OFF track, accent-harmonized ON gradient or luminous Pearl glass track, crisp 1dp Fresnel rim,
     * and elevated pure-white thumb with subtle slide/press stretch). Zero per-frame allocations.
     */
    public static void drawIosGlassSwitch(Canvas canvas, int viewWidth, int viewHeight, float progress, int accent, boolean isDark) {
        drawIosGlassSwitch(canvas, viewWidth, viewHeight, progress, false, accent, isDark);
    }

    public static void drawIosGlassSwitch(Canvas canvas, int viewWidth, int viewHeight, float progress, boolean pressed, int accent, boolean isDark) {
        if (viewWidth <= 0 || viewHeight <= 0) {
            return;
        }
        float p = Math.max(0f, Math.min(1f, progress));
        float targetW = dp(50);
        float targetH = dp(30);
        float trackW = viewWidth > targetW ? targetW : Math.max(viewWidth - dp(1), viewWidth * 0.96f);
        float trackH = viewHeight > targetH ? targetH : Math.max(viewHeight - dp(1), viewHeight * 0.95f);
        if (trackW <= dp(12) || trackH <= dp(10)) {
            return;
        }
        float left = (viewWidth - trackW) / 2f;
        float top = (viewHeight - trackH) / 2f;
        float radius = trackH / 2f;

        canvas.save();
        canvas.translate(left, top);
        localRect.set(0f, 0f, trackW, trackH);

        // 1. Base frosted glass OFF track
        int offFill = isDark ? 0x26FFFFFF : 0x2864748B;
        switchTrackPaint.setShader(null);
        switchTrackPaint.setColor(offFill);
        canvas.drawRoundRect(localRect, radius, radius, switchTrackPaint);

        // 2. Luminous accent-harmonized gradient ON track blended by progress
        int resolvedAccent = VelvetColorMath.opaque(accent);
        boolean lightAccent = VelvetColorMath.relativeLuminance(resolvedAccent) > 0.62;
        if (p > 0.01f) {
            int c1;
            int c2;
            if (lightAccent && VelvetColorMath.isMonochrome(resolvedAccent)) {
                // Monochrome Pearl/White accent: luminous smoked platinum glass so pure-white thumb pops crisply
                c1 = isDark ? 0xFF758094 : 0xFF94A3B8;
                c2 = isDark ? 0xFFCFD7E4 : 0xFFCBD5E1;
            } else {
                int shiftedDeep = VelvetColorMath.shiftGradientTone(resolvedAccent, false);
                c1 = VelvetColorMath.blend(resolvedAccent, shiftedDeep, isDark ? 0.35f : 0.22f);
                c2 = VelvetColorMath.blend(resolvedAccent, 0xFFFFFFFF, isDark ? 0.16f : 0.08f);
            }
            int onAlpha = Math.round(255 * p);
            switchTrackPaint.setShader(getSwitchOnShader(
                    VelvetColorMath.withAlpha(c1, onAlpha),
                    VelvetColorMath.withAlpha(c2, onAlpha),
                    trackW
            ));
            canvas.drawRoundRect(localRect, radius, radius, switchTrackPaint);
            switchTrackPaint.setShader(null);
        }

        // 3. Tight top micro-rim sheen on track
        int sheenAlpha = Math.round((isDark ? 20 : 38) + 16 * p);
        sheenPaint.setShader(getOverlaySheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenAlpha), Math.min(dp(8), trackH * 0.36f)));
        canvas.drawRoundRect(localRect, radius, radius, sheenPaint);

        // 4. Crisp 1dp top-lit Fresnel glass rim around track
        float strokeW = Math.max(1f, dpf2(0.95f));
        float inset = strokeW * 0.5f;
        tempRimRect.set(inset, inset, trackW - inset, trackH - inset);
        switchRimPaint.setStrokeWidth(strokeW);
        int rimTop = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round((isDark ? 60 : 114) + 46 * p));
        int rimBottom = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round((isDark ? 18 : 38) + 16 * p));
        switchRimPaint.setShader(getOverlayRimShader(rimTop, rimBottom, trackH));
        canvas.drawRoundRect(tempRimRect, radius - inset, radius - inset, switchRimPaint);

        // 5. Elevated solid pure-white iOS 26 thumb with tactile glide & press stretch
        float thumbPad = Math.max(dpf2(2.2f), trackH * 0.105f);
        float thumbDiameter = Math.max(dp(8), trackH - thumbPad * 2f);
        float thumbRadius = thumbDiameter / 2f;
        float travel = Math.max(0f, trackW - thumbPad * 2f - thumbDiameter);
        float cx = thumbPad + thumbRadius + travel * p;
        float cy = trackH / 2f;
        float midStretch = (float) Math.sin(p * Math.PI) * Math.min(dp(2.6f), travel * 0.22f);
        float pressStretch = pressed ? Math.min(dp(2.2f), travel * 0.16f) : 0f;
        float halfW = thumbRadius + midStretch + pressStretch;
        float minLeft = thumbPad;
        float maxRight = trackW - thumbPad;
        float thumbL = Math.max(minLeft, cx - halfW);
        float thumbR = Math.min(maxRight, cx + halfW);

        // Soft drop shadow behind thumb
        switchShadowPaint.setColor(lightAccent ? 0x5C000000 : (isDark ? 0x48000000 : 0x30000000));
        tempRimRect.set(thumbL, cy - thumbRadius + dp(1.2f), thumbR, cy + thumbRadius + dp(1.2f));
        canvas.drawRoundRect(tempRimRect, thumbRadius, thumbRadius, switchShadowPaint);

        // Crisp pure-white thumb
        switchThumbPaint.setColor(0xFFFFFFFF);
        tempRimRect.set(thumbL, cy - thumbRadius, thumbR, cy + thumbRadius);
        canvas.drawRoundRect(tempRimRect, thumbRadius, thumbRadius, switchThumbPaint);

        if (lightAccent && p > 0.1f) {
            switchThumbRingPaint.setStrokeWidth(dpf2(0.8f));
            switchThumbRingPaint.setColor(VelvetColorMath.withAlpha(0xFF10121C, Math.round(58 * p)));
            canvas.drawRoundRect(tempRimRect, thumbRadius, thumbRadius, switchThumbRingPaint);
        }

        canvas.restore();
    }

    /**
     * Reusable zero-allocation iOS 26 frosted Liquid Glass pill / lens renderer for tab lenses,
     * folder pills, reaction pills, pinned chat cards, reply quotes, and profile action pills.
     */
    public static void drawGlassLensPill(
            Canvas canvas,
            float left,
            float top,
            float right,
            float bottom,
            float cornerRadius,
            int fillColor,
            boolean isDark,
            float rimBoost) {
        float w = right - left;
        float h = bottom - top;
        if (w <= 2f || h <= 2f) {
            return;
        }
        float rad = Math.min(cornerRadius, Math.min(w, h) * 0.5f);
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();

        canvas.save();
        canvas.translate(left, top);
        localRect.set(0f, 0f, w, h);

        // 1. Translucent frosted glass body
        fillPaint.setColor(fillColor);
        canvas.drawRoundRect(localRect, rad, rad, fillPaint);

        // 2. Micro-rim top specular light catch (tight 7dp edge highlight)
        int sheenAlpha = Math.min(255, Math.round((isDark ? 18 + 14 * intensity : 48 + 26 * intensity) * rimBoost));
        if (sheenAlpha > 2) {
            float sheenH = Math.max(2f, Math.min(dp(7), h * 0.34f));
            sheenPaint.setShader(getOverlaySheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenAlpha), sheenH));
            canvas.drawRoundRect(localRect, rad, rad, sheenPaint);
        }

        // 3. 1dp 3-stop Fresnel specular rim
        int topRimAlpha = Math.min(255, Math.round((isDark ? 62 + 40 * intensity : 120 + 60 * intensity) * rimBoost));
        int midRimAlpha = Math.max(6, Math.round(topRimAlpha * 0.22f));
        int botRimAlpha = Math.max(10, Math.round(topRimAlpha * 0.38f));
        if (topRimAlpha > 2) {
            float strokeW = Math.max(1f, dpf2(0.95f));
            float inset = strokeW * 0.5f;
            tempRimRect.set(inset, inset, w - inset, h - inset);
            rimPaint.setStrokeWidth(strokeW);
            rimPaint.setShader(getCardRimShader(
                    VelvetColorMath.withAlpha(0xFFFFFFFF, topRimAlpha),
                    VelvetColorMath.withAlpha(0xFFFFFFFF, midRimAlpha),
                    VelvetColorMath.withAlpha(0xFFFFFFFF, botRimAlpha),
                    Math.max(4f, h)
            ));
            canvas.drawRoundRect(tempRimRect, Math.max(0f, rad - inset), Math.max(0f, rad - inset), rimPaint);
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
        int topAlpha = Math.round(38 + 42 * intensity);
        float sheenH = Math.max(2f, tempRimRect.height() * 0.48f);
        sheenPaint.setShader(getOverlaySheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, topAlpha), sheenH));
        canvas.drawRoundRect(tempRimRect, r, r, sheenPaint);

        // Specular rim
        rimPaint.setStrokeWidth(Math.max(1f, dpf2(1f)));
        int rimTop = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round(78 + 64 * intensity));
        int rimBottom = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round(18 + 22 * intensity));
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
