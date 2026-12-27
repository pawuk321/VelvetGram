package org.telegram.utils.glass;

import java.util.Objects;

public class GlassSettings {

    public final boolean isBlurEnabled;
    public final boolean isLiquidGlassEnabled;
    // VelvetGram start
    public final int velvetBlurIntensity;
    public final int velvetConfigRevision;

    public GlassSettings(boolean isBlurEnabled, boolean isLiquidGlassEnabled) {
        this(isBlurEnabled, isLiquidGlassEnabled, 0, 0);
    }

    public GlassSettings(boolean isBlurEnabled, boolean isLiquidGlassEnabled, int velvetBlurIntensity, int velvetConfigRevision) {
        this.isBlurEnabled = isBlurEnabled;
        this.isLiquidGlassEnabled = isLiquidGlassEnabled;
        this.velvetBlurIntensity = velvetBlurIntensity;
        this.velvetConfigRevision = velvetConfigRevision;
    }
    // VelvetGram end

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof GlassSettings)) {
            return false;
        }

        GlassSettings settings = (GlassSettings) object;
        // VelvetGram start
        return isBlurEnabled == settings.isBlurEnabled
                && isLiquidGlassEnabled == settings.isLiquidGlassEnabled
                && velvetBlurIntensity == settings.velvetBlurIntensity
                && velvetConfigRevision == settings.velvetConfigRevision;
        // VelvetGram end
    }

    @Override
    public int hashCode() {
        // VelvetGram start
        return Objects.hash(isBlurEnabled, isLiquidGlassEnabled, velvetBlurIntensity, velvetConfigRevision);
        // VelvetGram end
    }
}