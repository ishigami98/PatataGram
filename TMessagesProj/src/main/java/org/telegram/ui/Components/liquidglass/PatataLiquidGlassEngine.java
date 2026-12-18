package org.telegram.ui.Components.liquidglass;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.telegram.messenger.AndroidUtilities;

/**
 * Motor Liquid Glass único para todo PatataGram.
 * Resuelve los cuatro perfiles ópticos (FOCAL_LENS, FLOATING_CONTROL, FROSTED_CHROME, CONTENT_FROST)
 * de forma centralizada sin alterar el comportamiento ni los parámetros de LiquidGlassBar.
 */
public final class PatataLiquidGlassEngine {

    /**
     * Perfiles ópticos jerárquicos de PatataGram.
     */
    public enum OpticalProfile {
        FOCAL_LENS,
        FLOATING_CONTROL,
        FROSTED_CHROME,
        CONTENT_FROST
    }

    /**
     * Especificación inmutable de parámetros ópticos para un perfil.
     */
    public static final class ProfileSpec {
        public final OpticalProfile profile;
        public final float blurDp;
        public final float lensHeightDp;
        public final float lensAmountDp;
        public final float depth;
        public final float chromaticAmount;
        public final boolean vibrancy;
        public final float rimAlphaDark;
        public final float rimAlphaLight;
        public final float tintAlphaDark;
        public final float tintAlphaLight;
        public final float innerShadowAlpha;

        public ProfileSpec(
                @NonNull OpticalProfile profile,
                float blurDp,
                float lensHeightDp,
                float lensAmountDp,
                float depth,
                float chromaticAmount,
                boolean vibrancy,
                float rimAlphaDark,
                float rimAlphaLight,
                float tintAlphaDark,
                float tintAlphaLight,
                float innerShadowAlpha
        ) {
            this.profile = profile;
            this.blurDp = blurDp;
            this.lensHeightDp = lensHeightDp;
            this.lensAmountDp = lensAmountDp;
            this.depth = depth;
            this.chromaticAmount = chromaticAmount;
            this.vibrancy = vibrancy;
            this.rimAlphaDark = rimAlphaDark;
            this.rimAlphaLight = rimAlphaLight;
            this.tintAlphaDark = tintAlphaDark;
            this.tintAlphaLight = tintAlphaLight;
            this.innerShadowAlpha = innerShadowAlpha;
        }

        public float getRimAlpha(boolean isDark) {
            return isDark ? rimAlphaDark : rimAlphaLight;
        }

        public float getTintAlpha(boolean isDark) {
            return isDark ? tintAlphaDark : tintAlphaLight;
        }
    }

    // Constantes de referencia de LiquidGlassBar (perfil FOCAL_LENS)
    public static final float BLUR_DP = 0.0f;
    public static final float LENS_HEIGHT_DP = 32.0f;
    public static final float LENS_AMOUNT_DP = 26.0f;
    public static final float DEPTH = 0.25f;
    public static final float CHROMATIC_AMOUNT = 0.55f;
    public static final float TINT_ALPHA = 0.10f;
    public static final float RIM_ALPHA = 1.0f;

    private static final ProfileSpec SPEC_FOCAL_LENS = new ProfileSpec(
            OpticalProfile.FOCAL_LENS,
            0.0f, 32.0f, 26.0f, 0.25f, 0.55f, true,
            1.0f, 1.0f, 0.10f, 0.10f, 1.0f
    );

    private static final ProfileSpec SPEC_FLOATING_CONTROL = new ProfileSpec(
            OpticalProfile.FLOATING_CONTROL,
            9.0f, 12.0f, 10.0f, 0.18f, 0.20f, true,
            0.30f, 0.18f, 0.14f, 0.14f, 0.55f
    );

    private static final ProfileSpec SPEC_FROSTED_CHROME_WITH_RIM = new ProfileSpec(
            OpticalProfile.FROSTED_CHROME,
            19.0f, 0.0f, 0.0f, 0.0f, 0.0f, true,
            0.20f, 0.14f, 0.20f, 0.22f, 0.30f
    );

    private static final ProfileSpec SPEC_FROSTED_CHROME_HEADER = new ProfileSpec(
            OpticalProfile.FROSTED_CHROME,
            19.0f, 0.0f, 0.0f, 0.0f, 0.0f, true,
            0.0f, 0.0f, 0.22f, 0.24f, 0.0f
    );

    private static final ProfileSpec SPEC_CONTENT_FROST = new ProfileSpec(
            OpticalProfile.CONTENT_FROST,
            22.0f, 0.0f, 0.0f, 0.0f, 0.0f, true,
            0.12f, 0.10f, 0.22f, 0.25f, 0.20f
    );

    private static final ProfileSpec SPEC_EMOJI_HEAVY_FROST = new ProfileSpec(
            OpticalProfile.CONTENT_FROST,
            24.0f, 0.0f, 0.0f, 0.0f, 0.0f, true,
            0.08f, 0.08f, 0.46f, 0.52f, 0.12f
    );

