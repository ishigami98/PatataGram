package org.telegram.messenger.patatagram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.patatagram.glass.PatataSectionGlassHelper;
import org.telegram.messenger.patatagram.updater.PatataReleaseNotesParser;
import org.telegram.messenger.patatagram.updater.PatataUpdateInfo;
import org.telegram.messenger.patatagram.updater.PatataUpdateManager;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.liquidglass.LiquidGlassSurfaceEffect;
import org.telegram.ui.Components.liquidglass.PatataLiquidGlassDrawable;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Diálogo modal flotante Frosted Glass para el flujo completo de actualización in-app de PatataGram.
 */
public class PatataUpdateDialog extends Dialog implements PatataUpdateManager.Listener {

    private final Activity hostActivity;
    private final PatataUpdateManager updateManager = PatataUpdateManager.getInstance();

    private FrameLayout rootBackdrop;
    private LinearLayout cardView;
    private TextView titleView;
    private TextView subtitleView;

    private LinearLayout progressContainer;
    private SmoothProgressBar progressBar;
    private TextView progressPercentView;
    private TextView progressSizeView;

    private ScrollView notesScrollView;
    private ImageView promoImageView;
    private TextView whatsNewLabelView;
    private TextView releaseTitleView;
    private TextView releaseNotesView;

    private View bottomDivider;
    private LinearLayout buttonsContainer;
    private TextView primaryButton;
    private View buttonDivider;
    private TextView secondaryButton;

    @Nullable
    private PatataLiquidGlassDrawable cardGlass;
    @Nullable
    private AtomicBoolean imageLoadCancelFlag;
    @Nullable
    private String loadedPromoUrl;
    private boolean isDismissing = false;

