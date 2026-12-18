package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.math.MathUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.messenger.patatagram.PatataHomeWallpaperManager;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSourceColor;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSourceRenderNode;
import org.telegram.ui.Components.chat.ViewPositionWatcher;

/**
 * Editor visual completo para el fondo global de PatataGram.
 * Permite previsualizar sobre una interfaz simulada real de PatataGram,
 * mover, hacer zoom con dos dedos, elegir Rellenar / Ajustar / Manual,
 * regular desenfoque, oscurecimiento y movimiento antes de aplicar.
 */
public class PatataWallpaperEditorActivity extends BaseFragment {

    @Nullable
    private final Uri sourceUri;

    @Nullable
    private Bitmap originalBitmap;
    @Nullable
    private Bitmap blurredPreviewBitmap;
    private int cachedPreviewBlur = -1;

    private int scaleMode = PatataConfig.getHomeWallpaperScaleMode();
    private float panX = PatataConfig.getHomeWallpaperPanX();
    private float panY = PatataConfig.getHomeWallpaperPanY();
    private float zoom = PatataConfig.getHomeWallpaperZoom();
    private int blurPercent = PatataConfig.getHomeWallpaperBlur();
    private int dimPercent = PatataConfig.getHomeWallpaperDim();
    private boolean motionEnabled = PatataConfig.isHomeWallpaperMotionEnabled();

    private FrameLayout rootContainer;
    private WallpaperPreviewCanvas previewCanvas;
    private LinearLayout bottomControlsPanel;
    private TextView modeFillBtn;
    private TextView modeFitBtn;
    private TextView modeManualBtn;
    private TextView motionToggleBtn;
    private SeekBar blurSeekBar;
    private SeekBar dimSeekBar;
    private TextView blurValueText;
    private TextView dimValueText;

    @Nullable
    private BlurredBackgroundSourceRenderNode glassSourceNode;
    @Nullable
    private BlurredBackgroundDrawableViewFactory glassFactory;

    private boolean motionPreviewRunning;
    private long motionStartMs;
    private float motionOffsetX;
    private float motionOffsetY;

    private final Runnable motionTick = new Runnable() {
        @Override
        public void run() {
            if (!motionPreviewRunning || previewCanvas == null || !motionEnabled) {
                motionPreviewRunning = false;
                motionOffsetX = 0f;
                motionOffsetY = 0f;
                return;
            }
            float t = (System.currentTimeMillis() - motionStartMs) / 1000f;
            float shift = dp(6);
            motionOffsetX = (float) Math.sin(t * 0.55) * shift;
            motionOffsetY = (float) Math.cos(t * 0.42) * shift * 0.75f;
            previewCanvas.invalidate();
            previewCanvas.postOnAnimation(this);
        }
    };

    public PatataWallpaperEditorActivity(@Nullable Uri sourceUri) {
        super();
        this.sourceUri = sourceUri;
    }

