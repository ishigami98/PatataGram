package org.telegram.ui.Components.liquidglass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.math.MathUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * AGSL RuntimeShader-powered Liquid Glass Floating Bar with real-time optical refraction,
 * chromatic dispersion, and 240 Hz spring physics for Android 13+ (API 33+).
 */
public class LiquidGlassBar extends FrameLayout {

    // Optical & physical layout constants
    public static final float BAR_HEIGHT_DP = 64.0f;
    public static final float INNER_PADDING_DP = 4.0f;
    public static final float SIDE_MARGIN_DP = 24.0f;
    public static final float BOTTOM_GAP_DP = 12.0f;
    public static final float PAD_DP = 20.0f;

    private static final float PANEL_BLUR_DP = 0.0f;
    private static final float PANEL_LENS_HEIGHT_DP = 32.0f;
    private static final float PANEL_LENS_AMOUNT_DP = 26.0f;
    private static final float PANEL_DEPTH = 0.25f;
    private static final float PANEL_CHROMATIC = 0.55f;

    private static final float THUMB_REST_LENS_HEIGHT_DP = 8.0f;
    private static final float THUMB_REST_LENS_AMOUNT_DP = 8.0f;
    private static final float THUMB_REST_CHROMATIC = 0.45f;
    private static final float THUMB_REST_RIM_ALPHA = 0.35f;

    private static final float THUMB_LENS_HEIGHT_DP = 12.0f;
    private static final float THUMB_LENS_AMOUNT_DP = 16.0f;
    private static final float PRESSED_SCALE = 1.3928572f;
    private static final float THUMB_MAGNIFY = 1.2f;
    private static final float THUMB_DEPTH = 0.25f;
    private static final float TINT_ALPHA = 0.10f;

    private static final float SHADOW_RADIUS_DP = 12.0f;
    private static final float SHADOW_DY_DP = 2.0f;
    private static final float SHADOW_ALPHA = 0.16f;

    private static final float ANIM_STIFFNESS = 1000.0f;
    private static final float ANIM_DAMPING = 1.0f;
    private static final float ANIM_STRETCH = 1.0f;

    public interface SourceProvider {
        @Nullable View getBackdropSource();
    }

    public interface BackgroundProvider {
        @Nullable Drawable getBackdropBackground();
        int getFallbackBackgroundColor();
    }

    public interface OnTabSelectedListener {
        void onTabSelected(int index);
    }

    public interface OnTabLongClickListener {
        boolean onTabLongClick(int index, @Nullable View anchor);
    }

    private final SourceProvider sourceProvider;
    private final BackgroundProvider backgroundProvider;
    private final OnTabSelectedListener onTabSelected;
    @Nullable
    private OnTabLongClickListener onTabLongClick;
    private final int tabCount;

    private final float d;
    private final float pad;
    private boolean dark;

    private final LinearLayout row;
    private final LinearLayout row2;
    private final ArrayList<LiquidGlassTabWrapper> stockViews = new ArrayList<>();
    private final ArrayList<LiquidGlassTabWrapper> stockViews2 = new ArrayList<>();

    private final LiquidGlassLayer panelLayer = new LiquidGlassLayer();
    private final LiquidGlassLayer thumbLayer = new LiquidGlassLayer();
    private final LiquidGlassLayer iconLayer = new LiquidGlassLayer();
    private final LiquidGlassRimHighlight panelRim;
    private final LiquidGlassRimHighlight thumbRim;
    private final LiquidGlassInnerShadow panelInnerShadow = new LiquidGlassInnerShadow();
    private final LiquidGlassInnerShadow thumbInnerShadow = new LiquidGlassInnerShadow();
    private final LiquidGlassInteractiveHighlight interactiveHighlight = new LiquidGlassInteractiveHighlight();
    private final float[] panelRadii = new float[8];
    private final float[] thumbRadii = new float[8];
    private final LiquidGlassSpring panelOffsetSpring = new LiquidGlassSpring(0.0f, 0.85f, 600.0f, 0.05f);

