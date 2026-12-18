package org.telegram.ui.Components;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.LinearLayoutManager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AdjustPanLayoutHelper;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BackDrawable;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Business.QuickRepliesController;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;

public abstract class UniversalFragment extends BaseFragment implements org.telegram.messenger.patatagram.PatataHomeWallpaperManager.Listener, org.telegram.messenger.patatagram.PatataConfig.DesignStyleListener {

    public UniversalRecyclerView listView;
    protected final org.telegram.messenger.patatagram.glass.PatataSectionGlassHelper patataSectionGlassHelper =
            new org.telegram.messenger.patatagram.glass.PatataSectionGlassHelper(
                    org.telegram.ui.Components.liquidglass.LiquidGlassSurfaceEffect.SurfacePreset.SETTINGS_PANEL)
                    .setFrostedBlurMode(true);

    @Override
    public boolean onFragmentCreate() {
        org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().addListener(this);
        org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().ensureLoadedAsync();
        org.telegram.messenger.patatagram.PatataConfig.addDesignStyleListener(this);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().removeListener(this);
        org.telegram.messenger.patatagram.PatataConfig.removeDesignStyleListener(this);
        patataSectionGlassHelper.destroy();
        super.onFragmentDestroy();
    }

    @Override
    public void onHomeWallpaperUpdated() {
        patataSectionGlassHelper.invalidateDesign();
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().isWallpaperActive()
                    ? Color.TRANSPARENT
                    : getThemedColor(Theme.key_windowBackgroundGray));
            fragmentView.invalidate();
        }
        if (listView != null) {
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
    }

    @Override
    public void onDesignStyleChanged(int newStyle) {
        patataSectionGlassHelper.invalidateDesign();
        if (fragmentView != null) {
            fragmentView.invalidate();
        }
        if (listView != null) {
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
    }

    protected void applyPatataGlassSections() {
        if (listView == null) {
            return;
        }
        listView.setSections(
                view -> !(view instanceof org.telegram.ui.Cells.TextInfoPrivacyCell
                        || view instanceof org.telegram.ui.Cells.ShadowSectionCell
                        || view instanceof org.telegram.ui.FiltersSetupActivity.HintInnerCell
                        || view instanceof org.telegram.ui.Cells.GraySectionCell
                        || view instanceof org.telegram.ui.Cells.CollapseTextCell)
                        && !java.util.Objects.equals(view.getTag(), RecyclerListView.TAG_NOT_SECTION),
                AndroidUtilities.dp(12),
                AndroidUtilities.dp(16),
                (c, rect, topRadius, bottomRadius, alpha) ->
                        patataSectionGlassHelper.drawSection(c, rect, topRadius, bottomRadius, alpha, listView, resourceProvider),
                false
        );
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonDrawable(new BackDrawable(false));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getTitle());
        actionBar.setAddToContainer(false);
        actionBar.setOccupyStatusBar(true);
        actionBar.setBackgroundColor(Color.TRANSPARENT);
        actionBar.setCastShadows(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout contentView = new SizeNotifierFrameLayout(context) {
            @Override
            protected void dispatchDraw(Canvas canvas) {
                final boolean wallpaperActive = org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().isWallpaperActive();
                if (wallpaperActive) {
                    org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().drawWallpaper(
                            canvas, getMeasuredWidth(), getMeasuredHeight(), getThemedColor(Theme.key_windowBackgroundGray)
                    );
                }
                patataSectionGlassHelper.beginFrame(
                        getMeasuredWidth(), getMeasuredHeight(), getThemedColor(Theme.key_windowBackgroundGray), 0f, 0f
                );
                super.dispatchDraw(canvas);
            }

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(
                    MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(heightMeasureSpec), MeasureSpec.EXACTLY)
                );
            }
        };
        contentView.setBackgroundColor(org.telegram.messenger.patatagram.PatataHomeWallpaperManager.getInstance().isWallpaperActive()
                ? Color.TRANSPARENT
                : Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, this::onLongClick) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
//                applyScrolledPosition();
                super.onMeasure(widthSpec, heightSpec);
            }

            @Override
            protected void onLayout(boolean changed, int l, int t, int r, int b) {
                super.onLayout(changed, l, t, r, b);
                savedScrollPosition = -1;
            }
        };
        listView.setBackgroundColor(Color.TRANSPARENT);
        listView.setClipToPadding(false);
        listView.setPadding(0, AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight() + AndroidUtilities.dp(12), 0, AndroidUtilities.navigationBarHeight);
        applyPatataGlassSections();
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        contentView.addView(actionBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));
        actionBar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or2, ob) -> {
            org.telegram.messenger.patatagram.glass.PatataSectionGlassHelper.applyOverlayActionBarPadding(
                    listView, actionBar, AndroidUtilities.statusBarHeight, listView.getPaddingBottom()
            );
        });
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(contentView, (v, insets) -> {
            final androidx.core.graphics.Insets sys = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            org.telegram.messenger.patatagram.glass.PatataSectionGlassHelper.applyOverlayActionBarPadding(
                    listView, actionBar, sys.top, sys.bottom
            );
            return insets;
        });

        return fragmentView = contentView;
    }

    protected abstract CharSequence getTitle();
    protected abstract void fillItems(ArrayList<UItem> items, UniversalAdapter adapter);
    protected abstract void onClick(UItem item, View view, int position, float x, float y);
    protected abstract boolean onLongClick(UItem item, View view, int position, float x, float y);

    private int savedScrollPosition = -1;
    private int savedScrollOffset;

    public void saveScrollPosition() {
        if (listView != null && listView.getChildCount() > 0) {
            View view = null;
            int position = -1;
            int top = Integer.MAX_VALUE;
            for (int i = 0; i < listView.getChildCount(); i++) {
                int childPosition = listView.getChildAdapterPosition(listView.getChildAt(i));
                View child = listView.getChildAt(i);
                if (childPosition != RecyclerListView.NO_POSITION && child.getTop() < top) {
                    view = child;
                    position = childPosition;
                    top = child.getTop();
                }
            }
            if (view != null) {
                savedScrollPosition = position;
                savedScrollOffset = view.getTop();
                if (savedScrollPosition == 0 && savedScrollOffset > AndroidUtilities.dp(88)) {
                    savedScrollOffset = AndroidUtilities.dp(88);
                }
                listView.layoutManager.scrollToPositionWithOffset(position, view.getTop() - listView.getPaddingTop());
            }
        }
    }

    public void applyScrolledPosition() {
        if (savedScrollPosition >= 0) {
            listView.layoutManager.scrollToPositionWithOffset(savedScrollPosition, savedScrollOffset - listView.getPaddingTop());
        }
    }
}