    @Override
    public View createView(Context context) {
        actionBar.setAddToContainer(false);

        rootContainer = new FrameLayout(context);
        fragmentView = rootContainer;

        previewCanvas = new WallpaperPreviewCanvas(context);
        rootContainer.addView(previewCanvas, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            glassSourceNode = new BlurredBackgroundSourceRenderNode(null);
            glassSourceNode.setupRenderer(new org.telegram.ui.Components.blur3.RenderNodeWithHash.Renderer() {
                @Override
                public void renderNodeCalculateHash(org.telegram.ui.Components.blur3.capture.IBlur3Hash hash) {
                    hash.add(scaleMode);
                    hash.addF(panX);
                    hash.addF(panY);
                    hash.addF(zoom);
                    hash.add(blurPercent);
                    hash.add(dimPercent);
                    hash.addF(motionOffsetX);
                    hash.addF(motionOffsetY);
                }

                @Override
                public void renderNodeUpdateDisplayList(Canvas canvas) {
                    if (previewCanvas != null) {
                        previewCanvas.drawWallpaperOnly(canvas, rootContainer.getWidth(), rootContainer.getHeight());
                    }
                }
            });
            glassFactory = new BlurredBackgroundDrawableViewFactory(glassSourceNode);
            glassFactory.setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS));
        } else {
            BlurredBackgroundSourceColor colorSource = new BlurredBackgroundSourceColor();
            colorSource.setColor(getThemedColor(Theme.key_windowBackgroundWhite));
            glassFactory = new BlurredBackgroundDrawableViewFactory(colorSource);
        }
        glassFactory.setSourceRootView(new ViewPositionWatcher(rootContainer), rootContainer);

        // Simulated PatataGram UI preview (header + chat bubbles)
        buildSimulatedPreviewOverlay(context);

        // Top Liquid Glass toolbar (Back, Center, Reset, Apply)
        buildTopEditorBar(context);

        // Bottom Liquid Glass controls panel
        buildBottomEditorControls(context);

        loadInitialBitmap(context);
        return fragmentView;
    }

    private void loadInitialBitmap(Context context) {
        if (sourceUri != null) {
            PatataHomeWallpaperManager.getInstance().loadPreviewFromUri(context, sourceUri, bmp -> {
                if (bmp != null) {
                    originalBitmap = bmp;
                    refreshBlurredPreviewAsync();
                    if (previewCanvas != null) {
                        previewCanvas.invalidate();
                    }
                }
            });
        } else {
            Bitmap active = PatataHomeWallpaperManager.getInstance().getCachedBitmap();
            if (active != null && !active.isRecycled()) {
                originalBitmap = active.copy(Bitmap.Config.ARGB_8888, false);
                refreshBlurredPreviewAsync();
            }
        }
    }

    private void refreshBlurredPreviewAsync() {
        final Bitmap src = originalBitmap;
        if (src == null || src.isRecycled()) {
            return;
        }
        if (blurPercent <= 0) {
            if (blurredPreviewBitmap != null && !blurredPreviewBitmap.isRecycled()) {
                blurredPreviewBitmap.recycle();
            }
            blurredPreviewBitmap = null;
            cachedPreviewBlur = 0;
            if (previewCanvas != null) {
                previewCanvas.invalidate();
            }
            return;
        }
        final int target = blurPercent;
        Utilities.globalQueue.postRunnable(() -> {
            Bitmap blurred = PatataHomeWallpaperManager.createBlurredCopy(src, target);
            AndroidUtilities.runOnUIThread(() -> {
                if (blurred != null && blurPercent == target) {
                    Bitmap old = blurredPreviewBitmap;
                    blurredPreviewBitmap = blurred;
                    cachedPreviewBlur = target;
                    if (old != null && !old.isRecycled() && old != originalBitmap) {
                        old.recycle();
                    }
                    if (previewCanvas != null) {
                        previewCanvas.invalidate();
                    }
                } else if (blurred != null) {
                    blurred.recycle();
                }
            });
        });
    }

    private void buildSimulatedPreviewOverlay(Context context) {
        LinearLayout previewOverlay = new LinearLayout(context);
        previewOverlay.setOrientation(LinearLayout.VERTICAL);
        previewOverlay.setPadding(dp(16), dp(96), dp(16), dp(220));
        previewOverlay.setClickable(false);
        previewOverlay.setFocusable(false);

        TextView incomingBubble = new TextView(context);
        incomingBubble.setText(getString(R.string.PatataWallpaperPreviewMsgIn));
        incomingBubble.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        incomingBubble.setTextColor(getThemedColor(Theme.key_chat_messageTextIn));
        incomingBubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable inBg = new GradientDrawable();
        inBg.setColor(getThemedColor(Theme.key_chat_inBubble));
        inBg.setCornerRadius(dp(16));
        incomingBubble.setBackground(inBg);
        previewOverlay.addView(incomingBubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 0, 0, 48, 10));

        TextView outgoingBubble = new TextView(context);
        outgoingBubble.setText(getString(R.string.PatataWallpaperPreviewMsgOut));
        outgoingBubble.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        outgoingBubble.setTextColor(getThemedColor(Theme.key_chat_messageTextOut));
        outgoingBubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable outBg = new GradientDrawable();
        outBg.setColor(getThemedColor(Theme.key_chat_outBubble));
        outBg.setCornerRadius(dp(16));
        outgoingBubble.setBackground(outBg);
        previewOverlay.addView(outgoingBubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.RIGHT, 48, 0, 0, 0));

        rootContainer.addView(previewOverlay, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
    }

    private void buildTopEditorBar(Context context) {
        LinearLayout topBar = new LinearLayout(context);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        if (glassFactory != null) {
            topBar.setBackground(glassFactory.create(topBar, BlurredBackgroundProviderImpl.topPanel(resourceProvider))
                    .setRadius(dp(24))
                    .setPadding(dp(4)));
        }

        TextView cancelBtn = createActionChip(context, getString(R.string.Cancel), v -> finishFragment());
        TextView centerBtn = createActionChip(context, getString(R.string.PatataWallpaperCenter), v -> {
            panX = 0f;
            panY = 0f;
            if (previewCanvas != null) previewCanvas.invalidate();
        });
        TextView resetBtn = createActionChip(context, getString(R.string.PatataWallpaperResetShort), v -> {
            scaleMode = PatataConfig.HOME_WALLPAPER_MODE_FILL;
            panX = 0f;
            panY = 0f;
            zoom = 1.0f;
            blurPercent = 0;
            dimPercent = 25;
            motionEnabled = false;
            syncControlsState();
            refreshBlurredPreviewAsync();
            updateMotionPreviewState();
        });
        TextView applyBtn = createActionChip(context, getString(R.string.PatataWallpaperApply), v -> applyAndFinish());
        applyBtn.setTypeface(AndroidUtilities.bold());

        topBar.addView(cancelBtn, LayoutHelper.createLinear(0, 36, 1f));
        topBar.addView(centerBtn, LayoutHelper.createLinear(0, 36, 1f));
        topBar.addView(resetBtn, LayoutHelper.createLinear(0, 36, 1f));
        topBar.addView(applyBtn, LayoutHelper.createLinear(0, 36, 1f));

        rootContainer.addView(topBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 12, 36, 12, 0));
    }

    private void buildBottomEditorControls(Context context) {
        bottomControlsPanel = new LinearLayout(context);
        bottomControlsPanel.setOrientation(LinearLayout.VERTICAL);
        bottomControlsPanel.setPadding(dp(14), dp(12), dp(14), dp(14));
        if (glassFactory != null) {
            bottomControlsPanel.setBackground(glassFactory.create(bottomControlsPanel, BlurredBackgroundProviderImpl.topPanel(resourceProvider))
                    .setRadius(dp(24))
                    .setPadding(dp(6)));
        }

        LinearLayout modeRow = new LinearLayout(context);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeFillBtn = createActionChip(context, getString(R.string.PatataWallpaperModeFillShort), v -> {
            scaleMode = PatataConfig.HOME_WALLPAPER_MODE_FILL;
            syncControlsState();
            if (previewCanvas != null) previewCanvas.invalidate();
        });
        modeFitBtn = createActionChip(context, getString(R.string.PatataWallpaperModeFitShort), v -> {
            scaleMode = PatataConfig.HOME_WALLPAPER_MODE_FIT;
            syncControlsState();
            if (previewCanvas != null) previewCanvas.invalidate();
        });
        modeManualBtn = createActionChip(context, getString(R.string.PatataWallpaperModeManualShort), v -> {
            scaleMode = PatataConfig.HOME_WALLPAPER_MODE_MANUAL;
            syncControlsState();
            if (previewCanvas != null) previewCanvas.invalidate();
        });
        motionToggleBtn = createActionChip(context, getString(R.string.PatataWallpaperMotion), v -> {
            motionEnabled = !motionEnabled;
            syncControlsState();
            updateMotionPreviewState();
        });
        modeRow.addView(modeFillBtn, LayoutHelper.createLinear(0, 36, 1f));
        modeRow.addView(modeFitBtn, LayoutHelper.createLinear(0, 36, 1f));
        modeRow.addView(modeManualBtn, LayoutHelper.createLinear(0, 36, 1f));
        modeRow.addView(motionToggleBtn, LayoutHelper.createLinear(0, 36, 1f));
        bottomControlsPanel.addView(modeRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        // Blur slider
        LinearLayout blurRow = new LinearLayout(context);
        blurRow.setOrientation(LinearLayout.HORIZONTAL);
        blurRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView blurLabel = createLabel(context, getString(R.string.PatataWallpaperBlur));
        blurValueText = createLabel(context, blurPercent + "%");
        blurSeekBar = new SeekBar(context);
        blurSeekBar.setMax(100);
        blurSeekBar.setProgress(blurPercent);
        blurSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                blurPercent = progress;
                blurValueText.setText(progress + "%");
                if (fromUser) {
                    refreshBlurredPreviewAsync();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) { refreshBlurredPreviewAsync(); }
        });
        blurRow.addView(blurLabel, LayoutHelper.createLinear(88, LayoutHelper.WRAP_CONTENT));
        blurRow.addView(blurSeekBar, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        blurRow.addView(blurValueText, LayoutHelper.createLinear(44, LayoutHelper.WRAP_CONTENT));
        bottomControlsPanel.addView(blurRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        // Dim slider
        LinearLayout dimRow = new LinearLayout(context);
        dimRow.setOrientation(LinearLayout.HORIZONTAL);
        dimRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView dimLabel = createLabel(context, getString(R.string.PatataWallpaperDim));
        dimValueText = createLabel(context, dimPercent + "%");
        dimSeekBar = new SeekBar(context);
        dimSeekBar.setMax(80);
        dimSeekBar.setProgress(dimPercent);
        dimSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                dimPercent = progress;
                dimValueText.setText(progress + "%");
                if (previewCanvas != null) {
                    previewCanvas.invalidate();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        dimRow.addView(dimLabel, LayoutHelper.createLinear(88, LayoutHelper.WRAP_CONTENT));
        dimRow.addView(dimSeekBar, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        dimRow.addView(dimValueText, LayoutHelper.createLinear(44, LayoutHelper.WRAP_CONTENT));
        bottomControlsPanel.addView(dimRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        rootContainer.addView(bottomControlsPanel, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM, 12, 0, 12, 24));
        syncControlsState();
    }

    private TextView createActionChip(Context context, String text, View.OnClickListener onClick) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tv.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
        tv.setBackground(Theme.createRadSelectorDrawable(getThemedColor(Theme.key_listSelector), dp(12), dp(12)));
        tv.setOnClickListener(onClick);
        return tv;
    }

    private TextView createLabel(Context context, String text) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tv.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
        return tv;
    }

    private void syncControlsState() {
        int activeColor = getThemedColor(Theme.key_windowBackgroundWhiteBlueText4);
        int normalColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
        if (modeFillBtn != null) modeFillBtn.setTextColor(scaleMode == PatataConfig.HOME_WALLPAPER_MODE_FILL ? activeColor : normalColor);
        if (modeFitBtn != null) modeFitBtn.setTextColor(scaleMode == PatataConfig.HOME_WALLPAPER_MODE_FIT ? activeColor : normalColor);
        if (modeManualBtn != null) modeManualBtn.setTextColor(scaleMode == PatataConfig.HOME_WALLPAPER_MODE_MANUAL ? activeColor : normalColor);
        if (motionToggleBtn != null) motionToggleBtn.setTextColor(motionEnabled ? activeColor : normalColor);
        if (blurSeekBar != null && blurSeekBar.getProgress() != blurPercent) blurSeekBar.setProgress(blurPercent);
        if (dimSeekBar != null && dimSeekBar.getProgress() != dimPercent) dimSeekBar.setProgress(dimPercent);
        if (blurValueText != null) blurValueText.setText(blurPercent + "%");
        if (dimValueText != null) dimValueText.setText(dimPercent + "%");
    }

    private void updateMotionPreviewState() {
        if (motionEnabled && previewCanvas != null) {
            if (!motionPreviewRunning) {
                motionPreviewRunning = true;
                motionStartMs = System.currentTimeMillis();
                previewCanvas.removeCallbacks(motionTick);
                previewCanvas.postOnAnimation(motionTick);
            }
        } else {
            motionPreviewRunning = false;
            motionOffsetX = 0f;
            motionOffsetY = 0f;
            if (previewCanvas != null) {
                previewCanvas.removeCallbacks(motionTick);
                previewCanvas.invalidate();
            }
        }
    }

    private void applyAndFinish() {
        if (originalBitmap == null || originalBitmap.isRecycled()) {
            finishFragment();
            return;
        }
        PatataHomeWallpaperManager.getInstance().commitWallpaper(
                originalBitmap,
                scaleMode,
                panX,
                panY,
                zoom,
                blurPercent,
                dimPercent,
                motionEnabled,
                this::finishFragment
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        updateMotionPreviewState();
    }

    @Override
    public void onPause() {
        super.onPause();
        motionPreviewRunning = false;
        if (previewCanvas != null) {
            previewCanvas.removeCallbacks(motionTick);
        }
    }

    @Override
    public void onFragmentDestroy() {
        motionPreviewRunning = false;
        if (previewCanvas != null) {
            previewCanvas.removeCallbacks(motionTick);
        }
        if (blurredPreviewBitmap != null && !blurredPreviewBitmap.isRecycled()) {
            blurredPreviewBitmap.recycle();
        }
        blurredPreviewBitmap = null;
        if (originalBitmap != null && !originalBitmap.isRecycled()) {
            originalBitmap.recycle();
        }
        originalBitmap = null;
        super.onFragmentDestroy();
    }

    private final class WallpaperPreviewCanvas extends View {

        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix matrix = new Matrix();
        private final ScaleGestureDetector scaleDetector;
        private float lastTouchX;
        private float lastTouchY;
        private boolean isPanning;

        WallpaperPreviewCanvas(Context context) {
            super(context);
            scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector detector) {
                    scaleMode = PatataConfig.HOME_WALLPAPER_MODE_MANUAL;
                    zoom = MathUtils.clamp(zoom * detector.getScaleFactor(), 0.5f, 4.0f);
                    syncControlsState();
                    invalidate();
                    return true;
                }
            });
        }

        void drawWallpaperOnly(Canvas canvas, int w, int h) {
            canvas.drawColor(getThemedColor(Theme.key_windowBackgroundWhite));
            Bitmap bmp = (blurPercent > 0 && blurredPreviewBitmap != null && !blurredPreviewBitmap.isRecycled())
                    ? blurredPreviewBitmap
                    : originalBitmap;
            if (bmp == null || bmp.isRecycled()) {
                return;
            }
            PatataHomeWallpaperManager.drawConfiguredBitmap(
                    canvas, bmp, w, h, scaleMode, panX, panY, zoom,
                    dimPercent, motionEnabled, motionOffsetX, motionOffsetY,
                    matrix, bmpPaint, dimPaint
            );
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            drawWallpaperOnly(canvas, getWidth(), getHeight());
            if (glassSourceNode != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                glassSourceNode.setSize(getWidth(), getHeight());
                glassSourceNode.updateDisplayListIfNeeded();
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            scaleDetector.onTouchEvent(event);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastTouchX = event.getX();
                    lastTouchY = event.getY();
                    isPanning = true;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (isPanning && !scaleDetector.isInProgress() && getWidth() > 0 && getHeight() > 0) {
                        float dx = event.getX() - lastTouchX;
                        float dy = event.getY() - lastTouchY;
                        lastTouchX = event.getX();
                        lastTouchY = event.getY();
                        panX = MathUtils.clamp(panX + (dx / (getWidth() * 0.5f)), -1f, 1f);
                        panY = MathUtils.clamp(panY + (dy / (getHeight() * 0.5f)), -1f, 1f);
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isPanning = false;
                    return true;
            }
            return super.onTouchEvent(event);
        }
    }
}
