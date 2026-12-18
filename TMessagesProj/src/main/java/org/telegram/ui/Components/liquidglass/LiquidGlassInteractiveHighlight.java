package org.telegram.ui.Components.liquidglass;

import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.math.MathUtils;

/**
 * Implementación limpia de InteractiveHighlight (sKernelSU):
 * destello luminoso radial (RuntimeShader + BlendMode.PLUS en API 33+) que sigue las
 * coordenadas del toque en tiempo real con transición suave de intensidad.
 */
public final class LiquidGlassInteractiveHighlight {

    private static final float BASE_ALPHA = 0.0f;
    private static final float GLOW_ALPHA = 0.045f;

    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF rect = new RectF();
    private final LiquidGlassSpring progressSpring = new LiquidGlassSpring(0f, 1.0f, 800f, 0.002f);

    @Nullable
    private RuntimeShader shader;
    private boolean shaderFailed;

    private float touchX;
    private float touchY;
    private boolean hasTouch;
    private boolean pressed;
    private long lastFrameNs;

    public LiquidGlassInteractiveHighlight() {
        basePaint.setColor(Color.WHITE);
        glowPaint.setColor(Color.WHITE);
    }

    public void onTouchEvent(@NonNull MotionEvent event, @Nullable View hostView) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                hasTouch = true;
                touchX = event.getX();
                touchY = event.getY();
                progressSpring.setTarget(1.0f);
                if (hostView != null) {
                    hostView.invalidate();
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (pressed) {
                    touchX = event.getX();
                    touchY = event.getY();
                    if (hostView != null) {
                        hostView.invalidate();
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pressed = false;
                progressSpring.setTarget(0.0f);
                if (hostView != null) {
                    hostView.invalidate();
                }
                break;
        }
    }

    public void setPosition(float x, float y, boolean active, @Nullable View hostView) {
        touchX = x;
        touchY = y;
        hasTouch = true;
        pressed = active;
        progressSpring.setTarget(active ? 1.0f : 0.0f);
        if (hostView != null) {
            hostView.invalidate();
        }
    }

    public void reset() {
        pressed = false;
        hasTouch = false;
        lastFrameNs = 0L;
        progressSpring.snap(0f);
    }

    public void draw(@NonNull Canvas canvas, int w, int h, float[] radii, @Nullable View hostView) {
        if (w <= 0 || h <= 0) {
            return;
        }
        final long now = System.nanoTime();
        final float dt = lastFrameNs == 0L ? 0.016666668f : Math.min((now - lastFrameNs) / 1.0E9f, 0.05f);
        lastFrameNs = now;
        progressSpring.step(dt);
        final boolean animating = progressSpring.isRunning();
        final float progress = MathUtils.clamp(progressSpring.getValue(), 0f, 1f);
        if (progress <= 0.005f) {
            if (!animating) {
                lastFrameNs = 0L;
            }
            return;
        }
        if (animating && hostView != null) {
            hostView.postInvalidateOnAnimation();
        } else if (!animating) {
            lastFrameNs = 0L;
        }

        rect.set(0f, 0f, w, h);
        clipPath.rewind();
        clipPath.addRoundRect(rect, radii, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(clipPath);

        // Capa base aditiva desactivada para evitar destello blanco uniforme sobre toda la barra
        if (BASE_ALPHA > 0.001f) {
            basePaint.setAlpha((int) (BASE_ALPHA * progress * 255f));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                basePaint.setBlendMode(BlendMode.PLUS);
            }
            canvas.drawRect(rect, basePaint);
        }

        // Micro-brillo especular localizado únicamente bajo el punto del dedo
        final float px = hasTouch ? touchX : w * 0.5f;
        final float py = hasTouch ? touchY : h * 0.5f;
        final float radius = Math.min(w, h) * 0.9f;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !shaderFailed && radius > 1f) {
            if (shader == null) {
                shader = LiquidGlassShaders.compile(LiquidGlassShaders.INTERACTIVE_HIGHLIGHT_SHADER, "InteractiveHighlightShader");
                if (shader == null) {
                    shaderFailed = true;
                }
            }
            if (shader != null) {
                try {
                    shader.setFloatUniform("size", w, h);
                    shader.setColorUniform("color", Color.argb((int) (GLOW_ALPHA * progress * 255f), 255, 255, 255));
                    shader.setFloatUniform("radius", radius);
                    shader.setFloatUniform("position", px, py);
                    glowPaint.setShader(shader);
                    glowPaint.setBlendMode(BlendMode.PLUS);
                    canvas.drawRect(rect, glowPaint);
                } catch (Throwable t) {
                    shaderFailed = true;
                    glowPaint.setShader(null);
                    glowPaint.setBlendMode(null);
                }
            }
        } else {
            glowPaint.setShader(null);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                glowPaint.setBlendMode(BlendMode.PLUS);
            }
            glowPaint.setAlpha((int) (GLOW_ALPHA * progress * 255f));
            canvas.drawCircle(px, py, radius * 0.5f, glowPaint);
        }

        canvas.restore();
    }
}
