package org.telegram.ui.Components.liquidglass;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RecordingCanvas;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.math.MathUtils;

/**
 * Isolated RenderNode + RenderEffect (vibrancy + blur + AGSL refraction/dispersion) layer.
 * Zero heavy allocations inside draw().
 */
public final class LiquidGlassLayer {

    private static final String TAG = "LiquidGlass";
    private static final float VIBRANCY_SATURATION = 1.25f;

    public interface Recorder {
        void record(Canvas rc);
    }

    public static final class Params {
        public float blurPx;
        public boolean vibrancy;
        public float lensHeightPx;
        public float lensAmountPx;
        public boolean chromatic;
        public float chromaticAmount = 1.0f;
        public float depth;

        public void set(float blurPx, boolean vibrancy, float lensHeightPx, float lensAmountPx, boolean chromatic, float chromaticAmount, float depth) {
            this.blurPx = blurPx;
            this.vibrancy = vibrancy;
            this.lensHeightPx = lensHeightPx;
            this.lensAmountPx = lensAmountPx;
            this.chromatic = chromatic;
            this.chromaticAmount = chromaticAmount;
            this.depth = depth;
        }
    }

    public static final class Shadow {
        public float radiusPx;
        public float dyPx;
        public float alpha;

        public void set(float radiusPx, float dyPx, float alpha) {
            this.radiusPx = radiusPx;
            this.dyPx = dyPx;
            this.alpha = alpha;
        }
    }

    private static ColorMatrixColorFilter sVibrancyFilter;

