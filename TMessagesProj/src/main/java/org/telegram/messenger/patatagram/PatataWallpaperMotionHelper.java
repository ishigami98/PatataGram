package org.telegram.messenger.patatagram;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;

/**
 * Animación sutil y consciente del ciclo de vida para el fondo global con movimiento.
 * No depende del giroscopio, no interfiere con gestos y se detiene cuando la vista no está visible.
 */
public final class PatataWallpaperMotionHelper {

    private final View targetView;
    private boolean running;
    private long startTimeMs;
    private float offsetX;
    private float offsetY;

    private final Runnable frameCallback = new Runnable() {
        @Override
        public void run() {
            if (!running || !targetView.isAttachedToWindow() || !targetView.isShown()
                    || !PatataHomeWallpaperManager.getInstance().isWallpaperActive()
                    || !PatataConfig.isHomeWallpaperMotionEnabled()) {
                running = false;
                offsetX = 0f;
                offsetY = 0f;
                return;
            }
            final float elapsedSec = (System.currentTimeMillis() - startTimeMs) / 1000.0f;
            final float maxShift = AndroidUtilities.dpf2(6.0f);
            offsetX = (float) Math.sin(elapsedSec * 0.55) * maxShift;
            offsetY = (float) Math.cos(elapsedSec * 0.42) * maxShift * 0.75f;
            targetView.invalidate();
            targetView.postOnAnimation(this);
        }
    };

    public PatataWallpaperMotionHelper(@NonNull View targetView) {
        this.targetView = targetView;
    }

    public void startIfEnabled() {
        if (!PatataConfig.isHomeWallpaperMotionEnabled()
                || !PatataHomeWallpaperManager.getInstance().isWallpaperActive()) {
            stop();
            return;
        }
        if (running) {
            return;
        }
        running = true;
        startTimeMs = System.currentTimeMillis();
        targetView.removeCallbacks(frameCallback);
        targetView.postOnAnimation(frameCallback);
    }

    public void stop() {
        running = false;
        offsetX = 0f;
        offsetY = 0f;
        targetView.removeCallbacks(frameCallback);
    }

    public float getOffsetX() {
        return running ? offsetX : 0f;
    }

    public float getOffsetY() {
        return running ? offsetY : 0f;
    }

    public static void sync(@Nullable PatataWallpaperMotionHelper helper, boolean active) {
        if (helper == null) {
            return;
        }
        if (active) {
            helper.startIfEnabled();
        } else {
            helper.stop();
        }
    }
}
