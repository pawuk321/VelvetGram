package org.telegram.messenger.velvet;

import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/**
 * Hardware-accelerated 120fps spring animation engine for VelvetGram.
 *
 * All animations operate strictly on RenderThread properties ({@code scaleX}, {@code scaleY},
 * {@code translationY}, {@code alpha}) with strict debouncing and per-view active-spring
 * cancellation so rapid typing or fast taps never spawn competing SpringAnimations.
 */
public final class VelvetAnimationEngine {

    private static final long TYPING_PULSE_MIN_INTERVAL_MS = 130L;
    private static final int SLOT_SCALE_X = 0;
    private static final int SLOT_SCALE_Y = 1;
    private static final int SLOT_TRANSLATION_Y = 2;
    private static final int SLOT_COUNT = 3;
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
     * Silky Liquid Glass typing feedback: triggers a luminous specular rim shimmer gliding across
     * the floating composer island (keeping typed text razor-sharp with zero scale jitter!) plus
     * a delicate elastic micro-lift & breathing spring on the Send button.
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
        float damping = Math.min(0.88f, getDampingRatio(style) + 0.12f);

        // 1. Trigger Liquid Glass specular light wave along the composer pill rim (no text distortion)
        if (composerContainer != null) {
            VelvetGlassHelper.triggerComposerTypingGlow();
            composerContainer.postInvalidateOnAnimation();
        }

        // 2. Smooth, well-damped micro-breathing spring on the Send button
        if (sendButton != null && sendButton.getVisibility() == View.VISIBLE && sendButton.getAlpha() > 0.1f) {
            float btnImpulse = 1.0f + (getTypingPulseScale(style) - 1.0f) * 2.2f;
            float liftPx = -AndroidUtilities.dpf2((getTypingPulseScale(style) - 1.0f) * 95f);
            cancelSpring(sendButton, SLOT_SCALE_X);
            cancelSpring(sendButton, SLOT_SCALE_Y);
            cancelSpring(sendButton, SLOT_TRANSLATION_Y);
            sendButton.setScaleX(btnImpulse);
            sendButton.setScaleY(btnImpulse);
            sendButton.setTranslationY(liftPx);
            springTo(sendButton, SLOT_SCALE_X, DynamicAnimation.SCALE_X, 1.0f, stiffness * 1.15f, damping);
            springTo(sendButton, SLOT_SCALE_Y, DynamicAnimation.SCALE_Y, 1.0f, stiffness * 1.15f, damping);
            springTo(sendButton, SLOT_TRANSLATION_Y, DynamicAnimation.TRANSLATION_Y, 0.0f, stiffness * 1.15f, damping);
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
            cancelSpring(sendButton, SLOT_SCALE_X);
            cancelSpring(sendButton, SLOT_SCALE_Y);
            sendButton.setScaleX(dipScale);
            sendButton.setScaleY(dipScale);
            springTo(sendButton, SLOT_SCALE_X, DynamicAnimation.SCALE_X, 1.0f, stiffness, damping);
            springTo(sendButton, SLOT_SCALE_Y, DynamicAnimation.SCALE_Y, 1.0f, stiffness, damping);
        }
        if (composerContainer != null) {
            float gentleDip = 1.0f - (1.0f - dipScale) * 0.18f;
            cancelSpring(composerContainer, SLOT_SCALE_X);
            cancelSpring(composerContainer, SLOT_SCALE_Y);
            composerContainer.setScaleX(gentleDip);
            composerContainer.setScaleY(gentleDip);
            springTo(composerContainer, SLOT_SCALE_X, DynamicAnimation.SCALE_X, 1.0f, stiffness, getDampingRatio(style));
            springTo(composerContainer, SLOT_SCALE_Y, DynamicAnimation.SCALE_Y, 1.0f, stiffness, getDampingRatio(style));
        }
    }

    /**
     * Subtle spring upward reveal for cards and list rows, with detach cleanup so recycled
     * views are never stranded translucent or offset.
     */
    public static void animateViewEntrance(View view, int staggerIndex) {
        if (view == null || !isEnabled() || !VelvetConfig.listEntranceAnimation) {
            return;
        }
        int style = VelvetConfig.animationStyle;
        float stiffness = getStiffness(style);
        float damping = getDampingRatio(style);
        float startOffset = Math.min(48f, 18f + Math.max(0, staggerIndex) * 4f);

        cancelSpring(view, SLOT_TRANSLATION_Y);
        view.animate().cancel();
        view.setTranslationY(startOffset);
        view.setAlpha(0.0f);
        view.animate().alpha(1.0f).setDuration(180).start();
        springTo(view, SLOT_TRANSLATION_Y, DynamicAnimation.TRANSLATION_Y, 0.0f, stiffness, damping);
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                v.removeOnAttachStateChangeListener(this);
                cancelEntrance(v);
            }
        });
    }

    /**
     * Animates the first visible screenful of children in a list/settings container once upon open.
     */
    public static void animateListEntrance(ViewGroup listContainer) {
        if (listContainer == null || !isEnabled() || !VelvetConfig.listEntranceAnimation) {
            return;
        }
        int count = Math.min(listContainer.getChildCount(), 10);
        for (int i = 0; i < count; i++) {
            View child = listContainer.getChildAt(i);
            if (child != null && child.getVisibility() == View.VISIBLE) {
                animateViewEntrance(child, i);
            }
        }
    }

    /**
     * Cancels any running entrance animation and restores neutral alpha/translation.
     */
    public static void cancelEntrance(View view) {
        if (view == null) {
            return;
        }
        cancelSpring(view, SLOT_TRANSLATION_Y);
        view.animate().cancel();
        view.setTranslationY(0f);
        view.setAlpha(1f);
    }

    private static SpringAnimation[] getOrCreateSlots(View view) {
        Object tag = view.getTag(R.id.velvet_spring_slots);
        if (tag instanceof SpringAnimation[]) {
            return (SpringAnimation[]) tag;
        }
        SpringAnimation[] slots = new SpringAnimation[SLOT_COUNT];
        view.setTag(R.id.velvet_spring_slots, slots);
        return slots;
    }

    private static void cancelSpring(View view, int slot) {
        Object tag = view.getTag(R.id.velvet_spring_slots);
        if (tag instanceof SpringAnimation[]) {
            SpringAnimation[] slots = (SpringAnimation[]) tag;
            if (slot >= 0 && slot < slots.length && slots[slot] != null) {
                slots[slot].cancel();
                slots[slot] = null;
            }
        }
    }

    private static void springTo(
            View view,
            int slot,
            DynamicAnimation.ViewProperty property,
            float finalPosition,
            float stiffness,
            float dampingRatio) {
        if (stiffness <= 0f) {
            return;
        }
        SpringAnimation[] slots = getOrCreateSlots(view);
        if (slots[slot] != null) {
            slots[slot].cancel();
        }
        SpringAnimation anim = new SpringAnimation(view, property, finalPosition);
        SpringForce force = new SpringForce(finalPosition);
        force.setStiffness(stiffness);
        force.setDampingRatio(dampingRatio);
        anim.setSpring(force);
        anim.addEndListener((animation, canceled, value, velocity) -> {
            if (slots[slot] == animation) {
                slots[slot] = null;
            }
        });
        slots[slot] = anim;
        anim.start();
    }
}
