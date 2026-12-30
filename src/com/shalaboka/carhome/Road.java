package com.shalaboka.carhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** The car seen from behind, on a road that passes at the speed of the car. Drawn as 1280x720 and scaled. */
final class Road extends View {
    /** Where the car is, for the touch area over it. */
    static final RectF CAR = new RectF(393, 217, 887, 587);

    private static final float CENTRE = 640, HORIZON = 98, TOP = Horizon.GROUND, BOTTOM = 720, HALF_WIDTH = 0.594f;
    /** Depth is 1 at the bottom of the screen; one unit is about 4 m. */
    private static final float METRES = 4, PERIOD = 3, DASH = 1.1f, FAR = (BOTTOM - HORIZON) / (TOP - HORIZON);
    private static final float SIDE_LANE = 2.1f, SIDE_LINE = 0.035f, EDGE_LINE = 0.045f;
    private static final long FRAME_MS = 33, LONGEST_FRAME_MS = 100, BRAKE_MS = 1_200;
    private static final float BRAKE_KMH = 4;
    /** In a sharp turn: how far the end of the road moves aside, how the car leans, and how fast both follow. */
    private static final float BEND_PX = 330, LEAN_DEGREES = 3, FOLLOW = 0.07f, STILL = 0.004f;
    private static final int CURVE_STEPS = 16;