    private PatataLiquidGlassEngine() {
    }

    @NonNull
    public static OpticalProfile resolveProfile(@Nullable LiquidGlassSurfaceEffect.SurfacePreset preset) {
        if (preset == null) {
            return OpticalProfile.FROSTED_CHROME;
        }
        switch (preset) {
            case NAVIGATION:
                return OpticalProfile.FOCAL_LENS;
            case INPUT:
            case INPUT_BAR:
            case TOOLBAR:
                return OpticalProfile.FLOATING_CONTROL;
            case SETTINGS_PANEL:
            case PROFILE_PANEL:
            case PANEL_SHEET:
            case BOTTOM_SHEET:
            case EMOJI_PANEL:
                return OpticalProfile.CONTENT_FROST;
            case HEADER:
            case HEADER_BAR:
            case ACTION_MODE:
            case CONTEXT_MENU:
            case POPUP:
            case POPUP_MENU:
            case DIALOG:
            default:
                return OpticalProfile.FROSTED_CHROME;
        }
    }

    @NonNull
    public static ProfileSpec getSpec(@Nullable LiquidGlassSurfaceEffect.SurfacePreset preset) {
        if (preset == LiquidGlassSurfaceEffect.SurfacePreset.EMOJI_PANEL) {
            return SPEC_EMOJI_HEAVY_FROST;
        }
        if (preset == LiquidGlassSurfaceEffect.SurfacePreset.HEADER
                || preset == LiquidGlassSurfaceEffect.SurfacePreset.HEADER_BAR
                || preset == LiquidGlassSurfaceEffect.SurfacePreset.ACTION_MODE) {
            return SPEC_FROSTED_CHROME_HEADER;
        }
        switch (resolveProfile(preset)) {
            case FOCAL_LENS:
                return SPEC_FOCAL_LENS;
            case FLOATING_CONTROL:
                return SPEC_FLOATING_CONTROL;
            case CONTENT_FROST:
                return SPEC_CONTENT_FROST;
            case FROSTED_CHROME:
            default:
                return SPEC_FROSTED_CHROME_WITH_RIM;
        }
    }

    /**
     * Color de superficie neutro para el perfil por defecto.
     */
    public static int getNeutralSurfaceColor(boolean isDark) {
        return getNeutralSurfaceColor(isDark, LiquidGlassSurfaceEffect.SurfacePreset.HEADER_BAR);
    }

    /**
     * Color de superficie neutro calibrado según el preset y el tema claro/oscuro,
     * evitando tintes cálidos o amarillentos.
     */
    public static int getNeutralSurfaceColor(boolean isDark, @Nullable LiquidGlassSurfaceEffect.SurfacePreset preset) {
        return getNeutralSurfaceColor(isDark, preset, true);
    }

    /**
     * Color de superficie calibrado según preset, tema claro/oscuro y presencia de wallpaper.
     * Sin wallpaper (fondo uniforme), evita volverse invisible en oscuro o lavado en claro.
     */
    public static int getNeutralSurfaceColor(
            boolean isDark,
            @Nullable LiquidGlassSurfaceEffect.SurfacePreset preset,
            boolean hasWallpaper
    ) {
        final ProfileSpec spec = getSpec(preset);
        if (hasWallpaper) {
            final float alpha = spec.getTintAlpha(isDark);
            final int c = isDark ? 24 : 250;
            return Color.argb((int) (alpha * 255.0f), c, c, c);
        }
        final OpticalProfile profile = spec.profile;
        if (preset == LiquidGlassSurfaceEffect.SurfacePreset.EMOJI_PANEL) {
            return isDark ? 0x7A2A2E36 : 0xBDFFFFFF;
        }
        if (isDark) {
            switch (profile) {
                case FOCAL_LENS:
                    return 0x48323740;
                case FLOATING_CONTROL:
                    return 0x52343942;
                case CONTENT_FROST:
                    return 0x542D313A;
                case FROSTED_CHROME:
                default:
                    return 0x6430353E;
            }
        } else {
            switch (profile) {
                case FOCAL_LENS:
                    return 0x80FFFFFF;
                case FLOATING_CONTROL:
                    return 0x8CFFFFFF;
                case CONTENT_FROST:
                    return 0xA6FFFFFF;
                case FROSTED_CHROME:
                default:
                    return 0x9EFFFFFF;
            }
        }
    }

    /**
     * Intensidad de borde luminoso adaptada a la presencia de wallpaper para evitar
     * líneas blancas excesivas sobre fondos uniformes oscuros.
     */
    public static float getAdaptiveRimAlpha(
            boolean isDark,
            @Nullable LiquidGlassSurfaceEffect.SurfacePreset preset,
            boolean hasWallpaper
    ) {
        final ProfileSpec spec = getSpec(preset);
        final float base = spec.getRimAlpha(isDark);
        if (hasWallpaper || base <= 0.005f) {
            return base;
        }
        return isDark ? Math.min(base, 0.12f) : Math.min(base, 0.18f);
    }

