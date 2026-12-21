package org.telegram.messenger.velvet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
