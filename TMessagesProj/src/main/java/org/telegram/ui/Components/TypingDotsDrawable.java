/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.view.animation.DecelerateInterpolator;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.Theme;

public class TypingDotsDrawable extends StatusDrawable {

    private int currentAccount = UserConfig.selectedAccount;
    private boolean isChat = false;
    private float[] scales = new float[] {1.48f, 1.48f, 1.48f};
    private float[] startTimes = new float[] {0, 150, 300};
    private float[] elapsedTimes = new float[] {0, 0, 0};
    // VelvetGram start
    private float velvetPhase = 0f;
    private float[] velvetWaveOffset = new float[3];
    private int[] velvetDotAlpha = new int[] {255, 255, 255};
    // VelvetGram end
    private long lastUpdateTime = 0;
    private boolean started = false;
    private DecelerateInterpolator decelerateInterpolator = new DecelerateInterpolator();
    private boolean ignoreAnimationLocks;

    private Paint currentPaint;

    public TypingDotsDrawable(boolean createPaint) {
        if (createPaint) {
            currentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        }
    }

    public void setIgnoreAnimationLocks() {
        this.ignoreAnimationLocks = true;
    }

    @Override
    public void setColor(int color) {
        if (currentPaint != null) {
            currentPaint.setColor(color);
        }
    }

    public void setIsChat(boolean value) {
        isChat = value;
    }

    private void update() {
        long newTime = System.currentTimeMillis();
        long dt = newTime - lastUpdateTime;
        lastUpdateTime = newTime;
        if (dt > 50) {
            dt = 50;
        }

        // VelvetGram start
        if (org.telegram.messenger.velvet.VelvetConfig.animationStyle != org.telegram.messenger.velvet.VelvetConfig.ANIM_OFF) {
            // Silky continuous harmonic liquid wave (zero 800ms reset hitch)
            velvetPhase = (velvetPhase + dt * 0.0062f) % ((float) (Math.PI * 2.0));
            for (int a = 0; a < 3; a++) {
                float s = (float) Math.sin(velvetPhase - a * 0.92f);
                float wave = 0.5f + 0.5f * s; // smooth [0..1]
                float smooth = wave * wave * (3f - 2f * wave); // smoothstep for organic float
                scales[a] = 1.48f + smooth * 0.88f;
                velvetWaveOffset[a] = -AndroidUtilities.dpf2(2.35f) * smooth;
                velvetDotAlpha[a] = Math.round(108 + 147 * smooth);
            }
            invalidateLimited();
            return;
        }
        // VelvetGram end

        for (int a = 0; a < 3; a++) {
            elapsedTimes[a] += dt;
            float timeSinceStart = elapsedTimes[a] - startTimes[a];
            if (timeSinceStart > 0) {
                if (timeSinceStart <= 320) {
                    float diff = decelerateInterpolator.getInterpolation(timeSinceStart / 320.0f);
                    scales[a] = 1.33f + diff;
                } else if (timeSinceStart <= 640) {
                    float diff = decelerateInterpolator.getInterpolation((timeSinceStart - 320.0f) / 320.0f);
                    scales[a] = 1.33f + (1 - diff);
                } else if (timeSinceStart >= 800) {
                    elapsedTimes[a] = 0;
                    startTimes[a] = 0;
                    scales[a] = 1.33f;
                } else {
                    scales[a] = 1.33f;
                }
            } else {
                scales[a] = 1.33f;
            }
        }

        invalidateLimited();
    }

    public void start() {
        lastUpdateTime = System.currentTimeMillis();
        // VelvetGram start
        if (scales[0] < 1f) {
            scales[0] = scales[1] = scales[2] = 1.48f;
        }
        // VelvetGram end
        started = true;
        invalidateSelf();
    }

    public void stop() {
        for (int a = 0; a < 3; a++) {
            elapsedTimes[a] = 0;
            scales[a] = 1.33f;
            // VelvetGram start
            velvetWaveOffset[a] = 0f;
            velvetDotAlpha[a] = 255;
            // VelvetGram end
        }
        velvetPhase = 0f;
        startTimes[0] = 0;
        startTimes[1] = 150;
        startTimes[2] = 300;
        started = false;
    }

    @Override
    public void draw(Canvas canvas) {
        int x = getBounds().left;
        int y;
        if (isChat) {
            y = AndroidUtilities.dp(8.5f) + getBounds().top;
        } else {
            y = AndroidUtilities.dp(9.3f) + getBounds().top;
        }
        Paint paint;
        if (currentPaint == null) {
            paint = Theme.chat_statusPaint;
            paint.setAlpha(255);
        } else {
            paint = currentPaint;
        }

        // VelvetGram start
        if (org.telegram.messenger.velvet.VelvetConfig.animationStyle != org.telegram.messenger.velvet.VelvetConfig.ANIM_OFF) {
            int savedAlpha = paint.getAlpha();
            for (int a = 0; a < 3; a++) {
                paint.setAlpha(Math.round(savedAlpha * (velvetDotAlpha[a] / 255f)));
                canvas.drawCircle(x + AndroidUtilities.dp(3 + a * 6), y + velvetWaveOffset[a], scales[a] * AndroidUtilities.density, paint);
            }
            paint.setAlpha(savedAlpha);
            checkUpdate();
            return;
        }
        // VelvetGram end
        canvas.drawCircle(x + AndroidUtilities.dp(3), y, scales[0] * AndroidUtilities.density, paint);
        canvas.drawCircle(x + AndroidUtilities.dp(9), y, scales[1] * AndroidUtilities.density, paint);
        canvas.drawCircle(x + AndroidUtilities.dp(15), y, scales[2] * AndroidUtilities.density, paint);
        checkUpdate();
    }

    private void checkUpdate() {
        if (started) {
            if (!NotificationCenter.getInstance(currentAccount).isAnimationInProgress() || ignoreAnimationLocks) {
                update();
            } else {
                AndroidUtilities.runOnUIThread(this::checkUpdate, 100);
            }
        }
    }

    public boolean isStarted() {
        return started;
    }

    @Override
    public void setAlpha(int alpha) {

    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        if (currentPaint != null) {
            currentPaint.setColorFilter(cf);
        }
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSPARENT;
    }

    @Override
    public int getIntrinsicWidth() {
        return AndroidUtilities.dp(18);
    }

    @Override
    public int getIntrinsicHeight() {
        return AndroidUtilities.dp(18);
    }
}
