package org.telegram.ui.Components.liquidglass;

import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.os.Build;
import android.util.Log;

import androidx.core.math.MathUtils;

/**
 * 1dp specular rim highlight using AGSL RimHighlightShader + BlendMode.PLUS on API 33+.
 */
public final class LiquidGlassRimHighlight {

    private static final String TAG = "LiquidGlass";
    private static final float ANGLE_RAD = (float) Math.toRadians(45.0d);

    private final Paint paint;
    private final float[] radiiBuf = new float[4];
    private RuntimeShader shader;
    private boolean shaderFailed;

    public LiquidGlassRimHighlight(float density, float widthDp) {
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density * widthDp);
    }

    public void draw(Canvas canvas, int w, int h, float radius, float alpha) {
        if (alpha <= 0.01f || w <= 0 || h <= 0) {
            return;
        }
        float r = Math.min(radius, Math.min(w, h) / 2.0f);
        paint.setAlpha((int) (MathUtils.clamp(alpha, 0.0f, 1.0f) * 0.5f * 255.0f));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !shaderFailed) {
            if (shader == null) {
                shader = LiquidGlassShaders.compile(LiquidGlassShaders.RIM_HIGHLIGHT_SHADER, "RimHighlightShader");
                if (shader == null) {
                    shaderFailed = true;
                }
            }
            if (shader != null) {
                try {
                    radiiBuf[0] = r;
                    radiiBuf[1] = r;
                    radiiBuf[2] = r;
                    radiiBuf[3] = r;
                    shader.setFloatUniform("size", w, h);
                    shader.setFloatUniform("cornerRadii", radiiBuf);
                    shader.setColorUniform("color", Color.WHITE);
                    shader.setFloatUniform("angle", ANGLE_RAD);
                    shader.setFloatUniform("falloff", 1.0f);
                    paint.setShader(shader);
                    paint.setBlendMode(BlendMode.PLUS);
                } catch (Throwable t) {
                    Log.e(TAG, "RimHighlightShader uniform error", t);
                    shaderFailed = true;
                    paint.setShader(null);
                    paint.setBlendMode(null);
                }
            }
        } else {
            paint.setShader(null);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                paint.setBlendMode(null);
            }
            paint.setColor(Color.argb((int) (70.0f * alpha), 255, 255, 255));
        }

        float inset = paint.getStrokeWidth() / 2.0f;
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, r - inset, r - inset, paint);
    }
}
