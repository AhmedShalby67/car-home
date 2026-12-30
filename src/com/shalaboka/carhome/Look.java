package com.shalaboka.carhome;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Colours and sizes. Sizes are pixels of a 1280x720 screen, scaled, as head units report odd densities. */
final class Look {
    static final int RAISED = Color.rgb(20, 34, 45), GLOW = Color.rgb(73, 199, 255), INK = Color.rgb(8, 15, 21);
    static final int RED = Color.rgb(216, 35, 42);
    static final int TEXT = Color.rgb(242, 246, 248), MUTED = Color.rgb(152, 175, 188);

    private final Context context;
    private final float scale;

    Look(Context context) {
        this.context = context;
        DisplayMetrics screen = context.getResources().getDisplayMetrics();
        scale = Math.min(screen.widthPixels / 1280f, screen.heightPixels / 720f);
    }

    int px(float design) {
        return Math.round(design * scale);
    }

    TextView text(String value, float size, int color, boolean isStrong) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextColor(color);
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        text.setTypeface(Typeface.create(isStrong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return text;
    }

    Drawable pressable(int color, float radius) {
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(90, 255, 255, 255)), plate(color, radius), plate(Color.WHITE, radius));
    }

    Drawable plate(int color, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(px(radius));
        return shape;
    }

    /** Keeps light text readable on a bright sky. */
    void shade(TextView text) {
        text.setShadowLayer(px(8), 0, px(2), Color.argb(130, 0, 0, 0));
    }

    TextView button(String label, View.OnClickListener onClick) {
        TextView button = text(label, 23, TEXT, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(px(26), 0, px(26), 0);
        button.setBackground(pressable(RAISED, 16));
        button.setOnClickListener(onClick);
        return button;
    }

    /** An icon over its name; {@link #fill} sets both. */
    LinearLayout tile(float icon, float name) {
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.addView(new ImageView(context), new LinearLayout.LayoutParams(px(icon), px(icon)));
        TextView label = text("", name, TEXT, false);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine();
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(px(6), px(6), px(6), 0);
        tile.addView(label, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return tile;
    }

    static void fill(LinearLayout tile, String name, Drawable icon) {
        ((ImageView) tile.getChildAt(0)).setImageDrawable(icon);
        ((TextView) tile.getChildAt(1)).setText(name);
        tile.setContentDescription(name);
    }
}
