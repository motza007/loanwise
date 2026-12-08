package com.pmdeveloper.loanwise;

import android.content.Context;
import android.graphics.*;
import android.view.View;

public final class LoanViews {
    private LoanViews() {}

    public static final class AuroraView extends View {
        private final Paint p1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int cBg, c1, c2, c3;
        public AuroraView(Context ctx, SatinTheme th) { super(ctx); applyTheme(th); }
        public void applyTheme(SatinTheme th) { cBg = th.surfaceBg; c1 = th.orb1; c2 = th.orb2; c3 = th.orb3; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            c.drawColor(cBg);
            float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
            p1.setShader(new RadialGradient(w * 0.14f, h * 0.12f, w * 0.65f, c1, 0, Shader.TileMode.CLAMP));
            p2.setShader(new RadialGradient(w * 0.88f, h * 0.36f, w * 0.62f, c2, 0, Shader.TileMode.CLAMP));
            p3.setShader(new RadialGradient(w * 0.48f, h * 0.88f, w * 0.56f, c3, 0, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p1); c.drawRect(0, 0, w, h, p2); c.drawRect(0, 0, w, h, p3);
        }
    }

    public static final class LoanSplitBar extends View {
        private float princFrac = 0.65f, savedFrac = 0.15f;
        private int accent = 0xFF9F1239;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        public LoanSplitBar(Context ctx, SatinTheme th) { super(ctx); this.accent = th.accentStart; }
        public void setSplit(double principal, double netInterest, double savedInterest) {
            double tot = Math.max(1.0, principal + netInterest + savedInterest);
            princFrac = (float) (principal / tot);
            savedFrac = (float) (savedInterest / tot);
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
            float r = h * 0.5f;
            float x1 = w * princFrac;
            float x2 = x1 + w * (1f - princFrac - savedFrac);
            p.setColor(0xFF0F766E); c.drawRoundRect(0, 0, Math.max(x1, 4), h, r, r, p);
            p.setColor(accent); c.drawRect(x1, 0, Math.max(x1, x2), h, p);
            p.setColor(0xFF22C55E); c.drawRoundRect(Math.max(x2 - r, 0), 0, w, h, r, r, p);
        }
    }
}
