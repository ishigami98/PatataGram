package org.telegram.messenger.patatagram;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * Vista superpuesta global y transparente al tacto para el efecto estacional de nieve navideña.
 *
 * <p>Reutiliza un pool fijo de partículas preasignadas y un único bitmap cristalino dibujado
 * mediante {@link Canvas} sin asignaciones por frame. Se pausa automáticamente cuando la app
 * pasa a segundo plano, la pantalla se apaga, el ahorro de energía está activo o el usuario
 * tiene desactivadas las animaciones del sistema.</p>
 */
public class PatataSnowOverlayView extends View {

    private static final int MAX_PARTICLES_HIGH = 50;
    private static final int MAX_PARTICLES_MEDIUM = 38;
    private static final int MAX_PARTICLES_LOW = 26;
    private static final int TEXTURE_SIZE_DP = 14;

    private static final class Snowflake {
        float x;
        float y;
        float radiusDp;
        float fallSpeedPxPerSec;
        float driftPxPerSec;
        float swayAmplitudePx;
        float swayFrequency;
        float swayPhase;
        float scale;
        float rotationDeg;
        float rotationSpeedDegPerSec;
        int alpha;
        boolean crystalline;
    }

    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flakePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix flakeMatrix = new Matrix();

    private Snowflake[] particles;
    private int activeParticleCount;
    private Bitmap snowflakeBitmap;

    private boolean hostResumed = true;
    private boolean screenInteractive = true;
    private boolean receiverRegistered = false;
    private boolean running = false;
    private long lastFrameTimeMs = 0L;
    private int viewWidth = 0;
    private int viewHeight = 0;
    private int lastColor = 0;

