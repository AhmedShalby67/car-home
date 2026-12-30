package com.shalaboka.carhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** The car standing in a studio light, a little turned, to show its colour and plate. */
final class CarStage extends View {
    /** Of the pictures of the car: turned to the left. */
    static final int FRAME = 14;
    /** The picture of the car is 4:3 with air around it; the wheels stand at this part of its height. */
    private static final float SHAPE = 4 / 3f, WHEELS = 0.9f;

    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG), shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private Car car;
    private Plate plate = new Plate("", "");

    CarStage(Context context) {
        super(context);
        light.setShader(new RadialGradient(0, 0, 100, 0xFF4A6A7E, 0x004A6A7E, Shader.TileMode.CLAMP));
        shadow.setShader(new RadialGradient(0, 0, 100, new int[]{0xD0000000, 0xA0000000, 0x00000000}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
    }

    void setCar(Car newCar) {
        car = newCar;
        invalidate();
    }

    void setPlate(Plate newPlate) {
        plate = newPlate;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = Math.min(getWidth(), getHeight() * SHAPE), height = width / SHAPE;
        box.set(0, 0, width, height);
        box.offset((getWidth() - width) / 2, (getHeight() - height) / 2);
        glow(canvas, getHeight() / 2f, getWidth() / 2f, getHeight() / 2f, light);
        if (car == null) return;
        glow(canvas, box.top + height * WHEELS, width * 0.46f, height * 0.1f, shadow);
        car.draw(canvas, FRAME, box, plate);
    }

    private void glow(Canvas canvas, float y, float halfWidth, float halfHeight, Paint paint) {
        canvas.save();
        canvas.translate(box.centerX(), y);
        canvas.scale(halfWidth / 100, halfHeight / 100);
        canvas.drawCircle(0, 0, 100, paint);
        canvas.restore();
    }
}
