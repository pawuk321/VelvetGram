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
}
