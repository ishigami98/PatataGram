package org.telegram.ui.Components.blur3.drawable;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderNode;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import org.telegram.messenger.LiteMode;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.LiquidGlassEffect;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSource;
import org.telegram.ui.Components.liquidglass.LiquidGlassBar;
import org.telegram.ui.Components.liquidglass.LiquidGlassSurfaceEffect;

@RequiresApi(api = Build.VERSION_CODES.Q)
public class BlurredBackgroundDrawableRenderNode extends BlurredBackgroundDrawable {
    private final BlurredBackgroundSource source;
    private final Outline outline = new Outline();
    private final Rect outlineRect = new Rect();

    private final RenderNode renderNode;
    private final RenderNode renderNodeFill;

    private final Paint paintShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintStrokeTop = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintStrokeBottom = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean renderNodeInvalidated;

    public BlurredBackgroundDrawableRenderNode(BlurredBackgroundSource source) {
        this.renderNode = new RenderNode("BlurredNode");
        this.renderNodeFill = new RenderNode("BlurredFill");
        this.renderNode.setClipToOutline(true);
        this.renderNode.setClipToBounds(true);

        this.source = source;

        this.paintShadow.setColor(0);
        this.paintStrokeTop.setStyle(Paint.Style.STROKE);
        this.paintStrokeBottom.setStyle(Paint.Style.STROKE);
    }

    @Override
    public BlurredBackgroundDrawable setClipToOutline(boolean clipToOutline) {
        renderNode.setClipToOutline(clipToOutline);
        return super.setClipToOutline(clipToOutline);
    }

    private LiquidGlassEffect liquidGlassEffect;
    private LiquidGlassSurfaceEffect globalSurfaceEffect;
    private LiquidGlassSurfaceEffect.SurfacePreset surfacePresetOverride;

    @Override
    public org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable setSurfacePreset(
            @androidx.annotation.Nullable LiquidGlassSurfaceEffect.SurfacePreset preset
    ) {
        if (this.surfacePresetOverride != preset) {
            this.surfacePresetOverride = preset;
            this.renderNodeInvalidated = true;
        }
        return this;
    }

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    public void setLiquidGlassEffectAllowed() {
        if (LiquidGlassBar.isSupported() && org.telegram.messenger.patatagram.glass.PatataGlassConfig.isDesignLiquidGlass()) {
            globalSurfaceEffect = new LiquidGlassSurfaceEffect(renderNodeFill);
            liquidGlassEffect = null;
        } else {
            liquidGlassEffect = null;
            globalSurfaceEffect = null;
        }
    }


    @Override
    public BlurredBackgroundSource getSource() {
        return source;
    }

    @Override
    protected void onBoundPropsChanged() {
        super.onBoundPropsChanged();

        paintStrokeTop.setStrokeWidth(boundProps.strokeWidthTop);
        paintStrokeBottom.setStrokeWidth(boundProps.strokeWidthBottom);

        outlineRect.set(0, 0,
            boundProps.boundsWithPadding.width(),
            boundProps.boundsWithPadding.height()
        );
        getOutline(outline, outlineRect, boundProps.radii);
        outline.setAlpha(1);

        if (!boundProps.boundsWithPadding.isEmpty()) {
            renderNodeFill.setPosition(0, 0, boundProps.boundsWithPadding.width(), boundProps.boundsWithPadding.height());
            renderNode.setPosition(0, 0, boundProps.boundsWithPadding.width(), boundProps.boundsWithPadding.height());
            renderNode.setOutline(outline);

            renderNodeInvalidated = true;
        }
    }

    @Override
    protected void onSourceOffsetChange(float sourceOffsetX, float sourceOffsetY) {
        super.onSourceOffsetChange(sourceOffsetX, sourceOffsetY);
        renderNodeInvalidated = true;
    }

    @Override
    public boolean hasDisplayList() {
        return renderNode.hasDisplayList();
    }

