package org.telegram.messenger.velvet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class VelvetDesignModuleTest {

    @Before
    public void setUp() {
        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_VELVET_NOIR);
    }

    @Test
    public void colorMath_parseHexColor_validAndInvalidInputs() {
        int fallback = 0xFF123456;
        assertEquals(0xFF8B5CF6, VelvetColorMath.parseHexColor("#8B5CF6", fallback));
        assertEquals(0xFF8B5CF6, VelvetColorMath.parseHexColor("8b5cf6", fallback));
        assertEquals(0xFF8B5CF6, VelvetColorMath.parseHexColor("  #8B5CF6  ", fallback));
        assertEquals(0x80AABBCC, VelvetColorMath.parseHexColor("#80AABBCC", fallback));

        // Edge / invalid inputs
        assertEquals(fallback, VelvetColorMath.parseHexColor(null, fallback));
        assertEquals(fallback, VelvetColorMath.parseHexColor("", fallback));
        assertEquals(fallback, VelvetColorMath.parseHexColor("#12345", fallback));
        assertEquals(fallback, VelvetColorMath.parseHexColor("#GGGGGG", fallback));
        assertEquals(fallback, VelvetColorMath.parseHexColor("not-a-color", fallback));

        assertEquals("#8B5CF6", VelvetColorMath.toHexString(0xFF8B5CF6));
        assertEquals("#000000", VelvetColorMath.toHexString(0xFF000000));
    }

    @Test
    public void colorMath_blendAndBrightnessClampSafely() {
        assertEquals(0xFF000000, VelvetColorMath.blend(0xFF000000, 0xFFFFFFFF, 0.0f));
        assertEquals(0xFFFFFFFF, VelvetColorMath.blend(0xFF000000, 0xFFFFFFFF, 1.0f));
        assertEquals(0xFF000000, VelvetColorMath.blend(0xFF000000, 0xFFFFFFFF, -5.0f));
        assertEquals(0xFFFFFFFF, VelvetColorMath.blend(0xFF000000, 0xFFFFFFFF, 5.0f));

        int mid = VelvetColorMath.blend(0xFF000000, 0xFFFFFFFF, 0.5f);
        assertEquals(128, VelvetColorMath.red(mid));
        assertEquals(128, VelvetColorMath.green(mid));
        assertEquals(128, VelvetColorMath.blue(mid));

        // Brightness preserves alpha and clamps RGB
        int brightened = VelvetColorMath.adjustBrightness(0x80804020, 4.0f);
        assertEquals(0x80, VelvetColorMath.alpha(brightened));
        assertEquals(255, VelvetColorMath.red(brightened));
        assertEquals(255, VelvetColorMath.green(brightened));
        assertEquals(128, VelvetColorMath.blue(brightened));

        int darkened = VelvetColorMath.adjustBrightness(0x80FFFFFF, -1.0f);
        assertEquals(0x80000000, darkened);
    }

    @Test
    public void colorMath_wcagContrastAndReadableAccent() {
        assertEquals(0.0, VelvetColorMath.relativeLuminance(0xFF000000), 1e-6);
        assertEquals(1.0, VelvetColorMath.relativeLuminance(0xFFFFFFFF), 1e-6);
        assertEquals(21.0, VelvetColorMath.contrastRatio(0xFFFFFFFF, 0xFF000000), 0.01);

        // Text on dark accent is white; text on light accent is deep charcoal
        assertEquals(0xFFFFFFFF, VelvetColorMath.deriveTextOnAccent(0xFF4C1D95));
        assertEquals(0xFF111116, VelvetColorMath.deriveTextOnAccent(0xFFFDE047));

        // Pure black accent on dark background must be lifted for readability
        int liftedDark = VelvetColorMath.ensureReadableAccent(0xFF050505, true);
        assertTrue(VelvetColorMath.contrastRatio(liftedDark, 0xFF0E0E14) >= 3.0);

        // Pure white accent on light background must be darkened for readability
        int darkenedLight = VelvetColorMath.ensureReadableAccent(0xFFFAFAFA, false);
        assertTrue(VelvetColorMath.contrastRatio(darkenedLight, 0xFFFFFFFF) >= 3.0);
    }

    @Test
    public void colorMath_computePaletteCoversDarkLightAndAmoled() {
        VelvetColorMath.VelvetPalette darkAmoled = VelvetColorMath.computePalette(0xFF8B5CF6, true, true);
        assertTrue(darkAmoled.isDark);
        assertTrue(darkAmoled.isAmoled);
        assertEquals(0xFF, VelvetColorMath.alpha(darkAmoled.accent));
        assertEquals(0xFF, VelvetColorMath.alpha(darkAmoled.outBubble1));
        assertTrue(darkAmoled.outBubble1 != darkAmoled.outBubble2);

        VelvetColorMath.VelvetPalette light = VelvetColorMath.computePalette(0xFF8B5CF6, false, false);
        assertFalse(light.isDark);
        assertFalse(light.isAmoled);
        // Light outgoing bubble should be pastel/light
        assertTrue(VelvetColorMath.relativeLuminance(light.outBubble1) > 0.5);
    }

    @Test
    public void config_presetsAndBoundaryClamping() {
        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_PURE_OLED_NEON);
        assertTrue(VelvetConfig.pureAmoledEnabled);
        assertTrue(VelvetConfig.isThemeOverrideActive());
        assertEquals(14, VelvetConfig.avatarRadiusDp);

        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_MATERIAL_YOU);
        assertTrue(VelvetConfig.materialYouEnabled);
        assertFalse(VelvetConfig.pureAmoledEnabled);

        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_STOCK);
        assertFalse(VelvetConfig.isThemeOverrideActive());
        assertFalse(VelvetConfig.isCustomAvatarRadiusActive());
        assertTrue(VelvetRadiusHelper.isFabCircular());
        assertEquals(VelvetConfig.ANIM_OFF, VelvetConfig.animationStyle);

        // Boundary clamps
        VelvetConfig.setAvatarRadiusDp(-50);
        assertEquals(VelvetConfig.MIN_AVATAR_RADIUS_DP, VelvetConfig.avatarRadiusDp);
        VelvetConfig.setAvatarRadiusDp(999);
        assertEquals(VelvetConfig.MAX_AVATAR_RADIUS_DP, VelvetConfig.avatarRadiusDp);

        VelvetConfig.setBubbleRadiusDp(-1);
        assertEquals(VelvetConfig.MIN_BUBBLE_RADIUS_DP, VelvetConfig.bubbleRadiusDp);
        VelvetConfig.setBubbleRadiusDp(100);
        assertEquals(VelvetConfig.MAX_BUBBLE_RADIUS_DP, VelvetConfig.bubbleRadiusDp);

        VelvetConfig.setInputBarRadiusDp(0);
        assertEquals(VelvetConfig.MIN_INPUT_RADIUS_DP, VelvetConfig.inputBarRadiusDp);
        VelvetConfig.setInputBarRadiusDp(500);
        assertEquals(VelvetConfig.MAX_INPUT_RADIUS_DP, VelvetConfig.inputBarRadiusDp);

        VelvetConfig.setFabRadiusDp(0);
        assertEquals(VelvetConfig.MIN_FAB_RADIUS_DP, VelvetConfig.fabRadiusDp);
        VelvetConfig.setFabRadiusDp(100);
        assertEquals(VelvetConfig.MAX_FAB_RADIUS_DP, VelvetConfig.fabRadiusDp);

        VelvetConfig.setBlurIntensity(-10);
        assertEquals(0, VelvetConfig.blurIntensity);
        VelvetConfig.setBlurIntensity(200);
        assertEquals(100, VelvetConfig.blurIntensity);

        // Custom accent disables Material You and enforces opaque alpha
        VelvetConfig.materialYouEnabled = true;
        VelvetConfig.setCustomAccentColor(0x00EC4899);
        assertEquals(0xFFEC4899, VelvetConfig.customAccentColor);
        assertTrue(VelvetConfig.customAccentEnabled);
        assertFalse(VelvetConfig.materialYouEnabled);
    }

    @Test
    public void radiusHelper_proportionalAvatarScalingAndBlurFraction() {
        assertEquals(0, VelvetRadiusHelper.computeProportionalAvatarRadius(0, 84));
        assertEquals(84, VelvetRadiusHelper.computeProportionalAvatarRadius(28, 84));
        assertEquals(42, VelvetRadiusHelper.computeProportionalAvatarRadius(14, 84));
        assertEquals(0, VelvetRadiusHelper.computeProportionalAvatarRadius(16, 0));
        assertEquals(0, VelvetRadiusHelper.computeProportionalAvatarRadius(16, -10));

        // Blur intensity fraction
        VelvetConfig.frostedBlurEnabled = false;
        assertEquals(0f, VelvetRadiusHelper.getBlurIntensityFraction(), 1e-5f);

        VelvetConfig.frostedBlurEnabled = true;
        VelvetConfig.setBlurIntensity(0);
        assertEquals(0.15f, VelvetRadiusHelper.getBlurIntensityFraction(), 1e-5f);
        VelvetConfig.setBlurIntensity(100);
        assertEquals(1.0f, VelvetRadiusHelper.getBlurIntensityFraction(), 1e-5f);
    }

    @Test
    public void animationEngine_physicsCurvesOrderedAndSafe() {
        assertEquals(0f, VelvetAnimationEngine.getStiffness(VelvetConfig.ANIM_OFF), 1e-5f);
        assertEquals(1.0f, VelvetAnimationEngine.getTypingPulseScale(VelvetConfig.ANIM_OFF), 1e-5f);
        assertEquals(1.0f, VelvetAnimationEngine.getSendBounceStartScale(VelvetConfig.ANIM_OFF), 1e-5f);

        // Bouncy is bouncier (lower damping, stronger pulse/dip) than Spring, which is bouncier than Subtle
        assertTrue(VelvetAnimationEngine.getDampingRatio(VelvetConfig.ANIM_BOUNCY)
                < VelvetAnimationEngine.getDampingRatio(VelvetConfig.ANIM_VELVET_SPRING));
        assertTrue(VelvetAnimationEngine.getDampingRatio(VelvetConfig.ANIM_VELVET_SPRING)
                < VelvetAnimationEngine.getDampingRatio(VelvetConfig.ANIM_SUBTLE));

        assertTrue(VelvetAnimationEngine.getTypingPulseScale(VelvetConfig.ANIM_BOUNCY)
                > VelvetAnimationEngine.getTypingPulseScale(VelvetConfig.ANIM_VELVET_SPRING));
        assertTrue(VelvetAnimationEngine.getTypingPulseScale(VelvetConfig.ANIM_VELVET_SPRING)
                > VelvetAnimationEngine.getTypingPulseScale(VelvetConfig.ANIM_SUBTLE));

        assertTrue(VelvetAnimationEngine.getSendBounceStartScale(VelvetConfig.ANIM_BOUNCY)
                < VelvetAnimationEngine.getSendBounceStartScale(VelvetConfig.ANIM_VELVET_SPRING));
        assertTrue(VelvetAnimationEngine.getSendBounceStartScale(VelvetConfig.ANIM_VELVET_SPRING)
                < VelvetAnimationEngine.getSendBounceStartScale(VelvetConfig.ANIM_SUBTLE));
    }

    @Test
    public void colorMath_parseHexColorOrNull_handlesWhiteWithoutSentinelCollision() {
        // 0xFFFFFFFF == -1 in Java int; parseHexColorOrNull must accept pure white!
        Integer white = VelvetColorMath.parseHexColorOrNull("#FFFFFF");
        assertTrue(white != null);
        assertEquals(0xFFFFFFFF, white.intValue());

        Integer whiteNoHash = VelvetColorMath.parseHexColorOrNull("ffffff");
        assertTrue(whiteNoHash != null);
        assertEquals(0xFFFFFFFF, whiteNoHash.intValue());

        Integer whiteArgb = VelvetColorMath.parseHexColorOrNull("#FFFFFFFF");
        assertTrue(whiteArgb != null);
        assertEquals(0xFFFFFFFF, whiteArgb.intValue());

        Integer black = VelvetColorMath.parseHexColorOrNull("#000000");
        assertTrue(black != null);
        assertEquals(0xFF000000, black.intValue());

        // Reject signed/malformed strings like "+12345" or "-12345"
        assertEquals(null, VelvetColorMath.parseHexColorOrNull("+12345"));
        assertEquals(null, VelvetColorMath.parseHexColorOrNull("-12345"));
        assertEquals(null, VelvetColorMath.parseHexColorOrNull("#XYZ123"));
        assertEquals(null, VelvetColorMath.parseHexColorOrNull(""));
        assertEquals(null, VelvetColorMath.parseHexColorOrNull(null));
    }

    @Test
    public void colorMath_allAccentSwatchesMaintainReadableContrastInAllModes() {
        boolean[][] modes = new boolean[][] {
                { false, false }, // Light
                { true, false },  // Dark
                { true, true }    // Pure AMOLED
        };
        for (int swatch : VelvetConfig.ACCENT_SWATCHES) {
            for (boolean[] mode : modes) {
                VelvetColorMath.VelvetPalette p = VelvetColorMath.computePalette(swatch, mode[0], mode[1]);
                // Any color's max contrast against {#FFFFFF, #111116} is mathematically >= 4.34 (WCAG AA UI >= 3.0).
                double onAccentContrast = VelvetColorMath.contrastRatio(p.textOnAccent, p.accent);
                assertTrue("Low contrast on accent for " + VelvetColorMath.toHexString(swatch)
                        + " (dark=" + mode[0] + "): " + onAccentContrast, onAccentContrast >= 4.2);

                double outTextContrast = VelvetColorMath.contrastRatio(p.outTextColor, p.outBubble1);
                assertTrue("Low contrast on outBubble for " + VelvetColorMath.toHexString(swatch)
                        + " (dark=" + mode[0] + "): " + outTextContrast, outTextContrast >= 4.2);
            }
        }
        // Specifically verify light Pearl Monochrome swatch gets dark foreground text (not unreadable white-on-white)
        VelvetColorMath.VelvetPalette pearlDark = VelvetColorMath.computePalette(0xFFE2E8F0, true, true);
        assertEquals(0xFF111116, pearlDark.textOnAccent);
        assertTrue(VelvetColorMath.contrastRatio(pearlDark.textOnAccent, pearlDark.accent) > 10.0);
    }

    @Test
    public void config_presetsSyncSharedConfigBubbleRadiusAndRevisionTracksMutations() {
        int rev0 = VelvetConfig.configRevision;
        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_AMETHYST_GLASS);
        assertTrue(VelvetConfig.configRevision > rev0);
        assertEquals(VelvetConfig.bubbleRadiusDp, org.telegram.messenger.SharedConfig.bubbleRadius);

        int rev1 = VelvetConfig.configRevision;
        VelvetConfig.setCardRadiusDp(26);
        assertTrue(VelvetConfig.configRevision > rev1);
        assertEquals(VelvetConfig.PRESET_CUSTOM, VelvetConfig.designPreset);

        int rev2 = VelvetConfig.configRevision;
        VelvetConfig.setCardRadiusDp(26); // no-op same value
        assertEquals(rev2, VelvetConfig.configRevision);

        VelvetConfig.setCustomAccentColor(0xFFFFFFFF);
        assertEquals(0xFFFFFFFF, VelvetConfig.customAccentColor);
        assertEquals(VelvetConfig.PRESET_CUSTOM, VelvetConfig.designPreset);
    }

    @Test
    public void radiusHelper_liquidGlassMultiplierAndGlassAlphaModulation() {
        VelvetConfig.frostedBlurEnabled = false;
        assertEquals(0f, VelvetRadiusHelper.getLiquidGlassIntensityMultiplier(), 1e-5f);
        assertEquals(0x80123456, VelvetRadiusHelper.adjustGlassBackgroundAlpha(0x80123456));

        VelvetConfig.frostedBlurEnabled = true;
        VelvetConfig.setBlurIntensity(0);
        float multMin = VelvetRadiusHelper.getLiquidGlassIntensityMultiplier();
        int alphaAtMin = VelvetColorMath.alpha(VelvetRadiusHelper.adjustGlassBackgroundAlpha(0xAA202030));

        VelvetConfig.setBlurIntensity(100);
        float multMax = VelvetRadiusHelper.getLiquidGlassIntensityMultiplier();
        int alphaAtMax = VelvetColorMath.alpha(VelvetRadiusHelper.adjustGlassBackgroundAlpha(0xAA202030));

        assertTrue(multMin > 0f && multMax > multMin);
        assertTrue("Higher blur intensity should produce clearer glass alpha", alphaAtMax < alphaAtMin);

        // Opaque (255) and fully transparent (0) colors remain untouched
        assertEquals(0xFF123456, VelvetRadiusHelper.adjustGlassBackgroundAlpha(0xFF123456));
        assertEquals(0x00123456, VelvetRadiusHelper.adjustGlassBackgroundAlpha(0x00123456));
    }

    @Test
    public void radiusHelper_clampedBubbleWidthAndAvailableTextWidth_neverOverflow() {
        // Fits naturally when measured text + 2*padding is between min and max
        assertEquals(186f, VelvetRadiusHelper.computeClampedBubbleWidth(159.2f, 13f, 96f, 260f), 1e-4f);

        // Short / empty text respects minWidthPx
        assertEquals(96f, VelvetRadiusHelper.computeClampedBubbleWidth(12f, 13f, 96f, 260f), 1e-4f);
        assertEquals(96f, VelvetRadiusHelper.computeClampedBubbleWidth(0f, 13f, 96f, 260f), 1e-4f);

        // Long text (e.g. Russian preview outgoing bubble) clamps strictly to maxWidthPx
        assertEquals(260f, VelvetRadiusHelper.computeClampedBubbleWidth(310f, 13f, 96f, 260f), 1e-4f);

        // Ultra-narrow viewport where minWidthPx > maxWidthPx clamps to maxWidthPx
        assertEquals(64f, VelvetRadiusHelper.computeClampedBubbleWidth(200f, 13f, 96f, 64f), 1e-4f);

        // Non-finite and negative edge inputs never produce NaN/negative widths
        assertEquals(0f, VelvetRadiusHelper.computeClampedBubbleWidth(100f, 13f, 96f, 0f), 1e-4f);
        assertEquals(0f, VelvetRadiusHelper.computeClampedBubbleWidth(100f, 13f, 96f, -50f), 1e-4f);
        assertEquals(0f, VelvetRadiusHelper.computeClampedBubbleWidth(100f, 13f, 96f, Float.NaN), 1e-4f);
        assertEquals(96f, VelvetRadiusHelper.computeClampedBubbleWidth(Float.NaN, -5f, 96f, 260f), 1e-4f);
        assertEquals(96f, VelvetRadiusHelper.computeClampedBubbleWidth(-20f, Float.POSITIVE_INFINITY, 96f, 260f), 1e-4f);

        // Available inner text width inside bubbles & input pill
        assertEquals(234f, VelvetRadiusHelper.computeAvailableTextWidth(260f, 13f), 1e-4f);
        assertEquals(0f, VelvetRadiusHelper.computeAvailableTextWidth(20f, 14f), 1e-4f);
        assertEquals(0f, VelvetRadiusHelper.computeAvailableTextWidth(-10f, 14f), 1e-4f);
        assertEquals(0f, VelvetRadiusHelper.computeAvailableTextWidth(Float.NaN, 14f), 1e-4f);
        assertEquals(120f, VelvetRadiusHelper.computeAvailableTextWidth(120f, -5f), 1e-4f);
    }

    @Test
    public void radiusHelper_preservesSpecialDialogBaseRadii() {
        // Community avatar base radius dp(12) -> 36px at 3x density
        assertEquals(36, VelvetRadiusHelper.computeProportionalAvatarRadius(VelvetConfig.MAX_AVATAR_RADIUS_DP, 36));
        assertEquals(18, VelvetRadiusHelper.computeProportionalAvatarRadius(14, 36));
        assertEquals(0, VelvetRadiusHelper.computeProportionalAvatarRadius(0, 36));

        // Forum / Saved Messages-as-chats base radius dp(16) -> 48px at 3x density
        assertEquals(48, VelvetRadiusHelper.computeProportionalAvatarRadius(VelvetConfig.MAX_AVATAR_RADIUS_DP, 48));
        assertEquals(24, VelvetRadiusHelper.computeProportionalAvatarRadius(14, 48));
        assertEquals(0, VelvetRadiusHelper.computeProportionalAvatarRadius(0, 48));
    }

    @Test
    public void colorMath_outgoingLinkColorMaintainsContrastOnAllSwatchesAndExtremes() {
        boolean[][] modes = new boolean[][] {
                { false, false }, // Light
                { true, false },  // Dark
                { true, true }    // Pure AMOLED
        };
        int[] accents = new int[VelvetConfig.ACCENT_SWATCHES.length + 3];
        System.arraycopy(VelvetConfig.ACCENT_SWATCHES, 0, accents, 0, VelvetConfig.ACCENT_SWATCHES.length);
        accents[VelvetConfig.ACCENT_SWATCHES.length] = 0xFFFFFFFF;
        accents[VelvetConfig.ACCENT_SWATCHES.length + 1] = 0xFF000000;
        accents[VelvetConfig.ACCENT_SWATCHES.length + 2] = 0xFFFDE047;

        for (int accent : accents) {
            for (boolean[] mode : modes) {
                VelvetColorMath.VelvetPalette p = VelvetColorMath.computePalette(accent, mode[0], mode[1]);
                double linkContrast = VelvetColorMath.contrastRatio(p.outLinkColor, p.outBubble1);
                assertTrue("Low outLinkColor contrast for " + VelvetColorMath.toHexString(accent)
                        + " (dark=" + mode[0] + ", amoled=" + mode[1] + "): " + linkContrast,
                        linkContrast >= 4.2);
                assertEquals(0xFF, VelvetColorMath.alpha(p.outLinkColor));
            }
        }
    }

    @Test
    public void colorMath_recolorBlueAccent_shiftsAllTelegramBluesAndPreservesNonBlues() {
        int purple = 0xFF8B5CF6; // hue ~258
        int emerald = 0xFF10B981; // hue ~160

        // All signature Telegram blue UI colors (Light ActionBar, buttons, FAB, Dark blue, Night surfaces)
        int[] telegramBlues = new int[] {
                0xFF527DA3, // Light ActionBar
                0xFF2481CC, // Light links & buttons
                0xFF3390EC, // Light FAB
                0xFF64B5EF, // Dark blue accents
                0xFF2B5278, // Dark outgoing bubble
                0xFF1D2733, // Night Blue dark surface
                0xFF212D3B, // Night Blue action bar
                0x802481CC  // Translucent blue highlight
        };
        float[] hsv = new float[3];
        for (int blue : telegramBlues) {
            int shiftedPurple = VelvetColorMath.recolorBlueAccent(blue, purple, true);
            assertTrue("Expected Telegram blue " + Integer.toHexString(blue) + " to shift", shiftedPurple != blue);
            assertEquals("Alpha must be preserved", VelvetColorMath.alpha(blue), VelvetColorMath.alpha(shiftedPurple));
            VelvetColorMath.rgbToHsv(shiftedPurple, hsv);
            assertTrue("Shifted hue should be near purple (~258), got " + hsv[0],
                    Math.abs(hsv[0] - 258f) < 12f);

            int shiftedEmerald = VelvetColorMath.recolorBlueAccent(blue, emerald, false);
            assertTrue(shiftedEmerald != blue);
            VelvetColorMath.rgbToHsv(shiftedEmerald, hsv);
            assertTrue("Shifted hue should be near emerald (~160), got " + hsv[0],
                    Math.abs(hsv[0] - 160f) < 12f);
        }

        // Semantic non-blues and neutrals MUST remain completely untouched
        int[] preserved = new int[] {
                0xFFE53935, // Red error/destructive
                0xFF4ECC5E, // Green call/online
                0xFFF59E0B, // Amber/orange
                0xFF808080, // Neutral gray
                0xFF000000, // Pure black
                0xFFFFFFFF, // Pure white
                0x002481CC  // Fully transparent
        };
        for (int color : preserved) {
            assertEquals("Non-blue color should be untouched: " + Integer.toHexString(color),
                    color, VelvetColorMath.recolorBlueAccent(color, purple, true));
        }

        // Pearl monochrome accent desaturates blue cleanly
        int mono = VelvetColorMath.recolorBlueAccent(0xFF2481CC, 0xFFE2E8F0, false);
        VelvetColorMath.rgbToHsv(mono, hsv);
        assertTrue("Monochrome shift should have very low saturation, got " + hsv[1], hsv[1] < 0.15f);
    }

    @Test
    public void glassMath_liquidGlassCardColorsValidAcrossModes() {
        int lightFill = VelvetColorMath.computeGlassCardFill(0xFFFFFFFF, 0xFF8B5CF6, false, false, 0.8f);
        assertTrue(VelvetColorMath.alpha(lightFill) < 255 && VelvetColorMath.alpha(lightFill) > 180);

        int darkFill = VelvetColorMath.computeGlassCardFill(0xFF1D2733, 0xFF8B5CF6, true, false, 0.8f);
        assertTrue(VelvetColorMath.alpha(darkFill) < 255 && VelvetColorMath.alpha(darkFill) > 170);

        int amoledFill = VelvetColorMath.computeGlassCardFill(0xFF0C0C12, 0xFF8B5CF6, true, true, 0.8f);
        assertTrue(VelvetColorMath.alpha(amoledFill) < 255 && VelvetColorMath.alpha(amoledFill) > 180);

        int specDark = VelvetColorMath.computeGlassSpecularTop(true, 1.0f);
        int specLight = VelvetColorMath.computeGlassSpecularTop(false, 1.0f);
        assertTrue(VelvetColorMath.alpha(specDark) > 0);
        assertTrue(VelvetColorMath.alpha(specLight) > VelvetColorMath.alpha(specDark));

        int rimDark = VelvetColorMath.computeGlassRimColor(0xFF8B5CF6, true, 0.8f);
        int rimLight = VelvetColorMath.computeGlassRimColor(0xFF8B5CF6, false, 0.8f);
        assertTrue(VelvetColorMath.alpha(rimDark) > 20);
        assertTrue(VelvetColorMath.alpha(rimLight) > 40);

        // Incoming glass bubbles are translucent frosted glass across dark, AMOLED, and light
        int inDark = VelvetColorMath.computeGlassBubbleInFill(0xFF1F2230, 0xFF8B5CF6, true, false, 0.8f);
        int inAmoled = VelvetColorMath.computeGlassBubbleInFill(0xFF121218, 0xFF8B5CF6, true, true, 0.8f);
        int inLight = VelvetColorMath.computeGlassBubbleInFill(0xFFFFFFFF, 0xFF8B5CF6, false, false, 0.8f);
        assertTrue(VelvetColorMath.alpha(inDark) < 235 && VelvetColorMath.alpha(inDark) > 170);
        assertTrue(VelvetColorMath.alpha(inAmoled) < 235 && VelvetColorMath.alpha(inAmoled) > 170);
        assertTrue(VelvetColorMath.alpha(inLight) < 245 && VelvetColorMath.alpha(inLight) > 190);

        // Floating glass islands: preserves 0/255 alpha, boosts faint Telegram dark strokes into crisp specular rims
        assertEquals(0x00123456, VelvetColorMath.computeFloatingGlassBackground(0x00123456, 0xFF8B5CF6, true, false, 0.8f));
        assertEquals(0xFF123456, VelvetColorMath.computeFloatingGlassBackground(0xFF123456, 0xFF8B5CF6, true, false, 0.8f));
        int floatingDark = VelvetColorMath.computeFloatingGlassBackground(0xD91E202C, 0xFF8B5CF6, true, false, 0.8f);
        assertTrue(VelvetColorMath.alpha(floatingDark) >= 128 && VelvetColorMath.alpha(floatingDark) <= 220);

        int floatingAmoled = VelvetColorMath.computeFloatingGlassBackground(0xD91E202C, 0xFF8B5CF6, true, true, 0.8f);
        assertTrue(VelvetColorMath.alpha(floatingAmoled) >= 148 && VelvetColorMath.alpha(floatingAmoled) <= 173);
        // Faint overlays are not lifted to the glass floor, and dark surfaces in light themes are not whitened
        assertTrue(VelvetColorMath.alpha(VelvetColorMath.computeFloatingGlassBackground(0x33000000, 0xFF8B5CF6, true, true, 0.8f)) <= 0x33);
        assertTrue(VelvetColorMath.alpha(VelvetColorMath.computeFloatingGlassBackground(0x13000000, 0xFF8B5CF6, false, false, 0.8f)) <= 0x13);
        assertEquals(0x282828, VelvetColorMath.computeFloatingGlassBackground(0xD1282828, 0xFF8B5CF6, false, false, 0.8f) & 0xFFFFFF);

        assertEquals(0, VelvetColorMath.computeFloatingGlassStrokeTop(0, 0xFF8B5CF6, true, 0.8f));
        assertEquals(0, VelvetColorMath.computeFloatingGlassStrokeBottom(0, true, 0.8f));
        int boostedTopDark = VelvetColorMath.computeFloatingGlassStrokeTop(0x06FFFFFF, 0xFF8B5CF6, true, 0.8f);
        int boostedBottomDark = VelvetColorMath.computeFloatingGlassStrokeBottom(0x11FFFFFF, true, 0.8f);
        assertTrue("Expected boosted dark top specular stroke >= 70, got " + VelvetColorMath.alpha(boostedTopDark),
                VelvetColorMath.alpha(boostedTopDark) >= 70);
        assertTrue(VelvetColorMath.alpha(boostedBottomDark) >= 24);

        // Synthetic menu/bulletin glass rim from minimal non-zero seed (0x01FFFFFF) also produces crisp specular stroke
        int syntheticMenuTop = VelvetColorMath.computeFloatingGlassStrokeTop(0x01FFFFFF, 0xFF10B981, true, 0.78f);
        int syntheticMenuBottom = VelvetColorMath.computeFloatingGlassStrokeBottom(0x01FFFFFF, true, 0.78f);
        assertTrue(VelvetColorMath.alpha(syntheticMenuTop) >= 70);
        assertTrue(VelvetColorMath.alpha(syntheticMenuBottom) >= 24);
    }

    @Test
    public void localization_enAndRuVelvetStringsMatchExactlyAndAreRegisteredInBuildPlugin() throws Exception {
        java.io.File projectDir = new java.io.File("src/main/res");
        if (!projectDir.exists()) {
            projectDir = new java.io.File("TMessagesProj/src/main/res");
        }
        java.io.File enFile = new java.io.File(projectDir, "values/velvet_strings.xml");
        java.io.File ruFile = new java.io.File(projectDir, "values-ru/velvet_strings.xml");
        assertTrue("Missing EN velvet_strings.xml at " + enFile.getAbsolutePath(), enFile.exists());
        assertTrue("Missing RU velvet_strings.xml at " + ruFile.getAbsolutePath(), ruFile.exists());

        java.util.Set<String> enKeys = parseStringKeys(enFile);
        java.util.Set<String> ruKeys = parseStringKeys(ruFile);
        assertTrue("Expected >= 50 VelvetGram strings, found " + enKeys.size(), enKeys.size() >= 50);
        assertEquals("EN and RU velvet_strings.xml key sets must match 100%", enKeys, ruKeys);

        // Verify TelegramBuildAppPlugin includes velvet_strings.xml so TelegramStringsTask packs them into .bin assets
        java.io.File absResDir = projectDir.getAbsoluteFile();
        java.io.File repoRoot = absResDir.getParentFile().getParentFile().getParentFile().getParentFile();
        java.io.File pluginFile = new java.io.File(repoRoot,
                "buildSrc/src/main/kotlin/org/telegram/plugin/TelegramBuildAppPlugin.kt");
        assertTrue("Missing TelegramBuildAppPlugin.kt at " + pluginFile.getAbsolutePath(), pluginFile.exists());
        String pluginText = new String(java.nio.file.Files.readAllBytes(pluginFile.toPath()), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue("TelegramBuildAppPlugin must include velvet_strings.xml", pluginText.contains("velvet_strings.xml"));
        assertTrue("TelegramBuildAppPlugin must include values-*/velvet_strings.xml", pluginText.contains("values-*/velvet_strings.xml"));
    }

    @Test
    public void recolorBlueAccent_shiftsLightPastelBlues_butPreservesNeutralMidGrays() {
        int amethyst = 0xFF8B5CF6;
        // Real Telegram pastel sky-blue theme fields (Arctic / BlueBubbles / DarkBlue)
        int[] pastelBlues = new int[] {
                0xFFE5F4FF, // chat_inBubbleSelected
                0xFFEBF3FC, // chat_inFileBackground
                0xFFE0EFF5, // dialogLineProgressBackground
                0x14E6F7FF  // profile_tabSelector / listSelectorSDK21
        };
        float[] hsv = new float[3];
        for (int pastel : pastelBlues) {
            int shifted = VelvetColorMath.recolorBlueAccent(pastel, amethyst, false);
            assertEquals("Alpha must be preserved for pastel blue", VelvetColorMath.alpha(pastel), VelvetColorMath.alpha(shifted));
            VelvetColorMath.rgbToHsv(shifted, hsv);
            assertTrue("Pastel blue should shift out of blue hue band, got h=" + hsv[0], hsv[0] > 240f);
        }

        // Neutral slate mid-grays must remain untouched
        assertEquals(0xFF8B929A, VelvetColorMath.recolorBlueAccent(0xFF8B929A, amethyst, false));
        assertEquals(0xFF424449, VelvetColorMath.recolorBlueAccent(0xFF424449, amethyst, false));
    }

    @Test
    public void glassMath_outgoingBubblesAreTrueLiquidGlassAndMonochromeSafeOnAmoled() {
        // Monochrome detection & neutral gradient shifting (never injects cyan/pink into white/pearl)
        assertTrue(VelvetColorMath.isMonochrome(0xFFFFFFFF));
        assertTrue(VelvetColorMath.isMonochrome(0xFFE2E8F0));
        assertFalse(VelvetColorMath.isMonochrome(0xFF8B5CF6));
        assertFalse(VelvetColorMath.isMonochrome(0xFF10B981));

        float[] hsv = new float[3];
        int shiftedWhiteCool = VelvetColorMath.shiftGradientTone(0xFFFFFFFF, false);
        int shiftedWhiteWarm = VelvetColorMath.shiftGradientTone(0xFFE2E8F0, true);
        VelvetColorMath.rgbToHsv(shiftedWhiteCool, hsv);
        assertTrue("Monochrome cool shift must stay neutral (low saturation), got " + hsv[1], hsv[1] < 0.22f);
        VelvetColorMath.rgbToHsv(shiftedWhiteWarm, hsv);
        assertTrue("Monochrome warm shift must stay neutral (low saturation), got " + hsv[1], hsv[1] < 0.22f);

        // Outgoing Liquid Glass bubbles must be translucent across all swatches and modes
        boolean[][] modes = new boolean[][] {
                { false, false },
                { true, false },
                { true, true }
        };
        for (int swatch : VelvetConfig.ACCENT_SWATCHES) {
            for (boolean[] mode : modes) {
                int[] low = VelvetColorMath.computeGlassBubbleOutStops(swatch, mode[0], mode[1], 0.2f);
                int[] high = VelvetColorMath.computeGlassBubbleOutStops(swatch, mode[0], mode[1], 0.95f);
                assertEquals(2, low.length);
                assertEquals(2, high.length);
                assertTrue("Outgoing glass top must be translucent (<255)", VelvetColorMath.alpha(high[0]) < 240);
                assertTrue("Outgoing glass bottom must be translucent (<255)", VelvetColorMath.alpha(high[1]) < 245);
                assertTrue("Higher intensity must yield clearer glass", VelvetColorMath.alpha(high[0]) < VelvetColorMath.alpha(low[0]));
            }
        }

        // AMOLED + White/Pearl outgoing bubble must be deep smoked-crystal glass (NOT bright white slab) with crisp white text
        VelvetColorMath.VelvetPalette amoledPearl = VelvetColorMath.computePalette(0xFFE2E8F0, true, true);
        assertTrue("AMOLED pearl outgoing bubble must be dark smoked glass, got lum="
                + VelvetColorMath.relativeLuminance(amoledPearl.outBubble1),
                VelvetColorMath.relativeLuminance(amoledPearl.outBubble1) < 0.08);
        assertEquals(0xFFFFFFFF, amoledPearl.outTextColor);
        assertTrue(VelvetColorMath.contrastRatio(amoledPearl.outTextColor, amoledPearl.outBubble1) > 10.0);

        // Popup glass fill is translucent across all modes
        int popupAmoled = VelvetColorMath.computeGlassPopupFill(0xFF0C0C12, 0xFFE2E8F0, true, true, 0.85f);
        int popupDark = VelvetColorMath.computeGlassPopupFill(0xFF1E2230, 0xFF8B5CF6, true, false, 0.85f);
        int popupLight = VelvetColorMath.computeGlassPopupFill(0xFFFFFFFF, 0xFF8B5CF6, false, false, 0.85f);
        assertTrue(VelvetColorMath.alpha(popupAmoled) < 230 && VelvetColorMath.alpha(popupAmoled) > 170);
        assertTrue(VelvetColorMath.alpha(popupDark) < 230 && VelvetColorMath.alpha(popupDark) > 170);
        assertTrue(VelvetColorMath.alpha(popupLight) < 240 && VelvetColorMath.alpha(popupLight) > 190);
    }

    @Test
    public void config_amoledPearlPresetAndLocalEmojiStatusPersistence() {
        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_AMOLED_PEARL);
        assertTrue(VelvetConfig.pureAmoledEnabled);
        assertTrue(VelvetConfig.isLiquidGlassActive());
        assertEquals(0xFFE2E8F0, VelvetConfig.customAccentColor);
        assertEquals(84, VelvetConfig.blurIntensity);

        // Local Emoji Status save, expiry, multi-account isolation, and restoration onto TLRPC.User
        VelvetConfig.clearLocalEmojiStatusMemoryCache();
        VelvetConfig.localPremiumEnabled = true;

        long userA = 10001L;
        long userB = 20002L;
        long docA = 5368324170671202286L;
        int now = 1_760_000_000;

        assertEquals(0L, VelvetConfig.getLocalEmojiStatusDocumentId(userA));
        VelvetConfig.saveLocalEmojiStatus(userA, docA, now + 3600);
        assertEquals(docA, VelvetConfig.getLocalEmojiStatusDocumentId(userA));
        assertEquals(now + 3600, VelvetConfig.getLocalEmojiStatusUntil(userA));
        assertEquals(0L, VelvetConfig.getLocalEmojiStatusDocumentId(userB));

        // Restore onto a non-real-premium user (simulating app restart / server user overwrite)
        org.telegram.tgnet.TLRPC.TL_user selfUser = new org.telegram.tgnet.TLRPC.TL_user();
        selfUser.id = userA;
        selfUser.self = true;
        selfUser.premium = false;
        assertTrue(VelvetConfig.applyLocalEmojiStatusIfNeeded(selfUser, false, now));
        assertTrue(selfUser.emoji_status instanceof org.telegram.tgnet.TLRPC.TL_emojiStatus);
        assertEquals(docA, ((org.telegram.tgnet.TLRPC.TL_emojiStatus) selfUser.emoji_status).document_id);
        assertTrue((selfUser.flags & org.telegram.tgnet.TLObject.FLAG_30) != 0);

        // Never overwrite a real server Premium account
        org.telegram.tgnet.TLRPC.TL_user realPremiumUser = new org.telegram.tgnet.TLRPC.TL_user();
        realPremiumUser.id = userA;
        realPremiumUser.premium = true;
        assertFalse(VelvetConfig.applyLocalEmojiStatusIfNeeded(realPremiumUser, true, now));
        assertEquals(null, realPremiumUser.emoji_status);

        // Expired local status auto-clears cleanly
        assertEquals(null, VelvetConfig.buildLocalEmojiStatus(userA, now + 4000));
        assertEquals(0L, VelvetConfig.getLocalEmojiStatusDocumentId(userA));

        // Clearing status works and saving 0 clears too
        VelvetConfig.saveLocalEmojiStatus(userA, docA, 0);
        assertEquals(docA, VelvetConfig.getLocalEmojiStatusDocumentId(userA));
        VelvetConfig.saveLocalEmojiStatus(userA, 0L, 0);
        assertEquals(0L, VelvetConfig.getLocalEmojiStatusDocumentId(userA));
        VelvetConfig.clearLocalEmojiStatusMemoryCache();
    }

    @Test
    public void glassHelper_typingGlowStrengthCurveIsBoundedAndSmooth() {
        assertEquals(0f, VelvetGlassHelper.computeTypingGlowStrength(0L, 1000L), 1e-5f);
        assertEquals(0f, VelvetGlassHelper.computeTypingGlowStrength(2000L, 1000L), 1e-5f);
        assertEquals(1.0f, VelvetGlassHelper.computeTypingGlowStrength(1000L, 1000L), 1e-5f);
        float mid = VelvetGlassHelper.computeTypingGlowStrength(1000L, 1230L);
        assertTrue("Mid decay should be strictly in (0, 1), got " + mid, mid > 0.1f && mid < 0.6f);
        assertEquals(0f, VelvetGlassHelper.computeTypingGlowStrength(1000L, 1500L), 1e-5f);

        // Continuous monotonic horizontal sweep moves across [0.12, 0.88] without resetting
        float p0 = VelvetGlassHelper.computeTypingGlowPhase(0L);
        float pQuarter = VelvetGlassHelper.computeTypingGlowPhase(240L);
        float pHalf = VelvetGlassHelper.computeTypingGlowPhase(480L);
        assertEquals(0.12f, p0, 1e-3f);
        assertTrue("Quarter sweep should be centered ~0.5, got " + pQuarter, pQuarter > 0.45f && pQuarter < 0.55f);
        assertEquals(0.88f, pHalf, 1e-3f);
    }

    @Test
    public void glassBubbles_compositedWcagContrastAcrossAllSwatchesAndModes() {
        int[][] modeBackgrounds = new int[][] {
                { 0, 0, 0xFFECEFF6 }, // Light
                { 1, 0, 0xFF0E1118 }, // Dark
                { 1, 1, 0xFF000000 }  // Pure AMOLED
        };
        for (int swatch : VelvetConfig.ACCENT_SWATCHES) {
            for (int[] cfg : modeBackgrounds) {
                boolean isDark = cfg[0] == 1;
                boolean amoled = cfg[1] == 1;
                int chatBg = cfg[2];

                VelvetColorMath.VelvetPalette palette = VelvetColorMath.computePalette(swatch, isDark, amoled);
                int[] stops = VelvetColorMath.computeGlassBubbleOutStops(swatch, isDark, amoled, 0.82f);
                int compositedTop = VelvetColorMath.compositeOver(stops[0], chatBg);
                int compositedBot = VelvetColorMath.compositeOver(stops[1], chatBg);

                double topContrast = VelvetColorMath.contrastRatio(palette.outTextColor, compositedTop);
                double botContrast = VelvetColorMath.contrastRatio(palette.outTextColor, compositedBot);
                double linkContrast = VelvetColorMath.contrastRatio(palette.outLinkColor, compositedTop);

                assertTrue("Swatch " + VelvetColorMath.toHexString(swatch) + " dark=" + isDark + " amoled=" + amoled
                                + " top contrast too low: " + topContrast, topContrast >= 4.5);
                assertTrue("Swatch " + VelvetColorMath.toHexString(swatch) + " dark=" + isDark + " amoled=" + amoled
                                + " bottom contrast too low: " + botContrast, botContrast >= 4.5);
                assertTrue("Swatch " + VelvetColorMath.toHexString(swatch) + " dark=" + isDark + " amoled=" + amoled
                                + " link contrast too low: " + linkContrast, linkContrast >= 4.5);

                if (isDark) {
                    assertEquals("Dark mode outgoing text must always be crisp white for swatch "
                            + VelvetColorMath.toHexString(swatch), 0xFFFFFFFF, palette.outTextColor);
                }
            }
        }

        // Pure White & Pearl Monochrome accents must pair with dark charcoal icons/text (>12:1 contrast)
        assertTrue(VelvetColorMath.contrastRatio(VelvetColorMath.deriveTextOnAccent(0xFFFFFFFF), 0xFFFFFFFF) > 15.0);
        assertTrue(VelvetColorMath.contrastRatio(VelvetColorMath.deriveTextOnAccent(0xFFE2E8F0), 0xFFE2E8F0) > 12.0);
    }

    @Test
    public void localPremium_peerColorsAndToggleSyncPersistCleanly() {
        VelvetConfig.clearLocalEmojiStatusMemoryCache();
        VelvetConfig.localPremiumEnabled = true;

        long userId = 77_001L;
        long statusDocId = 5111222333444L;
        long nameBgEmoji = 5222333444555L;
        long profBgEmoji = 5333444555666L;
        int now = 1_760_000_000;

        VelvetConfig.saveLocalEmojiStatus(userId, statusDocId, 0);
        VelvetConfig.saveLocalPeerColors(userId, true, 5, nameBgEmoji, true, 9, profBgEmoji);

        org.telegram.tgnet.TLRPC.TL_user freshUser = new org.telegram.tgnet.TLRPC.TL_user();
        freshUser.id = userId;
        freshUser.self = true;
        freshUser.premium = false;

        assertTrue(VelvetConfig.applyLocalEmojiStatusIfNeeded(freshUser, false, now));
        assertTrue(freshUser.emoji_status instanceof org.telegram.tgnet.TLRPC.TL_emojiStatus);
        assertEquals(statusDocId, ((org.telegram.tgnet.TLRPC.TL_emojiStatus) freshUser.emoji_status).document_id);
        assertTrue(freshUser.color != null && freshUser.color.color == 5 && freshUser.color.background_emoji_id == nameBgEmoji);
        assertTrue(freshUser.profile_color != null && freshUser.profile_color.color == 9 && freshUser.profile_color.background_emoji_id == profBgEmoji);

        // Toggling Local Premium OFF clears active emoji_status on user; toggling back ON restores it
        VelvetConfig.localPremiumEnabled = false;
        VelvetConfig.syncLocalEmojiStatusOnToggle(freshUser, false, now);
        assertEquals(null, freshUser.emoji_status);
        assertEquals(0, freshUser.flags & org.telegram.tgnet.TLObject.FLAG_30);

        VelvetConfig.localPremiumEnabled = true;
        VelvetConfig.syncLocalEmojiStatusOnToggle(freshUser, false, now);
        assertTrue(freshUser.emoji_status instanceof org.telegram.tgnet.TLRPC.TL_emojiStatus);
        assertEquals(statusDocId, ((org.telegram.tgnet.TLRPC.TL_emojiStatus) freshUser.emoji_status).document_id);

        VelvetConfig.clearLocalEmojiStatusMemoryCache();
    }

    @Test
    public void proPresets_allSevenCuratedPresetsValidAndContrastVerified() {
        int[] proPresets = new int[] {
                VelvetConfig.PRESET_AMOLED_PEARL,
                VelvetConfig.PRESET_VELVET_NOIR,
                VelvetConfig.PRESET_MIDNIGHT_SAPPHIRE,
                VelvetConfig.PRESET_EMERALD_OBSIDIAN,
                VelvetConfig.PRESET_FROST_GLASS,
                VelvetConfig.PRESET_MATERIAL_YOU,
                VelvetConfig.PRESET_STOCK
        };

        for (int preset : proPresets) {
            VelvetConfig.applyPresetValues(preset);
            assertEquals(preset, VelvetConfig.designPreset);
            assertEquals(VelvetConfig.bubbleRadiusDp, org.telegram.messenger.SharedConfig.bubbleRadius);

            if (preset == VelvetConfig.PRESET_STOCK) {
                assertFalse(VelvetConfig.isThemeOverrideActive());
                assertFalse(VelvetConfig.isLiquidGlassActive());
                continue;
            }
            assertTrue("Expected theme override active for preset " + preset, VelvetConfig.isThemeOverrideActive());
            assertTrue("Expected liquid glass active for preset " + preset, VelvetConfig.isLiquidGlassActive());

            boolean isLightPreset = preset == VelvetConfig.PRESET_FROST_GLASS;
            boolean isDark = !isLightPreset;
            boolean amoled = VelvetConfig.pureAmoledEnabled;
            int chatBg = amoled ? 0xFF000000 : (isDark ? 0xFF07080D : 0xFFF2F4F8);

            VelvetColorMath.VelvetPalette palette = VelvetColorMath.computePalette(VelvetConfig.customAccentColor, isDark, amoled);
            int[] outStops = VelvetColorMath.computeGlassBubbleOutStops(VelvetConfig.customAccentColor, isDark, amoled, VelvetRadiusHelper.getBlurIntensityFraction());
            int compTop = VelvetColorMath.compositeOver(outStops[0], chatBg);
            int compBot = VelvetColorMath.compositeOver(outStops[1], chatBg);

            assertTrue("Preset " + preset + " on-accent contrast too low",
                    VelvetColorMath.contrastRatio(palette.textOnAccent, palette.accent) >= 4.2);
            assertTrue("Preset " + preset + " bubble top contrast too low",
                    VelvetColorMath.contrastRatio(palette.outTextColor, compTop) >= 4.5);
            assertTrue("Preset " + preset + " bubble bottom contrast too low",
                    VelvetColorMath.contrastRatio(palette.outTextColor, compBot) >= 4.5);
        }

        // Verify Plane 0 canvas background colors (pure #000000 AMOLED, #07080D Obsidian, #F2F4F8 Frost)
        assertEquals(0xFF000000, VelvetGlassHelper.resolveCanvasBackgroundColor(true, true));
        assertEquals(0xFF07080D, VelvetGlassHelper.resolveCanvasBackgroundColor(true, false));
        assertEquals(0xFFF2F4F8, VelvetGlassHelper.resolveCanvasBackgroundColor(false, false));

        // Verify Obsidian Pearl specific properties & reset defaults
        VelvetConfig.taillessBubbles = true;
        VelvetConfig.chatMicroMesh = false;
        VelvetConfig.resetDefaults();
        assertEquals(VelvetConfig.PRESET_AMOLED_PEARL, VelvetConfig.designPreset);
        assertTrue(VelvetConfig.pureAmoledEnabled);
        assertFalse(VelvetConfig.taillessBubbles);
        assertTrue(VelvetConfig.chatMicroMesh);
    }

    @Test
    public void isMonochrome_matchesHsvThresholdAcrossAllSwatchesAndEdgeColors() {
        assertTrue(VelvetColorMath.isMonochrome(0xFF000000));
        assertTrue(VelvetColorMath.isMonochrome(0xFFFFFFFF));
        assertTrue(VelvetColorMath.isMonochrome(0xFFE2E8F0));
        assertTrue(VelvetColorMath.isMonochrome(0xFF808080));
        assertTrue(VelvetColorMath.isMonochrome(0xFF222326));  // S = 4/38 = 10.5% < 14%
        assertFalse(VelvetColorMath.isMonochrome(0xFF202226)); // S = 6/38 = 15.8% >= 14%
        assertFalse(VelvetColorMath.isMonochrome(0xFF8B5CF6));
        assertFalse(VelvetColorMath.isMonochrome(0xFF38BDF8));
        assertFalse(VelvetColorMath.isMonochrome(0xFF10B981));
        assertFalse(VelvetColorMath.isMonochrome(0xFF3B82F6));
        assertFalse(VelvetColorMath.isMonochrome(0xFFEC4899));
        // Semi-transparent monochrome still evaluates RGB channels only
        assertTrue(VelvetColorMath.isMonochrome(0x40E2E8F0));
        assertFalse(VelvetColorMath.isMonochrome(0x4038BDF8));
    }

    @Test
    public void presetPolarity_andLightModePearlContrast_verified() {
        assertEquals(Boolean.FALSE, VelvetConfig.getPreferredDarkPolarityForPreset(VelvetConfig.PRESET_FROST_GLASS));
        assertEquals(Boolean.TRUE, VelvetConfig.getPreferredDarkPolarityForPreset(VelvetConfig.PRESET_AMOLED_PEARL));
        assertEquals(Boolean.TRUE, VelvetConfig.getPreferredDarkPolarityForPreset(VelvetConfig.PRESET_VELVET_NOIR));
        assertEquals(Boolean.TRUE, VelvetConfig.getPreferredDarkPolarityForPreset(VelvetConfig.PRESET_MIDNIGHT_SAPPHIRE));
        assertEquals(Boolean.TRUE, VelvetConfig.getPreferredDarkPolarityForPreset(VelvetConfig.PRESET_EMERALD_OBSIDIAN));
        assertNull(VelvetConfig.getPreferredDarkPolarityForPreset(VelvetConfig.PRESET_MATERIAL_YOU));
        assertNull(VelvetConfig.getPreferredDarkPolarityForPreset(VelvetConfig.PRESET_STOCK));

        // White/Pearl accents in Light Mode must still achieve >= 3.0:1 readability on #FFFFFF
        int readableWhiteLight = VelvetColorMath.ensureReadableAccent(0xFFFFFFFF, false);
        int readablePearlLight = VelvetColorMath.ensureReadableAccent(0xFFE2E8F0, false);
        assertTrue("White accent unreadable in light mode",
                VelvetColorMath.contrastRatio(readableWhiteLight, 0xFFFFFFFF) >= 3.0);
        assertTrue("Pearl accent unreadable in light mode",
                VelvetColorMath.contrastRatio(readablePearlLight, 0xFFFFFFFF) >= 3.0);

        // Intro emblem obsidian disc fallback for bright Pearl/White accents must exceed 15:1 against white plane
        assertTrue(VelvetColorMath.contrastRatio(0xFFFFFFFF, 0xFFE2E8F0) < 3.0);
        assertTrue(VelvetColorMath.contrastRatio(0xFFFFFFFF, 0xFF141722) >= 15.0);
    }

    @Test
    public void liveStockToLiquidGlassTransitions_blurRevision_andTopBarContrast() {
        // Switching live from Liquid Glass preset to Stock disables Liquid Glass cleanly
        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_AMOLED_PEARL);
        assertTrue(VelvetConfig.isLiquidGlassActive());

        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_STOCK);
        assertFalse(VelvetConfig.isLiquidGlassActive());
        assertFalse(VelvetConfig.liquidGlassEnabled);
        assertFalse(VelvetConfig.isThemeOverrideActive());

        // Switching back to Frost Glass / Obsidian Pearl restores Liquid Glass
        VelvetConfig.applyPresetValues(VelvetConfig.PRESET_FROST_GLASS);
        assertTrue(VelvetConfig.isLiquidGlassActive());
        assertTrue(VelvetConfig.frostedBlurEnabled);

        // setBlurIntensity clamps boundaries and bumps configRevision only on real changes
        VelvetConfig.setBlurIntensity(80);
        int revAfter80 = VelvetConfig.configRevision;
        VelvetConfig.setBlurIntensity(80);
        assertEquals("Unchanged blur intensity must not bump configRevision", revAfter80, VelvetConfig.configRevision);
        VelvetConfig.setBlurIntensity(-50);
        assertEquals(VelvetConfig.MIN_BLUR_INTENSITY, VelvetConfig.blurIntensity);
        assertTrue(VelvetConfig.configRevision > revAfter80);
        int revAfterMin = VelvetConfig.configRevision;
        VelvetConfig.setBlurIntensity(250);
        assertEquals(VelvetConfig.MAX_BLUR_INTENSITY, VelvetConfig.blurIntensity);
        assertTrue(VelvetConfig.configRevision > revAfterMin);

        // Top-bar active Ghost accent maintains readability against white, dark-blue classic, and AMOLED bars
        int classicBlueBar = 0xFF517DA2;
        assertTrue(VelvetColorMath.relativeLuminance(classicBlueBar) < 0.35);
        for (int swatch : VelvetConfig.ACCENT_SWATCHES) {
            int onWhite = VelvetColorMath.ensureReadableAccent(swatch, false);
            int onDark = VelvetColorMath.ensureReadableAccent(swatch, true);
            assertTrue("Ghost icon contrast too low on white bar for swatch " + Integer.toHexString(swatch),
                    VelvetColorMath.contrastRatio(onWhite, 0xFFFFFFFF) >= 3.0);
            assertTrue("Ghost icon contrast too low on AMOLED bar for swatch " + Integer.toHexString(swatch),
                    VelvetColorMath.contrastRatio(onDark, 0xFF000000) >= 4.5);
        }
        VelvetConfig.resetDefaults();
    }

    @Test
    public void glassSettings_blurRadiusMultiplier_andStealthDotGeometry_verified() {
        // GlassSettings equality must distinguish live blurIntensity and configRevision updates
        // even when isBlurEnabled and isLiquidGlassEnabled stay true.
        org.telegram.utils.glass.GlassSettings s1 =
                new org.telegram.utils.glass.GlassSettings(true, true, 84, 10);
        org.telegram.utils.glass.GlassSettings s1Copy =
                new org.telegram.utils.glass.GlassSettings(true, true, 84, 10);
        org.telegram.utils.glass.GlassSettings sBlurChanged =
                new org.telegram.utils.glass.GlassSettings(true, true, 40, 10);
        org.telegram.utils.glass.GlassSettings sRevChanged =
                new org.telegram.utils.glass.GlassSettings(true, true, 84, 11);

        assertEquals(s1, s1Copy);
        assertEquals(s1.hashCode(), s1Copy.hashCode());
        assertNotEquals("Blur intensity change must invalidate GlassSettings equality", s1, sBlurChanged);
        assertNotEquals("Config revision change must invalidate GlassSettings equality", s1, sRevChanged);

        // Blur radius multiplier scales monotonically with blurIntensity and stays in [0.55f, 1.25f]
        VelvetConfig.frostedBlurEnabled = true;
        VelvetConfig.blurIntensity = VelvetConfig.MIN_BLUR_INTENSITY;
        float multMin = VelvetRadiusHelper.getBlurRadiusMultiplier();
        VelvetConfig.blurIntensity = 50;
        float multMid = VelvetRadiusHelper.getBlurRadiusMultiplier();
        VelvetConfig.blurIntensity = VelvetConfig.MAX_BLUR_INTENSITY;
        float multMax = VelvetRadiusHelper.getBlurRadiusMultiplier();
        assertTrue(multMin >= 0.55f && multMin < multMid);
        assertTrue(multMid < multMax && multMax <= 1.2501f);

        VelvetConfig.frostedBlurEnabled = false;
        assertEquals(1.0f, VelvetRadiusHelper.getBlurRadiusMultiplier(), 0.0001f);

        // Stealth dot + halo must remain strictly inside the 40dp pill & specular ring (regression: 7.5dp inset overflowed)
        float cutoutDp = org.telegram.ui.velvet.VelvetTopBarPillDrawable.STEALTH_DOT_RADIUS_DP
                + org.telegram.ui.velvet.VelvetTopBarPillDrawable.STEALTH_DOT_HALO_EXTRA_DP;
        assertTrue(
                "Stealth dot + halo must fit cleanly inside 40dp circular pill",
                org.telegram.ui.velvet.VelvetTopBarPillDrawable.isStealthDotContainedInPill(
                        40f,
                        org.telegram.ui.velvet.VelvetTopBarPillDrawable.STEALTH_DOT_INSET_DP,
                        cutoutDp
                )
        );
        // Verify old 7.5dp inset with 4.2dp cutout would have failed containment
        assertFalse(
                "Legacy 7.5dp inset + 4.2dp halo must be flagged as overflowing the 40dp pill",
                org.telegram.ui.velvet.VelvetTopBarPillDrawable.isStealthDotContainedInPill(40f, 7.5f, 4.2f)
        );
        // Verify LTR vs RTL horizontal mirroring inside [0, 40] bounds
        float ltrCx = org.telegram.ui.velvet.VelvetTopBarPillDrawable.computeStealthDotCenterX(0f, 40f, 9.5f, false);
        float rtlCx = org.telegram.ui.velvet.VelvetTopBarPillDrawable.computeStealthDotCenterX(0f, 40f, 9.5f, true);
        assertEquals(30.5f, ltrCx, 0.001f);
        assertEquals(9.5f, rtlCx, 0.001f);

        VelvetConfig.resetDefaults();
    }

    private static java.util.Set<String> parseStringKeys(java.io.File xmlFile) throws Exception {
        javax.xml.parsers.DocumentBuilderFactory factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
        org.w3c.dom.Document doc = factory.newDocumentBuilder().parse(xmlFile);
        org.w3c.dom.NodeList nodes = doc.getElementsByTagName("string");
        java.util.Set<String> keys = new java.util.TreeSet<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            org.w3c.dom.Element el = (org.w3c.dom.Element) nodes.item(i);
            String name = el.getAttribute("name");
            String val = el.getTextContent();
            assertTrue("Empty string key in " + xmlFile.getName(), name != null && !name.isEmpty());
            assertTrue("Empty value for " + name + " in " + xmlFile.getName(), val != null && !val.trim().isEmpty());
            keys.add(name);
        }
        return keys;
    }
}
