package org.telegram.messenger.patatagram.glass;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.SharedConfig;

/**
 * Política centralizada de captura adaptativa para PatataGlassEngine.
 * Decide el factor de reducción inicial k y el uso selectivo de noise suppression
 * según el perfil activo, el tipo y tamaño de superficie y la capacidad del dispositivo.
 */
public final class PatataCapturePolicy {

    private static final long SMALL_SURFACE_AREA_THRESHOLD_PX = 300_000L;

    public static final class Decision {
        public final int scaleK;
        public final boolean allowNoiseSuppress;
        public final PatataGlassProfile profile;
        public final PatataGlassQualityTier tier;
        public final String reason;

        public Decision(
                int scaleK,
                boolean allowNoiseSuppress,
                @NonNull PatataGlassProfile profile,
                @NonNull PatataGlassQualityTier tier,
                @NonNull String reason
        ) {
            this.scaleK = scaleK;
            this.allowNoiseSuppress = allowNoiseSuppress;
            this.profile = profile;
            this.tier = tier;
            this.reason = reason;
        }
    }

    private PatataCapturePolicy() {
    }

    @NonNull
    public static Decision resolve(@NonNull PatataSurfaceType surfaceType, int surfaceWidthPx, int surfaceHeightPx) {
        final PatataGlassProfile profile = PatataGlassConfig.getSelectedProfile();
        final PatataGlassQualityTier tier = PatataGlassConfig.resolveEffectiveTier(profile);

        if (tier == PatataGlassQualityTier.TIER_0_TINT) {
            return new Decision(1, false, profile, tier, "tint_no_capture");
        }

        final int perfClass = SharedConfig.getDevicePerformanceClass();
        final boolean isTablet = AndroidUtilities.isTablet();
        final boolean isHighRefresh = AndroidUtilities.screenRefreshRate >= 90f;
        final boolean isSmallSurface = surfaceWidthPx > 0 && surfaceHeightPx > 0
                && ((long) surfaceWidthPx * (long) surfaceHeightPx) <= SMALL_SURFACE_AREA_THRESHOLD_PX;

        if (profile == PatataGlassProfile.FROST) {
            if (perfClass == SharedConfig.PERFORMANCE_CLASS_LOW) {
                return new Decision(8, false, profile, tier, "frost_low_perf_k8");
            }
            if (isSmallSurface || surfaceType == PatataSurfaceType.MAIN_TABS || surfaceType == PatataSurfaceType.EMOJI_PICKER) {
                return new Decision(2, false, profile, tier, "frost_small_surface_k2");
            }
            return new Decision(4, false, profile, tier, "frost_balanced_k4");
        }

        // Perfil FULL (TIER_2_AGSL_LIQUID en API 33+ o fallback TIER_1_GPU_FROST en API 31-32)
        final boolean isDynamicHeavyList = surfaceType == PatataSurfaceType.CHAT_LIST
                || surfaceType == PatataSurfaceType.DIALOGS_LIST
                || surfaceType == PatataSurfaceType.ADMIN_LOG_LIST;

        if (!isDynamicHeavyList || isSmallSurface) {
            if (perfClass == SharedConfig.PERFORMANCE_CLASS_LOW) {
                return new Decision(2, false, profile, tier, "full_small_low_perf_k2");
            }
            return new Decision(1, false, profile, tier, "full_small_or_static_k1");
        }

        if (perfClass == SharedConfig.PERFORMANCE_CLASS_LOW) {
            return new Decision(4, false, profile, tier, "full_heavy_low_perf_k4");
        }
        if (isTablet || isHighRefresh || perfClass == SharedConfig.PERFORMANCE_CLASS_AVERAGE) {
            return new Decision(2, false, profile, tier, "full_heavy_adaptive_k2");
        }
        return new Decision(1, false, profile, tier, "full_heavy_high_60hz_k1");
    }
}
