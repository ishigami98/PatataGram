package org.telegram.ui.Components.glass;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.lerp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.core.math.MathUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.patatagram.glass.PatataGlassConfig;
import org.telegram.messenger.patatagram.glass.PatataGlassProfile;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.blur3.LiquidGlassEffect;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSource;

/**
 * Contenedor de pestañas con lente interactiva Liquid Glass (Android Views + RenderNode + AGSL).
 * Implementación independiente bajo GPL-2.0-only con máquina de estados física.
 */
public class GlassTabsView extends FrameLayout {

    public enum LensState {
        IDLE,
        PRESS,
        DRAGGING,
        SETTLING,
        SELECTED
    }

    public interface LensContentDrawer {
        void drawAccentContent(@NonNull Canvas canvas, int width, int height);
    }

    public final LinearLayout linearLayout;

    private LensState lensState = LensState.IDLE;
    private float lensVisibility;
    private float pressProgress;
    private float lensCenterX;
    private float lensWidth;
    private float lensVelocityNorm;
    private float rubberBandOffsetX;
    private float touchHighlightX;
    private float touchHighlightY;
    private float dragStartX;

    private final Rect lensBounds = new Rect();
    private final Rect lensBoundsForeground = new Rect();
    private final RectF tmpRectF = new RectF();
    private final Path clipPath = new Path();
    private final Outline lensOutline = new Outline();
    private final Paint lensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lensStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private @Nullable BlurredBackgroundSource backdropSource;
    private float backdropOffsetX;
    private float backdropOffsetY;
    private @Nullable LensContentDrawer accentContentDrawer;
    private boolean accentContentDirty = true;
    private int accentColor = 0xFF3390EC;
    private int lensBackgroundColor = 0x18000000;
    private int lensForegroundColor = 0x18FFFFFF;

    private @Nullable RenderNode lensContainerNode;
    private @Nullable RenderNode lensFillNode;
    private @Nullable RenderNode accentContentNode;
    private @Nullable LiquidGlassEffect liquidGlassEffect;
    private final PatataInnerShadowHelper innerShadowHelper = new PatataInnerShadowHelper();

    private @Nullable VelocityTracker velocityTracker;
    private final SpringAnimation posSpring;
    private final SpringAnimation pressSpring;
    private final SpringAnimation rubberSpring;

    public GlassTabsView(@NonNull Context context) {
        super(context);
        setPadding(dp(8), dp(8), dp(8), dp(8));
        setClipChildren(false);
        setClipToPadding(false);

        linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(LinearLayout.HORIZONTAL);
        addView(linearLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        lensStrokePaint.setStyle(Paint.Style.STROKE);
        lensStrokePaint.setStrokeWidth(dp(1));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            lensContainerNode = new RenderNode("GlassTabsLensContainer");
            lensContainerNode.setClipToOutline(true);
            lensContainerNode.setClipToBounds(true);
            lensFillNode = new RenderNode("GlassTabsLensFill");
            accentContentNode = new RenderNode("GlassTabsAccentContent");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                liquidGlassEffect = new LiquidGlassEffect(lensFillNode);
            }
        }

        posSpring = new SpringAnimation(this, new FloatPropertyCompat<GlassTabsView>("lensX") {
            @Override
            public float getValue(GlassTabsView object) {
                return object.lensCenterX;
            }

            @Override
            public void setValue(GlassTabsView object, float value) {
                object.lensCenterX = value;
                object.syncBoundsFromCenter();
                object.invalidate();
            }
        });
        posSpring.setSpring(new SpringForce(0f)
                .setStiffness(420f)
                .setDampingRatio(0.78f));
        posSpring.addEndListener((animation, canceled, value, velocity) -> {
            if (!canceled && lensState == LensState.SETTLING) {
                setLensState(LensState.SELECTED);
                animatePress(0f);
            }
        });

        pressSpring = new SpringAnimation(this, new FloatPropertyCompat<GlassTabsView>("pressProgress") {
            @Override
            public float getValue(GlassTabsView object) {
                return object.pressProgress;
            }

            @Override
            public void setValue(GlassTabsView object, float value) {
                object.pressProgress = MathUtils.clamp(value, 0f, 1f);
                object.lensVisibility = object.pressProgress;
                object.checkBounds();
                object.invalidate();
            }
        });
        pressSpring.setSpring(new SpringForce(0f)
                .setStiffness(500f)
                .setDampingRatio(0.85f));
        pressSpring.addEndListener((animation, canceled, value, velocity) -> {
            if (!canceled && value <= 0.01f && (lensState == LensState.SELECTED || lensState == LensState.SETTLING)) {
                setLensState(LensState.IDLE);
            }
        });