    public PatataUpdateDialog(@NonNull Activity activity) {
        super(activity, R.style.TransparentDialog);
        this.hostActivity = activity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        final Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.getDecorView().setBackground(null);
            window.getDecorView().setPadding(0, 0, 0, 0);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            }
        }

        final Context ctx = getContext();
        final boolean isDark = Theme.isCurrentThemeDark();
        final int textPrimary = Theme.getColor(Theme.key_dialogTextBlack);
        final int textSecondary = Theme.getColor(Theme.key_dialogTextGray3);
        final int accentColor = Theme.getColor(Theme.key_dialogTextBlue2);
        final int dividerColor = isDark ? 0x26FFFFFF : 0x1A000000;

        rootBackdrop = new FrameLayout(ctx);
        rootBackdrop.setBackgroundColor(isDark ? 0x80000000 : 0x55000000);
        rootBackdrop.setOnClickListener(v -> {
            if (updateManager.getState() != PatataUpdateManager.State.DOWNLOADING
                    && updateManager.getState() != PatataUpdateManager.State.VERIFYING) {
                dismissWithAnimation();
            }
        });

        cardGlass = new PatataLiquidGlassDrawable(null, null);
        cardGlass.setSurfacePreset(LiquidGlassSurfaceEffect.SurfacePreset.DIALOG)
                .setFrostedBlurMode(true)
                .setShadowEnabled(false)
                .setCornerRadius(dp(22))
                .setSolidColorKey(Theme.key_dialogBackground);

        cardView = new LinearLayout(ctx) {
            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                if (cardGlass != null) {
                    PatataSectionGlassHelper.bindCrossWindowFrostedBackdrop(
                            cardGlass, this, Theme.getColor(Theme.key_dialogBackground)
                    );
                }
            }

            @Override
            protected void onDetachedFromWindow() {
                super.onDetachedFromWindow();
                PatataSectionGlassHelper.unbindCrossWindowFrostedBackdrop(cardGlass);
            }

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                final int specW = MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED
                        ? MeasureSpec.getSize(widthMeasureSpec)
                        : AndroidUtilities.displaySize.x;
                final int specH = MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED
                        ? MeasureSpec.getSize(heightMeasureSpec)
                        : AndroidUtilities.displaySize.y;
                final int availW = specW > 0 ? specW : AndroidUtilities.displaySize.x;
                final int availH = specH > 0 ? specH : AndroidUtilities.displaySize.y;
                final int maxW = Math.min(Math.max(dp(260), availW - dp(36)), dp(400));
                final int maxH = Math.max(dp(260), (int) (availH * 0.82f));
                super.onMeasure(
                        MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST)
                );
            }
        };
        cardView.setOrientation(LinearLayout.VERTICAL);
        cardView.setBackground(cardGlass);
        cardView.setClickable(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cardView.setElevation(0f);
            cardView.setStateListAnimator(null);
        }
        cardView.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(22));
            }
        });
        cardView.setClipToOutline(true);

        // Encabezado fijo
        LinearLayout headerBox = new LinearLayout(ctx);
        headerBox.setOrientation(LinearLayout.VERTICAL);
        headerBox.setPadding(dp(22), dp(20), dp(22), dp(12));

        titleView = new TextView(ctx);
        titleView.setText(getStringCompat(R.string.PatataUpdateModalTitle, "Software Update"));
        titleView.setTextColor(textPrimary);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setGravity(Gravity.CENTER_HORIZONTAL);
        headerBox.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        subtitleView = new TextView(ctx);
        subtitleView.setTextColor(textSecondary);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        subtitleView.setGravity(Gravity.CENTER_HORIZONTAL);
        subtitleView.setPadding(0, dp(4), 0, 0);
        headerBox.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // Bloque de progreso (DOWNLOADING / VERIFYING)
        progressContainer = new LinearLayout(ctx);
        progressContainer.setOrientation(LinearLayout.VERTICAL);
        progressContainer.setPadding(0, dp(14), 0, dp(2));
        progressContainer.setVisibility(View.GONE);

        progressBar = new SmoothProgressBar(ctx, accentColor, isDark ? 0x28FFFFFF : 0x1A000000);
        progressContainer.addView(progressBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 6));

        LinearLayout progressMetaRow = new LinearLayout(ctx);
        progressMetaRow.setOrientation(LinearLayout.HORIZONTAL);
        progressMetaRow.setPadding(0, dp(6), 0, 0);

        progressPercentView = new TextView(ctx);
        progressPercentView.setTextColor(textPrimary);
        progressPercentView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        progressPercentView.setTypeface(AndroidUtilities.bold());
        progressMetaRow.addView(progressPercentView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        progressSizeView = new TextView(ctx);
        progressSizeView.setTextColor(textSecondary);
        progressSizeView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        progressMetaRow.addView(progressSizeView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        progressContainer.addView(progressMetaRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        headerBox.addView(progressContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        cardView.addView(headerBox, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // Cuerpo desplazable (What's new + imagen promocional + notas Markdown)
        notesScrollView = new ScrollView(ctx);
        notesScrollView.setVerticalScrollBarEnabled(true);
        notesScrollView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        LinearLayout notesContent = new LinearLayout(ctx);
        notesContent.setOrientation(LinearLayout.VERTICAL);
        notesContent.setPadding(dp(22), dp(4), dp(22), dp(16));

        promoImageView = new ImageView(ctx);
        promoImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        promoImageView.setAdjustViewBounds(true);
        promoImageView.setVisibility(View.GONE);
        promoImageView.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(12));
            }
        });
        promoImageView.setClipToOutline(true);
        notesContent.addView(promoImageView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        whatsNewLabelView = new TextView(ctx);
        whatsNewLabelView.setText(getStringCompat(R.string.PatataUpdateWhatsNew, "What's new"));
        whatsNewLabelView.setTextColor(accentColor);
        whatsNewLabelView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        whatsNewLabelView.setTypeface(AndroidUtilities.bold());
        notesContent.addView(whatsNewLabelView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        releaseTitleView = new TextView(ctx);
        releaseTitleView.setTextColor(textPrimary);
        releaseTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
        releaseTitleView.setTypeface(AndroidUtilities.bold());
        notesContent.addView(releaseTitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        releaseNotesView = new TextView(ctx);
        releaseNotesView.setTextColor(ColorUtils.setAlphaComponent(textPrimary, 225));
        releaseNotesView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        releaseNotesView.setLineSpacing(dp(2), 1.05f);
        releaseNotesView.setMovementMethod(LinkMovementMethod.getInstance());
        releaseNotesView.setHighlightColor(Color.TRANSPARENT);
        notesContent.addView(releaseNotesView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        notesScrollView.addView(notesContent, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        cardView.addView(notesScrollView, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, 0, 1f));

        // Botones inferiores fijos con divisores finos
        bottomDivider = new View(ctx);
        bottomDivider.setBackgroundColor(dividerColor);
        cardView.addView(bottomDivider, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, 1));

        buttonsContainer = new LinearLayout(ctx);
        buttonsContainer.setOrientation(LinearLayout.VERTICAL);

        primaryButton = createActionButton(ctx, accentColor, true);
        buttonsContainer.addView(primaryButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        buttonDivider = new View(ctx);
        buttonDivider.setBackgroundColor(dividerColor);
        buttonsContainer.addView(buttonDivider, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, 1));

        secondaryButton = createActionButton(ctx, textSecondary, false);
        buttonsContainer.addView(secondaryButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        cardView.addView(buttonsContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        rootBackdrop.addView(cardView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        setContentView(rootBackdrop);

        bindFromManager(updateManager.getState());
    }

    private TextView createActionButton(@NonNull Context ctx, int color, boolean bold) {
        TextView btn = new TextView(ctx);
        btn.setGravity(Gravity.CENTER);
        btn.setTextColor(color);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
        if (bold) {
            btn.setTypeface(AndroidUtilities.bold());
        } else {
            btn.setTypeface(Typeface.DEFAULT);
        }
        btn.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), Theme.RIPPLE_MASK_ALL));
        return btn;
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateManager.addListener(this);
        bindFromManager(updateManager.getState());

        if (rootBackdrop != null && cardView != null) {
            rootBackdrop.setAlpha(0f);
            cardView.setAlpha(0f);
            cardView.setScaleX(0.93f);
            cardView.setScaleY(0.93f);
            rootBackdrop.animate().alpha(1f).setDuration(200).start();
            cardView.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(240)
                    .setInterpolator(new DecelerateInterpolator(1.8f))
                    .start();
        }
    }

    @Override
    protected void onStop() {
        updateManager.removeListener(this);
        if (imageLoadCancelFlag != null) {
            imageLoadCancelFlag.set(true);
            imageLoadCancelFlag = null;
        }
        super.onStop();
    }

    @Override
    public void onBackPressed() {
        if (updateManager.getState() == PatataUpdateManager.State.DOWNLOADING
                || updateManager.getState() == PatataUpdateManager.State.VERIFYING) {
            return;
        }
        dismissWithAnimation();
    }

    public void dismissWithAnimation() {
        if (isDismissing || !isShowing()) {
            return;
        }
        isDismissing = true;
        if (rootBackdrop == null || cardView == null) {
            dismiss();
            return;
        }
        rootBackdrop.animate().alpha(0f).setDuration(180).start();
        cardView.animate()
                .alpha(0f)
                .scaleX(0.94f)
                .scaleY(0.94f)
                .setDuration(180)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (isShowing()) {
                            dismiss();
                        }
                    }
                })
                .start();
    }

    @Override
    public void onUpdateStateChanged(@NonNull PatataUpdateManager.State state) {
        if (!isShowing() || isDismissing) {
            return;
        }
        bindFromManager(state);
    }

    private void bindFromManager(@NonNull PatataUpdateManager.State state) {
        final PatataUpdateInfo info = updateManager.getLatestUpdate();
        final String version = info != null && !info.remoteVersionName.isEmpty()
                ? info.remoteVersionName
                : (info != null ? info.tagName : "");

        bindReleaseNotes(info);

        final boolean isDownloadingOrVerifying = state == PatataUpdateManager.State.DOWNLOADING
                || state == PatataUpdateManager.State.VERIFYING;
        setCancelable(!isDownloadingOrVerifying);
        setCanceledOnTouchOutside(!isDownloadingOrVerifying);

        switch (state) {
            case DOWNLOADING: {
                subtitleView.setText(formatStringCompat("PatataUpdateSubDownloading", R.string.PatataUpdateSubDownloading, "Downloading PatataGram %1$s…", version));
                progressContainer.setVisibility(View.VISIBLE);
                int pct = updateManager.getDownloadProgress();
                progressBar.setProgressAnimated(pct);
                progressPercentView.setText(pct + "%");
                long dl = updateManager.getDownloadedBytes();
                long tot = updateManager.getTotalBytes();
                progressSizeView.setText(tot > 0
                        ? AndroidUtilities.formatFileSize(dl) + " / " + AndroidUtilities.formatFileSize(tot)
                        : AndroidUtilities.formatFileSize(dl));

                primaryButton.setText(getStringCompat(R.string.PatataUpdatesCancelDownload, "Cancel"));
                primaryButton.setOnClickListener(v -> updateManager.cancelDownload());
                buttonDivider.setVisibility(View.GONE);
                secondaryButton.setVisibility(View.GONE);
                break;
            }
            case VERIFYING: {
                subtitleView.setText(formatStringCompat("PatataUpdateSubVerifying", R.string.PatataUpdateSubVerifying, "Verifying PatataGram %1$s…", version));
                progressContainer.setVisibility(View.VISIBLE);
                progressBar.setProgressAnimated(100);
                progressPercentView.setText("100%");
                progressSizeView.setText(getStringCompat(R.string.PatataUpdateVerifying, "Verifying integrity..."));

                primaryButton.setText(getStringCompat(R.string.PatataUpdatesCancelDownload, "Cancel"));
                primaryButton.setOnClickListener(v -> updateManager.cancelDownload());
                buttonDivider.setVisibility(View.GONE);
                secondaryButton.setVisibility(View.GONE);
                break;
            }
            case READY_TO_INSTALL:
            case INSTALLING: {
                subtitleView.setText(formatStringCompat("PatataUpdateSubReady", R.string.PatataUpdateSubReady, "PatataGram %1$s is ready to install.", version));
                progressContainer.setVisibility(View.GONE);

                primaryButton.setText(getStringCompat(R.string.PatataUpdateInstallNow, "Install Now"));
                primaryButton.setOnClickListener(v -> updateManager.installDownloadedApk(hostActivity));
                buttonDivider.setVisibility(View.VISIBLE);
                secondaryButton.setVisibility(View.VISIBLE);
                secondaryButton.setText(getStringCompat(R.string.PatataUpdateLater, "Later"));
                secondaryButton.setOnClickListener(v -> dismissWithAnimation());
                break;
            }
            case WAITING_FOR_PERMISSION: {
                subtitleView.setText(formatStringCompat("PatataUpdateSubPermission", R.string.PatataUpdateSubPermission, "Allow installing unknown apps to install PatataGram %1$s.", version));
                progressContainer.setVisibility(View.GONE);

                primaryButton.setText(getStringCompat(R.string.PatataUpdateOpenSettings, "Open Settings"));
                primaryButton.setOnClickListener(v -> updateManager.openUnknownAppSourcesSettings(hostActivity));
                buttonDivider.setVisibility(View.VISIBLE);
                secondaryButton.setVisibility(View.VISIBLE);
                secondaryButton.setText(getStringCompat(R.string.PatataUpdateLater, "Later"));
                secondaryButton.setOnClickListener(v -> dismissWithAnimation());
                break;
            }
            case ERROR: {
                subtitleView.setText(resolveErrorText(updateManager.getLastError(), updateManager.getLastErrorDetail()));
                progressContainer.setVisibility(View.GONE);

                primaryButton.setText(getStringCompat(R.string.PatataUpdateRetry, "Retry"));
                primaryButton.setOnClickListener(v -> {
                    if (info != null) {
                        updateManager.startDownload();
                    } else {
                        updateManager.checkForUpdates();
                    }
                });
                buttonDivider.setVisibility(View.VISIBLE);
                secondaryButton.setVisibility(View.VISIBLE);
                secondaryButton.setText(getStringCompat(R.string.Close, "Close"));
                secondaryButton.setOnClickListener(v -> dismissWithAnimation());
                break;
            }
            case UPDATE_AVAILABLE:
            case CANCELLED:
            case PAUSED:
            default: {
                subtitleView.setText(formatStringCompat("PatataUpdateSubAvailable", R.string.PatataUpdateSubAvailable, "PatataGram %1$s is available to download.", version));
                progressContainer.setVisibility(View.GONE);

                primaryButton.setText(getStringCompat(R.string.PatataUpdateDownloadNow, "Download Now"));
                primaryButton.setOnClickListener(v -> updateManager.startDownload());
                buttonDivider.setVisibility(View.VISIBLE);
                secondaryButton.setVisibility(View.VISIBLE);
                secondaryButton.setText(getStringCompat(R.string.PatataUpdateRemindLater, "Remind Me Later"));
                secondaryButton.setOnClickListener(v -> {
                    updateManager.remindMeLater();
                    dismissWithAnimation();
                });
                break;
            }
        }
    }

    private void bindReleaseNotes(@Nullable PatataUpdateInfo info) {
        if (info == null) {
            releaseTitleView.setVisibility(View.GONE);
            releaseNotesView.setText("");
            promoImageView.setVisibility(View.GONE);
            return;
        }
        if (!info.releaseName.isEmpty()) {
            releaseTitleView.setText(info.releaseName);
            releaseTitleView.setVisibility(View.VISIBLE);
        } else {
            releaseTitleView.setVisibility(View.GONE);
        }

        final boolean isDark = Theme.isCurrentThemeDark();
        final int linkColor = Theme.getColor(Theme.key_dialogTextBlue2);
        final int codeBg = isDark ? 0x26FFFFFF : 0x14000000;
        CharSequence parsed = PatataReleaseNotesParser.parse(getContext(), info.body, linkColor, codeBg);
        releaseNotesView.setText(parsed);

        if (info.promoImageUrl != null && !info.promoImageUrl.isEmpty()) {
            if (!info.promoImageUrl.equals(loadedPromoUrl)) {
                loadedPromoUrl = info.promoImageUrl;
                if (imageLoadCancelFlag != null) {
                    imageLoadCancelFlag.set(true);
                }
                imageLoadCancelFlag = PatataReleaseNotesParser.loadPromoImageAsync(info.promoImageUrl, bitmap -> {
                    if (bitmap != null && !bitmap.isRecycled()) {
                        promoImageView.setImageBitmap(bitmap);
                        promoImageView.setVisibility(View.VISIBLE);
                    } else {
                        promoImageView.setVisibility(View.GONE);
                    }
                });
            }
        } else {
            loadedPromoUrl = null;
            promoImageView.setVisibility(View.GONE);
        }
    }

    @NonNull
    private String resolveErrorText(@NonNull PatataUpdateManager.ErrorCode err, @Nullable String detail) {
        switch (err) {
            case DEBUG_BUILD_MISMATCH:
                return getStringCompat(R.string.PatataUpdatesErrorDebugMismatch, "Debug builds cannot install release updates.");
            case SIGNATURE_MISMATCH:
                return getStringCompat(R.string.PatataUpdatesErrorSignature, "APK signature verification failed.");
            case SHA256_MISMATCH:
                return getStringCompat(R.string.PatataUpdateErrorSha256, "SHA-256 verification failed. Update blocked.");
            case PACKAGE_MISMATCH:
            case VERSION_DOWNGRADE:
            case MIN_SDK_INCOMPATIBLE:
            case INVALID_APK:
                return getStringCompat(R.string.PatataUpdatesErrorInvalidApk, "Downloaded APK failed integrity checks.");
            case NO_COMPATIBLE_APK:
                return getStringCompat(R.string.PatataUpdatesErrorNoApk, "No compatible APK found in release.");
            case GITHUB_UNAVAILABLE:
                return getStringCompat(R.string.PatataUpdatesErrorGithub, "GitHub Releases unavailable.");
            case DOWNLOAD_INTERRUPTED:
            case NETWORK_ERROR:
            default:
                return detail != null && !detail.isEmpty()
                        ? formatStringCompat("PatataUpdateErrorGeneric", R.string.PatataUpdateErrorGeneric, "Update error: %1$s", detail)
                        : getStringCompat(R.string.PatataUpdatesErrorNetwork, "Network error while updating.");
        }
    }

    @NonNull
    private static String getStringCompat(int resId, @NonNull String fallback) {
        try {
            String s = LocaleController.getString(resId);
            return s != null && !s.isEmpty() ? s : fallback;
        } catch (Throwable ignore) {
            return fallback;
        }
    }

    @NonNull
    private static String formatStringCompat(@NonNull String key, int resId, @NonNull String fallbackPattern, @NonNull Object... args) {
        try {
            String s = LocaleController.formatString(key, resId, args);
            if (s != null && !s.isEmpty()) {
                return s;
            }
        } catch (Throwable ignore) {
        }
        return String.format(fallbackPattern, args);
    }

    private static final class SmoothProgressBar extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float currentProgress = 0f;
        @Nullable
        private ValueAnimator animator;

        SmoothProgressBar(@NonNull Context context, int fillColor, int trackColor) {
            super(context);
            trackPaint.setColor(trackColor);
            fillPaint.setColor(fillColor);
        }

        void setProgressAnimated(int target) {
            float clamped = Math.max(0f, Math.min(100f, target));
            if (Math.abs(clamped - currentProgress) < 0.5f) {
                return;
            }
            if (animator != null) {
                animator.cancel();
            }
            animator = ValueAnimator.ofFloat(currentProgress, clamped);
            animator.setDuration(180);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(a -> {
                currentProgress = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            final int w = getWidth();
            final int h = getHeight();
            if (w <= 0 || h <= 0) return;
            final float r = h * 0.5f;
            rect.set(0f, 0f, w, h);
            canvas.drawRoundRect(rect, r, r, trackPaint);
            final float fw = w * (currentProgress / 100f);
            if (fw > 0.5f) {
                rect.set(0f, 0f, Math.max(h, fw), h);
                canvas.drawRoundRect(rect, r, r, fillPaint);
            }
        }
    }
}
