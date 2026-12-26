package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.velvet.VelvetColorMath;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.messenger.velvet.VelvetGlassHelper;
import org.telegram.messenger.velvet.VelvetThemeEngine;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Reusable iPhone / VisionOS Liquid Glass UI primitives for VelvetGram's native control centers.
 * Zero per-frame allocations on draw hot paths.
 */
public final class VelvetGlassWidgets {

    private VelvetGlassWidgets() {
    }

    /**
     * Styles a VelvetGram screen's ActionBar to blend seamlessly with the obsidian nebula Liquid Glass canvas.
     */
    public static void styleGlassActionBar(ActionBar actionBar, Context context) {
        if (actionBar == null) {
            return;
        }
        boolean isDark = Theme.isCurrentThemeDark();
        boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
        int bg;
        int fg;
        if (amoled) {
            bg = 0xE605050A;
            fg = 0xFFF5F5FA;
        } else if (isDark) {
            bg = 0xDC0E0F18;
            fg = 0xFFF5F5FA;
        } else {
            bg = 0xE8F3F4FA;
            fg = 0xFF141622;
        }
        actionBar.setBackgroundColor(bg);
        actionBar.setTitleColor(fg);
        actionBar.setItemsColor(fg, false);
        actionBar.setCastShadows(false);
    }

    /**
     * Root container that renders VelvetGram's clean Plane 0 canvas (pure #000000 AMOLED,
     * Obsidian Graphite #07080D, or Cool Alabaster #F2F4F8) with zero painted nebula blobs.
     */
    public static class AmbientFrameLayout extends FrameLayout {
        public AmbientFrameLayout(Context context) {
            super(context);
            setWillNotDraw(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            boolean isDark = Theme.isCurrentThemeDark();
            boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
            canvas.drawColor(VelvetGlassHelper.resolveCanvasBackgroundColor(isDark, amoled));
        }
    }

    /**
     * Sleek 6dp iOS / VisionOS Liquid Glass slider with glowing accent gradient fill,
     * translucent glass inactive track, and an 18dp glowing pure-white thumb with accent ring.
     */
    public static class GlassSliderView extends View {

        public interface Listener {
            void onChanged(int value);
            void onCommit(int value);
        }

        private int minValue = 0;
        private int maxValue = 100;
        private int currentValue = 50;
        private int accentColor = 0xFF8B5CF6;
        private boolean isDark = true;
        private boolean dragging = false;
        private Listener listener;

        private final Paint trackBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint trackFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint trackRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final RectF fillRect = new RectF();

        private LinearGradient cachedFillGradient;
        private int cachedGradAccent;
        private boolean cachedGradDark;
        private float cachedGradWidth;

        public GlassSliderView(Context context) {
            super(context);
            trackRimPaint.setStyle(Paint.Style.STROKE);
            trackRimPaint.setStrokeWidth(dpf2(0.8f));
            thumbRingPaint.setStyle(Paint.Style.STROKE);
            thumbRingPaint.setStrokeWidth(dpf2(2f));
        }

