package org.telegram.messenger.patatagram.glass;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Build;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.messenger.patatagram.PatataHomeWallpaperManager;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.liquidglass.LiquidGlassSurfaceEffect;
import org.telegram.ui.Components.liquidglass.PatataLiquidGlassDrawable;

import java.util.ArrayList;

/**
 * Helper aislado (sin dependencia de blur3 de Telegram) para renderizar los recuadros de sección
 * en ContactsActivity, ProfileActivity y SettingsActivity usando PatataLiquidGlassDrawable
 * con su SurfacePreset correspondiente (CONTENT_FROST / FROSTED_CHROME).
 */
public final class PatataSectionGlassHelper {

    private static final int MAX_POOL_SIZE = 24;

    private final ArrayList<PatataLiquidGlassDrawable> drawablePool = new ArrayList<>();
    @NonNull
    private final LiquidGlassSurfaceEffect.SurfacePreset surfacePreset;

    private int poolCursor;
    private float lastSectionTop = Float.MAX_VALUE;
    private int lastWidth;
    private int lastHeight;
    private int lastFallbackColor;
    private float lastMotionX;
    private float lastMotionY;
    private boolean frostedBlurMode;

    public PatataSectionGlassHelper(@Nullable LiquidGlassSurfaceEffect.SurfacePreset preset) {
        this.surfacePreset = preset != null ? preset : LiquidGlassSurfaceEffect.SurfacePreset.SETTINGS_PANEL;
    }

    public PatataSectionGlassHelper setFrostedBlurMode(boolean frostedBlurMode) {
        this.frostedBlurMode = frostedBlurMode;
        return this;
    }

    public void beginFrame(int width, int height, int fallbackBgColor, float motionX, float motionY) {
        poolCursor = 0;
        lastSectionTop = Float.MAX_VALUE;
        lastWidth = width;
        lastHeight = height;
        lastFallbackColor = fallbackBgColor;
        lastMotionX = motionX;
        lastMotionY = motionY;
    }

    public void drawSection(
            @NonNull Canvas canvas,
            @NonNull RectF rect,
            float topRadius,
            float bottomRadius,
            float alpha,
            @NonNull View listView,
            @Nullable Theme.ResourcesProvider resourcesProvider
    ) {
        if (alpha <= 0f || rect.width() <= 0f || rect.height() <= 0f) {
            return;
        }
        if (!PatataGlassConfig.isDesignLiquidGlass()
                || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || !canvas.isHardwareAccelerated()) {
            RecyclerListView.drawBackgroundRect(canvas, rect, topRadius, bottomRadius, alpha, resourcesProvider);
            return;
        }

        // Durante el scroll del RecyclerView, contentView.dispatchDraw puede no ejecutarse en cada frame.
        // Detectamos el inicio de una nueva pasada de dibujo cuando rect.top retrocede respecto al anterior.
        if (rect.top <= lastSectionTop + 0.5f) {
            poolCursor = 0;
        }
        lastSectionTop = rect.top;

        final int effectiveW = lastWidth > 0 ? lastWidth : Math.max(listView.getMeasuredWidth(), canvas.getWidth());
        final int effectiveH = lastHeight > 0 ? lastHeight : Math.max(listView.getMeasuredHeight(), canvas.getHeight());
        final int effectiveBg = lastFallbackColor != 0
                ? lastFallbackColor
                : Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider);

        final int slot = poolCursor % MAX_POOL_SIZE;
        poolCursor++;

        PatataLiquidGlassDrawable drawable;
        if (slot < drawablePool.size()) {
            drawable = drawablePool.get(slot);
        } else {
            drawable = new PatataLiquidGlassDrawable(null, resourcesProvider);
            drawable.setShadowEnabled(false);
            drawablePool.add(drawable);
        }

