package com.craftplay777.ruck;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

// Dibuja el joystick y los FPS encima del juego. No intercepta toques
public class HudView extends View {
    private final InputState input;
    private final Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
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

        c.drawText("RUCK v0.2.2  |  FPS: " + input.fps, 12f * density, 24f * density, text);

        if (input.joyActive) {
            postInvalidateOnAnimation();
        } else {
            postInvalidateDelayed(500);
        }
    }
}
