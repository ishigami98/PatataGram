package org.telegram.ui.Components.liquidglass;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.ui.ActionBar.Theme;

import java.lang.ref.WeakReference;

/**
 * Drawable aislado del motor Liquid Glass de PatataGram (inspirado en sKernelSU).
 * No depende ni envuelve blur3 de Telegram: usa directamente LiquidGlassLayer,
 * LiquidGlassBackdrop, LiquidGlassInnerShadow, LiquidGlassRimHighlight y
 * LiquidGlassInteractiveHighlight, respetando los 3 estilos globales (Liquid Glass, Blur, Color sólido).
 */
public class PatataLiquidGlassDrawable extends Drawable {

    private final LiquidGlassLayer layer = new LiquidGlassLayer();
    private final LiquidGlassLayer.Params params = new LiquidGlassLayer.Params();
    private final LiquidGlassLayer.Shadow shadow = new LiquidGlassLayer.Shadow();
    private final LiquidGlassInnerShadow innerShadow = new LiquidGlassInnerShadow();
    private final LiquidGlassRimHighlight rimHighlight;
    private final LiquidGlassInteractiveHighlight interactiveHighlight = new LiquidGlassInteractiveHighlight();
    private final LiquidGlassBackdrop backdrop = new LiquidGlassBackdrop();

    private final Paint solidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF solidRect = new RectF();
    private final float[] radii = new float[8];

    @Nullable
    private WeakReference<View> hostViewRef;
    @Nullable
    private Theme.ResourcesProvider resourcesProvider;
    private int solidColorKey = Theme.key_windowBackgroundWhite;
    private int customSolidColor = 0;
    private boolean hasShadow = true;
    private boolean frostedBlurMode = false;
    private boolean showRimAndInnerShadow = true;
    @NonNull
    private LiquidGlassSurfaceEffect.SurfacePreset surfacePreset = LiquidGlassSurfaceEffect.SurfacePreset.POPUP_MENU;
    private float shadowRadiusDp = 10.0f;
    private float shadowDyDp = 2.0f;
    private float shadowAlpha = 0.14f;
    private int alpha = 255;

    public PatataLiquidGlassDrawable() {
        this(null, null);
    }

    public PatataLiquidGlassDrawable(@Nullable View hostView, @Nullable Theme.ResourcesProvider resourcesProvider) {
        this.hostViewRef = hostView != null ? new WeakReference<>(hostView) : null;
        this.resourcesProvider = resourcesProvider;
        this.rimHighlight = new LiquidGlassRimHighlight(AndroidUtilities.density, 1.0f);
        setCornerRadius(AndroidUtilities.dpf2(16.0f));
    }

    public void setHostView(@Nullable View hostView) {
        this.hostViewRef = hostView != null ? new WeakReference<>(hostView) : null;
    }

    public void setResourcesProvider(@Nullable Theme.ResourcesProvider resourcesProvider) {
        this.resourcesProvider = resourcesProvider;
    }

    public PatataLiquidGlassDrawable setCornerRadius(float radiusPx) {
        return setCornerRadii(radiusPx, radiusPx, radiusPx, radiusPx);
    }

    public PatataLiquidGlassDrawable setCornerRadii(float topLeft, float topRight, float bottomRight, float bottomLeft) {
        radii[0] = radii[1] = Math.max(0f, topLeft);
        radii[2] = radii[3] = Math.max(0f, topRight);
        radii[4] = radii[5] = Math.max(0f, bottomRight);
        radii[6] = radii[7] = Math.max(0f, bottomLeft);
        return this;
    }

    public PatataLiquidGlassDrawable setSolidColorKey(int themeKey) {
        this.solidColorKey = themeKey;
        this.customSolidColor = 0;
        return this;
    }

    public PatataLiquidGlassDrawable setCustomSolidColor(int color) {
        this.customSolidColor = color;
        return this;
    }

    public PatataLiquidGlassDrawable setShadowEnabled(boolean enabled) {
        this.hasShadow = enabled;
        return this;
    }

    /**
     * Activa el modo de blur esmerilado suave (sin refracción ni distorsión de lente)
     * para menús contextuales, menús de 3 puntos y selector de cuentas.
     */
    public PatataLiquidGlassDrawable setFrostedBlurMode(boolean frostedBlurMode) {
        this.frostedBlurMode = frostedBlurMode;
        return this;
    }

    public PatataLiquidGlassDrawable setShowRimAndInnerShadow(boolean showRimAndInnerShadow) {
        this.showRimAndInnerShadow = showRimAndInnerShadow;
        return this;
    }

    public PatataLiquidGlassDrawable setSurfacePreset(@NonNull LiquidGlassSurfaceEffect.SurfacePreset preset) {
        this.surfacePreset = preset;
        invalidateSelf();
        return this;
    }

    public PatataLiquidGlassDrawable setShadow(float radiusDp, float dyDp, float alpha) {
        this.hasShadow = alpha > 0.005f;
        this.shadowRadiusDp = radiusDp;
        this.shadowDyDp = dyDp;
        this.shadowAlpha = alpha;
        return this;
    }

    public LiquidGlassBackdrop getBackdrop() {
        return backdrop;
    }

