package com.shalaboka.carhome;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/** A long Sharjah number plate: the code, the emirate, the number. The number is typed on the head unit and stays there. */
final class Plate {
    /** Millimetres of the real plate. */
    private static final float WIDTH = 550, HEIGHT = 110;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final String code, number;

    Plate(String code, String number) {
        this.code = code;
        this.number = number;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
    }

    boolean isEmpty() {
        return number.isEmpty();
    }

    void draw(Canvas canvas, float centreX, float top, float width) {
        canvas.save();
        canvas.translate(centreX - width / 2, top);
        canvas.scale(width / WIDTH, width / WIDTH);
        paint.setColor(Color.BLACK);
        box.set(0, 0, WIDTH, HEIGHT);
        canvas.drawRoundRect(box, 8, 8, paint);
        paint.setColor(Color.WHITE);
        box.inset(6, 6);
        canvas.drawRoundRect(box, 5, 5, paint);
        paint.setColor(Color.BLACK);
        text(canvas, code, 50, 88, 92, 74);
        text(canvas, "الشارقة", 168, 44, 44, 140);
        text(canvas, "U.A.E   ا.ع.م", 168, 68, 23, 140);
        text(canvas, "SHARJAH", 168, 94, 25, 140);
        text(canvas, number, 396, 91, 104, 290);
        canvas.restore();
    }

    /** Narrowed when it is wider than its place. */
    private void text(Canvas canvas, String text, float x, float baseline, float size, float widest) {
        paint.setTextScaleX(1);
        paint.setTextSize(size);
        float width = paint.measureText(text);
        if (width > widest) paint.setTextScaleX(widest / width);
        canvas.drawText(text, x, baseline, paint);
    }
}
