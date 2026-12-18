package org.telegram.messenger.patatagram.glass;

import android.os.Build;

import androidx.annotation.NonNull;

import org.telegram.messenger.patatagram.PatataConfig;

/**
 * Configuración compartida de PatataGlassEngine para los perfiles FULL, FROST y TINT.
 */
public final class PatataGlassConfig {

    private PatataGlassConfig() {
    }

    @NonNull
    public static PatataGlassProfile getSelectedProfile() {
        final int style = PatataConfig.getDesignStyle();
        if (style == PatataConfig.DESIGN_LIQUID_GLASS) {
            return PatataGlassProfile.FULL;
        } else if (style == PatataConfig.DESIGN_BLUR) {
            return PatataGlassProfile.FROST;
        }
        return PatataGlassProfile.TINT;
    }

    public static void setSelectedProfile(@NonNull PatataGlassProfile profile) {
        if (profile == PatataGlassProfile.FULL) {
            PatataConfig.setDesignStyle(PatataConfig.DESIGN_LIQUID_GLASS);
        } else if (profile == PatataGlassProfile.FROST) {
            PatataConfig.setDesignStyle(PatataConfig.DESIGN_BLUR);
        } else {
            PatataConfig.setDesignStyle(PatataConfig.DESIGN_SOLID);
        }
    }

    public static boolean isDesignLiquidGlass() {
        return PatataConfig.getDesignStyle() == PatataConfig.DESIGN_LIQUID_GLASS
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    }

    public static boolean isDesignBlur() {
        return PatataConfig.getDesignStyle() == PatataConfig.DESIGN_BLUR
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    public static boolean isDesignSolid() {
        return !isDesignLiquidGlass() && !isDesignBlur();
    }

    @NonNull
    public static PatataGlassQualityTier resolveEffectiveTier() {
        return resolveEffectiveTier(getSelectedProfile());
    }

    @NonNull
    public static PatataGlassQualityTier resolveEffectiveTier(@NonNull PatataGlassProfile profile) {
        switch (profile) {
            case FULL:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    return PatataGlassQualityTier.TIER_2_AGSL_LIQUID;
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    return PatataGlassQualityTier.TIER_1_GPU_FROST;
                }
                return PatataGlassQualityTier.TIER_0_TINT;
            case FROST:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    return PatataGlassQualityTier.TIER_1_GPU_FROST;
                }
                return PatataGlassQualityTier.TIER_0_TINT;
            case TINT:
            default:
                return PatataGlassQualityTier.TIER_0_TINT;
        }
    }

    public static boolean isCaptureAndBlurEnabled() {
        return resolveEffectiveTier() != PatataGlassQualityTier.TIER_0_TINT;
    }

    public static boolean isAgslRefractionEnabled() {
        return resolveEffectiveTier() == PatataGlassQualityTier.TIER_2_AGSL_LIQUID;
    }

    public static boolean isFullGlassSelected() {
        return getSelectedProfile() == PatataGlassProfile.FULL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    public static float getTintAlpha(boolean isDark) {
        switch (getSelectedProfile()) {
            case FULL:
                return 0.85f;
            case FROST:
                return 0.76f;
            case TINT:
            default:
                return isDark ? 0.92f : 0.90f;
        }
    }

    public static float getBlurRadiusDp() {
        switch (resolveEffectiveTier()) {
            case TIER_2_AGSL_LIQUID:
                return 6f;
            case TIER_1_GPU_FROST:
                return getSelectedProfile() == PatataGlassProfile.FULL ? 6f : 40f;
            case TIER_0_TINT:
            default:
                return 0f;
        }
    }

    public static float getRefractionIntensity() {
        return isAgslRefractionEnabled() ? PatataConfig.getGlassRefractionIntensityPref() : 0f;
    }

    public static float getFresnelIntensity() {
        return isAgslRefractionEnabled() ? PatataConfig.getGlassFresnelIntensityPref() : 0f;
    }

    public static float getFresnelExponent() {
        return 2.4f;
    }

    public static float getSpecularIntensity() {
        return isAgslRefractionEnabled() ? PatataConfig.getGlassSpecularIntensityPref() : 0f;
    }

    public static float getInnerShadowIntensity() {
        return isAgslRefractionEnabled() ? PatataConfig.getGlassInnerShadowIntensityPref() : 0f;
    }

    public static float getDispersionIntensity() {
        if (!isAgslRefractionEnabled() || !PatataConfig.isGlassDispersionEnabledPref()) {
            return 0f;
        }
        return 0.45f;
    }

    public static float getMagnificationIntensity() {
        return isAgslRefractionEnabled() ? PatataConfig.getGlassMagnificationIntensityPref() : 0f;
    }

    public static float getMagnificationRadius() {
        return PatataConfig.getGlassMagnificationRadiusPref();
    }

    public static float getCurvature() {
        return PatataConfig.getGlassCurvaturePref();
    }

    public static float getOpticalThicknessMultiplier() {
        return PatataConfig.getGlassOpticalThicknessPref();
    }

    public static float getEdgeDistortion() {
        return isAgslRefractionEnabled() ? PatataConfig.getGlassEdgeDistortionPref() : 0f;
    }
}