    public static ColorMatrixColorFilter getVibrancyFilter() {
        if (sVibrancyFilter == null) {
            float s = VIBRANCY_SATURATION;
            float inv = 1.0f - s;
            float r = 0.213f * inv;
            float g = 0.715f * inv;
            float b = 0.072f * inv;
            sVibrancyFilter = new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                r + s, g, b, 0.0f, 0.0f,
                r, g + s, b, 0.0f, 0.0f,
                r, g, b + s, 0.0f, 0.0f,
                0.0f, 0.0f, 0.0f, 1.0f, 0.0f
            }));
        }
        return sVibrancyFilter;
    }

    @Nullable
    private final RenderNode node;
    private final Paint shadowPaint;
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final float[] radiiBuf = new float[4];

    private float shadowBlurKey = -1.0f;
    private float lastW = -1;
    private float lastH = -1;
    private float lastRTL = -1.0f;
    private float lastRTR = -1.0f;
    private float lastRBR = -1.0f;
    private float lastRBL = -1.0f;
    private float lastBlurPx = -1.0f;
    private boolean lastVibrancy;
    private float lastLensHeightPx = -1.0f;
    private float lastLensAmountPx = -1.0f;
    private boolean lastChromatic;
    private float lastChromaticAmount = -1.0f;
    private float lastDepth = -1.0f;

    @Nullable
    private RuntimeShader lens;
    @Nullable
    private RuntimeShader lensCa;
    private boolean lensFailed;
    private boolean lensCaFailed;

    public LiquidGlassLayer() {
        node = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ? new RenderNode("patata_glass") : null;
        shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadowPaint.setColor(0xFF000000);
    }

    public void draw(Canvas canvas, int w, int h, float radius, Params params, int surfaceColor, @Nullable Shadow shadow, Recorder record) {
        draw(canvas, w, h, radius, radius, radius, radius, params, surfaceColor, shadow, record);
    }

    public void draw(Canvas canvas, int w, int h, float rTL, float rTR, float rBR, float rBL, Params params, int surfaceColor, @Nullable Shadow shadow, Recorder record) {
        if (w <= 0 || h <= 0 || !canvas.isHardwareAccelerated()) {
            return;
        }
        final float maxR = Math.min(w, h) * 0.5f;
        final float cTL = Math.min(rTL, maxR);
        final float cTR = Math.min(rTR, maxR);
        final float cBR = Math.min(rBR, maxR);
        final float cBL = Math.min(rBL, maxR);
        final float[] cornerArray = new float[]{cTL, cTL, cTR, cTR, cBR, cBR, cBL, cBL};
        final float avgRadius = Math.max(Math.max(cTL, cTR), Math.max(cBR, cBL));

        if (shadow != null) {
            drawShadow(canvas, w, h, avgRadius, shadow);
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || node == null) {
            rect.set(0.0f, 0.0f, w, h);
            path.rewind();
            path.addRoundRect(rect, cornerArray, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(path);
            record.record(canvas);
            if (surfaceColor != 0) {
                canvas.drawColor(surfaceColor);
            }
            canvas.restore();
            return;
        }

        node.setPosition(0, 0, w, h);
        RecordingCanvas rc = node.beginRecording(w, h);
        try {
            record.record(rc);
        } finally {
            node.endRecording();
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (lastW != w || lastH != h
                || Math.abs(lastRTL - cTL) > 0.25f || Math.abs(lastRTR - cTR) > 0.25f
                || Math.abs(lastRBR - cBR) > 0.25f || Math.abs(lastRBL - cBL) > 0.25f
                || lastBlurPx != params.blurPx || lastVibrancy != params.vibrancy
                || lastLensHeightPx != params.lensHeightPx || lastLensAmountPx != params.lensAmountPx
                || lastChromatic != params.chromatic || lastChromaticAmount != params.chromaticAmount || lastDepth != params.depth) {
                lastW = w;
                lastH = h;
                lastRTL = cTL;
                lastRTR = cTR;
                lastRBR = cBR;
                lastRBL = cBL;
                lastBlurPx = params.blurPx;
                lastVibrancy = params.vibrancy;
                lastLensHeightPx = params.lensHeightPx;
                lastLensAmountPx = params.lensAmountPx;
                lastChromatic = params.chromatic;
                lastChromaticAmount = params.chromaticAmount;
                lastDepth = params.depth;
                node.setRenderEffect(buildEffect(w, h, cTL, cTR, cBR, cBL, params));
            }
        }

        rect.set(0.0f, 0.0f, w, h);
        path.rewind();
        path.addRoundRect(rect, cornerArray, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(path);
        canvas.drawRenderNode(node);
        if (surfaceColor != 0) {
            canvas.drawColor(surfaceColor);
        }
        canvas.restore();
    }

    private void drawShadow(Canvas canvas, int w, int h, float radius, Shadow s) {
        if (s.alpha <= 0.005f || s.radiusPx <= 0.0f) {
            return;
        }
        if (shadowBlurKey != s.radiusPx) {
            shadowBlurKey = s.radiusPx;
            shadowPaint.setMaskFilter(new BlurMaskFilter(s.radiusPx, BlurMaskFilter.Blur.NORMAL));
        }
        shadowPaint.setAlpha((int) (MathUtils.clamp(s.alpha, 0.0f, 1.0f) * 255.0f));
        canvas.drawRoundRect(0.0f, s.dyPx, w, h + s.dyPx, radius, radius, shadowPaint);
    }

    @Nullable
    @RequiresApi(api = Build.VERSION_CODES.S)
    private RenderEffect buildEffect(int w, int h, float radius, Params p) {
        float r = Math.min(radius, Math.min(w, h) / 2.0f);
        return buildEffect(w, h, r, r, r, r, p);
    }

    @Nullable
    @RequiresApi(api = Build.VERSION_CODES.S)
    public RenderEffect buildEffect(int w, int h, float rTL, float rTR, float rBR, float rBL, Params p) {
        RenderEffect e = null;
        if (p.vibrancy) {
            e = RenderEffect.createColorFilterEffect(getVibrancyFilter());
        }
        if (p.blurPx > 0.0f) {
            e = e != null
                ? RenderEffect.createBlurEffect(p.blurPx, p.blurPx, e, Shader.TileMode.CLAMP)
                : RenderEffect.createBlurEffect(p.blurPx, p.blurPx, Shader.TileMode.CLAMP);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && p.lensHeightPx > 0.0f && p.lensAmountPx > 0.0f) {
            RenderEffect l = lensEffect(w, h, rTL, rTR, rBR, rBL, p);
            if (l != null) {
                return e != null ? RenderEffect.createChainEffect(l, e) : l;
            }
        }
        return e;
    }

    @Nullable
    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private RenderEffect lensEffect(int w, int h, float rTL, float rTR, float rBR, float rBL, Params p) {
        RuntimeShader shader;
        if (p.chromatic) {
            if (lensCaFailed) {
                return null;
            }
            if (lensCa == null) {
                lensCa = LiquidGlassShaders.compile(LiquidGlassShaders.REFRACTION_DISPERSION_SHADER, "RefractionDispersionShader");
                if (lensCa == null) {
                    lensCaFailed = true;
                    return null;
                }
            }
            shader = lensCa;
        } else {
            if (lensFailed) {
                return null;
            }
            if (lens == null) {
                lens = LiquidGlassShaders.compile(LiquidGlassShaders.REFRACTION_SHADER, "RefractionShader");
                if (lens == null) {
                    lensFailed = true;
                    return null;
                }
            }
            shader = lens;
        }

        try {
            final float maxR = Math.min(w, h) / 2.0f;
            radiiBuf[0] = Math.min(rTL, maxR);
            radiiBuf[1] = Math.min(rTR, maxR);
            radiiBuf[2] = Math.min(rBR, maxR);
            radiiBuf[3] = Math.min(rBL, maxR);
            shader.setFloatUniform("size", w, h);
            shader.setFloatUniform("offset", 0.0f, 0.0f);
            shader.setFloatUniform("cornerRadii", radiiBuf);
            shader.setFloatUniform("refractionHeight", p.lensHeightPx);
            shader.setFloatUniform("refractionAmount", -p.lensAmountPx);
            shader.setFloatUniform("depthEffect", p.depth);
            if (p.chromatic) {
                shader.setFloatUniform("chromaticAberration", p.chromaticAmount);
            }
            return RenderEffect.createRuntimeShaderEffect(shader, "content");
        } catch (Throwable t) {
            Log.e(TAG, "lensEffect uniform/create error", t);
            return null;
        }
    }
}
