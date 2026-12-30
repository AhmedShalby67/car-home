package com.shalaboka.carhome;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** The car from a 3D model, in one colour: a picture for each angle, from a full turn right to a full turn left. */
final class Car {
    static final int FRAMES = 17;
    static final int[] COLOURS = {0xFFA60812, 0xFFF1F2F3, 0xFFA9B0B6, 0xFF5B636B, 0xFF14171A, 0xFF123F9C, 0xFF4FA9D8,
            0xFF0F6B4A, 0xFF9BBF2E, 0xFFF2B211, 0xFFE8641B, 0xFFC9B58F, 0xFF6B2A3A, 0xFFE58FA8, 0xFF6A4BA3};
    /** In spots.txt: x and y of the corners of the plate, then of the two lamps, as parts of the picture. */
    static final int PLATE = 0, LAMPS = 8, SPOTS = 12;

    final int colour;
    final Bitmap[] frames = new Bitmap[FRAMES];
    final float[][] spots = new float[FRAMES][SPOTS];

    private final Paint picture = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final float[] corners = new float[LAMPS - PLATE];

    /** Slow: never on the main thread. */
    Car(AssetManager assets, int colour) throws IOException {
        this(assets, colour, 0, FRAMES - 1);
    }

    /** With only some of the pictures, to have them sooner. */
    Car(AssetManager assets, int colour, int first, int last) throws IOException {
        this.colour = colour;
        try (BufferedReader lines = new BufferedReader(new InputStreamReader(assets.open("car/spots.txt"), StandardCharsets.US_ASCII))) {
            for (float[] spot : spots) {
                String[] numbers = lines.readLine().split(" ");
                for (int i = 0; i < SPOTS; i++) spot[i] = Float.parseFloat(numbers[i]);
            }
        }
        int[] base = null, paint = null;
        for (int i = first; i <= last; i++) {
            Bitmap frame = read(assets, "car/base_" + i + ".webp"), light = read(assets, "car/paint_" + i + ".webp");
            int width = frame.getWidth(), height = frame.getHeight();
            if (base == null) {
                base = new int[width * height];
                paint = new int[width * height];
            }
            frame.getPixels(base, 0, width, 0, 0, width, height);
            light.getPixels(paint, 0, width, 0, 0, width, height);
            light.recycle();
            for (int at = 0; at < base.length; at++) base[at] = mix(base[at], colour, paint[at] & 0xFF);
            frame.setPixels(base, 0, width, 0, 0, width, height);
            frame.prepareToDraw();
            frames[i] = frame;
        }
    }

    /** With its plate, in a box of the shape of the pictures. */
    void draw(Canvas canvas, int frame, RectF box, Plate plate) {
        canvas.drawBitmap(frames[frame], null, box, picture);
        if (plate.isEmpty()) return;
        for (int i = 0; i < corners.length; i += 2) {
            corners[i] = box.left + spots[frame][PLATE + i] * box.width();
            corners[i + 1] = box.top + spots[frame][PLATE + i + 1] * box.height();
        }
        plate.draw(canvas, corners);
    }

    /** The picture for a bend of the road, from -1 (left) to 1 (right). */
    static int frame(float bend) {
        return Math.round((1 - Math.max(-1, Math.min(1, bend))) * (FRAMES - 1) / 2);
    }

    /** The black car plus the light on its paint, in the colour of the paint. */
    static int mix(int base, int colour, int light) {
        if (light == 0) return base;
        int red = Math.min(255, (base >> 16 & 0xFF) + (colour >> 16 & 0xFF) * light / 255);
        int green = Math.min(255, (base >> 8 & 0xFF) + (colour >> 8 & 0xFF) * light / 255);
        int blue = Math.min(255, (base & 0xFF) + (colour & 0xFF) * light / 255);
        return base & 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static Bitmap read(AssetManager assets, String name) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inMutable = true;
        try (InputStream in = assets.open(name)) {
            Bitmap picture = BitmapFactory.decodeStream(in, null, options);
            if (picture == null) throw new IOException("cannot read " + name);
            return picture;
        }
    }

    static boolean isLight(int colour) {
        return Color.luminance(colour) > 0.4f;
    }
}
