package com.oppsbooster;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    static final int BLACK = 0xFF000000;
    static final int WHITE = 0xFFFFFFFF;
    static final int PINK = 0xFFFF2E88;
    static final int GREY = 0xFF5E5E5E;

    static final String[] MODES = {"LITE", "BALANCED", "EXTREME"};
    // Placeholders: none of these do anything yet (UI only)
    static final String[] OPTIONS = {"FPS BOOST", "MEMORY FREE", "CPU LOCK", "NETWORK", "DND MODE", "COOLING"};
    static final boolean[] ON = {true, true, false, false, false, false};

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(BLACK);
        getWindow().setNavigationBarColor(BLACK);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BLACK);

        TextView mark = tv(this, "OPPS BOOSTER", 10, GREY, 0.6f, "sans-serif-light");
        mark.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = dp(48);
        root.addView(mark, mp);

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(48));
        bp.topMargin = dp(20);
        root.addView(new ModeBar(this), bp);

        root.addView(new BoostView(this), new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(20), 0, dp(20), dp(32));
        for (int r = 0; r < 3; r++) {
            LinearLayout line = new LinearLayout(this);
            for (int c = 0; c < 2; c++) {
                int i = r * 2 + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(64), 1f);
                lp.setMargins(dp(6), dp(6), dp(6), dp(6));
                line.addView(new OptionTile(this, OPTIONS[i], ON[i]), lp);
            }
            grid.addView(line, new LinearLayout.LayoutParams(-1, -2));
        }
        root.addView(grid, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    static TextView tv(Context c, String s, float sp, int color, float spacing, String font) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setLetterSpacing(spacing);
        t.setSingleLine(true);
        t.setTypeface(Typeface.create(font, Typeface.NORMAL));
        return t;
    }

    // ---------------------------------------------------------------
    // Mode bar: three words, a glowing pink line slides under the active one

    static class ModeBar extends View {
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ArgbEvaluator ev = new ArgbEvaluator();
        private final float d;
        private int sel = 2;
        private float pos = 2f;

        ModeBar(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setTextSize(12 * d);
            txt.setLetterSpacing(0.35f);
            txt.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            bar.setStrokeCap(Paint.Cap.ROUND);
            bar.setColor(PINK);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_UP) {
                int i = Math.max(0, Math.min(2, (int) (e.getX() / (getWidth() / 3f))));
                if (i != sel) {
                    sel = i;
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    ValueAnimator a = ValueAnimator.ofFloat(pos, i);
                    a.setDuration(260);
                    a.setInterpolator(new DecelerateInterpolator());
                    a.addUpdateListener(an -> {
                        pos = (float) an.getAnimatedValue();
                        invalidate();
                    });
                    a.start();
                }
                performClick();
            }
            return true;
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), base = getHeight() / 2f;
            for (int i = 0; i < 3; i++) {
                float t = Math.max(0f, 1f - Math.abs(pos - i));
                txt.setColor((int) ev.evaluate(t, GREY, WHITE));
                c.drawText(MODES[i], w * (i + 0.5f) / 3f, base, txt);
            }
            float x = w * (pos + 0.5f) / 3f, y = base + 16 * d;
            bar.setStrokeWidth(9 * d);
            bar.setAlpha(45);
            c.drawLine(x - 10 * d, y, x + 10 * d, y, bar);
            bar.setStrokeWidth(2 * d);
            bar.setAlpha(255);
            c.drawLine(x - 10 * d, y, x + 10 * d, y, bar);
        }
    }

    // ---------------------------------------------------------------
    // Option tile: dark card, pink hairline + pink "ON" when enabled

    static class OptionTile extends LinearLayout {
        private boolean on;
        private final float d;
        private final GradientDrawable bg = new GradientDrawable();
        private final TextView name, state;

        OptionTile(Context c, String n, boolean on) {
            super(c);
            this.on = on;
            d = c.getResources().getDisplayMetrics().density;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding((int) (18 * d), 0, (int) (18 * d), 0);
            bg.setCornerRadius(18 * d);
            setBackground(bg);

            name = tv(c, n, 11, WHITE, 0.2f, "sans-serif-light");
            state = tv(c, "", 9, GREY, 0.4f, "sans-serif-medium");
            addView(name);
            addView(state);
            apply();

            setOnClickListener(v -> {
                this.on = !this.on;
                apply();
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                animate().scaleX(0.95f).scaleY(0.95f).setDuration(70)
                        .withEndAction(() -> animate().scaleX(1f).scaleY(1f).setDuration(140).start())
                        .start();
            });
        }

        private void apply() {
            bg.setColor(on ? 0xFF14070E : 0xFF0A0A0A);
            bg.setStroke(Math.max(1, Math.round(1.2f * d)), on ? PINK : 0xFF1C1C1C);
            name.setTextColor(on ? WHITE : GREY);
            state.setText(on ? "ON" : "OFF");
            state.setTextColor(on ? PINK : 0xFF3A3A3A);
        }
    }

    // ---------------------------------------------------------------
    // The ring: breathing glow when idle, glowing arc + bright head when boosting

    static class BoostView extends View {
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pulseRing = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final float d;

        private float progress = 0f; // 0..1
        private float breath = 0f;   // 0..1 looping
        private float r;
        private int state = 0;       // 0 idle, 1 boosting, 2 done
        private ValueAnimator breathAnim;

        BoostView(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;

            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(1.2f * d);
            ring.setColor(0xFF2E2E2E);

            pulseRing.setStyle(Paint.Style.STROKE);
            pulseRing.setStrokeWidth(1f * d);
            pulseRing.setColor(PINK);

            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setColor(PINK);

            big.setTextAlign(Paint.Align.CENTER);
            big.setLetterSpacing(0.3f);
            big.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));

            small.setTextAlign(Paint.Align.CENTER);
            small.setTextSize(10 * d);
            small.setLetterSpacing(0.5f);
            small.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));

            setOnClickListener(v -> start());
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            r = Math.min(w, h) * 0.36f;
            glow.setShader(new RadialGradient(w / 2f, h / 2f, r * 2.1f,
                    new int[]{0x40FF2E88, 0x00FF2E88}, null, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            breathAnim = ValueAnimator.ofFloat(0f, 1f);
            breathAnim.setDuration(3200);
            breathAnim.setRepeatCount(ValueAnimator.INFINITE);
            breathAnim.setInterpolator(new LinearInterpolator());
            breathAnim.addUpdateListener(an -> {
                breath = (float) an.getAnimatedValue();
                invalidate();
            });
            breathAnim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (breathAnim != null) breathAnim.cancel();
            super.onDetachedFromWindow();
        }

        private void start() {
            if (state == 1) return;
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            state = 1;
            progress = 0f;

            ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
            a.setDuration(2600);
            a.setInterpolator(new DecelerateInterpolator(1.2f));
            a.addUpdateListener(an -> progress = (float) an.getAnimatedValue());
            a.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    progress = 1f;
                    state = 2;
                }
            });
            a.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float pulse = (float) (0.5 + 0.5 * Math.sin(breath * 2 * Math.PI));

            // ambient glow
            glow.setAlpha(state == 0 ? (int) (110 + 110 * pulse) : 255);
            c.drawCircle(cx, cy, r * 2.1f, glow);

            // expanding rings (idle + done)
            if (state != 1) {
                for (int k = 0; k < 2; k++) {
                    float t = (breath + k * 0.5f) % 1f;
                    pulseRing.setAlpha((int) ((1f - t) * 70));
                    c.drawCircle(cx, cy, r * (1f + 0.22f * t), pulseRing);
                }
            }

            c.drawCircle(cx, cy, r, ring);

            // arc with fake glow (three strokes) + bright head
            if (state != 0) {
                box.set(cx - r, cy - r, cx + r, cy + r);
                float sweep = 360f * progress;
                arc.setStrokeWidth(16 * d); arc.setAlpha(28);
                c.drawArc(box, -90, sweep, false, arc);
                arc.setStrokeWidth(8 * d); arc.setAlpha(60);
                c.drawArc(box, -90, sweep, false, arc);
                arc.setStrokeWidth(2.5f * d); arc.setAlpha(255);
                c.drawArc(box, -90, sweep, false, arc);

                if (state == 1) {
                    double a = Math.toRadians(-90 + sweep);
                    float hx = cx + (float) (r * Math.cos(a));
                    float hy = cy + (float) (r * Math.sin(a));
                    dot.setColor(PINK); dot.setAlpha(90);
                    c.drawCircle(hx, hy, 11 * d, dot);
                    dot.setColor(WHITE);
                    c.drawCircle(hx, hy, 3.5f * d, dot);
                }
            }

            // center text
            String main = "BOOST";
            big.setColor(WHITE);
            big.setTextSize(34 * d);
            if (state == 1) {
                main = String.valueOf((int) (progress * 100));
                big.setTextSize(60 * d);
            } else if (state == 2) {
                main = "DONE";
                big.setColor(PINK);
            }
            c.drawText(main, cx, cy + big.getTextSize() * 0.32f, big);

            if (state == 1) {
                small.setColor(PINK);
                c.drawText("BOOSTING", cx, cy + r * 0.5f, small);
            } else if (state == 2) {
                small.setColor(0xFF777777);
                c.drawText("READY TO PLAY", cx, cy + r * 0.5f, small);
            }
        }
    }
}
