package com.shalaboka.carhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

import java.util.Random;

/** Everything beyond the road: the sky of this moment, the sun where it really stands, and the emirate's landmarks. */
final class Horizon {
    static final float GROUND = 190;
    private static final float WIDTH = 1280, CENTRE = WIDTH / 2;
    private static final int LEFT = 320, RIGHT = 960, HIGH = 41;
    private static final float ACROSS_PX = 9, UP_PX = 7, SUN = 30, GLOW = 190;
    private static final int STARS = 70;
    private static final long FADE_MS = 1_500;

    private final Context context;
    private final Paint sky = new Paint(), ground = new Paint(), sun = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(), city = new Paint(), star = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] stars = new float[STARS * 3];
    private Palette palette;
    private Sun position;
    private String place = "";
    private Drawable landmarks;
    private Drawable previous;
    private long changedAt;

    Horizon(Context context) {
        this.context = context;
        Random random = new Random(7); // the same sky every night
        for (int i = 0; i < stars.length; i += 3) {
            stars[i] = random.nextFloat() * WIDTH;
            stars[i + 1] = random.nextFloat() * (GROUND - 40);
            stars[i + 2] = 0.8f + random.nextFloat() * 1.3f;
        }
        glow.setShader(new RadialGradient(0, 0, GLOW, 0x99FFC27A, 0x00FFC27A, Shader.TileMode.CLAMP));
        city.setShader(new RadialGradient(0, 0, 360, 0x66FFB45E, 0x00FFB45E, Shader.TileMode.CLAMP));
        set(Sun.at(0, 0, 0));
    }

    void set(Sun now) {
        position = now;
        palette = new Palette(now.altitude);
        if (landmarks != null) landmarks.setTint(palette.buildings);
        sky.setShader(new LinearGradient(0, 0, 0, GROUND, new int[]{palette.top, palette.middle, palette.horizon},
                new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
        ground.setShader(new LinearGradient(0, GROUND, 0, 520, palette.far, palette.near, Shader.TileMode.CLAMP));
        sun.setColor(Palette.blend(0xFFFFD08A, 0xFFFFF6DC, Palette.clamp(now.altitude / 15)));
    }

    void setPlace(String emirate) {
        if (emirate.equals(place)) return;
        place = emirate;
        previous = landmarks;
        landmarks = context.getDrawable(drawable(emirate)).mutate();
        landmarks.setBounds(LEFT, HIGH, RIGHT, (int) GROUND + 1);
        landmarks.setTint(palette.buildings);
        changedAt = SystemClock.uptimeMillis();
    }

    private static int drawable(String emirate) {
        switch (emirate) {
            case "abudhabi": return R.drawable.sky_abudhabi;
            case "dubai": return R.drawable.sky_dubai;
            case "sharjah": return R.drawable.sky_sharjah;
            case "ajman":
            case "ummalquwain": return R.drawable.sky_ajman;
            case "rasalkhaimah": return R.drawable.sky_rasalkhaimah;
            case "fujairah": return R.drawable.sky_fujairah;
            default: return R.drawable.sky_desert;
        }
    }

    float darkness() {
        return palette.darkness;
    }

    boolean isFading() {
        return SystemClock.uptimeMillis() - changedAt < FADE_MS;
    }

    /** The heading of the car, so that the sun is ahead only when the car drives towards it. */
    void draw(Canvas canvas, float heading, float bend) {
        canvas.drawRect(0, 0, WIDTH, GROUND + 1, sky);
        int starlight = Math.round(220 * Palette.clamp(palette.darkness * 2 - 1));
        star.setColor(Color.argb(starlight, 255, 255, 255));
        if (starlight > 0) for (int i = 0; i < stars.length; i += 3) canvas.drawCircle(stars[i], stars[i + 1], stars[i + 2], star);
        drawSun(canvas, heading);

        float shift = -bend * 70;
        city.setAlpha(Math.round(255 * palette.darkness));
        at(canvas, CENTRE + shift, GROUND, 360, city);
        canvas.save();
        canvas.translate(shift, 0);
        float fade = Palette.clamp((SystemClock.uptimeMillis() - changedAt) / (float) FADE_MS);
        if (fade < 1) drawLandmarks(canvas, previous, 1 - fade);
        drawLandmarks(canvas, landmarks, fade);
        canvas.restore();
        canvas.drawRect(0, GROUND, WIDTH, 720, ground);
    }

    private void drawSun(Canvas canvas, float heading) {
        float x = CENTRE + Turn.difference(heading, position.azimuth) * ACROSS_PX;
        float y = GROUND - position.altitude * UP_PX;
        if (y > GROUND + GLOW || y < -GLOW || x < -GLOW || x > WIDTH + GLOW) return;
        at(canvas, x, y, GLOW, glow);
        canvas.drawCircle(x, y, SUN, sun);
    }

    private static void at(Canvas canvas, float x, float y, float radius, Paint paint) {
        canvas.save();
        canvas.translate(x, y);
        canvas.drawCircle(0, 0, radius, paint);
        canvas.restore();
    }

    private void drawLandmarks(Canvas canvas, Drawable drawing, float visible) {
        if (drawing == null) return;
        drawing.setAlpha(Math.round(255 * visible));
        drawing.draw(canvas);
    }
}
