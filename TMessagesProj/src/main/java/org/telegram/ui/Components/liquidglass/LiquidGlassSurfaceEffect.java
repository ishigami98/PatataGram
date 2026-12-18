package org.telegram.ui.Components.liquidglass;

import android.graphics.Canvas;
import android.graphics.RenderNode;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import org.telegram.ui.ActionBar.Theme;

/**
 * Adaptador de compatibilidad que delega íntegramente en {@link PatataLiquidGlassEngine}
 * resolviendo los parámetros ópticos diferenciados según cada {@link SurfacePreset}.
 */
@RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
public final class LiquidGlassSurfaceEffect {

    public enum SurfacePreset {
        NAVIGATION,
        HEADER,
        TOOLBAR,
        INPUT,
        CONTEXT_MENU,
        POPUP,
        BOTTOM_SHEET,
        DIALOG,
        EMOJI_PANEL,
        ACTION_MODE,
        PROFILE_PANEL,
        SETTINGS_PANEL,
        HEADER_BAR,
        INPUT_BAR,
        PANEL_SHEET,
        POPUP_MENU
    }

    private final PatataLiquidGlassEngine.SurfaceRenderer renderer;

    public LiquidGlassSurfaceEffect(@NonNull RenderNode targetNode) {
        this.renderer = new PatataLiquidGlassEngine.SurfaceRenderer(targetNode);
    }

    public void update(
        int width,
        int height,
        float rTopLeft,
        float rTopRight,
        float rBottomRight,
        float rBottomLeft,
        float thicknessPx,
        float intensity,
        @NonNull SurfacePreset preset
    ) {
        renderer.update(width, height, rTopLeft, rTopRight, rBottomRight, rBottomLeft, preset);
    }

    public void clearEffect() {
        renderer.clearEffect();
    }

    public void drawRim(@NonNull Canvas canvas, int width, int height, float radius, @NonNull SurfacePreset preset) {
        renderer.drawRim(canvas, width, height, radius, preset, Theme.isCurrentThemeDark());
    }

    public void drawInnerShadow(@NonNull Canvas canvas, int width, int height, float radius, boolean isDark) {
        renderer.drawInnerShadow(canvas, width, height, radius, isDark, SurfacePreset.HEADER_BAR);
    }

    public void drawInnerShadow(@NonNull Canvas canvas, int width, int height, float radius, boolean isDark, @NonNull SurfacePreset preset) {
        renderer.drawInnerShadow(canvas, width, height, radius, isDark, preset);
    }
}