    // Reusable params/shadow objects for zero allocations in onDraw/dispatchDraw
    private final LiquidGlassLayer.Params panelParams = new LiquidGlassLayer.Params();
    private final LiquidGlassLayer.Params thumbParams = new LiquidGlassLayer.Params();
    private final LiquidGlassLayer.Params iconParams = new LiquidGlassLayer.Params();
    private final LiquidGlassLayer.Shadow barShadow = new LiquidGlassLayer.Shadow();
    private final LiquidGlassLayer.Shadow thumbShadow = new LiquidGlassLayer.Shadow();

    private final LiquidGlassSpring thumbSpring = new LiquidGlassSpring(0.0f, 1.0f * ANIM_DAMPING, ANIM_STIFFNESS, 0.001f);
    private final LiquidGlassSpring pressSpring = new LiquidGlassSpring(0.0f, 1.0f * ANIM_DAMPING, ANIM_STIFFNESS, 0.001f);
    private final LiquidGlassSpring scaleXSpring = new LiquidGlassSpring(1.0f, 0.6f * ANIM_DAMPING, 0.25f * ANIM_STIFFNESS, 0.001f);
    private final LiquidGlassSpring scaleYSpring = new LiquidGlassSpring(1.0f, 0.7f * ANIM_DAMPING, 0.25f * ANIM_STIFFNESS, 0.001f);
    private final LiquidGlassSpring velSpring = new LiquidGlassSpring(0.0f, 0.5f * ANIM_DAMPING, 0.3f * ANIM_STIFFNESS, 0.01f);
    private final LiquidGlassSpring activeSpring = new LiquidGlassSpring(0.0f, 0.8f, 450.0f, 0.001f);

    private int currentIndex = 0;
    private int gestureOriginTab = -1;
    private int targetTab = 0;
    private int lastHapticIdx = 0;
    private boolean pressed = false;
    private boolean dragging = false;
    private boolean longPressActivated = false;
    private boolean longPressFired = false;
    private int longPressDownIdx = 0;
    private float downX = 0.0f;
    private float gestureStartX = 0.0f;
    private float gestureStartY = 0.0f;
    private float gestureCurrentX = 0.0f;
    private float gestureCurrentY = 0.0f;
    private float downK = 1.0f;
    private final int slop;

    private final Runnable longPressRunnable = () -> {
        if (!pressed || dragging || gestureOriginTab < 0) {
            return;
        }
        if (onTabLongClick != null && onTabLongClick.onTabLongClick(gestureOriginTab, getTabAnchorView(gestureOriginTab))) {
            longPressFired = true;
            pressed = false;
            gestureOriginTab = -1;
            setPress(false);
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            return;
        }
        longPressActivated = true;
        targetTab = gestureOriginTab;
        lastHapticIdx = gestureOriginTab;
        thumbSpring.snap(gestureOriginTab);
        setPress(true);
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        invalidate();
    };

    private boolean running = false;
    private long lastFrameNs = 0L;

    private final int[] barLoc = new int[2];
    private final int[] srcLoc = new int[2];

    // Pre-allocated state for drawPanel/drawThumb lambdas
    private float curPs = 1.0f;
    private int curW = 0;
    private int curH = 0;
    private float curCx = 0.0f;
    private float curCy = 0.0f;
    private int curTw = 0;
    private int curTh = 0;
    private float curSx = 1.0f;
    private float curSy = 1.0f;
    private float curZoom = 1.0f;

    private final LiquidGlassLayer.Recorder panelRecorder;
    private final LiquidGlassLayer.Recorder thumbRecorder;
    private final LiquidGlassLayer.Recorder iconRecorder;

    private final ViewTreeObserver.OnPreDrawListener backdropPreDrawListener = () -> {
        if (isShown() && getWidth() > 0 && getHeight() > 0) {
            invalidate();
        }
        return true;
    };