    /**
     * Instancia de renderizador unificado por superficie, respaldado por LiquidGlassLayer.
     */
    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    public static final class SurfaceRenderer {

        private final RenderNode targetNode;
        private final LiquidGlassLayer layer = new LiquidGlassLayer();
        private final LiquidGlassLayer.Params params = new LiquidGlassLayer.Params();
        private final LiquidGlassRimHighlight rimHighlight;
        private final LiquidGlassInnerShadow innerShadow = new LiquidGlassInnerShadow();
        private final float[] innerRadii = new float[8];

        private int lastW = -1;
        private int lastH = -1;
        private float lastRTL = -1f, lastRTR = -1f, lastRBR = -1f, lastRBL = -1f;
        @Nullable
        private LiquidGlassSurfaceEffect.SurfacePreset lastPreset;

        public SurfaceRenderer(@NonNull RenderNode targetNode) {
            this.targetNode = targetNode;
            this.rimHighlight = new LiquidGlassRimHighlight(AndroidUtilities.density, 1.0f);
        }

        public void update(int width, int height, float rTopLeft, float rTopRight, float rBottomRight, float rBottomLeft) {
            update(width, height, rTopLeft, rTopRight, rBottomRight, rBottomLeft, LiquidGlassSurfaceEffect.SurfacePreset.HEADER_BAR);
        }

        public void update(
                int width,
                int height,
                float rTopLeft,
                float rTopRight,
                float rBottomRight,
                float rBottomLeft,
                @NonNull LiquidGlassSurfaceEffect.SurfacePreset preset
        ) {
            if (width <= 0 || height <= 0) {
                return;
            }
            if (lastW == width && lastH == height
                    && lastPreset == preset
                    && Math.abs(lastRTL - rTopLeft) < 0.25f
                    && Math.abs(lastRTR - rTopRight) < 0.25f
                    && Math.abs(lastRBR - rBottomRight) < 0.25f
                    && Math.abs(lastRBL - rBottomLeft) < 0.25f) {
                return;
            }

            final ProfileSpec spec = getSpec(preset);
            params.set(
                    AndroidUtilities.dpf2(spec.blurDp),
                    spec.vibrancy,
                    AndroidUtilities.dpf2(spec.lensHeightDp),
                    AndroidUtilities.dpf2(spec.lensAmountDp),
                    spec.chromaticAmount > 0.001f,
                    spec.chromaticAmount,
                    spec.depth
            );
            final RenderEffect effect = layer.buildEffect(width, height, rTopLeft, rTopRight, rBottomRight, rBottomLeft, params);
            targetNode.setRenderEffect(effect);

            lastW = width;
            lastH = height;
            lastPreset = preset;
            lastRTL = rTopLeft;
            lastRTR = rTopRight;
            lastRBR = rBottomRight;
            lastRBL = rBottomLeft;
        }

        public void clearEffect() {
            if (lastW != -1) {
                targetNode.setRenderEffect(null);
                lastW = -1;
                lastH = -1;
                lastPreset = null;
            }
        }

        public void drawRim(@NonNull Canvas canvas, int width, int height, float radius) {
            drawRim(canvas, width, height, radius, LiquidGlassSurfaceEffect.SurfacePreset.HEADER_BAR, false);
        }

        public void drawRim(
                @NonNull Canvas canvas,
                int width,
                int height,
                float radius,
                @NonNull LiquidGlassSurfaceEffect.SurfacePreset preset,
                boolean isDark
        ) {
            if (width <= 0 || height <= 0) {
                return;
            }
            final float rimAlpha = getSpec(preset).getRimAlpha(isDark);
            if (rimAlpha <= 0.005f) {
                return;
            }
            rimHighlight.draw(canvas, width, height, radius, rimAlpha);
        }

        public void drawInnerShadow(@NonNull Canvas canvas, int width, int height, float radius, boolean isDark) {
            drawInnerShadow(canvas, width, height, radius, isDark, LiquidGlassSurfaceEffect.SurfacePreset.HEADER_BAR);
        }

        public void drawInnerShadow(
                @NonNull Canvas canvas,
                int width,
                int height,
                float radius,
                boolean isDark,
                @NonNull LiquidGlassSurfaceEffect.SurfacePreset preset
        ) {
            if (width <= 0 || height <= 0) {
                return;
            }
            final float shadowAlpha = getSpec(preset).innerShadowAlpha;
            if (shadowAlpha <= 0.005f) {
                return;
            }
            final float r = Math.min(radius, Math.min(width, height) * 0.5f);
            for (int i = 0; i < 8; i++) {
                innerRadii[i] = r;
            }
            innerShadow.draw(
                    canvas,
                    width,
                    height,
                    innerRadii,
                    AndroidUtilities.dpf2(6.0f),
                    0f,
                    AndroidUtilities.dpf2(1.5f),
                    isDark ? 0x45FFFFFF : 0x22000000,
                    shadowAlpha
            );
        }
    }

    @Nullable
    public static SurfaceRenderer createRenderer(@NonNull RenderNode targetNode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new SurfaceRenderer(targetNode);
        }
        return null;
    }
}
