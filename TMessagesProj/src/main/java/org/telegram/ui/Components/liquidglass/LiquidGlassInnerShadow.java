package org.telegram.ui.Components.liquidglass;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RecordingCanvas;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.math.MathUtils;

/**
 * Implementación limpia en Android Views + RenderNode de InnerShadow (sKernelSU):
 * dibuja una sombra interna desplazada mediante capa offscreen, BlurEffect y máscara PorterDuff.CLEAR
 * para esculpir volumen 3D dentro del cristal.
 */
public final class LiquidGlassInnerShadow {

    @Nullable
    private final RenderNode node;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF rect = new RectF();

    private float lastBlurPx = -1f;

    public LiquidGlassInnerShadow() {
        this.node = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? new RenderNode("patata_inner_shadow") : null;
        this.clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
    }

    public void draw(
            @NonNull Canvas canvas,
            int w,
            int h,
            float[] radii,
            float radiusPx,
            float offsetX,
            float offsetY,
            int shadowColor,
            float alpha
    ) {
        if (w <= 0 || h <= 0 || alpha <= 0.005f || radiusPx <= 0.5f || !canvas.isHardwareAccelerated()) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || node == null) {
            return;
        }

        final int effectiveAlpha = (int) (Color.alpha(shadowColor) * MathUtils.clamp(alpha, 0f, 1f));
        if (effectiveAlpha <= 1) {
            return;
        }
        fillPaint.setColor(Color.argb(effectiveAlpha, Color.red(shadowColor), Color.green(shadowColor), Color.blue(shadowColor)));

        rect.set(0f, 0f, w, h);
        clipPath.rewind();
        clipPath.addRoundRect(rect, radii, Path.Direction.CW);

        if (Math.abs(lastBlurPx - radiusPx) > 0.25f) {
            lastBlurPx = radiusPx;
            node.setRenderEffect(RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.DECAL));
        }

        node.setPosition(0, 0, w, h);
        RecordingCanvas rc = node.beginRecording(w, h);
        try {
            rc.save();
            rc.clipPath(clipPath);
            rc.drawPath(clipPath, fillPaint);
            rc.translate(offsetX, offsetY);
            rc.drawPath(clipPath, clearPaint);
            rc.restore();
        } finally {
            node.endRecording();
        }

        canvas.save();
        canvas.clipPath(clipPath);
        canvas.drawRenderNode(node);
        canvas.restore();
    }
}