    private final Paint road = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint moving = new Paint(Paint.ANTI_ALIAS_FLAG), picture = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint brake = new Paint(Paint.ANTI_ALIAS_FLAG), beam = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] corners = new float[8];
    private final Horizon horizon;
    private final Path shape = new Path();
    private Car car;
    private Plate plate = new Plate("", "");
    private int speed;
    private float heading;
    private float bend;
    private float wantedBend;
    private float travelled;
    private long lastFrame;
    private long brakeUntil;

    Road(Context context) {
        super(context);
        horizon = new Horizon(context);
        beam.setShader(new LinearGradient(0, TOP, 0, 440, 0x00FFF1C4, 0x80FFF1C4, Shader.TileMode.CLAMP));
        road.setShader(new LinearGradient(0, TOP, 0, BOTTOM, new int[]{0x001F303C, Color.rgb(33, 51, 63), Color.rgb(23, 38, 48)},
                new float[]{0, 0.35f, 1}, Shader.TileMode.CLAMP));
        edge.setShader(new LinearGradient(0, TOP, 0, BOTTOM, 0x0049C7FF, Look.GLOW, Shader.TileMode.CLAMP));
        shadow.setShader(new RadialGradient(0, 0, 100, new int[]{0xE0000000, 0xC0000000, 0x00000000}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
        brake.setShader(new RadialGradient(0, 0, 70, 0xDDFF3B30, 0x00FF3B30, Shader.TileMode.CLAMP));
    }

    void setCar(Car newCar) {
        car = newCar;
        invalidate();
    }

    void setPlate(Plate newPlate) {
        plate = newPlate;
        invalidate();
    }

    void setSun(Sun now) {
        horizon.set(now);
        invalidate();
    }

    void setPlace(String emirate) {
        horizon.setPlace(emirate);
        invalidate();
    }

    /** Where the car points, in degrees, and how much the road bends (-1 to 1). */
    void setCourse(float newHeading, float newBend) {
        heading = newHeading;
        wantedBend = newBend;
        invalidate();
    }

    void setSpeed(int shown) {
        int now = Math.max(0, shown);
        if (shown != Speed.UNKNOWN && speed - now >= BRAKE_KMH) brakeUntil = SystemClock.uptimeMillis() + BRAKE_MS;
        speed = now;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        long passed = Math.min(LONGEST_FRAME_MS, now - lastFrame);
        lastFrame = now;
        travelled = (travelled + speed / 3.6f / METRES * passed / 1000f) % (PERIOD * 2);

        bend += (wantedBend - bend) * FOLLOW;
        if (Math.abs(wantedBend - bend) < STILL) bend = wantedBend;

        // Fills the whole view, whatever its shape; the drawing itself stays in the middle.
        canvas.drawColor(Look.INK);
        float scale = Math.max(getWidth() / 1280f, getHeight() / 720f);
        canvas.translate(getWidth() / 2f - CENTRE * scale, getHeight() - BOTTOM * scale);
        canvas.scale(scale, scale);
        horizon.draw(canvas, heading, bend);
        strip(canvas, -1, 1, FAR, 1, road);
        for (float at = -travelled; at < FAR; at += PERIOD) {
            float near = Math.max(1, at), far = Math.min(FAR, at + DASH);
            if (far <= near) continue;
            int clear = Math.round(255 * (1 - near / FAR));
            moving.setColor(Color.argb(clear / 12, 255, 255, 255));
            strip(canvas, -1, 1, far, near, moving);
            moving.setColor(Color.argb(clear / 3, 255, 255, 255));
            strip(canvas, -SIDE_LANE - SIDE_LINE, -SIDE_LANE + SIDE_LINE, far, near, moving);
            strip(canvas, SIDE_LANE - SIDE_LINE, SIDE_LANE + SIDE_LINE, far, near, moving);
        }
        strip(canvas, -1 - EDGE_LINE, -1 + EDGE_LINE, FAR, 1, edge);
        strip(canvas, 1 - EDGE_LINE, 1 + EDGE_LINE, FAR, 1, edge);

        beam.setAlpha(Math.round(255 * horizon.darkness()));
        strip(canvas, -0.8f, 0.8f, FAR, 1.9f, beam);

        boolean isBraking = now < brakeUntil;
        if (car != null) drawCar(canvas, isBraking);
        if (speed > 0 || isBraking || bend != wantedBend || horizon.isFading()) postInvalidateDelayed(FRAME_MS);
    }

    private void drawCar(Canvas canvas, boolean isBraking) {
        canvas.save();
        canvas.translate(CENTRE, 548);
        canvas.scale(2.15f, 0.3f);
        canvas.drawCircle(0, 0, 100, shadow);
        canvas.restore();

        int frame = Car.frame(bend);
        float[] spots = car.spots[frame];
        canvas.save();
        canvas.rotate(-bend * LEAN_DEGREES, CENTRE, CAR.bottom);
        canvas.drawBitmap(car.frames[frame], null, CAR, picture);
        for (int i = 0; i < corners.length; i += 2) {
            corners[i] = onCarX(spots[Car.PLATE + i]);
            corners[i + 1] = onCarY(spots[Car.PLATE + i + 1]);
        }
        if (!plate.isEmpty()) plate.draw(canvas, corners);
        for (int i = Car.LAMPS; isBraking && i < Car.SPOTS; i += 2) {
            canvas.save();
            canvas.translate(onCarX(spots[i]), onCarY(spots[i + 1]));
            canvas.drawCircle(0, 0, 70, brake);
            canvas.restore();
        }
        canvas.restore();
    }

    private static float onCarX(float part) {
        return CAR.left + part * CAR.width();
    }

    private static float onCarY(float part) {
        return CAR.top + part * CAR.height();
    }

    /** A piece of road from one depth to another, between two sides (-1 and 1 are the edges of the lane). */
    private void strip(Canvas canvas, float left, float right, float far, float near, Paint paint) {
        float farY = HORIZON + (BOTTOM - HORIZON) / far, nearY = HORIZON + (BOTTOM - HORIZON) / near;
        int steps = bend == 0 ? 1 : CURVE_STEPS;
        shape.rewind();
        for (int i = 0; i <= steps; i++) edgePoint(left, farY + (nearY - farY) * i / steps, i == 0);
        for (int i = steps; i >= 0; i--) edgePoint(right, farY + (nearY - farY) * i / steps, false);
        shape.close();
        canvas.drawPath(shape, paint);
    }

    private void edgePoint(float side, float y, boolean isFirst) {
        float away = ((BOTTOM - HORIZON) / (y - HORIZON) - 1) / (FAR - 1);
        float x = CENTRE + side * HALF_WIDTH * (y - HORIZON) + bend * BEND_PX * away * away;
        if (isFirst) shape.moveTo(x, y);
        else shape.lineTo(x, y);
    }
}
