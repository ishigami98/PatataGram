package org.telegram.ui.Components.glass;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;

import androidx.annotation.NonNull;

/**
 * Implementación propia (clean-room) de sombra interna para superficies de cristal
 * mediante RenderNode + RenderEffect.createBlurEffect (API 31+) y máscara PorterDuff.Mode.CLEAR.
 * No realiza capturas adicionales del fondo.
 */
public class PatataInnerShadowHelper {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF tmpRect = new RectF();

    private RenderNode shadowNode;
    private float lastBlurRadius = -1f;
    private float lastWidth = -1f;
    private float lastHeight = -1f;
    private float lastRadius = -1f;
    private float lastOffsetX = Float.NaN;
    private float lastOffsetY = Float.NaN;
    private int lastColor = 0;

    public PatataInnerShadowHelper() {
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            shadowNode = new RenderNode("PatataInnerShadow");
            shadowNode.setClipToBounds(true);
        }
    }

    public void draw(
            @NonNull Canvas canvas,
            float left, float top, float right, float bottom,
            float cornerRadius,
            float blurRadius,
            float offsetX,
            float offsetY,
            int shadowColor,
            float alpha
    ) {
        if (alpha <= 0.005f || Color.alpha(shadowColor) == 0) {
            return;
        }
        final float width = right - left;
        final float height = bottom - top;
        if (width <= 1f || height <= 1f) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && shadowNode != null && canvas.isHardwareAccelerated()) {
            final int w = Math.max(1, Math.round(width));
            final int h = Math.max(1, Math.round(height));
            final boolean needRecord = !shadowNode.hasDisplayList()
                    || Math.abs(lastWidth - w) > 0.5f
                    || Math.abs(lastHeight - h) > 0.5f
                    || Math.abs(lastRadius - cornerRadius) > 0.5f
                    || Math.abs(lastBlurRadius - blurRadius) > 0.5f
                    || Math.abs(lastOffsetX - offsetX) > 0.25f
                    || Math.abs(lastOffsetY - offsetY) > 0.25f
                    || lastColor != shadowColor;

            if (needRecord) {
                lastWidth = w;
                lastHeight = h;
                lastRadius = cornerRadius;
                lastOffsetX = offsetX;
                lastOffsetY = offsetY;
                lastColor = shadowColor;

                shadowNode.setPosition(0, 0, w, h);
                if (Math.abs(lastBlurRadius - blurRadius) > 0.5f) {
                    lastBlurRadius = blurRadius;
                    shadowNode.setRenderEffect(blurRadius > 0.5f
                            ? RenderEffect.createBlurEffect(blurRadius, blurRadius, Shader.TileMode.DECAL)
                            : null);
                }

                fillPaint.setColor(shadowColor);
                tmpRect.set(0, 0, w, h);
                clipPath.rewind();
                clipPath.addRoundRect(tmpRect, cornerRadius, cornerRadius, Path.Direction.CW);

                Canvas rc = shadowNode.beginRecording(w, h);
                rc.save();
                rc.clipPath(clipPath);
                rc.drawRoundRect(tmpRect, cornerRadius, cornerRadius, fillPaint);
                rc.translate(offsetX, offsetY);
                rc.drawRoundRect(tmpRect, cornerRadius, cornerRadius, clearPaint);
                rc.restore();
                shadowNode.endRecording();
            }

            shadowNode.setAlpha(Math.max(0f, Math.min(1f, alpha)));
            tmpRect.set(left, top, right, bottom);
            clipPath.rewind();
            clipPath.addRoundRect(tmpRect, cornerRadius, cornerRadius, Path.Direction.CW);

            canvas.save();
            canvas.clipPath(clipPath);
            canvas.translate(left, top);
            canvas.drawRenderNode(shadowNode);
            canvas.restore();
        }
    }
}
