package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import org.telegram.margelet.MargyYou;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Выбор цветов Material You, как в настройках обоев андроида: первый кружок —
 * цвета обоев телефона, дальше готовые цвета. Каждый кружок показывает три
 * тона своей палитры.
 */
@SuppressLint("ViewConstructor")
public class MargySeedPicker extends HorizontalScrollView {

    /** 0 — цвета обоев, остальное — сид палитры. */
    private static final int[] SEEDS = {0, 0xFF8DD1B0, 0xFF6750A4, 0xFF4285F4, 0xFF00897B, 0xFF43A047, 0xFFFBC02D,
            0xFFFB8C00, 0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF6D4C41, 0xFF546E7A};

    public MargySeedPicker(Context context, Runnable picked) {
        super(context);
        setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(context);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        for (int seed : SEEDS) {
            final Swatch swatch = new Swatch(context, seed);
            swatch.setOnClickListener(v -> {
                if (MargyYou.seed() != seed) {
                    MargyYou.setSeed(seed);
                    if (picked != null) picked.run();
                }
            });
            row.addView(swatch, LayoutHelper.createLinear(56, 56, 4, 0, 4, 0));
        }
        addView(row);
        // после выбора экран пересобирается: ставим карусель туда же, где была
        post(() -> scrollTo(savedScroll, 0));
    }

    /** Где стояла карусель: переживает пересборку экрана после смены цвета. */
    private static int savedScroll;

    @Override
    protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        savedScroll = l;
    }

    private static class Swatch extends View {
        private final int seed;
        private final int[] colors;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        Swatch(Context context, int seed) {
            super(context);
            this.seed = seed;
            this.colors = MargyYou.swatch(seed);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float cx = getWidth() / 2f, cy = getHeight() / 2f;
            final boolean selected = MargyYou.seed() == seed;
            final float r = dp(selected ? 20 : 24);
            rect.set(cx - r, cy - r, cx + r, cy + r);
            // верх основным, низ пополам вторичным и третичным
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(colors[0]);
            canvas.drawArc(rect, 180, 180, true, paint);
            paint.setColor(colors[1]);
            canvas.drawArc(rect, 90, 90, true, paint);
            paint.setColor(colors[2]);
            canvas.drawArc(rect, 0, 90, true, paint);
            if (selected) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2));
                paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                canvas.drawCircle(cx, cy, dp(25), paint);
            }
            if (seed == 0) {
                // кружок «из обоев»: маленькая точка в середине
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                canvas.drawCircle(cx, cy, dp(5), paint);
            }
        }
    }
}