        rubberSpring = new SpringAnimation(this, new FloatPropertyCompat<GlassTabsView>("rubberX") {
            @Override
            public float getValue(GlassTabsView object) {
                return object.rubberBandOffsetX;
            }

            @Override
            public void setValue(GlassTabsView object, float value) {
                object.rubberBandOffsetX = value;
                object.invalidate();
            }
        });
        rubberSpring.setSpring(new SpringForce(0f)
                .setStiffness(300f)
                .setDampingRatio(0.75f));
    }

    public LensState getLensState() {
        return lensState;
    }

    private void setLensState(LensState state) {
        this.lensState = state;
    }

    public void setBackdropSource(@Nullable BlurredBackgroundSource source, float offsetX, float offsetY) {
        this.backdropSource = source;
        this.backdropOffsetX = offsetX;
        this.backdropOffsetY = offsetY;
        invalidate();
    }

    public void setAccentContentDrawer(@Nullable LensContentDrawer drawer) {
        this.accentContentDrawer = drawer;
        this.accentContentDirty = true;
        invalidate();
    }

    public void invalidateAccentContent() {
        this.accentContentDirty = true;
        invalidate();
    }

    protected void setLensColor(int lensBackgroundColor, int lensForegroundColor) {
        this.lensBackgroundColor = lensBackgroundColor;
        this.lensForegroundColor = lensForegroundColor;
        lensPaint.setColor(lensBackgroundColor);
        invalidate();
    }

    public void setAccentColor(int accentColor) {
        this.accentColor = accentColor;
        this.accentContentDirty = true;
        invalidate();
    }

    protected void setLensBounds(int l, int t, int r, int b) {
        lensBounds.set(l, t, r, b);
        lensWidth = Math.max(1f, r - l);
        lensCenterX = (l + r) * 0.5f;
        checkBounds();
        invalidate();
    }

    public void animateLensTo(float targetCenterX, float targetWidth) {
        this.lensWidth = Math.max(1f, targetWidth);
        setLensState(LensState.SETTLING);
        animatePress(1f);
        posSpring.animateToFinalPosition(targetCenterX);
    }

    protected void setLensVisibility(float visibility) {
        lensVisibility = MathUtils.clamp(visibility, 0f, 1f);
        pressProgress = lensVisibility;
        checkBounds();
        invalidate();
    }

    private void animatePress(float target) {
        pressSpring.animateToFinalPosition(target);
    }

    private void syncBoundsFromCenter() {
        final int halfW = Math.round(lensWidth * 0.5f);
        final int top = lensBounds.isEmpty() ? getPaddingTop() : lensBounds.top;
        final int bottom = lensBounds.isEmpty() ? Math.max(top + 1, getHeight() - getPaddingBottom()) : lensBounds.bottom;
        final int center = Math.round(lensCenterX);
        lensBounds.set(center - halfW, top, center + halfW, bottom);
        checkBounds();
    }

    private void checkBounds() {
        int i = dp(7f * lensVisibility);
        lensBoundsForeground.set(lensBounds);
        lensBoundsForeground.inset(-i, -i);
    }

    public void onLensDragStart(float x, float y) {
        dragStartX = x;
        touchHighlightX = x;
        touchHighlightY = y;
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain();
        } else {
            velocityTracker.clear();
        }
        setLensState(LensState.PRESS);
        animatePress(1f);
    }

    public void onLensDragMove(float x, float y, MotionEvent ev) {
        if (velocityTracker != null && ev != null) {
            velocityTracker.addMovement(ev);
            velocityTracker.computeCurrentVelocity(1000);
            lensVelocityNorm = MathUtils.clamp(velocityTracker.getXVelocity() / dp(1200f), -1f, 1f);
        }
        touchHighlightX = x;
        touchHighlightY = y;
        setLensState(LensState.DRAGGING);
        final float minX = getPaddingLeft() + lensWidth * 0.5f;
        final float maxX = Math.max(minX, getWidth() - getPaddingRight() - lensWidth * 0.5f);
        lensCenterX = MathUtils.clamp(x, minX, maxX);
        final float maxRubber = dp(4f);
        final float rawDelta = x - dragStartX;
        rubberBandOffsetX = MathUtils.clamp(rawDelta * 0.04f, -maxRubber, maxRubber);
        syncBoundsFromCenter();
        invalidate();
    }

    public void onLensDragEnd(float targetCenterX, float targetWidth) {
        lensVelocityNorm = 0f;
        rubberSpring.animateToFinalPosition(0f);
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
        animateLensTo(targetCenterX, targetWidth);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        posSpring.cancel();
        pressSpring.cancel();
        rubberSpring.cancel();
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        if (Math.abs(rubberBandOffsetX) > 0.05f) {
            canvas.save();
            canvas.translate(rubberBandOffsetX, 0f);
            super.dispatchDraw(canvas);
            drawInteractiveLens(canvas);
            canvas.restore();
        } else {
            super.dispatchDraw(canvas);
            drawInteractiveLens(canvas);
        }
    }

    private void drawInteractiveLens(@NonNull Canvas canvas) {
        final Rect target = pressProgress > 0.01f ? lensBoundsForeground : lensBounds;
        if (target.isEmpty()) {
            return;
        }

        final float squashX = 1f + Math.abs(lensVelocityNorm) * 0.14f * pressProgress;
        final float squashY = 1f - Math.abs(lensVelocityNorm) * 0.08f * pressProgress;
        final float cx = target.centerX();
        final float cy = target.centerY();

        final PatataGlassProfile profile = PatataGlassConfig.getSelectedProfile();
        final boolean isAgslFull = profile == PatataGlassProfile.FULL
                && PatataGlassConfig.isAgslRefractionEnabled()
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && canvas.isHardwareAccelerated()
                && lensContainerNode != null
                && lensFillNode != null;

        canvas.save();
        canvas.scale(squashX, squashY, cx, cy);

        if (isAgslFull) {
            drawAgslLens(canvas, target);
        } else if (profile == PatataGlassProfile.FROST && PatataGlassConfig.isCaptureAndBlurEnabled() && backdropSource != null && canvas.isHardwareAccelerated()) {
            drawFrostedLens(canvas, target);
        } else {
            drawTintLens(canvas, target);
        }

        if (pressProgress > 0.01f) {
            drawTouchHighlight(canvas, target);
        }
        canvas.restore();
    }

    private void drawAgslLens(@NonNull Canvas canvas, @NonNull Rect target) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || lensFillNode == null || lensContainerNode == null) {
            drawTintLens(canvas, target);
            return;
        }
        final int w = Math.max(1, target.width());
        final int h = Math.max(1, target.height());
        final float radius = h * 0.5f;

        if (accentContentDrawer != null && accentContentNode != null && (accentContentDirty || !accentContentNode.hasDisplayList())) {
            accentContentNode.setPosition(0, 0, Math.max(1, getWidth()), Math.max(1, getHeight()));
            Canvas ac = accentContentNode.beginRecording(Math.max(1, getWidth()), Math.max(1, getHeight()));
            accentContentDrawer.drawAccentContent(ac, getWidth(), getHeight());
            accentContentNode.endRecording();
            accentContentDirty = false;
        }

        lensFillNode.setPosition(0, 0, w, h);
        Canvas fc = lensFillNode.beginRecording(w, h);
        fc.save();
        if (backdropSource != null) {
            final float sL = target.left + backdropOffsetX;
            final float sT = target.top + backdropOffsetY;
            fc.translate(-sL, -sT);
            backdropSource.draw(fc, sL, sT, sL + w, sT + h);
        } else {
            fc.drawColor(lensForegroundColor);
        }
        fc.restore();
        if (accentContentNode != null && accentContentNode.hasDisplayList()) {
            fc.save();
            fc.translate(-target.left, -target.top);
            fc.drawRenderNode(accentContentNode);
            fc.restore();
        }
        lensFillNode.endRecording();

        if (liquidGlassEffect != null) {
            final float activeBoost = lerp(0.65f, 1.20f, pressProgress);
            final float motionBoost = 1f + 0.25f * pressProgress + 0.15f * Math.min(1f, Math.abs(lensVelocityNorm));
            final float thickness = Math.max(dp(11), Math.min(w, h) * 0.28f) * PatataGlassConfig.getOpticalThicknessMultiplier();
            liquidGlassEffect.update(
                    0, 0, w, h,
                    radius, radius, radius, radius,
                    thickness,
                    PatataGlassConfig.getRefractionIntensity() * activeBoost,
                    1.5f,
                    lensForegroundColor,
                    PatataGlassConfig.getFresnelIntensity() * activeBoost,
                    PatataGlassConfig.getFresnelExponent(),
                    0xB0FFFFFF,
                    PatataGlassConfig.getSpecularIntensity() * activeBoost,
                    -0.32f, -0.78f, 0.54f,
                    PatataGlassConfig.getDispersionIntensity() * Math.max(0.35f, pressProgress),
                    PatataGlassConfig.getInnerShadowIntensity() * Math.max(0.30f, pressProgress),
                    PatataGlassConfig.getMagnificationIntensity() * motionBoost,
                    PatataGlassConfig.getMagnificationRadius(),
                    PatataGlassConfig.getCurvature(),
                    PatataGlassConfig.getEdgeDistortion() * lerp(0.85f, 1.35f, pressProgress)
            );
        }

        lensOutline.setRoundRect(0, 0, w, h, radius);
        lensOutline.setAlpha(1f);
        lensContainerNode.setPosition(0, 0, w, h);
        lensContainerNode.setOutline(lensOutline);
        Canvas cc = lensContainerNode.beginRecording(w, h);
        cc.drawRenderNode(lensFillNode);
        lensContainerNode.endRecording();

        canvas.save();
        canvas.translate(target.left, target.top);
        canvas.drawRenderNode(lensContainerNode);
        canvas.restore();

        if (pressProgress > 0.02f) {
            innerShadowHelper.draw(
                    canvas,
                    target.left, target.top, target.right, target.bottom,
                    radius,
                    dp(8f * pressProgress),
                    0f, dp(3f * pressProgress),
                    Color.argb(48, 0, 0, 0),
                    pressProgress
            );
        }
    }

    private void drawFrostedLens(@NonNull Canvas canvas, @NonNull Rect target) {
        final float radius = target.height() * 0.5f;
        tmpRectF.set(target);
        clipPath.rewind();
        clipPath.addRoundRect(tmpRectF, radius, radius, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(clipPath);
        if (backdropSource != null) {
            final float sL = target.left + backdropOffsetX;
            final float sT = target.top + backdropOffsetY;
            canvas.translate(target.left - sL, target.top - sT);
            backdropSource.draw(canvas, sL, sT, sL + target.width(), sT + target.height());
        }
        canvas.restore();

        lensPaint.setColor(ColorUtils.setAlphaComponent(lensForegroundColor, Math.max(36, Color.alpha(lensForegroundColor))));
        canvas.drawRoundRect(tmpRectF, radius, radius, lensPaint);

        lensStrokePaint.setColor(Theme.multAlpha(Color.WHITE, 0.28f));
        canvas.drawRoundRect(tmpRectF, radius, radius, lensStrokePaint);
    }

    private void drawTintLens(@NonNull Canvas canvas, @NonNull Rect target) {
        final float radius = target.height() * 0.5f;
        tmpRectF.set(target);
        lensPaint.setColor(ColorUtils.setAlphaComponent(accentColor, Math.round(255 * lerp(0.11f, 0.20f, pressProgress))));
        canvas.drawRoundRect(tmpRectF, radius, radius, lensPaint);
        lensStrokePaint.setColor(Theme.multAlpha(Color.WHITE, 0.16f));
        canvas.drawRoundRect(tmpRectF, radius, radius, lensStrokePaint);
    }

    private void drawTouchHighlight(@NonNull Canvas canvas, @NonNull Rect target) {
        final float radius = Math.max(target.width(), target.height()) * 0.9f;
        if (radius <= 1f) {
            return;
        }
        final int centerColor = Theme.multAlpha(Color.WHITE, 0.16f * pressProgress);
        highlightPaint.setShader(new RadialGradient(
                MathUtils.clamp(touchHighlightX, target.left, target.right),
                MathUtils.clamp(touchHighlightY, target.top, target.bottom),
                radius,
                centerColor,
                0x00FFFFFF,
                Shader.TileMode.CLAMP
        ));
        final float r = target.height() * 0.5f;
        tmpRectF.set(target);
        canvas.drawRoundRect(tmpRectF, r, r, highlightPaint);
    }
}
