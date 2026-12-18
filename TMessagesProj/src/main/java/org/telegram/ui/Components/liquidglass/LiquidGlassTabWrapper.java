package org.telegram.ui.Components.liquidglass;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Renders a host tab view (PatataGram's GlassTabView) centered in its slot without reparenting it.
 */
public final class LiquidGlassTabWrapper extends View {

    @Nullable
    private View stock;

    public LiquidGlassTabWrapper(Context context) {
        super(context);
    }

    public void setStock(@Nullable View stock) {
        if (this.stock != stock) {
            this.stock = stock;
            invalidate();
        }
    }

    @Nullable
    public View getStock() {
        return stock;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (stock == null) {
            return;
        }
        int sw = stock.getWidth();
        int sh = stock.getHeight();
        if (sw <= 0 || sh <= 0) {
            return;
        }
        canvas.save();
        canvas.translate((getWidth() - sw) * 0.5f, (getHeight() - sh) * 0.5f);
        try {
            stock.draw(canvas);
        } catch (Throwable ignored) {
        }
        canvas.restore();
    }
}
