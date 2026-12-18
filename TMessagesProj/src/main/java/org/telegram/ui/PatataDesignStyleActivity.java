package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.messenger.patatagram.PatataHomeWallpaperManager;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.liquidglass.PatataLiquidGlassDrawable;

/**
 * Selector único «Tipo de diseño» con vista previa interactiva en tiempo real para
 * Liquid Glass, Blur y Color sólido.
 */
public class PatataDesignStyleActivity extends BaseFragment {

    private int selectedStyle;
    private DesignPreviewView previewView;

    private OptionCard liquidCard;
    private OptionCard blurCard;
    private OptionCard solidCard;

    @Override
    public boolean onFragmentCreate() {
        selectedStyle = PatataConfig.getDesignStyle();
        return super.onFragmentCreate();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(LocaleController.getString(R.string.PatataDesignStyleTitle));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setBackground(PatataHomeWallpaperManager.getInstance().createScreenAlignedDrawable(
                actionBar, getThemedColor(Theme.key_windowBackgroundGray), null, resourceProvider
        ));
        actionBar.setShadowAlpha(0);
        actionBar.setCastShadows(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(PatataHomeWallpaperManager.getInstance().createScreenAlignedDrawable(
                root, getThemedColor(Theme.key_windowBackgroundGray), null, resourceProvider
        ));

        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(14), dp(16), dp(16));

        previewView = new DesignPreviewView(context);
        content.addView(previewView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 240, 0, 0, 0, 16));

        liquidCard = new OptionCard(
                context,
                PatataConfig.DESIGN_LIQUID_GLASS,
                LocaleController.getString(R.string.PatataDesignStyleLiquidGlass),
                LocaleController.getString(R.string.PatataDesignStyleLiquidGlassDesc)
        );
        blurCard = new OptionCard(
                context,
                PatataConfig.DESIGN_BLUR,
                LocaleController.getString(R.string.PatataDesignStyleBlur),
                LocaleController.getString(R.string.PatataDesignStyleBlurDesc)
        );
        solidCard = new OptionCard(
                context,
                PatataConfig.DESIGN_SOLID,
                LocaleController.getString(R.string.PatataDesignStyleSolid),
                LocaleController.getString(R.string.PatataDesignStyleSolidDesc)
        );

        content.addView(liquidCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
        content.addView(blurCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
        content.addView(solidCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        scrollView.addView(content, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        root.addView(scrollView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

        LinearLayout bottomBar = new LinearLayout(context);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setPadding(dp(16), dp(10), dp(16), dp(14));
        final boolean useGlassBottom = PatataHomeWallpaperManager.getInstance().isWallpaperActive()
                || PatataConfig.getDesignStyle() != PatataConfig.DESIGN_SOLID;
        bottomBar.setBackgroundColor(useGlassBottom
                ? Color.TRANSPARENT
                : getThemedColor(Theme.key_windowBackgroundWhite));

        TextView cancelBtn = createFooterButton(context, LocaleController.getString(R.string.PatataDesignStyleCancel), false);
        cancelBtn.setOnClickListener(v -> finishFragment());

        TextView applyBtn = createFooterButton(context, LocaleController.getString(R.string.PatataDesignStyleApply), true);
        applyBtn.setOnClickListener(v -> {
            PatataConfig.setDesignStyle(selectedStyle);
            if (parentLayout != null) {
                parentLayout.rebuildAllFragmentViews(false, false);
            }
            finishFragment();
        });

        bottomBar.addView(cancelBtn, LayoutHelper.createLinear(0, 46, 1f, 0, 0, 6, 0));
        bottomBar.addView(applyBtn, LayoutHelper.createLinear(0, 46, 1f, 6, 0, 0, 0));
        root.addView(bottomBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        syncSelectionUi();
        fragmentView = root;
        return fragmentView;
    }

    private TextView createFooterButton(Context context, String text, boolean primary) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        if (primary) {
            tv.setTextColor(Color.WHITE);
            tv.setBackground(Theme.AdaptiveRipple.filledRect(getThemedColor(Theme.key_featuredStickers_addButton), 12));
        } else {
            tv.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            tv.setBackground(Theme.createRadSelectorDrawable(getThemedColor(Theme.key_listSelector), dp(12), dp(12)));
        }
        return tv;
    }

    private void selectPreviewStyle(int style) {
        if (selectedStyle == style) {
            return;
        }
        selectedStyle = style;
        syncSelectionUi();
    }

    private void syncSelectionUi() {
        if (liquidCard != null) liquidCard.setSelectedState(selectedStyle == PatataConfig.DESIGN_LIQUID_GLASS);
        if (blurCard != null) blurCard.setSelectedState(selectedStyle == PatataConfig.DESIGN_BLUR);
        if (solidCard != null) solidCard.setSelectedState(selectedStyle == PatataConfig.DESIGN_SOLID);
        if (previewView != null) previewView.setPreviewStyle(selectedStyle);
    }

    private final class OptionCard extends LinearLayout {
        private final ImageView checkIcon;
        private final GradientDrawable bg = new GradientDrawable();

        OptionCard(Context context, final int style, String title, String desc) {
            super(context);
            setOrientation(LinearLayout.HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(16), dp(14), dp(16), dp(14));
            bg.setCornerRadius(dp(16));
            setBackground(bg);

            LinearLayout textCol = new LinearLayout(context);
            textCol.setOrientation(LinearLayout.VERTICAL);

            TextView titleView = new TextView(context);
            titleView.setText(title);
            titleView.setTypeface(AndroidUtilities.bold());
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            titleView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));

            TextView descView = new TextView(context);
            descView.setText(desc);
            descView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            descView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
            descView.setPadding(0, dp(3), 0, 0);

            textCol.addView(titleView);
            textCol.addView(descView);
            addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 12, 0));

            checkIcon = new ImageView(context);
            checkIcon.setImageResource(R.drawable.msg_select);
            checkIcon.setColorFilter(getThemedColor(Theme.key_featuredStickers_addButton));
            addView(checkIcon, LayoutHelper.createLinear(24, 24));

            setOnClickListener(v -> selectPreviewStyle(style));
        }

        void setSelectedState(boolean selected) {
            if (org.telegram.messenger.patatagram.glass.PatataGlassConfig.isDesignLiquidGlass()) {
                bg.setColor(org.telegram.ui.Components.liquidglass.PatataLiquidGlassEngine.getNeutralSurfaceColor(
                        Theme.isCurrentThemeDark(),
                        org.telegram.ui.Components.liquidglass.LiquidGlassSurfaceEffect.SurfacePreset.SETTINGS_PANEL,
                        PatataHomeWallpaperManager.getInstance().isWallpaperActive()
                ));
            } else {
                bg.setColor(getThemedColor(Theme.key_windowBackgroundWhite));
            }
            if (selected) {
                bg.setStroke(dp(2), getThemedColor(Theme.key_featuredStickers_addButton));
                checkIcon.setVisibility(View.VISIBLE);
            } else {
                bg.setStroke(dp(1), Theme.multAlpha(getThemedColor(Theme.key_divider), 0.5f));
                checkIcon.setVisibility(View.INVISIBLE);
            }
        }
    }

