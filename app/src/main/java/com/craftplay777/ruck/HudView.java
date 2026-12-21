package com.craftplay777.ruck;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

// Dibuja el joystick, los FPS, la zona y el minimapa encima del juego. No intercepta toques
public class HudView extends View {
    private final InputState input;
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mapBg = new Paint();
    private final Paint mapAve = new Paint();
    private final Paint mapCity = new Paint();
    private final Paint mapBarrio = new Paint();
    private final Paint mapGreen = new Paint();
    private final Paint mapStadium = new Paint();
    private final Paint mapCancha = new Paint();
    private final Paint mapChurch = new Paint();
    private final Paint mapGray = new Paint();
    private final Paint mapMe = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;

    public HudView(Context context, InputState input) {
        super(context);
        this.input = input;
        density = context.getResources().getDisplayMetrics().density;

        base.setColor(Color.argb(60, 255, 255, 255));
        ring.setColor(Color.argb(140, 255, 255, 255));
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(2f * density);
        knob.setColor(Color.argb(150, 255, 255, 255));
        text.setColor(Color.WHITE);
        text.setTextSize(14f * density);
        text.setShadowLayer(3f, 1f, 1f, Color.BLACK);

        mapBg.setColor(Color.argb(190, 40, 40, 44));
        mapAve.setColor(Color.argb(220, 70, 70, 78));
        mapCity.setColor(Color.argb(230, 150, 160, 185));
        mapBarrio.setColor(Color.argb(230, 190, 160, 110));
        mapGreen.setColor(Color.argb(240, 90, 170, 80));
        mapStadium.setColor(Color.argb(240, 70, 130, 220));
        mapCancha.setColor(Color.argb(240, 220, 120, 60));
        mapChurch.setColor(Color.argb(240, 235, 235, 235));
        mapGray.setColor(Color.argb(230, 120, 120, 128));
        mapMe.setColor(Color.rgb(255, 60, 40));
        mapMe.setStrokeWidth(2f * density);
    }

    @Override
    protected void onDraw(Canvas c) {
        float r = input.joyRadius;
        if (input.joyActive) {
            c.drawCircle(input.joyCx, input.joyCy, r, base);
            c.drawCircle(input.joyCx, input.joyCy, r, ring);
            c.drawCircle(input.joyKx, input.joyKy, r * 0.45f, knob);
        } else {
            float cx = r * 1.7f;
            float cy = getHeight() - r * 1.7f;
            c.drawCircle(cx, cy, r, ring);
        }

        c.drawText("RUCK v0.7 beta  |  FPS: " + input.fps + (input.texOn ? "" : "  (sin texturas)"), 12f * density, 24f * density, text);
        c.drawText("Recha\u00f1a - " + zoneName(input.px), 12f * density, 44f * density, text);
        drawMap(c);

        if (input.joyActive) {
            postInvalidateOnAnimation();
        } else {
            postInvalidateDelayed(250);
        }
    }

    private static String zoneName(float x) {
        if (x < -CityWorld.AVE_HALF) return "Centro";
        if (x <= CityWorld.AVE_HALF) return "Avenida";
        return "Barrio";
    }

    // Minimapa con el norte arriba
    private void drawMap(Canvas c) {
        float mw = 150f * density;
        float totalX = CityWorld.MAX_X - CityWorld.MIN_X;
        float totalZ = CityWorld.MAX_Z - CityWorld.MIN_Z;
        float mh = mw * totalZ / totalX;
        float left = getWidth() - mw - 10f * density;
        float top = 10f * density;
        float sx = mw / totalX, sz = mh / totalZ;

        c.drawRect(left, top, left + mw, top + mh, mapBg);
        c.drawRect(left + (-CityWorld.AVE_HALF - CityWorld.MIN_X) * sx, top,
                left + (CityWorld.AVE_HALF - CityWorld.MIN_X) * sx, top + mh, mapAve);

        for (int col = 0; col < CityWorld.COLS; col++) {
            if (col == CityWorld.AVENUE_COL) continue;
            boolean city = col < CityWorld.AVENUE_COL;
            float x0 = CityWorld.colX0(col), x1 = CityWorld.colX1(col);
            float bx0 = city ? x0 + CityWorld.ROAD : x0;
            float bx1 = city ? x1 : x0 + CityWorld.BLOCK;
            for (int row = 0; row < CityWorld.ROWS - 1; row++) {
                float bz0 = CityWorld.rowZ0(row) + CityWorld.ROAD;
                float bz1 = CityWorld.rowZ1(row);
                Paint paint = city ? mapCity : mapBarrio;
                int type = CityWorld.blockType(col, row);
                if (type == CityWorld.T_PLAZA || type == CityWorld.T_PARK) paint = mapGreen;
                else if (type == CityWorld.T_STADIUM) paint = mapStadium;
                else if (type == CityWorld.T_CANCHA) paint = mapCancha;
                else if (type == CityWorld.T_CHURCH) paint = mapChurch;
                else if (type == CityWorld.T_PARKING || type == CityWorld.T_CONCRETE) paint = mapGray;
                c.drawRect(left + (bx0 - CityWorld.MIN_X) * sx, top + (bz0 - CityWorld.MIN_Z) * sz,
                        left + (bx1 - CityWorld.MIN_X) * sx, top + (bz1 - CityWorld.MIN_Z) * sz, paint);
            }
        }

        float mx = left + (input.px - CityWorld.MIN_X) * sx;
        float mz = top + (input.pz - CityWorld.MIN_Z) * sz;
        float h = input.ph;
        c.drawCircle(mx, mz, 3f * density, mapMe);
        c.drawLine(mx, mz, mx + (float) Math.sin(h) * 10f * density,
                mz - (float) Math.cos(h) * 10f * density, mapMe);
    }
}