    private final BroadcastReceiver systemStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) {
                return;
            }
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                screenInteractive = false;
            } else if (Intent.ACTION_SCREEN_ON.equals(action)) {
                screenInteractive = true;
            }
            refreshActiveState();
        }
    };

    public PatataSnowOverlayView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setFocusableInTouchMode(false);
        if (Build.VERSION.SDK_INT >= 16) {
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        dotPaint.setStyle(Paint.Style.FILL);
        updateThemeColor();
        initPool();
    }

    private void initPool() {
        int maxCount = getMaxParticleCountForDevice();
        particles = new Snowflake[maxCount];
        for (int i = 0; i < maxCount; i++) {
            particles[i] = new Snowflake();
        }
        activeParticleCount = maxCount;
    }

    private static int getMaxParticleCountForDevice() {
        int perf = SharedConfig.getDevicePerformanceClass();
        if (perf == SharedConfig.PERFORMANCE_CLASS_LOW) {
            return MAX_PARTICLES_LOW;
        }
        if (perf == SharedConfig.PERFORMANCE_CLASS_AVERAGE) {
            return MAX_PARTICLES_MEDIUM;
        }
        return MAX_PARTICLES_HIGH;
    }

    public void onHostResume() {
        hostResumed = true;
        refreshScreenInteractiveState();
        refreshActiveState();
    }

    public void onHostPause() {
        hostResumed = false;
        refreshActiveState();
    }

    public void onHostDestroy() {
        hostResumed = false;
        stopAnimation();
        unregisterSystemReceiver();
        if (snowflakeBitmap != null && !snowflakeBitmap.isRecycled()) {
            snowflakeBitmap.recycle();
            snowflakeBitmap = null;
        }
    }

    public void refreshActiveState() {
        boolean shouldRun = canRunNow();
        if (shouldRun) {
            updateThemeColor();
            if (getVisibility() != VISIBLE) {
                setVisibility(VISIBLE);
            }
            if (!running) {
                running = true;
                lastFrameTimeMs = SystemClock.uptimeMillis();
                postInvalidateOnAnimation();
            }
        } else {
            stopAnimation();
            if (getVisibility() != GONE) {
                setVisibility(GONE);
            }
        }
    }

    private void stopAnimation() {
        running = false;
        lastFrameTimeMs = 0L;
    }

    private boolean canRunNow() {
        if (!hostResumed || !screenInteractive || getWindowVisibility() != VISIBLE) {
            return false;
        }
        if (!PatataConfig.isSnowEffectEnabledForCurrentState()) {
            return false;
        }
        if (LiteMode.isPowerSaverApplied() || isSystemPowerSaveEnabled() || isReducedMotionEnabled()) {
            return false;
        }
        return true;
    }

    private void refreshScreenInteractiveState() {
        try {
            PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
            if (pm != null && Build.VERSION.SDK_INT >= 20) {
                screenInteractive = pm.isInteractive();
            }
        } catch (Exception ignored) {
        }
    }

    private boolean isSystemPowerSaveEnabled() {
        if (Build.VERSION.SDK_INT < 21) {
            return false;
        }
        try {
            PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isPowerSaveMode();
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean isReducedMotionEnabled() {
        try {
            float scale = Settings.Global.getFloat(
                    getContext().getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f
            );
            return scale <= 0.0f;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void updateThemeColor() {
        boolean dark = Theme.isCurrentThemeDark();
        int targetColor = dark ? Color.WHITE : 0xFFDCEBFF;
        if (lastColor != targetColor) {
            lastColor = targetColor;
            dotPaint.setColor(targetColor);
            if (snowflakeBitmap != null && !snowflakeBitmap.isRecycled()) {
                snowflakeBitmap.recycle();
                snowflakeBitmap = null;
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        registerSystemReceiver();
        refreshScreenInteractiveState();
        refreshActiveState();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        unregisterSystemReceiver();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        refreshActiveState();
    }

    private void registerSystemReceiver() {
        if (receiverRegistered) {
            return;
        }
        try {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            if (Build.VERSION.SDK_INT >= 21) {
                filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            }
            getContext().registerReceiver(systemStateReceiver, filter);
            receiverRegistered = true;
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private void unregisterSystemReceiver() {
        if (!receiverRegistered) {
            return;
        }
        try {
            getContext().unregisterReceiver(systemStateReceiver);
        } catch (Exception ignored) {
        }
        receiverRegistered = false;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) {
            return;
        }
        viewWidth = w;
        viewHeight = h;

        float areaFactor = Math.min(1.0f, Math.max(0.55f, (w * (float) h) / (dp(400) * (float) dp(800))));
        activeParticleCount = Math.max(18, Math.min(particles.length, Math.round(particles.length * areaFactor)));

        for (int i = 0; i < activeParticleCount; i++) {
            resetParticle(particles[i], true);
        }
    }

    private void resetParticle(Snowflake p, boolean initialSpread) {
        if (viewWidth <= 0 || viewHeight <= 0) {
            return;
        }
        int topInset = AndroidUtilities.statusBarHeight;
        int bottomInset = AndroidUtilities.navigationBarHeight;
        int usableHeight = Math.max(dp(120), viewHeight - topInset - bottomInset);

        p.x = Utilities.random.nextFloat() * viewWidth;
        if (initialSpread) {
            p.y = topInset + Utilities.random.nextFloat() * usableHeight;
        } else {
            p.y = topInset - dp(12) - Utilities.random.nextFloat() * dp(28);
        }

        p.crystalline = Utilities.random.nextFloat() < 0.38f;
        float depth = Utilities.random.nextFloat(); // 0 = lejano/pequeño, 1 = cercano/grande
        p.radiusDp = 1.2f + depth * 2.1f;
        p.scale = 0.48f + depth * 0.62f;
        p.fallSpeedPxPerSec = dp(24 + depth * 44) + Utilities.random.nextFloat() * dp(12);
        p.driftPxPerSec = (Utilities.random.nextFloat() - 0.5f) * dp(14);
        p.swayAmplitudePx = dp(6 + Utilities.random.nextFloat() * 14);
        p.swayFrequency = 0.8f + Utilities.random.nextFloat() * 1.4f;
        p.swayPhase = Utilities.random.nextFloat() * (float) (Math.PI * 2.0);
        p.rotationDeg = Utilities.random.nextFloat() * 360f;
        p.rotationSpeedDegPerSec = (Utilities.random.nextFloat() - 0.5f) * 32f;

        boolean dark = Theme.isCurrentThemeDark();
        int minAlpha = dark ? 75 : 105;
        int maxAlpha = dark ? 195 : 220;
        p.alpha = minAlpha + Math.round(depth * (maxAlpha - minAlpha));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!running || viewWidth <= 0 || viewHeight <= 0) {
            return;
        }

        long now = SystemClock.uptimeMillis();
        long dtMs = lastFrameTimeMs == 0L ? 16L : Math.min(48L, Math.max(1L, now - lastFrameTimeMs));
        lastFrameTimeMs = now;
        float dtSec = dtMs / 1000.0f;

        int topBound = AndroidUtilities.statusBarHeight;
        int bottomBound = Math.max(topBound + dp(60), viewHeight - AndroidUtilities.navigationBarHeight);

        canvas.save();
        canvas.clipRect(0, topBound, viewWidth, bottomBound);

        for (int i = 0; i < activeParticleCount; i++) {
            Snowflake p = particles[i];
            p.swayPhase += p.swayFrequency * dtSec;
            p.x += (p.driftPxPerSec + (float) Math.sin(p.swayPhase) * p.swayAmplitudePx) * dtSec;
            p.y += p.fallSpeedPxPerSec * dtSec;
            p.rotationDeg += p.rotationSpeedDegPerSec * dtSec;

            if (p.x < -dp(16)) {
                p.x = viewWidth + dp(12);
            } else if (p.x > viewWidth + dp(16)) {
                p.x = -dp(12);
            }

            if (p.y > bottomBound + dp(12)) {
                resetParticle(p, false);
            }

            if (p.crystalline) {
                Bitmap bmp = getOrCreateSnowflakeBitmap();
                if (bmp != null) {
                    flakePaint.setAlpha(p.alpha);
                    float halfW = bmp.getWidth() * 0.5f;
                    float halfH = bmp.getHeight() * 0.5f;
                    flakeMatrix.reset();
                    flakeMatrix.postTranslate(-halfW, -halfH);
                    flakeMatrix.postRotate(p.rotationDeg);
                    flakeMatrix.postScale(p.scale, p.scale);
                    flakeMatrix.postTranslate(p.x, p.y);
                    canvas.drawBitmap(bmp, flakeMatrix, flakePaint);
                }
            } else {
                dotPaint.setAlpha(p.alpha);
                canvas.drawCircle(p.x, p.y, dpf2(p.radiusDp), dotPaint);
            }
        }

        canvas.restore();

        if (running) {
            postInvalidateOnAnimation();
        }
    }

    private Bitmap getOrCreateSnowflakeBitmap() {
        if (snowflakeBitmap != null && !snowflakeBitmap.isRecycled()) {
            return snowflakeBitmap;
        }
        int sizePx = Math.max(12, dp(TEXTURE_SIZE_DP));
        Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(lastColor != 0 ? lastColor : Color.WHITE);
        p.setStrokeWidth(Math.max(1f, dpf2(0.9f)));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);

        float cx = sizePx * 0.5f;
        float cy = sizePx * 0.5f;
        float arm = sizePx * 0.40f;
        float branch = arm * 0.42f;
        float branchStart = arm * 0.58f;

        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(i * 60.0 - 90.0);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            c.drawLine(cx, cy, cx + cos * arm, cy + sin * arm, p);

            float bx = cx + cos * branchStart;
            float by = cy + sin * branchStart;
            double aLeft = angle - Math.toRadians(50.0);
            double aRight = angle + Math.toRadians(50.0);
            c.drawLine(bx, by, bx + (float) Math.cos(aLeft) * branch, by + (float) Math.sin(aLeft) * branch, p);
            c.drawLine(bx, by, bx + (float) Math.cos(aRight) * branch, by + (float) Math.sin(aRight) * branch, p);
        }

        snowflakeBitmap = bmp;
        return snowflakeBitmap;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }
}