    /**
     * Vista previa interactiva que renderiza un escenario real con tres implementaciones distintas:
     * - Liquid Glass: RenderNode + LiquidGlassSurfaceEffect (refracción, dispersión y rim specular).
     * - Blur: RenderNode + RenderEffect.createBlurEffect sin refracción.
     * - Color sólido: superficie opaca del tema sin blur ni cristal.
     */
    private final class DesignPreviewView extends FrameLayout {

        private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint backdropPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint rowTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint rowSubPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF cardRect = new RectF();
        private final RectF navRect = new RectF();
        private final RectF pillRect = new RectF();

        private PatataLiquidGlassDrawable activeCardDrawable;
        @Nullable
        private PatataLiquidGlassDrawable activeNavDrawable;

        private int previewStyle = selectedStyle;

        DesignPreviewView(Context context) {
            super(context);
            setWillNotDraw(false);
            setClipToOutline(true);
            setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(20));
                }
            });

            activeCardDrawable = new PatataLiquidGlassDrawable(this, resourceProvider);
            activeNavDrawable = new PatataLiquidGlassDrawable(this, resourceProvider);

            titlePaint.setTypeface(AndroidUtilities.bold());
            titlePaint.setTextSize(dp(15));
            rowTitlePaint.setTypeface(AndroidUtilities.bold());
            rowTitlePaint.setTextSize(dp(13.5f));
            rowSubPaint.setTextSize(dp(11.5f));
        }

        void setPreviewStyle(int style) {
            this.previewStyle = style;
            invalidate();
        }

        private void drawBackdropContent(@NonNull Canvas c, int w, int h) {
            if (PatataHomeWallpaperManager.getInstance().isWallpaperActive()) {
                PatataHomeWallpaperManager.getInstance().drawWallpaper(c, w, h, getThemedColor(Theme.key_windowBackgroundWhite));
            } else {
                backdropPaint.setShader(new LinearGradient(
                        0, 0, w, h,
                        new int[]{0xFF1D4E89, 0xFF7B2CBF, 0xFFE07A5F},
                        null,
                        Shader.TileMode.CLAMP
                ));
                c.drawRect(0, 0, w, h, backdropPaint);
                backdropPaint.setShader(null);
            }

            // Elementos detrás del cristal para evidenciar la refracción y el blur en la vista previa
            accentPaint.setColor(0x66FFFFFF);
            c.drawCircle(w * 0.18f, h * 0.42f, dp(34), accentPaint);
            accentPaint.setColor(0x55FFD166);
            c.drawCircle(w * 0.80f, h * 0.62f, dp(40), accentPaint);
            bubblePaint.setColor(0x882EA6FF);
            c.drawRoundRect(dp(24), dp(52), w - dp(76), dp(82), dp(14), dp(14), bubblePaint);
            bubblePaint.setColor(0x9934C759);
            c.drawRoundRect(dp(76), dp(92), w - dp(24), dp(122), dp(14), dp(14), bubblePaint);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            final int w = getWidth();
            final int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            drawBackdropContent(canvas, w, h);

            final boolean isLiquid = previewStyle == PatataConfig.DESIGN_LIQUID_GLASS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
            final boolean isBlur = previewStyle == PatataConfig.DESIGN_BLUR || (previewStyle == PatataConfig.DESIGN_LIQUID_GLASS && !isLiquid);

            // Encabezado limpio sobre el fondo continuo
            titlePaint.setColor(Color.WHITE);
            titlePaint.setShadowLayer(dp(2), 0, dp(1), 0x66000000);
            canvas.drawText(LocaleController.getString(R.string.PatataDesignStylePreviewHeader), dp(18), dp(28), titlePaint);
            titlePaint.clearShadowLayer();

            // Tarjeta central de contenido (Liquid Glass / Blur / Color sólido)
            cardRect.set(dp(16), dp(64), w - dp(16), h - dp(72));
            drawPreviewSurface(canvas, cardRect, dp(18), activeCardDrawable, isLiquid, isBlur, w, h);

            // Textos nítidos encima de la tarjeta
            rowTitlePaint.setColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            rowSubPaint.setColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
            canvas.drawText(LocaleController.getString(R.string.PatataDesignStylePreviewRow1Title), cardRect.left + dp(16), cardRect.top + dp(28), rowTitlePaint);
            canvas.drawText(LocaleController.getString(R.string.PatataDesignStylePreviewRow1Sub), cardRect.left + dp(16), cardRect.top + dp(46), rowSubPaint);
            canvas.drawText(LocaleController.getString(R.string.PatataDesignStylePreviewRow2Title), cardRect.left + dp(16), cardRect.top + dp(74), rowTitlePaint);
            canvas.drawText(LocaleController.getString(R.string.PatataDesignStylePreviewRow2Sub), cardRect.left + dp(16), cardRect.top + dp(92), rowSubPaint);

            // Barra flotante inferior simulada
            navRect.set(dp(36), h - dp(56), w - dp(36), h - dp(12));
            drawPreviewSurface(canvas, navRect, dp(22), activeNavDrawable, isLiquid, isBlur, w, h);
            pillRect.set(navRect.left + dp(6), navRect.top + dp(5), navRect.left + (navRect.width() / 3f), navRect.bottom - dp(5));
            cardPaint.setColor(Theme.multAlpha(getThemedColor(Theme.key_featuredStickers_addButton), 0.24f));
            canvas.drawRoundRect(pillRect, dp(17), dp(17), cardPaint);
        }

        private void drawPreviewSurface(
                Canvas canvas,
                RectF rect,
                float radius,
                @Nullable PatataLiquidGlassDrawable drawable,
                boolean isLiquid,
                boolean isBlur,
                int sceneW,
                int sceneH
        ) {
            if ((isLiquid || isBlur) && drawable != null && canvas.isHardwareAccelerated()) {
                final int savedStyle = PatataConfig.getDesignStyle();
                // Temporalmente dibujamos con el estilo de previsualización usando el mismo pipeline real
                drawable.getBackdrop().setPrimaryRecorder((c, dw, dh) -> {
                    c.save();
                    c.translate(-rect.left, -rect.top);
                    drawBackdropContent(c, sceneW, sceneH);
                    c.restore();
                });
                drawable.setCornerRadius(radius);
                drawable.setBounds((int) rect.left, (int) rect.top, (int) rect.right, (int) rect.bottom);
                if (previewStyle == savedStyle) {
                    drawable.draw(canvas);
                } else {
                    // Sincronización temporal sin persistir hasta pulsar Aplicar
                    PatataConfig.setDesignStylePreviewOnly(previewStyle);
                    try {
                        drawable.draw(canvas);
                    } finally {
                        PatataConfig.setDesignStylePreviewOnly(savedStyle);
                    }
                }
            } else {
                cardPaint.setColor(getThemedColor(Theme.key_windowBackgroundWhite));
                canvas.drawRoundRect(rect, radius, radius, cardPaint);
            }
        }
    }
}
