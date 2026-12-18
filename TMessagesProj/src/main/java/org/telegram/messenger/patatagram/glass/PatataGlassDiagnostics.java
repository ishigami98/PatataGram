package org.telegram.messenger.patatagram.glass;

import androidx.annotation.NonNull;

import org.telegram.messenger.FileLog;

/**
 * Instrumentación de diagnóstico ligera y desactivable para PatataGlassEngine.
 * Desactivada por defecto para evitar overhead o logs por frame en producción.
 */
public final class PatataGlassDiagnostics {

    private static volatile boolean enabled = false;

    private static volatile PatataGlassProfile lastProfile = PatataGlassProfile.TINT;
    private static volatile PatataGlassQualityTier lastTier = PatataGlassQualityTier.TIER_0_TINT;
    private static volatile PatataSurfaceType lastSurfaceType = PatataSurfaceType.GENERIC;
    private static volatile int lastK = 1;
    private static volatile int lastLogicalWidth;
    private static volatile int lastLogicalHeight;
    private static volatile int lastPhysicalWidth;
    private static volatile int lastPhysicalHeight;
    private static volatile String lastReason = "uninitialized";
    private static volatile boolean lastNoiseSuppress;

    private static long captureCount;
    private static long renderEffectUpdatedCount;
    private static long renderEffectSkippedCount;

    private PatataGlassDiagnostics() {
    }

    public static void setEnabled(boolean enable) {
        enabled = enable;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void recordCapture(
            @NonNull PatataSurfaceType surfaceType,
            @NonNull PatataCapturePolicy.Decision decision,
            int logicalWidth,
            int logicalHeight,
            int physicalWidth,
            int physicalHeight
    ) {
        if (!enabled) {
            return;
        }
        lastSurfaceType = surfaceType;
        lastProfile = decision.profile;
        lastTier = decision.tier;
        lastK = decision.scaleK;
        lastNoiseSuppress = decision.allowNoiseSuppress;
        lastReason = decision.reason;
        lastLogicalWidth = logicalWidth;
        lastLogicalHeight = logicalHeight;
        lastPhysicalWidth = physicalWidth;
        lastPhysicalHeight = physicalHeight;
        captureCount++;
    }

    public static void recordRenderEffectUpdate(boolean updated) {
        if (!enabled) {
            return;
        }
        if (updated) {
            renderEffectUpdatedCount++;
        } else {
            renderEffectSkippedCount++;
        }
    }

    public static void dumpSummaryToLog() {
        if (!enabled) {
            return;
        }
        FileLog.d(getSummary());
    }

    @NonNull
    public static String getSummary() {
        return "PatataGlassDiagnostics{" +
                "profile=" + lastProfile +
                ", tier=" + lastTier +
                ", surface=" + lastSurfaceType +
                ", k=" + lastK +
                ", logical=" + lastLogicalWidth + "x" + lastLogicalHeight +
                ", physical=" + lastPhysicalWidth + "x" + lastPhysicalHeight +
                ", noiseSuppress=" + lastNoiseSuppress +
                ", reason=" + lastReason +
                ", captures=" + captureCount +
                ", effectUpdated=" + renderEffectUpdatedCount +
                ", effectSkipped=" + renderEffectSkippedCount +
                '}';
    }
}
