package com.poknik910.launchertv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/** Garisan hujan jatuh dan titisan air meleleh di skrin. Hanya dilukis bila hujan. */
final class HujanView extends View {
    private static final int GARIS = 32;
    private static final int TITIS = 14;
    private final float[] gx = new float[GARIS], gLen = new float[GARIS], gSpeed = new float[GARIS], gOff = new float[GARIS];
    private final int[] gAlpha = new int[GARIS];
    private final float[] tx = new float[TITIS], ty = new float[TITIS], tSize = new float[TITIS], tDur = new float[TITIS], tOff = new float[TITIS];
    private final Paint garis = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titisIsi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titisTepi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean aktif;

    HujanView(Context c) {
        super(c);
        Random r = new Random(7);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < GARIS; i++) {
            gx[i] = r.nextFloat();
            gLen[i] = (24 + r.nextFloat() * 30) * d;
            gSpeed[i] = (550 + r.nextFloat() * 350) * d; // px sesaat
            gOff[i] = r.nextFloat();
            gAlpha[i] = 35 + r.nextInt(45);
        }
        for (int i = 0; i < TITIS; i++) {
            tx[i] = r.nextFloat();
            ty[i] = r.nextFloat() * 0.92f;
            tSize[i] = (2.5f + r.nextFloat() * 3.5f) * d;
            tDur[i] = 5 + r.nextFloat() * 7;
            tOff[i] = r.nextFloat() * 10;
        }
        garis.setStrokeWidth(1.4f * d);
        garis.setStrokeCap(Paint.Cap.ROUND);
        titisIsi.setColor(0x1AFFFFFF);
        titisTepi.setStyle(Paint.Style.STROKE);
        titisTepi.setStrokeWidth(1 * d);
        titisTepi.setColor(0x59FFFFFF);
        setWillNotDraw(false);
    }

    void setAktif(boolean on) {
        if (aktif == on) return;
        aktif = on;
        setVisibility(on ? VISIBLE : GONE);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!aktif) return;
        int w = getWidth(), h = getHeight();
        float t = SystemClock.uptimeMillis() / 1000f;
        canvas.drawColor(0x260A1423);
        for (int i = 0; i < GARIS; i++) {
            float span = h + gLen[i] * 2;
            float y = ((t * gSpeed[i]) + gOff[i] * span) % span - gLen[i];
            float x = gx[i] * w;
            garis.setColor((gAlpha[i] << 24) | 0xCDE1FF);
            canvas.drawLine(x, y, x, y + gLen[i], garis);
        }
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < TITIS; i++) {
            float p = ((t + tOff[i]) % tDur[i]) / tDur[i];
            float alpha = p < 0.15f ? p / 0.15f : 1f - (p - 0.15f) / 0.85f;
            float y = ty[i] * h + p * 90 * d;
            float x = tx[i] * w;
            int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
            titisIsi.setAlpha(Math.round(a * 0.1f));
            titisTepi.setAlpha(Math.round(a * 0.35f));
            canvas.drawOval(x - tSize[i], y - tSize[i] * 1.25f, x + tSize[i], y + tSize[i] * 1.25f, titisIsi);
            canvas.drawOval(x - tSize[i], y - tSize[i] * 1.25f, x + tSize[i], y + tSize[i] * 1.25f, titisTepi);
        }
        postInvalidateOnAnimation();
    }
}