        final float offsetX = listView.getLeft() + listView.getTranslationX() + rect.left;
        final float offsetY = listView.getTop() + listView.getTranslationY() + rect.top;
        final float mx = lastMotionX;
        final float my = lastMotionY;

        drawable.setResourcesProvider(resourcesProvider);
        drawable.setSurfacePreset(surfacePreset);
        drawable.setFrostedBlurMode(frostedBlurMode);
        drawable.getBackdrop().setPrimaryRecorder((c, dw, dh) -> {
            c.save();
            c.translate(-offsetX, -offsetY);
            if (PatataHomeWallpaperManager.getInstance().isWallpaperActive()) {
                PatataHomeWallpaperManager.getInstance().drawWallpaper(c, effectiveW, effectiveH, effectiveBg, mx, my);
            } else {
                c.drawColor(effectiveBg);
            }
            c.restore();
        });
        drawable.setCornerRadii(topRadius, topRadius, bottomRadius, bottomRadius);
        drawable.setBounds((int) rect.left, (int) rect.top, (int) rect.right, (int) rect.bottom);
        drawable.setAlpha(Math.max(0, Math.min(255, (int) (255 * alpha))));
        drawable.draw(canvas);
    }

    public void updateColors() {
        for (int i = 0; i < drawablePool.size(); i++) {
            drawablePool.get(i).invalidateSelf();
        }
    }

    public void invalidateDesign() {
        drawablePool.clear();
        poolCursor = 0;
        lastSectionTop = Float.MAX_VALUE;
    }

    public void destroy() {
        drawablePool.clear();
        poolCursor = 0;
        lastSectionTop = Float.MAX_VALUE;
    }

    /**
     * Adjunta de forma reutilizable el fondo global de PatataGram, ActionBar transparente sin solapamiento
     * por insets y tarjetas CONTENT_FROST a cualquier pantalla de ajustes nativa basada en BaseFragment.
     */
    @NonNull
    public static PatataSectionGlassHelper attachToSettingsScreen(
            @NonNull org.telegram.ui.ActionBar.BaseFragment fragment,
            @NonNull android.widget.FrameLayout rootContainer,
            @NonNull RecyclerListView listView,
            @NonNull org.telegram.ui.ActionBar.ActionBar actionBar,
            boolean topPaddingInSections
    ) {
        final PatataSectionGlassHelper helper = new PatataSectionGlassHelper(
                LiquidGlassSurfaceEffect.SurfacePreset.SETTINGS_PANEL
        ).setFrostedBlurMode(true);

        final Theme.ResourcesProvider rp = fragment.getResourceProvider();
        final int fallbackBg = Theme.getColor(Theme.key_windowBackgroundGray, rp);
        rootContainer.setBackground(PatataHomeWallpaperManager.getInstance().createDrawable(fallbackBg, null, rp));

        actionBar.setAddToContainer(false);
        actionBar.setOccupyStatusBar(true);
        actionBar.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        actionBar.setBackground(null);
        actionBar.setCastShadows(false);
        if (actionBar.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) actionBar.getParent()).removeView(actionBar);
        }
        rootContainer.addView(actionBar, org.telegram.ui.Components.LayoutHelper.createFrame(
                org.telegram.ui.Components.LayoutHelper.MATCH_PARENT,
                org.telegram.ui.Components.LayoutHelper.WRAP_CONTENT,
                android.view.Gravity.TOP
        ));

        listView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        listView.setClipToPadding(false);
        listView.setSections(
                view -> !(view instanceof org.telegram.ui.Cells.TextInfoPrivacyCell
                        || view instanceof org.telegram.ui.Cells.ShadowSectionCell
                        || view instanceof org.telegram.ui.FiltersSetupActivity.HintInnerCell
                        || view instanceof org.telegram.ui.Cells.GraySectionCell
                        || view instanceof org.telegram.ui.Cells.CollapseTextCell)
                        && !java.util.Objects.equals(view.getTag(), RecyclerListView.TAG_NOT_SECTION),
                org.telegram.messenger.AndroidUtilities.dp(12),
                org.telegram.messenger.AndroidUtilities.dp(16),
                (c, rect, topRadius, bottomRadius, alpha) ->
                        helper.drawSection(c, rect, topRadius, bottomRadius, alpha, listView, rp),
                topPaddingInSections
        );

        final Runnable updatePadding = () -> applyOverlayActionBarPadding(listView, actionBar, org.telegram.messenger.AndroidUtilities.statusBarHeight, Math.max(listView.getPaddingBottom(), org.telegram.messenger.AndroidUtilities.navigationBarHeight));
        actionBar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or2, ob) -> updatePadding.run());
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(rootContainer, (v, insets) -> {
            final androidx.core.graphics.Insets sys = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            applyOverlayActionBarPadding(listView, actionBar, sys.top, sys.bottom);
            return insets;
        });
        updatePadding.run();

        rootContainer.getViewTreeObserver().addOnPreDrawListener(() -> {
            helper.beginFrame(
                    rootContainer.getMeasuredWidth(),
                    rootContainer.getMeasuredHeight(),
                    Theme.getColor(Theme.key_windowBackgroundGray, rp),
                    0f, 0f
            );
            return true;
        });

        final PatataHomeWallpaperManager.Listener wpListener = () -> {
            helper.invalidateDesign();
            rootContainer.invalidate();
            listView.invalidateItemDecorations();
            listView.invalidate();
        };
        final PatataConfig.DesignStyleListener styleListener = newStyle -> {
            helper.invalidateDesign();
            rootContainer.invalidate();
            listView.invalidateItemDecorations();
            listView.invalidate();
        };
        rootContainer.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
                PatataHomeWallpaperManager.getInstance().addListener(wpListener);
                org.telegram.messenger.patatagram.PatataConfig.addDesignStyleListener(styleListener);
                helper.invalidateDesign();
                rootContainer.invalidate();
                listView.invalidate();
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                PatataHomeWallpaperManager.getInstance().removeListener(wpListener);
                org.telegram.messenger.patatagram.PatataConfig.removeDesignStyleListener(styleListener);
                helper.destroy();
            }
        });

        return helper;
    }

    public static void applyOverlayActionBarPadding(
            @NonNull RecyclerListView listView,
            @NonNull org.telegram.ui.ActionBar.ActionBar actionBar,
            int statusBarTop,
            int bottomPad
    ) {
        final int resolvedTop = actionBar.getMeasuredHeight() > 0
                ? actionBar.getMeasuredHeight()
                : (statusBarTop > 0 ? statusBarTop : org.telegram.messenger.AndroidUtilities.statusBarHeight)
                    + org.telegram.ui.ActionBar.ActionBar.getCurrentActionBarHeight();
        final int topPad = resolvedTop + org.telegram.messenger.AndroidUtilities.dp(12);
        final int finalBottom = Math.max(bottomPad, org.telegram.messenger.AndroidUtilities.navigationBarHeight);
        final boolean wasAtTop = listView.computeVerticalScrollOffset() <= 0;
        if (listView.getPaddingTop() != topPad || listView.getPaddingBottom() != finalBottom) {
            listView.setPadding(listView.getPaddingLeft(), topPad, listView.getPaddingRight(), finalBottom);
            if (wasAtTop && listView.getLayoutManager() instanceof androidx.recyclerview.widget.LinearLayoutManager) {
                ((androidx.recyclerview.widget.LinearLayoutManager) listView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
            }
        }
    }

    public static void reapplyOverlayActionBarPaddingIfNeeded(
            @Nullable android.view.View rootView,
            @Nullable org.telegram.ui.ActionBar.ActionBar actionBar,
            int statusBarTop,
            int bottomPad
    ) {
        if (!(rootView instanceof android.view.ViewGroup) || actionBar == null || actionBar.shouldAddToContainer() || actionBar.getParent() != rootView) {
            return;
        }
        final android.view.ViewGroup group = (android.view.ViewGroup) rootView;
        for (int i = 0; i < group.getChildCount(); i++) {
            final android.view.View child = group.getChildAt(i);
            if (child instanceof RecyclerListView && ((RecyclerListView) child).hasSections()) {
                applyOverlayActionBarPadding((RecyclerListView) child, actionBar, statusBarTop, bottomPad);
            }
        }
    }

    @Nullable
    public static android.view.View resolveSafeCrossWindowBackdropSource(@Nullable android.view.View hostView) {
        if (hostView == null) {
            return null;
        }
        final android.app.Activity activity = org.telegram.messenger.AndroidUtilities.findActivity(hostView.getContext());
        if (activity instanceof org.telegram.ui.LaunchActivity) {
            final org.telegram.ui.ActionBar.INavigationLayout layout = ((org.telegram.ui.LaunchActivity) activity).getActionBarLayout();
            final org.telegram.ui.ActionBar.BaseFragment lastFragment = layout != null ? layout.getLastFragment() : null;
            if (lastFragment != null) {
                final android.view.View fragView = lastFragment.getFragmentView();
                if (fragView != null && fragView != hostView && fragView.isAttachedToWindow()
                        && fragView.getMeasuredWidth() > 0 && fragView.getMeasuredHeight() > 0
                        && !isDescendantOf(hostView, fragView) && !isDescendantOf(fragView, hostView)) {
                    return fragView;
                }
            }
        }
        return null;
    }

    private static boolean isDescendantOf(@NonNull android.view.View view, @NonNull android.view.View potentialAncestor) {
        android.view.ViewParent parent = view.getParent();
        while (parent != null) {
            if (parent == potentialAncestor) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }

    public static void propagateGlobalWallpaperIfEligible(
            @NonNull org.telegram.ui.ActionBar.BaseFragment fragment,
            @Nullable android.view.View fragmentView
    ) {
        if (!(fragmentView instanceof android.view.ViewGroup)
                || fragment instanceof org.telegram.ui.ChatActivity
                || fragment instanceof org.telegram.ui.DialogsActivity) {
            return;
        }
        final android.graphics.drawable.Drawable bg = fragmentView.getBackground();
        if (!(bg instanceof android.graphics.drawable.ColorDrawable)) {
            return;
        }
        final Theme.ResourcesProvider rp = fragment.getResourceProvider();
        final int grayColor = Theme.getColor(Theme.key_windowBackgroundGray, rp);
        final int whiteColor = Theme.getColor(Theme.key_windowBackgroundWhite, rp);
        final int currentColor = ((android.graphics.drawable.ColorDrawable) bg).getColor();
        if (currentColor != grayColor && currentColor != whiteColor) {
            return;
        }
        final android.view.ViewGroup group = (android.view.ViewGroup) fragmentView;
        fragmentView.setBackground(PatataHomeWallpaperManager.getInstance().createDrawable(currentColor, null, rp));
        final PatataHomeWallpaperManager.Listener wpListener = () -> {
            fragmentView.invalidate();
            for (int i = 0; i < group.getChildCount(); i++) {
                final android.view.View child = group.getChildAt(i);
                if (child instanceof RecyclerListView) {
                    ((RecyclerListView) child).invalidateItemDecorations();
                    child.invalidate();
                } else if (child instanceof org.telegram.ui.Components.SectionsScrollView) {
                    child.invalidate();
                }
            }
        };
        fragmentView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
                PatataHomeWallpaperManager.getInstance().addListener(wpListener);
                v.invalidate();
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                PatataHomeWallpaperManager.getInstance().removeListener(wpListener);
            }
        });
        if (fragmentView.isAttachedToWindow()) {
            PatataHomeWallpaperManager.getInstance().addListener(wpListener);
            fragmentView.invalidate();
        }
    }
}
