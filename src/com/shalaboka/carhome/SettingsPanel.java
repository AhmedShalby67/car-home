package com.shalaboka.carhome;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The settings, over the home screen: one row for each, with its button. */
final class SettingsPanel extends LinearLayout {
    private final Look look;
    private final LinearLayout rows;

    SettingsPanel(Context context, Look look) {
        super(context);
        this.look = look;
        setOrientation(VERTICAL);
        setBackgroundColor(Look.INK);
        setClickable(true); // taps must not reach the home screen below
        setPadding(look.px(36), look.px(20), look.px(36), 0);
        setLayoutDirection(getResources().getConfiguration().getLayoutDirection());

        LinearLayout top = new LinearLayout(context);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(look.text(context.getString(R.string.settings), 32, Look.TEXT, true), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        top.addView(look.button(context.getString(R.string.close), tapped -> setVisibility(GONE)), new LayoutParams(LayoutParams.WRAP_CONTENT, look.px(68)));
        addView(top);

        rows = new LinearLayout(context);
        rows.setOrientation(VERTICAL);
        rows.setPadding(0, look.px(12), 0, look.px(24));
        ScrollView scroll = new ScrollView(context);
        scroll.addView(rows);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        setVisibility(GONE);
    }

    SettingsPanel note(String text) {
        TextView note = look.text(text, 18, Look.MUTED, false);
        note.setPadding(0, look.px(22), 0, 0);
        rows.addView(note);
        return this;
    }

    SettingsPanel row(String name, int button, Runnable action) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = look.text(name, 26, Look.TEXT, false);
        row.addView(label, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        TextView press = look.button(getContext().getString(button), tapped -> action.run());
        press.setContentDescription(name + ", " + press.getText());
        row.addView(press, new LayoutParams(look.px(260), look.px(76)));
        LayoutParams below = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        below.topMargin = look.px(16);
        rows.addView(row, below);
        return this;
    }
}