    private final Runnable frameRunnable = new Runnable() {
        @Override
        public void run() {
            long now = System.nanoTime();
            float dt = lastFrameNs == 0L ? 0.016666668f : (now - lastFrameNs) / 1.0E9f;
            lastFrameNs = now;

            thumbSpring.step(dt);
            pressSpring.step(dt);
            activeSpring.step(dt);
            scaleXSpring.step(dt);
            scaleYSpring.step(dt);
            velSpring.setTarget(thumbSpring.getVelocity());
            velSpring.step(dt);
            panelOffsetSpring.step(dt);

            applyTabScale();
            invalidate();

            if (!thumbSpring.isRunning()
                && !pressSpring.isRunning()
                && !activeSpring.isRunning()
                && !scaleXSpring.isRunning()
                && !scaleYSpring.isRunning()
                && !velSpring.isRunning()
                && !panelOffsetSpring.isRunning()) {
                running = false;
                lastFrameNs = 0L;
                return;
            }
            postOnAnimation(this);
        }
    };

    public LiquidGlassBar(
        @NonNull Context context,
        @NonNull SourceProvider sourceProvider,
        @NonNull BackgroundProvider backgroundProvider,
        int tabCount,
        @Nullable List<? extends View> stockTabs,
        boolean dark,
        @NonNull OnTabSelectedListener onTabSelected
    ) {
        super(context);
        this.sourceProvider = sourceProvider;
        this.backgroundProvider = backgroundProvider;
        this.tabCount = Math.max(1, tabCount);
        this.dark = dark;
        this.onTabSelected = onTabSelected;

        this.d = getResources().getDisplayMetrics().density;
        this.pad = dp(PAD_DP);
        this.slop = ViewConfiguration.get(context).getScaledTouchSlop();

        this.panelRim = new LiquidGlassRimHighlight(d, 1.0f);
        this.thumbRim = new LiquidGlassRimHighlight(d, 1.0f);
        this.panelRecorder = rc ->
            recordSource(rc, this.pad, this.pad, curSx, curSy, curW, curH, 1.0f, curW * 0.5f, curH * 0.5f);
        this.thumbRecorder = rc ->
            recordSource(rc, curCx - (curTw * 0.5f), curCy - (curTh * 0.5f), curSx, curSy, curTw, curTh, curZoom, curTw * 0.5f, curTh * 0.5f);
        this.iconRecorder = rc ->
            recordIcons(rc, curCx - (curTw * 0.5f), curCy - (curTh * 0.5f), curSx, curSy, curTw, curTh, curZoom, curPs);

        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);

        this.row = new LinearLayout(context);
        this.row2 = new LinearLayout(context);
        fillRow(row, stockViews, stockTabs);
        fillRow(row2, stockViews2, stockTabs);