        public void configure(int min, int max, int current, int accent, boolean dark, Listener listener) {
            this.minValue = min;
            this.maxValue = Math.max(min + 1, max);
            this.currentValue = VelvetConfig.clamp(current, this.minValue, this.maxValue);
            this.accentColor = VelvetColorMath.opaque(accent);
            this.isDark = dark;
            this.listener = listener;
            invalidate();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(dp(34), MeasureSpec.EXACTLY));
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) {
                return false;
            }
            int action = event.getActionMasked();
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    dragging = true;
                    if (getParent() != null) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    updateValueFromX(event.getX(), true);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) {
                        updateValueFromX(event.getX(), true);
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (dragging) {
                        dragging = false;
                        if (getParent() != null) {
                            getParent().requestDisallowInterceptTouchEvent(false);
                        }
                        if (action == MotionEvent.ACTION_UP) {
                            updateValueFromX(event.getX(), true);
                        }
                        if (listener != null) {
                            listener.onCommit(currentValue);
                        }
                        invalidate();
                        return true;
                    }
                    break;
            }
            return super.onTouchEvent(event);
        }

        private void updateValueFromX(float x, boolean notify) {
            float pad = dp(11);
            float usableW = Math.max(1f, getWidth() - pad * 2f);
            float frac = Math.max(0f, Math.min(1f, (x - pad) / usableW));
            int next = minValue + Math.round(frac * (maxValue - minValue));
            next = VelvetConfig.clamp(next, minValue, maxValue);
            if (next != currentValue) {
                currentValue = next;
                invalidate();
                if (notify && listener != null) {
                    listener.onChanged(currentValue);
                }
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= dp(24) || h <= 0) {
                return;
            }
            float pad = dp(11);
            float trackH = dp(6);
            float cy = h / 2f;
            float left = pad;
            float right = w - pad;
            float usableW = Math.max(1f, right - left);
            float frac = (currentValue - minValue) / (float) Math.max(1, maxValue - minValue);
            float thumbX = left + usableW * frac;
            float rad = trackH / 2f;

            // 1. Inactive translucent glass track
            trackRect.set(left, cy - rad, right, cy + rad);
            trackBgPaint.setColor(isDark ? 0x22FFFFFF : 0x1E1E2438);
            canvas.drawRoundRect(trackRect, rad, rad, trackBgPaint);
            trackRimPaint.setColor(isDark ? 0x1EFFFFFF : 0x24FFFFFF);
            canvas.drawRoundRect(trackRect, rad, rad, trackRimPaint);

            // 2. Active glowing accent-harmonized gradient fill
            boolean monoLight = VelvetColorMath.isMonochrome(accentColor)
                    && VelvetColorMath.relativeLuminance(accentColor) > 0.62;
            if (thumbX > left + 0.5f) {
                float fillRight = Math.max(left + trackH, thumbX);
                if (cachedFillGradient == null
                        || cachedGradAccent != accentColor
                        || cachedGradDark != isDark
                        || Math.abs(cachedGradWidth - usableW) > 1f) {
                    cachedGradAccent = accentColor;
                    cachedGradDark = isDark;
                    cachedGradWidth = usableW;
                    int c1;
                    int c2;
                    if (monoLight) {
                        c1 = isDark ? 0xFF8B95A8 : 0xFF94A3B8;
                        c2 = isDark ? 0xFFF1F5F9 : 0xFFE2E8F0;
                    } else {
                        int shiftedDeep = VelvetColorMath.shiftGradientTone(accentColor, false);
                        c1 = VelvetColorMath.blend(accentColor, shiftedDeep, isDark ? 0.36f : 0.22f);
                        c2 = VelvetColorMath.blend(accentColor, 0xFFFFFFFF, isDark ? 0.20f : 0.08f);
                    }
                    cachedFillGradient = new LinearGradient(left, 0f, right, 0f, c1, c2, Shader.TileMode.CLAMP);
                }
                fillRect.set(left, cy - rad, Math.min(right, fillRight), cy + rad);
                trackFillPaint.setShader(cachedFillGradient);
                canvas.drawRoundRect(fillRect, rad, rad, trackFillPaint);
                trackFillPaint.setShader(null);
            }

            // 3. Soft accent halo around thumb (prevent white-on-white bloom on Pearl/White accents)
            float thumbR = dragging ? dp(10.2f) : dp(9f);
            int haloBase = monoLight ? (isDark ? 0xFF94A3B8 : 0xFF64748B) : accentColor;
            int haloAlpha = monoLight ? (dragging ? 56 : 32) : (dragging ? 78 : 48);
            haloPaint.setColor(VelvetColorMath.withAlpha(haloBase, haloAlpha));
            canvas.drawCircle(thumbX, cy, thumbR + dp(4.5f), haloPaint);

            // 4. Crisp drop shadow + pure white thumb + high-contrast rim
            thumbShadowPaint.setColor(isDark ? 0x5A000000 : 0x34000000);
            canvas.drawCircle(thumbX, cy + dp(1.4f), thumbR, thumbShadowPaint);

            thumbPaint.setColor(0xFFFFFFFF);
            canvas.drawCircle(thumbX, cy, thumbR, thumbPaint);

            int ringColor = monoLight
                    ? (isDark ? 0x66121622 : 0x55475569)
                    : VelvetColorMath.withAlpha(accentColor, isDark ? 210 : 185);
            thumbRingPaint.setColor(ringColor);
            canvas.drawCircle(thumbX, cy, thumbR - dp(1f), thumbRingPaint);
        }
    }

    /**
     * Inline 4-option iOS / VisionOS Liquid Glass segmented control with smoothly animated glass pill indicator.
     */
    public static class GlassSegmentedControl extends FrameLayout {

        public interface OnSegmentSelectedListener {
            void onSegmentSelected(int index);
        }

        private final LinearLayout labelsRow;
        private final TextView[] labelViews;
        private final Paint pillFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillSheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF pillRect = new RectF();
        private LinearGradient cachedPillGradient;
        private LinearGradient cachedPillSheen;
        private int cachedPillAccent;
        private boolean cachedPillDark;
        private float cachedPillW;
        private float cachedPillH;

        private int selectedIndex = 0;
        private float animatedIndex = 0f;
        private int accentColor = 0xFF8B5CF6;
        private boolean isDark = true;
        private SpringAnimation slideSpring;
        private OnSegmentSelectedListener listener;

        private static final FloatPropertyCompat<GlassSegmentedControl> SEGMENT_INDEX_PROP =
                new FloatPropertyCompat<GlassSegmentedControl>("velvetSegmentIndex") {
                    @Override
                    public float getValue(GlassSegmentedControl object) {
                        return object.animatedIndex * 100f;
                    }

                    @Override
                    public void setValue(GlassSegmentedControl object, float value) {
                        object.animatedIndex = value / 100f;
                        object.invalidate();
                    }
                };

        public GlassSegmentedControl(Context context, int count) {
            super(context);
            setWillNotDraw(false);
            setPadding(dp(4), dp(4), dp(4), dp(4));

            pillRimPaint.setStyle(Paint.Style.STROKE);
            pillRimPaint.setStrokeWidth(dpf2(1f));

            labelsRow = new LinearLayout(context);
            labelsRow.setOrientation(LinearLayout.HORIZONTAL);
            addView(labelsRow, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            labelViews = new TextView[count];
            for (int i = 0; i < count; i++) {
                final int idx = i;
                TextView tv = new TextView(context);
                tv.setGravity(Gravity.CENTER);
                tv.setSingleLine(true);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
                tv.setPadding(dp(4), 0, dp(4), 0);
                tv.setOnClickListener(v -> {
                    setSelectedIndex(idx, true);
                    if (listener != null) {
                        listener.onSegmentSelected(idx);
                    }
                });
                labelsRow.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                labelViews[i] = tv;
            }
        }

        public void configure(String[] labels, int selected, int accent, boolean dark, OnSegmentSelectedListener listener) {
            this.accentColor = VelvetColorMath.opaque(accent);
            this.isDark = dark;
            this.listener = listener;
            for (int i = 0; i < labelViews.length && i < labels.length; i++) {
                labelViews[i].setText(labels[i]);
            }
            GradientDrawable containerBg = new GradientDrawable();
            containerBg.setCornerRadius(dp(16));
            containerBg.setColor(dark ? 0x16FFFFFF : 0x12161B2E);
            containerBg.setStroke(dp(1), dark ? 0x22FFFFFF : 0x18000000);
            setBackground(containerBg);

            setSelectedIndex(selected, false);
            updateLabelColors();
            invalidate();
        }

        public void setSelectedIndex(int index, boolean animated) {
            int clamped = VelvetConfig.clamp(index, 0, Math.max(0, labelViews.length - 1));
            selectedIndex = clamped;
            if (slideSpring != null) {
                slideSpring.cancel();
                slideSpring = null;
            }
            if (animated) {
                float target = clamped * 100f;
                slideSpring = new SpringAnimation(this, SEGMENT_INDEX_PROP, target);
                SpringForce force = new SpringForce(target);
                force.setStiffness(460f);
                force.setDampingRatio(0.74f);
                slideSpring.setSpring(force);
                slideSpring.setStartValue(animatedIndex * 100f);
                slideSpring.addEndListener((anim, canceled, value, velocity) -> {
                    if (slideSpring == anim) {
                        slideSpring = null;
                    }
                });
                slideSpring.start();
            } else {
                animatedIndex = clamped;
            }
            updateLabelColors();
            invalidate();
        }

        private boolean isMonoPearlDark() {
            return isDark && VelvetColorMath.isMonochrome(accentColor)
                    && VelvetColorMath.relativeLuminance(accentColor) > 0.62;
        }

        private void updateLabelColors() {
            int activeText = isMonoPearlDark() ? 0xFFFFFFFF : VelvetColorMath.deriveTextOnAccent(accentColor);
            int inactive = isDark ? 0xFF9EA3BA : 0xFF5A6075;
            for (int i = 0; i < labelViews.length; i++) {
                boolean active = i == selectedIndex;
                labelViews[i].setTextColor(active ? activeText : inactive);
                labelViews[i].setTypeface(active
                        ? AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM)
                        : Typeface.DEFAULT);
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(dp(42), MeasureSpec.EXACTLY));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int count = labelViews.length;
            if (count <= 0) {
                return;
            }
            float innerL = getPaddingLeft();
            float innerT = getPaddingTop();
            float innerW = getWidth() - getPaddingLeft() - getPaddingRight();
            float innerH = getHeight() - getPaddingTop() - getPaddingBottom();
            if (innerW <= 0f || innerH <= 0f) {
                return;
            }
            float segW = innerW / count;
            float left = innerL + segW * animatedIndex;
            float rad = dp(12.5f);

            if (cachedPillGradient == null
                    || cachedPillSheen == null
                    || cachedPillAccent != accentColor
                    || cachedPillDark != isDark
                    || Math.abs(cachedPillW - segW) > 0.5f
                    || Math.abs(cachedPillH - innerH) > 0.5f) {
                cachedPillAccent = accentColor;
                cachedPillDark = isDark;
                cachedPillW = segW;
                cachedPillH = innerH;
                int c1;
                int c2;
                if (isMonoPearlDark()) {
                    // Monochrome Pearl smoked titanium glass pill with crisp white label
                    c1 = 0xFF353A4A;
                    c2 = 0xFF222633;
                } else {
                    int shiftedDeep = VelvetColorMath.shiftGradientTone(accentColor, false);
                    c1 = VelvetColorMath.blend(accentColor, 0xFFFFFFFF, isDark ? 0.14f : 0.06f);
                    c2 = VelvetColorMath.blend(accentColor, shiftedDeep, isDark ? 0.32f : 0.20f);
                }
                cachedPillGradient = new LinearGradient(0f, 0f, segW, innerH, c1, c2, Shader.TileMode.CLAMP);
                cachedPillSheen = new LinearGradient(0f, 0f, 0f, Math.max(2f, dp(8)),
                        0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
            }

            canvas.save();
            canvas.translate(left, innerT);
            pillRect.set(0f, 0f, segW, innerH);
            pillFillPaint.setShader(cachedPillGradient);
            canvas.drawRoundRect(pillRect, rad, rad, pillFillPaint);
            pillFillPaint.setShader(null);

            pillSheenPaint.setShader(cachedPillSheen);
            canvas.drawRoundRect(pillRect, rad, rad, pillSheenPaint);
            pillSheenPaint.setShader(null);

            pillRimPaint.setColor(0x5AFFFFFF);
            canvas.drawRoundRect(pillRect, rad, rad, pillRimPaint);
            canvas.restore();
        }
    }

    /**
     * Translucent crimson-tinted Liquid Glass destructive action button (Reset defaults).
     */
    public static class DangerGlassButtonCell extends FrameLayout {
        private final TextView buttonText;

        public DangerGlassButtonCell(Context context) {
            super(context);
            setPadding(dp(12), dp(6), dp(12), dp(8));

            buttonText = new TextView(context);
            buttonText.setGravity(Gravity.CENTER);
            buttonText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
            buttonText.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            buttonText.setPadding(dp(16), dp(14), dp(16), dp(14));
            addView(buttonText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        public void bind(String label, OnClickListener onClick) {
            boolean isDark = Theme.isCurrentThemeDark();
            buttonText.setText(label);
            buttonText.setTextColor(isDark ? 0xFFFB7185 : 0xFFDC2626);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(Math.min(20, Math.max(14, VelvetConfig.cardRadiusDp))));
            bg.setColor(isDark ? 0x24EF4444 : 0x18EF4444);
            bg.setStroke(dp(1), isDark ? 0x55FB7185 : 0x44EF4444);
            buttonText.setBackground(bg);
            buttonText.setOnClickListener(onClick);
        }
    }
}
