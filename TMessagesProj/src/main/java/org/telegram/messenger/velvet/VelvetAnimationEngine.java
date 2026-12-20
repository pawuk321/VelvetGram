package org.telegram.messenger.velvet;

import android.os.SystemClock;
import android.view.View;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

/**
 * Hardware-accelerated 120fps spring animation engine for VelvetGram.
 *
 * All animations operate strictly on RenderThread properties ({@code scaleX}, {@code scaleY},
 * {@code translationY}, {@code alpha}) with strict debouncing so rapid typing or fast scrolling
 * stays silky smooth with zero layout thrashing.
 */
public final class VelvetAnimationEngine {

    private static final long TYPING_PULSE_MIN_INTERVAL_MS = 90L;
    private static long lastTypingPulseMs = 0L;

    private VelvetAnimationEngine() {
    }

    /**
     * Pure-Java spring stiffness for the configured animation style (unit-testable).
     */
    public static float getStiffness(int style) {
        switch (style) {
            case VelvetConfig.ANIM_SUBTLE:
                return 620f;
            case VelvetConfig.ANIM_BOUNCY:
                return 340f;
            case VelvetConfig.ANIM_VELVET_SPRING:
                return 460f;
            case VelvetConfig.ANIM_OFF:
            default:
                return 0f;
        }
    }

    /**
     * Pure-Java spring damping ratio for the configured animation style (unit-testable).
     */
    public static float getDampingRatio(int style) {
        switch (style) {
            case VelvetConfig.ANIM_SUBTLE:
                return 0.85f;
            case VelvetConfig.ANIM_BOUNCY:
                return 0.46f;
            case VelvetConfig.ANIM_VELVET_SPRING:
                return 0.62f;
            case VelvetConfig.ANIM_OFF:
            default:
                return 1.0f;
        }
    }

    /**
     * Pure-Java typing micro-pulse scale impulse amplitude.
     */
    public static float getTypingPulseScale(int style) {
        switch (style) {
            case VelvetConfig.ANIM_SUBTLE:
                return 1.008f;
            case VelvetConfig.ANIM_BOUNCY:
                return 1.024f;
            case VelvetConfig.ANIM_VELVET_SPRING:
                return 1.015f;
            case VelvetConfig.ANIM_OFF:
            default:
                return 1.0f;
        }
    }

    /**
     * Pure-Java send bounce dip scale before springing back to 1.0f.
     */
    public static float getSendBounceStartScale(int style) {
        switch (style) {
            case VelvetConfig.ANIM_SUBTLE:
                return 0.92f;
            case VelvetConfig.ANIM_BOUNCY:
                return 0.78f;
            case VelvetConfig.ANIM_VELVET_SPRING:
                return 0.85f;
            case VelvetConfig.ANIM_OFF:
            default:
                return 1.0f;
        }
    }

    public static boolean isEnabled() {
        return VelvetConfig.animationStyle != VelvetConfig.ANIM_OFF;
    }

    /**
     * Rate-limited elastic pulse while typing in the chat composer.
     */
    public static void animateTypingPulse(View composerContainer, View sendButton) {
        if (!isEnabled() || !VelvetConfig.typingSpringAnimation) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - lastTypingPulseMs < TYPING_PULSE_MIN_INTERVAL_MS) {
            return;
        }
        lastTypingPulseMs = now;

        int style = VelvetConfig.animationStyle;
        float stiffness = getStiffness(style);
        float damping = getDampingRatio(style);

        if (composerContainer != null) {
            float targetImpulse = getTypingPulseScale(style);
            composerContainer.setScaleX(targetImpulse);
            composerContainer.setScaleY(targetImpulse);
            springTo(composerContainer, DynamicAnimation.SCALE_X, 1.0f, stiffness, damping);
            springTo(composerContainer, DynamicAnimation.SCALE_Y, 1.0f, stiffness, damping);
        }
        if (sendButton != null && sendButton.getVisibility() == View.VISIBLE && sendButton.getAlpha() > 0.1f) {
            float btnImpulse = 1.0f + (getTypingPulseScale(style) - 1.0f) * 3.5f;
            sendButton.setScaleX(btnImpulse);
            sendButton.setScaleY(btnImpulse);
            springTo(sendButton, DynamicAnimation.SCALE_X, 1.0f, stiffness * 1.1f, damping);
            springTo(sendButton, DynamicAnimation.SCALE_Y, 1.0f, stiffness * 1.1f, damping);
        }
    }

    /**
     * Crisp spring pop on send button and composer when a message is sent.
     */
    public static void animateSendBounce(View sendButton, View composerContainer) {
        if (!isEnabled() || !VelvetConfig.sendBounceAnimation) {
            return;
        }
        int style = VelvetConfig.animationStyle;
        float stiffness = getStiffness(style);
        float damping = Math.max(0.40f, getDampingRatio(style) - 0.08f);
        float dipScale = getSendBounceStartScale(style);

        if (sendButton != null) {
            sendButton.setScaleX(dipScale);
            sendButton.setScaleY(dipScale);
            springTo(sendButton, DynamicAnimation.SCALE_X, 1.0f, stiffness, damping);
            springTo(sendButton, DynamicAnimation.SCALE_Y, 1.0f, stiffness, damping);
        }
        if (composerContainer != null) {
            float gentleDip = 1.0f - (1.0f - dipScale) * 0.18f;
            composerContainer.setScaleX(gentleDip);
            composerContainer.setScaleY(gentleDip);
            springTo(composerContainer, DynamicAnimation.SCALE_X, 1.0f, stiffness, getDampingRatio(style));
            springTo(composerContainer, DynamicAnimation.SCALE_Y, 1.0f, stiffness, getDampingRatio(style));
        }
    }

    /**
     * Subtle spring upward reveal for cards and list rows.
     */
    public static void animateViewEntrance(View view, int staggerIndex) {
        if (view == null || !isEnabled() || !VelvetConfig.listEntranceAnimation) {
            return;
        }
        int style = VelvetConfig.animationStyle;
        float stiffness = getStiffness(style);
        float damping = getDampingRatio(style);
        float startOffset = Math.min(48f, 18f + staggerIndex * 4f);

        view.setTranslationY(startOffset);
        view.setAlpha(0.0f);
        view.animate().alpha(1.0f).setDuration(180).start();
        springTo(view, DynamicAnimation.TRANSLATION_Y, 0.0f, stiffness, damping);
    }

    private static void springTo(
            View view,
            DynamicAnimation.ViewProperty property,
            float finalPosition,
            float stiffness,
            float dampingRatio) {
        SpringAnimation anim = new SpringAnimation(view, property, finalPosition);
        SpringForce force = new SpringForce(finalPosition);
        force.setStiffness(stiffness);
        force.setDampingRatio(dampingRatio);
        anim.setSpring(force);
        anim.start();
    }
}
