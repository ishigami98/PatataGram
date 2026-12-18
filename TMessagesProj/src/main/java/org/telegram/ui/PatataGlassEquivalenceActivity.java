package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.patatagram.PatataHomeWallpaperManager;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.liquidglass.LiquidGlassBar;
import org.telegram.ui.Components.liquidglass.PatataLiquidGlassDrawable;

import java.util.ArrayList;

/**
 * Pantalla de diagnóstico interno (no accesible desde ajustes de usuario final)
 * para comprobar la equivalencia óptica exacta entre LiquidGlassBar, una tarjeta,
 * un panel y un menú Liquid Glass usando exclusivamente el motor aislado (PatataLiquidGlassDrawable).
 */
public class PatataGlassEquivalenceActivity extends BaseFragment {

    private View backdropView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Liquid Glass Equivalence (Internal)");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);

        backdropView = new View(context) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(@NonNull Canvas canvas) {
                final int w = getWidth();
                final int h = getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }
                if (PatataHomeWallpaperManager.getInstance().isWallpaperActive()) {
                    PatataHomeWallpaperManager.getInstance().drawWallpaper(canvas, w, h, Color.BLACK);
                } else {
                    p.setShader(new LinearGradient(
                            0, 0, w, h,
                            new int[]{0xFF0F2027, 0xFF2C5364, 0xFF8E44AD, 0xFFE67E22},
                            null,
                            Shader.TileMode.CLAMP
                    ));
                    canvas.drawRect(0, 0, w, h, p);
                    p.setShader(null);
                }
                p.setColor(0xCCFFFFFF);
                canvas.drawRoundRect(dp(20), dp(40), w - dp(20), dp(90), dp(14), dp(14), p);
                p.setColor(0xCC2EA6FF);
                canvas.drawCircle(w * 0.25f, h * 0.35f, dp(64), p);
                p.setColor(0xCC34C759);
                canvas.drawCircle(w * 0.72f, h * 0.55f, dp(72), p);
                p.setColor(0xCCFF3B30);
                canvas.drawRoundRect(dp(30), h * 0.68f, w - dp(30), h * 0.78f, dp(16), dp(16), p);
            }
        };
        root.addView(backdropView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout stack = new LinearLayout(context);
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.setPadding(dp(16), dp(24), dp(16), dp(16));

        // 1. Tarjeta Liquid Glass
        FrameLayout card = createSampleSurface(context, "Tarjeta Liquid Glass (sKernelSU port)", dp(18));
        stack.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 96, 0, 0, 0, 14));

        // 2. Panel Liquid Glass
        FrameLayout panel = createSampleSurface(context, "Panel Liquid Glass (sKernelSU port)", dp(22));
        stack.addView(panel, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 110, 0, 0, 0, 14));

        // 3. Menú Liquid Glass
        ActionBarPopupWindow.ActionBarPopupWindowLayout menu = new ActionBarPopupWindow.ActionBarPopupWindowLayout(context, resourceProvider);
        PatataLiquidGlassDrawable menuBg = new PatataLiquidGlassDrawable(menu, resourceProvider);
        menuBg.setCornerRadius(dp(16));
        menuBg.setSolidColorKey(Theme.key_actionBarDefaultSubmenuBackground);
        menuBg.getBackdrop().setSourceView(backdropView);
        menu.setBackground(menuBg);

        TextView menuItem = new TextView(context);
        menuItem.setText("Menú Liquid Glass (sKernelSU port)");
        menuItem.setTextColor(getThemedColor(Theme.key_actionBarDefaultSubmenuItem));
        menuItem.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        menuItem.setPadding(dp(16), dp(14), dp(16), dp(14));
        menu.addView(menuItem);
        stack.addView(menu, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        root.addView(stack, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

        // 4. Barra flotante LiquidGlassBar de referencia
        if (LiquidGlassBar.isSupported()) {
            ArrayList<View> dummyTabs = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                TextView t = new TextView(context);
                t.setText("Tab " + (i + 1));
                t.setGravity(Gravity.CENTER);
                t.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
                dummyTabs.add(t);
            }
            final ColorDrawable fallback = new ColorDrawable(getThemedColor(Theme.key_windowBackgroundWhite));
            LiquidGlassBar bar = new LiquidGlassBar(
                    context,
                    () -> backdropView,
                    new LiquidGlassBar.BackgroundProvider() {
                        @Override
                        public Drawable getBackdropBackground() {
                            return fallback;
                        }

                        @Override
                        public int getFallbackBackgroundColor() {
                            return getThemedColor(Theme.key_windowBackgroundWhite);
                        }
                    },
                    dummyTabs.size(),
                    dummyTabs,
                    Theme.isCurrentThemeDark(),
                    idx -> {}
            );
            root.addView(bar, LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    (int) (LiquidGlassBar.BAR_HEIGHT_DP + LiquidGlassBar.PAD_DP * 2),
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL,
                    12, 0, 12, 16
            ));
        }

        fragmentView = root;
        return fragmentView;
    }

    private FrameLayout createSampleSurface(Context context, String label, int radius) {
        FrameLayout box = new FrameLayout(context);
        PatataLiquidGlassDrawable bg = new PatataLiquidGlassDrawable(box, resourceProvider);
        bg.setCornerRadius(radius);
        bg.getBackdrop().setSourceView(backdropView);
        box.setBackground(bg);

        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        box.addView(tv, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.LEFT, 16, 0, 16, 0));
        return box;
    }
}