    public void onTouchEvent(@NonNull MotionEvent event) {
        interactiveHighlight.onTouchEvent(event, hostViewRef != null ? hostViewRef.get() : null);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (alpha <= 0 || backdrop.isRecording()) {
            return;
        }
        final Rect bounds = getBounds();
        final int w = bounds.width();
        final int h = bounds.height();
        if (w <= 0 || h <= 0) {
            return;
        }

        final int style = PatataConfig.getDesignStyle();
        final boolean isLiquid = style == PatataConfig.DESIGN_LIQUID_GLASS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
        final boolean isBlur = (style == PatataConfig.DESIGN_BLUR || (style == PatataConfig.DESIGN_LIQUID_GLASS && !isLiquid))
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;

        final boolean isDark = resourcesProvider != null ? resourcesProvider.isDark() : Theme.isCurrentThemeDark();
        final int baseThemedColor = customSolidColor != 0
                ? customSolidColor
                : Theme.getColor(solidColorKey, resourcesProvider);

        final int save = canvas.save();
        canvas.translate(bounds.left, bounds.top);
        if (alpha < 255) {
            canvas.saveLayerAlpha(0f, 0f, w, h, alpha);
        }

        if (!isLiquid && !isBlur) {
            // Color sólido opaco adaptado al tema
            solidPaint.setColor(ColorUtils.setAlphaComponent(baseThemedColor, 255));
            solidRect.set(0f, 0f, w, h);
            final float r = Math.min(Math.max(Math.max(radii[0], radii[2]), Math.max(radii[4], radii[6])), Math.min(w, h) * 0.5f);
            canvas.drawRoundRect(solidRect, r, r, solidPaint);
        } else {
            final View host = hostViewRef != null ? hostViewRef.get() : null;
            final PatataLiquidGlassEngine.ProfileSpec spec = PatataLiquidGlassEngine.getSpec(surfacePreset);
            final boolean hasWallpaper = org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().isWallpaperActive();
            final int surfaceColor;
            if (frostedBlurMode) {
                final float blurDp = spec.blurDp > 0.5f ? spec.blurDp : 20.0f;
                params.set(
                        AndroidUtilities.dpf2(blurDp),
                        hasWallpaper && spec.vibrancy,
                        0f, 0f,
                        hasWallpaper,
                        hasWallpaper ? 1.25f : 0f,
                        0f
                );
                surfaceColor = PatataLiquidGlassEngine.getNeutralSurfaceColor(isDark, surfacePreset, hasWallpaper);
            } else if (isLiquid) {
                params.set(
                        AndroidUtilities.dpf2(spec.blurDp),
                        spec.vibrancy,
                        AndroidUtilities.dpf2(spec.lensHeightDp),
                        AndroidUtilities.dpf2(spec.lensAmountDp),
                        spec.chromaticAmount > 0.001f,
                        spec.chromaticAmount,
                        spec.depth
                );
                surfaceColor = PatataLiquidGlassEngine.getNeutralSurfaceColor(isDark, surfacePreset, hasWallpaper);
            } else {
                params.set(AndroidUtilities.dpf2(20.0f), false, 0f, 0f, false, 0f, 0f);
                surfaceColor = Theme.multAlpha(baseThemedColor, 0.72f);
            }

            LiquidGlassLayer.Shadow activeShadow = null;
            if (hasShadow && shadowAlpha > 0.005f) {
                shadow.set(AndroidUtilities.dpf2(shadowRadiusDp), AndroidUtilities.dpf2(shadowDyDp), shadowAlpha);
                activeShadow = shadow;
            }

            layer.draw(
                    canvas,
                    w,
                    h,
                    radii[0], radii[2], radii[4], radii[6],
                    params,
                    surfaceColor,
                    activeShadow,
                    rc -> backdrop.recordBehind(rc, host, w, h)
            );

            if (showRimAndInnerShadow && (frostedBlurMode || isLiquid)) {
                final float maxR = Math.min(Math.max(Math.max(radii[0], radii[2]), Math.max(radii[4], radii[6])), Math.min(w, h) * 0.5f);
                final float[] clampedRadii = new float[]{
                        Math.min(radii[0], maxR), Math.min(radii[0], maxR),
                        Math.min(radii[2], maxR), Math.min(radii[2], maxR),
                        Math.min(radii[4], maxR), Math.min(radii[4], maxR),
                        Math.min(radii[6], maxR), Math.min(radii[6], maxR)
                };
                final float innerAlpha = frostedBlurMode
                        ? (hasWallpaper ? spec.innerShadowAlpha * 0.7f : Math.max(spec.innerShadowAlpha, 0.16f))
                        : spec.innerShadowAlpha;
                if (innerAlpha > 0.005f) {
                    innerShadow.draw(
                            canvas, w, h, clampedRadii,
                            AndroidUtilities.dpf2(6.0f),
                            0f, AndroidUtilities.dpf2(1.5f),
                            isDark ? 0x40FFFFFF : 0x1E000000,
                            innerAlpha
                    );
                }
                final float rimAlpha = PatataLiquidGlassEngine.getAdaptiveRimAlpha(isDark, surfacePreset, hasWallpaper);
                if (rimAlpha > 0.005f) {
                    rimHighlight.draw(canvas, w, h, maxR, rimAlpha);
                }
                if (!frostedBlurMode) {
                    interactiveHighlight.draw(canvas, w, h, clampedRadii, host);
                }
            }
        }

        if (alpha < 255) {
            canvas.restore();
        }
        canvas.restoreToCount(save);
    }

    @Override
    public void setAlpha(int alpha) {
        if (this.alpha != alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
