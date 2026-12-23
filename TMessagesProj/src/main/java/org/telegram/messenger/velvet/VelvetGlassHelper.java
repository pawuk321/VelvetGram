package org.telegram.messenger.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;

import org.telegram.ui.ActionBar.Theme;

/**
 * Zero-allocation-per-frame iPhone / iOS 26 Liquid Glass surface renderer for VelvetGram.
 * Renders translucent frosted bodies, whisper-clean top specular highlights, razor-sharp 1dp
 * top-lit hairline rims, chat bubble glass accents, floating date pill rims, ambient nebula
 * backdrops, and custom iOS/VisionOS pill switches using fixed local-space shaders drawn under
 * {@code canvas.translate(...)}. Never mutates {@code Shader.setLocalMatrix(...)} per draw call.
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
    private static final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint outBubbleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint typingGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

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
    private static int cachedTypingGlowColor;
    private static float cachedTypingGlowWidth;
    private static float cachedTypingGlowPhase;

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

    private static LinearGradient cachedBubbleRimShader;
    private static int cachedBubbleRimTopColor;
    private static int cachedBubbleRimBottomColor;
    private static float cachedBubbleRimHeight;

    private static LinearGradient cachedBubbleSheenShader;
    private static int cachedBubbleSheenTopColor;
    private static float cachedBubbleSheenHeight;

    private static LinearGradient cachedSwitchOnShader;
    private static int cachedSwitchOnColor1;
    private static int cachedSwitchOnColor2;
    private static float cachedSwitchOnWidth;

    private static RadialGradient cachedOrb1Shader;
    private static RadialGradient cachedOrb2Shader;
    private static int cachedOrbW;
    private static int cachedOrbH;
    private static int cachedOrbAccent;
    private static boolean cachedOrbDark;
    private static boolean cachedOrbAmoled;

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

    private static LinearGradient getBubbleRimShader(int topColor, int midColor, int bottomColor, float heightPx) {
        if (cachedBubbleRimShader == null
                || cachedBubbleRimTopColor != topColor
                || cachedBubbleRimBottomColor != bottomColor
                || Math.abs(cachedBubbleRimHeight - heightPx) > 1f) {
            cachedBubbleRimTopColor = topColor;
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
        int peakAlpha = Math.round((isDark ? 136 : 102) * strength);
        int edgeAlpha = Math.round((isDark ? 26 : 20) * strength);
        int peakColor = VelvetColorMath.withAlpha(shimmerBase, peakAlpha);
        int edgeColor = VelvetColorMath.withAlpha(shimmerBase, edgeAlpha);

        float center = computeTypingGlowPhase(now);
        float quantizedPhase = Math.round(center * 24f) / 24f;
        if (cachedTypingGlowShader == null
                || cachedTypingGlowColor != peakColor
                || Math.abs(cachedTypingGlowWidth - w) > 4f
                || Math.abs(cachedTypingGlowPhase - quantizedPhase) > 0.01f) {
            cachedTypingGlowColor = peakColor;
            cachedTypingGlowWidth = w;
            cachedTypingGlowPhase = quantizedPhase;
            float leftStop = Math.max(0f, quantizedPhase - 0.26f);
            float rightStop = Math.min(1f, quantizedPhase + 0.26f);
            cachedTypingGlowShader = new LinearGradient(
                    0f, 0f, w, 0f,
                    new int[] { edgeColor, peakColor, edgeColor },
                    new float[] { leftStop, quantizedPhase, rightStop },
                    Shader.TileMode.CLAMP
            );
        }

        float strokeW = Math.max(1.2f, dpf2(1.45f));
        float inset = strokeW * 0.5f;
        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        tempRimRect.set(inset, inset, w - inset, h - inset);
        typingGlowPaint.setStrokeWidth(strokeW);
        typingGlowPaint.setShader(cachedTypingGlowShader);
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
     * Draws an obsidian ambient nebula canvas (subtle violet & indigo glowing orbs behind glass cards).
     * Used by VelvetGram's Design, Ghost Mode, and Features control centers.
     */
    public static void drawAmbientNebulaBackground(Canvas canvas, int width, int height, int accent, boolean isDark, boolean amoled) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int baseBg;
        if (amoled) {
            baseBg = VelvetColorMath.COLOR_AMOLED_BG;
        } else if (isDark) {
            baseBg = 0xFF0A0A0F;
        } else {
            baseBg = 0xFFF3F4FA;
        }
        canvas.drawColor(baseBg);

        if (!VelvetConfig.frostedBlurEnabled) {
            return;
        }
        float intensity = VelvetRadiusHelper.getBlurIntensityFraction();
        if (intensity <= 0.01f) {
            return;
        }

        int resolvedAccent = VelvetColorMath.opaque(accent);
        if (cachedOrb1Shader == null
                || cachedOrb2Shader == null
                || cachedOrbW != width
                || cachedOrbH != height
                || cachedOrbAccent != resolvedAccent
                || cachedOrbDark != isDark
                || cachedOrbAmoled != amoled) {
            cachedOrbW = width;
            cachedOrbH = height;
            cachedOrbAccent = resolvedAccent;
            cachedOrbDark = isDark;
            cachedOrbAmoled = amoled;

            boolean mono = VelvetColorMath.isMonochrome(resolvedAccent);
            float r1 = Math.max(width, height) * 0.46f;
            float cx1 = width * 0.86f;
            float cy1 = height * 0.14f;
            int orb1Alpha = isDark ? (amoled ? (mono ? 16 : 22) : 42) : 26;
            cachedOrb1Shader = new RadialGradient(
                    cx1, cy1, Math.max(1f, r1),
                    VelvetColorMath.withAlpha(resolvedAccent, orb1Alpha),
                    VelvetColorMath.withAlpha(resolvedAccent, 0),
                    Shader.TileMode.CLAMP
            );

            int secondary = mono
                    ? (isDark ? 0xFFCBD5E1 : 0xFF94A3B8)
                    : VelvetColorMath.shiftGradientTone(resolvedAccent, false);
            float r2 = Math.max(width, height) * 0.44f;
            float cx2 = width * 0.14f;
            float cy2 = height * 0.68f;
            int orb2Alpha = isDark ? (amoled ? (mono ? 11 : 16) : 34) : 20;
            cachedOrb2Shader = new RadialGradient(
                    cx2, cy2, Math.max(1f, r2),
                    VelvetColorMath.withAlpha(secondary, orb2Alpha),
                    VelvetColorMath.withAlpha(secondary, 0),
                    Shader.TileMode.CLAMP
            );
        }

        orbPaint.setShader(cachedOrb1Shader);
        canvas.drawRect(0f, 0f, width, height, orbPaint);
        orbPaint.setShader(cachedOrb2Shader);
        canvas.drawRect(0f, 0f, width, height, orbPaint);
        orbPaint.setShader(null);
    }

    /**
     * Draws a crisp iOS 26 / Stitch Liquid Glass rounded section card (used by {@code RecyclerListView.drawBackgroundRect}).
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

        // 1. Crisp frosted obsidian / pearl glass body
        drawShape(canvas, localRect, topRadius, uniformRadii, sharp, fillPaint);

        // 2. Whisper-thin top glass sheen (26dp tight highlight — crisp & crystal clear, never foggy)
        int sheenTop = VelvetColorMath.computeGlassSpecularTop(isDark, intensity);
        int sheenTopAlpha = Math.round(VelvetColorMath.alpha(sheenTop) * clampedAlpha);
        float sheenHeight = Math.max(2f, dp(26));
        if (sheenTopAlpha > 1 && localRect.height() > 2f) {
            sheenPaint.setShader(getCardSheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenTopAlpha), sheenHeight));
            drawShape(canvas, localRect, topRadius, uniformRadii, sharp, sheenPaint);
        }

        // 3. Razor-sharp top-lit glass rim border (0x48FFFFFF -> 0x0DFFFFFF falloff)
        int rimColor = VelvetColorMath.computeGlassRimColor(accent, isDark, intensity);
        int rimTopAlpha = Math.round(VelvetColorMath.alpha(rimColor) * clampedAlpha);
        int rimBottomAlpha = Math.max(8, Math.round(rimTopAlpha * 0.22f));
        if (rimTopAlpha > 2) {
            float strokeW = Math.max(1f, dpf2(1f));
            rimPaint.setStrokeWidth(strokeW);
            rimPaint.setShader(getCardRimShader(
                    VelvetColorMath.withAlpha(rimColor, rimTopAlpha),
                    VelvetColorMath.withAlpha(rimColor, rimBottomAlpha),
                    Math.max(4f, dp(72))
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

        // Soft ambient drop shadow behind floating glass popup
        switchShadowPaint.setColor(VelvetColorMath.withAlpha(0xFF000000, Math.round((isDark ? 92 : 44) * clampedAlpha)));
        tempRimRect.set(0f, dp(3f), w, h + dp(4f));
        canvas.drawRoundRect(tempRimRect, rad, rad, switchShadowPaint);

        // 1. Translucent frosted glass fill
        fillPaint.setColor(VelvetColorMath.withAlpha(fillColor, fillAlpha));
        canvas.drawRoundRect(localRect, rad, rad, fillPaint);

        // 2. Top inner glass sheen
        int sheenTop = VelvetColorMath.computeGlassSpecularTop(isDark, intensity);
        int sheenAlpha = Math.round(VelvetColorMath.alpha(sheenTop) * clampedAlpha);
        float sheenH = Math.max(2f, Math.min(dp(26), h * 0.42f));
        if (sheenAlpha > 2) {
            sheenPaint.setShader(getCardSheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenAlpha), sheenH));
            canvas.drawRoundRect(localRect, rad, rad, sheenPaint);
        }

        // 3. Crisp 1dp top-lit luminous rim
        int rimColor = VelvetColorMath.computeGlassRimColor(accent, isDark, intensity);
        int rimTopAlpha = Math.round(Math.min(255, VelvetColorMath.alpha(rimColor) * 1.15f) * clampedAlpha);
        int rimBotAlpha = Math.max(10, Math.round(rimTopAlpha * 0.25f));
        if (rimTopAlpha > 2) {
            float strokeW = Math.max(1f, dpf2(1f));
            float inset = strokeW * 0.5f;
            rimPaint.setStrokeWidth(strokeW);
            rimPaint.setShader(getCardRimShader(
                    VelvetColorMath.withAlpha(rimColor, rimTopAlpha),
                    VelvetColorMath.withAlpha(rimColor, rimBotAlpha),
                    Math.max(4f, Math.min(dp(84), h))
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
        int topAlpha = Math.round((isDark ? 16 + 18 * intensity : 44 + 34 * intensity) * clampedAlpha);
        if (topAlpha <= 2) {
            return;
        }
        float h = bounds.height();
        float sheenH = Math.max(2f, Math.min(dp(20), h * 0.45f));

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
     * Draws an authentic iOS 26 / VisionOS Liquid Glass pill switch (46x26dp capsule with frosted
     * translucent OFF track, glowing Velvet gradient ON track, crisp specular rim, and solid white
     * elevated thumb). Zero per-frame allocations.
     */
    public static void drawIosGlassSwitch(Canvas canvas, int viewWidth, int viewHeight, float progress, int accent, boolean isDark) {
        if (viewWidth <= 0 || viewHeight <= 0) {
            return;
        }
        float p = Math.max(0f, Math.min(1f, progress));
        float targetW = dp(48);
        float targetH = dp(28);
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
                // Monochrome Pearl/White accent: refined frosted platinum glass track so white thumb stays crisp
                c1 = isDark ? 0xFF7D8798 : 0xFF94A3B8;
                c2 = isDark ? 0xFFC5CEDB : 0xFFCBD5E1;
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

        // 3. Subtle top inner specular sheen on track
        int sheenAlpha = Math.round((isDark ? 24 : 42) + 18 * p);
        sheenPaint.setShader(getOverlaySheenShader(VelvetColorMath.withAlpha(0xFFFFFFFF, sheenAlpha), trackH * 0.55f));
        canvas.drawRoundRect(localRect, radius, radius, sheenPaint);

        // 4. Crisp 1dp top-lit specular glass rim around track
        float strokeW = Math.max(1f, dpf2(1f));
        float inset = strokeW * 0.5f;
        tempRimRect.set(inset, inset, trackW - inset, trackH - inset);
        switchRimPaint.setStrokeWidth(strokeW);
        int rimTop = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round((isDark ? 56 : 110) + 46 * p));
        int rimBottom = VelvetColorMath.withAlpha(0xFFFFFFFF, Math.round((isDark ? 16 : 36) + 14 * p));
        switchRimPaint.setShader(getOverlayRimShader(rimTop, rimBottom, trackH));
        canvas.drawRoundRect(tempRimRect, radius - inset, radius - inset, switchRimPaint);

        // 5. Elevated solid pure-white iOS thumb with proportional padding & subtle mid-transition stretch
        float thumbPad = Math.max(dpf2(2f), trackH * 0.11f);
        float thumbDiameter = Math.max(dp(8), trackH - thumbPad * 2f);
        float thumbRadius = thumbDiameter / 2f;
        float travel = Math.max(0f, trackW - thumbPad * 2f - thumbDiameter);
        float cx = thumbPad + thumbRadius + travel * p;
        float cy = trackH / 2f;
        // Gentle iOS 26 tactile stretch while sliding
        float midStretch = (float) Math.sin(p * Math.PI) * Math.min(dp(2.2f), travel * 0.18f);
        float halfW = thumbRadius + midStretch;

        // Soft drop shadow behind thumb (slightly deeper on bright pearl/white track for crisp definition)
        switchShadowPaint.setColor(lightAccent ? 0x5C000000 : (isDark ? 0x44000000 : 0x2E000000));
        tempRimRect.set(cx - halfW, cy - thumbRadius + dp(1.2f), cx + halfW, cy + thumbRadius + dp(1.2f));
        canvas.drawRoundRect(tempRimRect, thumbRadius, thumbRadius, switchShadowPaint);

        // Crisp white thumb
        switchThumbPaint.setColor(0xFFFFFFFF);
        tempRimRect.set(cx - halfW, cy - thumbRadius, cx + halfW, cy + thumbRadius);
        canvas.drawRoundRect(tempRimRect, thumbRadius, thumbRadius, switchThumbPaint);

        if (lightAccent && p > 0.1f) {
            switchThumbRingPaint.setStrokeWidth(dpf2(0.8f));
            switchThumbRingPaint.setColor(VelvetColorMath.withAlpha(0xFF10121C, Math.round(54 * p)));
            canvas.drawRoundRect(tempRimRect, thumbRadius, thumbRadius, switchThumbRingPaint);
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
