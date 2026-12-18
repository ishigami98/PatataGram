package org.telegram.ui.Components.liquidglass;

import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

/**
 * Captura aislada de backdrop (sin depender de blur3 de Telegram) con soporte para
 * composición dual (CombinedBackdrop: fondo de escena + contenido superpuesto bajo lente).
 * Garantiza ausencia de recursión omitiendo la propia vista receptora durante la captura.
 */
public final class LiquidGlassBackdrop {

    public interface LayerRecorder {
        void record(@NonNull Canvas canvas, int width, int height);
    }

    @Nullable
    private WeakReference<View> sourceViewRef;
    @Nullable
    private LayerRecorder primaryRecorder;
    @Nullable
    private LayerRecorder secondaryRecorder;
    private int fallbackColor = Color.TRANSPARENT;

    private final int[] srcLoc = new int[2];
    private final int[] dstLoc = new int[2];
    private boolean recordingInProgress;

    public void setSourceView(@Nullable View sourceView) {
        this.sourceViewRef = sourceView != null ? new WeakReference<>(sourceView) : null;
    }

    @Nullable
    public View getSourceView() {
        return sourceViewRef != null ? sourceViewRef.get() : null;
    }

    public void setPrimaryRecorder(@Nullable LayerRecorder recorder) {
        this.primaryRecorder = recorder;
    }

    public void setSecondaryRecorder(@Nullable LayerRecorder recorder) {
        this.secondaryRecorder = recorder;
    }

    public void setFallbackColor(int color) {
        this.fallbackColor = color;
    }

    public boolean isRecording() {
        return recordingInProgress;
    }

    /**
     * Graba el contenido situado detrás de {@code targetView} (o en coordenadas locales si
     * {@code targetView == null}) evitando recursión.
     */
    public void recordBehind(@NonNull Canvas canvas, @Nullable View targetView, int width, int height) {
        if (recordingInProgress || width <= 0 || height <= 0) {
            return;
        }
        recordingInProgress = true;
        try {
            if (primaryRecorder != null) {
                primaryRecorder.record(canvas, width, height);
            } else {
                final View sourceView = sourceViewRef != null ? sourceViewRef.get() : null;
                if (sourceView != null && sourceView != targetView && !isDescendantOf(targetView, sourceView)
                        && sourceView.getWidth() > 0 && sourceView.getHeight() > 0) {
                    if (fallbackColor != Color.TRANSPARENT) {
                        canvas.drawColor(fallbackColor);
                    }
                    if (targetView != null) {
                        sourceView.getLocationOnScreen(srcLoc);
                        targetView.getLocationOnScreen(dstLoc);
                        canvas.save();
                        canvas.translate(srcLoc[0] - dstLoc[0], srcLoc[1] - dstLoc[1]);
                        sourceView.draw(canvas);
                        canvas.restore();
                    } else {
                        sourceView.draw(canvas);
                    }
                } else if (fallbackColor != Color.TRANSPARENT) {
                    canvas.drawColor(fallbackColor);
                }
            }

            if (secondaryRecorder != null) {
                secondaryRecorder.record(canvas, width, height);
            }
        } finally {
            recordingInProgress = false;
        }
    }

    private static boolean isDescendantOf(@Nullable View view, @NonNull View potentialAncestor) {
        if (view == null) {
            return false;
        }
        android.view.ViewParent parent = view.getParent();
        while (parent != null) {
            if (parent == potentialAncestor) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }
}
