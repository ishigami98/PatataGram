package org.telegram.messenger.patatagram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.view.WindowManager;
import android.view.WindowMetrics;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;

/**
 * Helper adaptativo basado en el tamaño real de la ventana (WindowMetrics / Configuration),
 * sin depender de comprobaciones de marca/modelo ni APIs privadas de Samsung.
 * Permite activar el diseño de tablet/escritorio en Samsung DeX, monitores externos,
 * ventanas libres y modo multiventana cuando el ancho disponible es suficiente.
 */
public final class PatataAdaptiveLayoutHelper {

    /**
     * Umbral mínimo para activar modo tablet adaptativo (WindowSizeClass Medium: 600dp).
     */
    public static final int TABLET_UI_MIN_WIDTH_DP = 600;

    /**
     * Umbral mínimo para activar diseño de dos columnas (320dp lista + >=400dp conversación).
     */
    public static final int TWO_COLUMN_MIN_WIDTH_DP = 720;

    /**
     * Umbral de ventana amplia estilo escritorio (WindowSizeClass Expanded: 840dp).
     */
    public static final int EXPANDED_WINDOW_MIN_WIDTH_DP = 840;

    public enum WindowSizeClass {
        NARROW,
        COMPACT,
        EXPANDED
    }

    private PatataAdaptiveLayoutHelper() {
    }

    public static int getWindowWidthDp(@Nullable Context context, @Nullable Configuration overrideConfig) {
        if (overrideConfig != null && overrideConfig.screenWidthDp > 0
                && overrideConfig.screenWidthDp != Configuration.SCREEN_WIDTH_DP_UNDEFINED) {
            return overrideConfig.screenWidthDp;
        }
        if (context == null) {
            if (AndroidUtilities.displaySize.x > 0 && AndroidUtilities.density > 0f) {
                return Math.round(AndroidUtilities.displaySize.x / AndroidUtilities.density);
            }
            return -1;
        }

        final float density = context.getResources().getDisplayMetrics().density;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && density > 0f) {
            try {
                WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
                if (wm != null) {
                    WindowMetrics metrics = wm.getCurrentWindowMetrics();
                    if (metrics != null) {
                        Rect bounds = metrics.getBounds();
                        if (bounds != null && bounds.width() > 0) {
                            return Math.round(bounds.width() / density);
                        }
                    }
                }
            } catch (Exception ignore) {
            }
        }

        Configuration cfg = context.getResources().getConfiguration();
        if (cfg != null && cfg.screenWidthDp > 0
                && cfg.screenWidthDp != Configuration.SCREEN_WIDTH_DP_UNDEFINED) {
            return cfg.screenWidthDp;
        }

        if (AndroidUtilities.displaySize.x > 0 && AndroidUtilities.density > 0f) {
            return Math.round(AndroidUtilities.displaySize.x / AndroidUtilities.density);
        }
        return -1;
    }

    @NonNull
    public static WindowSizeClass classifyWidthDp(int widthDp) {
        if (widthDp >= EXPANDED_WINDOW_MIN_WIDTH_DP) {
            return WindowSizeClass.EXPANDED;
        }
        if (widthDp >= TABLET_UI_MIN_WIDTH_DP) {
            return WindowSizeClass.COMPACT;
        }
        return WindowSizeClass.NARROW;
    }

    public static boolean isWideWindowForTabletUi(int windowWidthDp, boolean resourceIsTablet) {
        if (windowWidthDp > 0) {
            return windowWidthDp >= TABLET_UI_MIN_WIDTH_DP;
        }
        return resourceIsTablet;
    }

    public static boolean shouldUseTwoColumnSplit(@Nullable Activity activity, int measuredWidthPx) {
        final float density = AndroidUtilities.density > 0f ? AndroidUtilities.density : 1f;
        int widthDp = measuredWidthPx > 0
                ? Math.round(measuredWidthPx / density)
                : getWindowWidthDp(activity, activity != null ? activity.getResources().getConfiguration() : null);

        if (widthDp > 0) {
            return widthDp >= TWO_COLUMN_MIN_WIDTH_DP;
        }
        boolean isLandscape = activity != null
                && activity.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        return !AndroidUtilities.isInMultiwindow && (!AndroidUtilities.isSmallTablet() || isLandscape);
    }
}