        row2.setAlpha(0.0f);
        row2.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);

        int pillH = (int) getPillH();
        LayoutParams lp2 = new LayoutParams(LayoutParams.MATCH_PARENT, pillH);
        lp2.leftMargin = (int) pad;
        lp2.rightMargin = (int) pad;
        lp2.topMargin = (int) pad;
        addView(row2, lp2);

        LayoutParams lp1 = new LayoutParams(LayoutParams.MATCH_PARENT, pillH);
        lp1.leftMargin = (int) pad;
        lp1.rightMargin = (int) pad;
        lp1.topMargin = (int) pad;
        addView(row, lp1);
    }

    public static boolean isSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    }

    public void setDark(boolean dark) {
        if (this.dark != dark) {
            this.dark = dark;
            invalidate();
        }
    }

    public void setOnTabLongClickListener(@Nullable OnTabLongClickListener listener) {
        this.onTabLongClick = listener;
    }

    @Nullable
    public View getTabAnchorView(int index) {
        if (index >= 0 && index < stockViews.size()) {
            return stockViews.get(index);
        }
        return null;
    }

    public void setStockTabs(@Nullable List<? extends View> stockTabs) {
        for (int i = 0; i < stockViews.size(); i++) {
            View st = (stockTabs != null && i < stockTabs.size()) ? stockTabs.get(i) : null;
            stockViews.get(i).setStock(st);
            if (i < stockViews2.size()) {
                stockViews2.get(i).setStock(st);
            }
        }
        invalidate();
    }

    public void syncSelected(int index, boolean animated) {
        if (index < 0 || index >= tabCount || pressed) {
            return;
        }
        if (currentIndex == index && thumbSpring.getTarget() == index) {
            return;
        }
        currentIndex = index;
        lastHapticIdx = index;
        if (animated) {
            thumbSpring.setTarget(index);
            kick();
        } else {
            thumbSpring.snap(index);
            invalidate();
        }
    }

    public void setGestureSelectedOverride(float position, boolean allow) {
        if (pressed || !allow) {
            return;
        }
        float clamped = MathUtils.clamp(position, 0.0f, tabCount - 1);
        thumbSpring.snap(clamped);
        invalidate();
    }

    private void fillRow(LinearLayout r, ArrayList<LiquidGlassTabWrapper> wrappers, @Nullable List<? extends View> stockTabs) {
        r.setOrientation(LinearLayout.HORIZONTAL);
        int inner = (int) getInner();
        r.setPadding(inner, inner, inner, inner);
        for (int i = 0; i < tabCount; i++) {
            LiquidGlassTabWrapper w = new LiquidGlassTabWrapper(getContext());
            if (stockTabs != null && i < stockTabs.size()) {
                w.setStock(stockTabs.get(i));
            }
            wrappers.add(w);
            r.addView(w, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1.0f));
        }
    }

    private float dp(float v) {
        return d * v;
    }

    private float getPillH() {
        return dp(BAR_HEIGHT_DP);
    }

    private float getThumbH() {
        return dp(BAR_HEIGHT_DP - (INNER_PADDING_DP * 2.0f));
    }

    private float getInner() {
        return dp(INNER_PADDING_DP);
    }

    private int getContainerColor() {
        int c = dark ? 18 : 250;
        return Color.argb((int) (TINT_ALPHA * 255.0f), c, c, c);
    }

    private int getDimColor() {
        return dark ? Color.WHITE : Color.BLACK;
    }

    private float panelScale(float press) {
        return ((dp(16.0f) * press) / Math.max(1.0f, getWidth() - (2.0f * pad))) + 1.0f;
    }

    private float tabWidth() {
        return ((getWidth() - (pad * 2.0f)) - (getInner() * 2.0f)) / tabCount;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ViewTreeObserver vto = getViewTreeObserver();
        if (vto.isAlive()) {
            vto.addOnPreDrawListener(backdropPreDrawListener);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        ViewTreeObserver vto = getViewTreeObserver();
        if (vto.isAlive()) {
            vto.removeOnPreDrawListener(backdropPreDrawListener);
        }
        removeCallbacks(longPressRunnable);
        removeCallbacks(frameRunnable);
        running = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (changed) {
            applyTabScale();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawPanel(canvas);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        drawThumb(canvas);
    }

    private void drawPanel(Canvas canvas) {
        int w = (int) (getWidth() - (2.0f * pad));
        int h = (int) getPillH();
        if (w <= 0 || h <= 0) {
            return;
        }
        float press = MathUtils.clamp(pressSpring.getValue(), 0.0f, 1.0f);
        float ps = panelScale(press);

        curW = w;
        curH = h;
        curPs = ps;
        curSx = ps;
        curSy = ps;

        final int designStyle = org.telegram.messenger.patatagram.PatataConfig.getDesignStyle();
        final boolean isLiquid = designStyle == org.telegram.messenger.patatagram.PatataConfig.DESIGN_LIQUID_GLASS;
        final boolean isBlur = designStyle == org.telegram.messenger.patatagram.PatataConfig.DESIGN_BLUR;
        final int panelSurfaceColor;
        if (isLiquid) {
            panelParams.set(PANEL_BLUR_DP, true, dp(PANEL_LENS_HEIGHT_DP), dp(PANEL_LENS_AMOUNT_DP), true, PANEL_CHROMATIC, PANEL_DEPTH);
            panelSurfaceColor = getContainerColor();
        } else if (isBlur) {
            panelParams.set(dp(20.0f), false, 0.0f, 0.0f, false, 0.0f, 0.0f);
            int c = dark ? 24 : 250;
            panelSurfaceColor = Color.argb(176, c, c, c);
        } else {
            panelParams.set(0.0f, false, 0.0f, 0.0f, false, 0.0f, 0.0f);
            panelSurfaceColor = dark ? 0xFF1F1F1F : 0xFFFFFFFF;
        }
        barShadow.set(dp(SHADOW_RADIUS_DP), dp(SHADOW_DY_DP), SHADOW_ALPHA);

        canvas.save();
        final float panelOffsetX = panelOffsetSpring.getValue();
        canvas.translate(pad + panelOffsetX, pad);
        canvas.scale(ps, ps, w * 0.5f, h * 0.5f);
        panelLayer.draw(canvas, w, h, h * 0.5f, panelParams, panelSurfaceColor, barShadow, panelRecorder);
        if (isLiquid) {
            final float r = h * 0.5f;
            for (int i = 0; i < 8; i++) panelRadii[i] = r;
            panelInnerShadow.draw(canvas, w, h, panelRadii, dp(6.0f), 0f, dp(1.5f), dark ? 0x40FFFFFF : 0x2A000000, 1.0f);
            panelRim.draw(canvas, w, h, r, 1.0f);
        }
        canvas.restore();
    }

    private void drawThumb(Canvas canvas) {
        int h = (int) getPillH();
        float tabW = tabWidth();
        int tw = (int) tabW;
        int th = (int) getThumbH();
        if (tw <= 0 || th <= 0 || getWidth() <= 2.0f * pad) {
            return;
        }

        float press = MathUtils.clamp(pressSpring.getValue(), 0.0f, 1.0f);
        float ps = panelScale(press);
        float tk = 1.0f;

        float pcx = getWidth() * 0.5f;
        float pcy = pad + (h * 0.5f);
        float cx0 = pad + getInner() + (thumbSpring.getValue() * tabW) + (tabW * 0.5f);
        float cy0 = pad + (h * 0.5f);
        float cx = pcx + ((cx0 - pcx) * tk);
        float cy = pcy + ((cy0 - pcy) * tk);

        float vel = (velSpring.getValue() / Math.max(1, tabCount - 1)) / 10.0f;
        float sx = (scaleXSpring.getValue() * tk) / (1.0f - MathUtils.clamp(0.75f * vel * ANIM_STRETCH, -0.2f, 0.2f));
        float sy = scaleYSpring.getValue() * tk * (1.0f - MathUtils.clamp(0.25f * vel * ANIM_STRETCH, -0.2f, 0.2f));
        float zoom = ((THUMB_MAGNIFY - 1.0f) * press) + 1.0f;

        curCx = cx;
        curCy = cy;
        curTw = tw;
        curTh = th;
        curSx = sx;
        curSy = sy;
        curZoom = zoom;
        curPs = ps;

        final int designStyle = org.telegram.messenger.patatagram.PatataConfig.getDesignStyle();
        final boolean isLiquid = designStyle == org.telegram.messenger.patatagram.PatataConfig.DESIGN_LIQUID_GLASS;

        int surface = overlayColor(getContainerColor(), getDimColor(), isLiquid ? (1.0f - press) * 0.14f : 0.12f);
        if (isLiquid) {
            float lensH = dp(THUMB_REST_LENS_HEIGHT_DP + ((THUMB_LENS_HEIGHT_DP - THUMB_REST_LENS_HEIGHT_DP) * press));
            float lensA = dp(THUMB_REST_LENS_AMOUNT_DP + ((THUMB_LENS_AMOUNT_DP - THUMB_REST_LENS_AMOUNT_DP) * press));
            float chroma = THUMB_REST_CHROMATIC + ((1.0f - THUMB_REST_CHROMATIC) * press);
            thumbParams.set(0.0f, true, lensH, lensA, true, chroma, THUMB_DEPTH * press);
            iconParams.set(0.0f, false, dp(10.0f) * press, dp(14.0f) * press, true, 1.0f, 0.15f * press);
        } else {
            thumbParams.set(0.0f, false, 0.0f, 0.0f, false, 0.0f, 0.0f);
            iconParams.set(0.0f, false, 0.0f, 0.0f, false, 0.0f, 0.0f);
        }
        float rimAlpha = THUMB_REST_RIM_ALPHA + ((1.0f - THUMB_REST_RIM_ALPHA) * press);

        LiquidGlassLayer.Shadow ts = null;
        if (press > 0.02f) {
            thumbShadow.set(dp(SHADOW_RADIUS_DP), dp(SHADOW_DY_DP), SHADOW_ALPHA * press);
            ts = thumbShadow;
        }

        canvas.save();
        canvas.translate(cx + panelOffsetSpring.getValue(), cy);
        canvas.scale(sx, sy);
        canvas.translate(-tw * 0.5f, -th * 0.5f);
        thumbLayer.draw(canvas, tw, th, th * 0.5f, thumbParams, surface, ts, thumbRecorder);
        iconLayer.draw(canvas, tw, th, th * 0.5f, iconParams, 0, null, iconRecorder);
        if (isLiquid) {
            final float tr = th * 0.5f;
            for (int i = 0; i < 8; i++) thumbRadii[i] = tr;
            if (press > 0.02f) {
                thumbInnerShadow.draw(canvas, tw, th, thumbRadii, dp(8.0f) * press, 0f, dp(2.0f) * press, dark ? 0x55FFFFFF : 0x38000000, press);
            }
            thumbRim.draw(canvas, tw, th, tr, rimAlpha);
        }
        canvas.restore();
    }

    private void recordSource(Canvas rc, float ox, float oy, float sx, float sy, int w, int h, float zoom, float pivotX, float pivotY) {
        View src = sourceProvider.getBackdropSource();
        if (src == null) {
            return;
        }
        getLocationInWindow(barLoc);
        src.getLocationInWindow(srcLoc);
        rc.scale(zoom / sx, zoom / sy, pivotX, pivotY);
        rc.save();
        rc.translate(-barLoc[0] - ox, -barLoc[1] - oy);
        Drawable bg = backgroundProvider.getBackdropBackground();
        if (bg != null) {
            bg.draw(rc);
        } else {
            rc.drawColor(backgroundProvider.getFallbackBackgroundColor());
        }
        rc.restore();
        rc.translate((srcLoc[0] - barLoc[0]) - ox, (srcLoc[1] - barLoc[1]) - oy);
        src.draw(rc);
    }

    private void recordIcons(Canvas rc, float ox, float oy, float sx, float sy, int w, int h, float zoom, float ps) {
        rc.scale(zoom / sx, zoom / sy, w * 0.5f, h * 0.5f);
        rc.translate(row2.getLeft() - ox, row2.getTop() - oy);
        rc.scale(ps, ps, row2.getWidth() * 0.5f, row2.getHeight() * 0.5f);
        row2.draw(rc);
    }

    private void applyTabScale() {
        float press = MathUtils.clamp(pressSpring.getValue(), 0.0f, 1.0f);
        float ts = (0.2f * press) + 1.0f;
        float ps = panelScale(press);

        row.setPivotX(row.getWidth() * 0.5f);
        row.setPivotY(row.getHeight() * 0.5f);
        row.setScaleX(ps);
        row.setScaleY(ps);

        for (int i = 0; i < stockViews.size(); i++) {
            LiquidGlassTabWrapper v = stockViews.get(i);
            v.setScaleX(ts);
            v.setScaleY(ts);
            v.invalidate();
        }
        for (int i = 0; i < stockViews2.size(); i++) {
            LiquidGlassTabWrapper v = stockViews2.get(i);
            v.setScaleX(ts);
            v.setScaleY(ts);
            v.invalidate();
        }
    }

    private void kick() {
        if (running) {
            return;
        }
        running = true;
        lastFrameNs = 0L;
        postOnAnimation(frameRunnable);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downK = 1.0f;
                downX = e.getX();
                gestureStartX = e.getX();
                gestureStartY = e.getY();
                gestureCurrentX = e.getX();
                gestureCurrentY = e.getY();
                dragging = false;
                longPressActivated = false;
                longPressFired = false;
                pressed = true;
                int origin = MathUtils.clamp((int) (((((getWidth() * 0.5f) + ((e.getX() - (getWidth() * 0.5f)) / downK)) - pad) - getInner()) / tabWidth()), 0, tabCount - 1);
                gestureOriginTab = origin;
                targetTab = origin;
                longPressDownIdx = origin;
                lastHapticIdx = origin;
                removeCallbacks(longPressRunnable);
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout());
                if (origin == currentIndex) {
                    setPress(true);
                }
                ViewParent parent = getParent();
                if (parent != null) {
                    parent.requestDisallowInterceptTouchEvent(true);
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                gestureCurrentX = e.getX();
                gestureCurrentY = e.getY();
                float dx = gestureCurrentX - gestureStartX;
                if (!dragging && Math.abs(dx) > slop) {
                    dragging = true;
                    removeCallbacks(longPressRunnable);
                    if (!longPressActivated && gestureOriginTab >= 0) {
                        thumbSpring.snap(gestureOriginTab);
                        lastHapticIdx = gestureOriginTab;
                        setPress(true);
                    }
                }
                if (dragging && !longPressFired && gestureOriginTab >= 0) {
                    float maxRubber = dp(4.0f);
                    float normDx = MathUtils.clamp(dx / Math.max(1f, getWidth() * 0.45f), -1.0f, 1.0f);
                    float eased = (float) (Math.signum(normDx) * (1.0 - Math.pow(1.0 - Math.abs(normDx), 2.0)));
                    panelOffsetSpring.setTarget(eased * maxRubber);
                    float target = MathUtils.clamp(gestureOriginTab + (dx / tabWidth()), 0.0f, tabCount - 1);
                    thumbSpring.setTarget(target);
                    targetTab = MathUtils.clamp(Math.round(target), 0, tabCount - 1);
                    if (targetTab != lastHapticIdx) {
                        lastHapticIdx = targetTab;
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    }
                    kick();
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPressRunnable);
                if (longPressFired) {
                    longPressFired = false;
                    longPressActivated = false;
                    pressed = false;
                    dragging = false;
                    gestureOriginTab = -1;
                    setPress(false);
                    return true;
                }
                if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    panelOffsetSpring.setTarget(0.0f);
                    pressed = false;
                    dragging = false;
                    longPressActivated = false;
                    gestureOriginTab = -1;
                    targetTab = currentIndex;
                    setPress(false);
                    thumbSpring.setTarget(currentIndex);
                    kick();
                    return true;
                }
                int idx;
                if (dragging) {
                    idx = Math.round(thumbSpring.getTarget());
                } else if (longPressActivated && gestureOriginTab >= 0) {
                    idx = gestureOriginTab;
                } else {
                    idx = (int) (((((getWidth() * 0.5f) + ((e.getX() - (getWidth() * 0.5f)) / downK)) - pad) - getInner()) / tabWidth());
                }
                idx = MathUtils.clamp(idx, 0, tabCount - 1);
                pressed = false;
                panelOffsetSpring.setTarget(0.0f);
                dragging = false;
                longPressActivated = false;
                gestureOriginTab = -1;
                setPress(false);
                currentIndex = idx;
                targetTab = idx;
                thumbSpring.setTarget(idx);
                kick();
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                onTabSelected.onTabSelected(idx);
                return true;

            default:
                return true;
        }
    }

    private void setPress(boolean down) {
        pressSpring.setTarget(down ? 1.0f : 0.0f);
        scaleXSpring.setTarget(down ? PRESSED_SCALE : 1.0f);
        scaleYSpring.setTarget(down ? PRESSED_SCALE : 1.0f);
        kick();
    }

    private static int overlayColor(int base, int over, float a) {
        int oa = (int) (MathUtils.clamp(a, 0.0f, 1.0f) * 255.0f);
        if (oa == 0) {
            return base;
        }
        int ba = Color.alpha(base);
        int outA = (((255 - oa) * ba) / 255) + oa;
        return Color.argb(
            outA,
            overlayCh(outA, oa, ba, Color.red(base), Color.red(over)),
            overlayCh(outA, oa, ba, Color.green(base), Color.green(over)),
            overlayCh(outA, oa, ba, Color.blue(base), Color.blue(over))
        );
    }

    private static int overlayCh(int outA, int oa, int ba, int b, int o) {
        if (outA == 0) {
            return 0;
        }
        return ((o * oa) + (((b * ba) * (255 - oa)) / 255)) / outA;
    }
}