    @Override
    public void updateDisplayList() {
        final float offsetX = sourceOffsetX;
        final float offsetY = sourceOffsetY;

        Canvas c;

        final float sL = boundProps.boundsWithPadding.left + offsetX;
        final float sT = boundProps.boundsWithPadding.top + offsetY;
        final float sR = boundProps.boundsWithPadding.right + offsetX;
        final float sB = boundProps.boundsWithPadding.bottom + offsetY;

        c = renderNodeFill.beginRecording();
        c.save();
        c.translate(-sL, -sT);
        final LiquidGlassSurfaceEffect.SurfacePreset activePreset = resolvePreset();
        final boolean designLiquid = org.telegram.messenger.patatagram.glass.PatataGlassConfig.isDesignLiquidGlass();
        final boolean designSolid = org.telegram.messenger.patatagram.glass.PatataGlassConfig.isDesignSolid();
        if (designLiquid && Build.VERSION.SDK_INT >= 33) {
            if (globalSurfaceEffect == null) {
                globalSurfaceEffect = new LiquidGlassSurfaceEffect(renderNodeFill);
            }
            final int w = boundProps.boundsWithPadding.width();
            final int h = boundProps.boundsWithPadding.height();
            globalSurfaceEffect.update(
                w, h,
                boundProps.shaderRadii[0], boundProps.shaderRadii[2],
                boundProps.shaderRadii[4], boundProps.shaderRadii[6],
                0f, 1.0f, activePreset
            );
        } else {
            if (globalSurfaceEffect != null && Build.VERSION.SDK_INT >= 33) {
                globalSurfaceEffect.clearEffect();
            }
            renderNodeFill.setRenderEffect(null);
        }
        source.draw(c, sL, sT, sR, sB);
        c.restore();
        renderNodeFill.endRecording();


        c = renderNode.beginRecording();
        if (designSolid || Color.alpha(backgroundColor) == 255) {
            c.drawColor(Color.alpha(backgroundColor) == 0 ? 0 : (backgroundColor | 0xFF000000));
        } else {
            c.drawRenderNode(renderNodeFill);
            if (designLiquid && globalSurfaceEffect != null && Build.VERSION.SDK_INT >= 33) {
                final int neutralTint = org.telegram.ui.Components.liquidglass.PatataLiquidGlassEngine.getNeutralSurfaceColor(Theme.isCurrentThemeDark(), activePreset);
                c.drawColor(neutralTint);
                final float maxR = Math.max(
                    Math.max(boundProps.shaderRadii[0], boundProps.shaderRadii[2]),
                    Math.max(boundProps.shaderRadii[4], boundProps.shaderRadii[6])
                );
                globalSurfaceEffect.drawInnerShadow(
                    c,
                    boundProps.boundsWithPadding.width(),
                    boundProps.boundsWithPadding.height(),
                    maxR,
                    Theme.isCurrentThemeDark(),
                    activePreset
                );
                globalSurfaceEffect.drawRim(
                    c,
                    boundProps.boundsWithPadding.width(),
                    boundProps.boundsWithPadding.height(),
                    maxR,
                    activePreset
                );
            } else if (Color.alpha(backgroundColor) != 0) {
                c.drawColor(backgroundColor);
            }
        }
        if (strokeColorTop != 0) {
            drawStroke(c, 0, 0, boundProps.boundsWithPadding.width(),
                    boundProps.boundsWithPadding.height(), boundProps.radii,
                    boundProps.strokeWidthTop, true, paintStrokeTop);
        }
        if (strokeColorBottom != 0) {
            drawStroke(c, 0, 0, boundProps.boundsWithPadding.width(),
                    boundProps.boundsWithPadding.height(), boundProps.radii,
                    boundProps.strokeWidthBottom, false, paintStrokeBottom);
        }
        renderNode.endRecording();
    }

    @Override
    public void updateColors() {
        super.updateColors();

        paintShadow.setShadowLayer(shadowLayerRadius, shadowLayerDx, shadowLayerDy, shadowColor);
        paintStrokeTop.setColor(strokeColorTop);
        paintStrokeBottom.setColor(strokeColorBottom);

        renderNodeInvalidated = true;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (boundProps.boundsWithPadding.isEmpty()) {
            return;
        }

        if (!canvas.isHardwareAccelerated()) {
            drawSource(canvas, source);
            return;
        }

        if (!renderNode.hasDisplayList()) {
            source.dispatchOnDrawablesRelativePositionChange();
            updateDisplayList();
        } else if (renderNodeInvalidated) {
            updateDisplayList();
        }
        renderNodeInvalidated = false;

        int color = Theme.multAlpha(shadowColor, renderNode.getAlpha() * shadowAlpha);
        if (Color.alpha(color) != 0) {
            paintShadow.setShadowLayer(shadowLayerRadius, shadowLayerDx, shadowLayerDy, color);
            boundProps.drawShadows(canvas, paintShadow, inAppKeyboardOptimization);
        }

        canvas.save();
        canvas.translate(boundProps.boundsWithPadding.left, boundProps.boundsWithPadding.top);
        canvas.drawRenderNode(renderNode);
        canvas.restore();
    }

    public void invalidateDisplayList() {
        renderNodeInvalidated = true;
    }

    @Override
    public void setAlpha(int alpha) {
        final int oldAlpha = getAlpha();

        super.setAlpha(alpha);
        renderNode.setAlpha(alpha / 255f);
        renderNodeInvalidated = true;

        if (oldAlpha == 0 && alpha > 0) {
            source.dispatchOnDrawablesRelativePositionChange();
        }
    }

    @Override
    protected void onSourceRelativePositionChanged(RectF position) {
        super.onSourceRelativePositionChanged(position);
        source.dispatchOnDrawablesRelativePositionChange();
    }

    private LiquidGlassSurfaceEffect.SurfacePreset resolvePreset() {
        if (surfacePresetOverride != null) {
            return surfacePresetOverride;
        }
        final int h = boundProps.boundsWithPadding.height();
        if (h > dp(120)) {
            return LiquidGlassSurfaceEffect.SurfacePreset.PANEL_SHEET;
        }
        if (h <= dp(68) && boundProps.shaderRadii[0] >= dp(18)) {
            return LiquidGlassSurfaceEffect.SurfacePreset.INPUT_BAR;
        }
        return LiquidGlassSurfaceEffect.SurfacePreset.HEADER_BAR;
    }
}
