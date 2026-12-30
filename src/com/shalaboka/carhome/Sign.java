package com.shalaboka.carhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** The speed limit, as the road sign. */
final class Sign extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String limit = "";

    Sign(Context context) {
        super(context);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    }

    void set(int newLimit) {
        limit = String.valueOf(newLimit);
        setContentDescription(getContext().getString(R.string.limit_is, newLimit));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float middle = getWidth() / 2f;
        paint.setColor(Look.RED);
        canvas.drawCircle(middle, middle, middle, paint);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(middle, middle, middle * 0.79f, paint);
        paint.setColor(Color.rgb(17, 17, 17));
        paint.setTextSize(middle * (limit.length() > 2 ? 0.8f : 1));
        canvas.drawText(limit, middle, middle - (paint.ascent() + paint.descent()) / 2, paint);
    }
}
