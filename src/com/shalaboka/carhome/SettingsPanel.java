package com.shalaboka.carhome;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The settings, over the home screen: the choices on the driver's side, the car with its colours beside them. */
final class SettingsPanel extends LinearLayout {
    interface Actions {
        void switchLanguage();
        void paint(int colour);
        void askPlate();
        void chooseHome();
        void openOldHome();
        void checkUpdate();
    }

    private static final int CARD = Color.rgb(17, 28, 37), LINE = Color.argb(28, 255, 255, 255), SWATCHES_A_ROW = 8;
    private static final long FADE_MS = 180;

    private final Look look;
    private final Actions actions;
    private final CarStage stage;
    private final GridLayout swatches;
    private final ImageView plateValue;
    private final TextView plateEmpty;

    SettingsPanel(Context context, Look look, Actions actions) {
        super(context);
        this.look = look;
        this.actions = actions;
        int direction = getResources().getConfiguration().getLayoutDirection();
        setOrientation(VERTICAL);
        setBackgroundColor(Look.INK);
        setClickable(true); // taps must not reach the home screen below
        setPadding(look.px(36), look.px(20), look.px(36), look.px(28));

        LinearLayout top = new LinearLayout(context);
        top.setLayoutDirection(direction);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(look.text(context.getString(R.string.settings), 38, Look.TEXT, true), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        TextView close = look.button(context.getString(R.string.close), tapped -> setVisibility(GONE));
        close.setBackground(look.pressable(CARD, 34));
        top.addView(close, new LayoutParams(LayoutParams.WRAP_CONTENT, look.px(68)));
        addView(top);

        plateValue = new ImageView(context);
        plateEmpty = look.text(context.getString(R.string.write), 23, Look.GLOW, true);
        LinearLayout list = list(direction);
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(list);

        stage = new CarStage(context);
        swatches = new GridLayout(context);
        swatches.setColumnCount(SWATCHES_A_ROW);
        swatches.setLayoutDirection(direction);

        LinearLayout sides = new LinearLayout(context);
        sides.setLayoutDirection(LAYOUT_DIRECTION_LTR); // the driver sits on the left, whatever the language
        sides.addView(scroll, new LayoutParams(look.px(556), LayoutParams.MATCH_PARENT));
        LayoutParams beside = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1);
        beside.leftMargin = look.px(24);
        sides.addView(garage(), beside);
        LayoutParams below = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1);
        below.topMargin = look.px(16);
        addView(sides, below);
        setVisibility(GONE);
    }

    void open() {
        setAlpha(0);
        setVisibility(VISIBLE);
        animate().alpha(1).setDuration(FADE_MS);
    }

    void setCar(Car car) {
        stage.setCar(car);
    }

    void setPlate(Plate plate) {
        stage.setPlate(plate);
        plateValue.setImageBitmap(plate.picture());
        plateValue.setVisibility(plate.isEmpty() ? GONE : VISIBLE);
        plateEmpty.setVisibility(plate.isEmpty() ? VISIBLE : GONE);
    }

    /** Marks the chosen colour. */
    void setColour(int chosen) {
        swatches.removeAllViews();
        for (int colour : Car.COLOURS) {
            boolean isChosen = colour == chosen;
            TextView swatch = look.text(isChosen ? "✓" : "", 28, Car.isLight(colour) ? Look.INK : Look.TEXT, true);
            swatch.setGravity(Gravity.CENTER);
            swatch.setBackground(swatch(colour, isChosen));
            swatch.setSelected(isChosen);
            swatch.setContentDescription(getContext().getString(R.string.colour) + " " + (swatches.getChildCount() + 1));
            swatch.setOnClickListener(tapped -> actions.paint(colour));
            GridLayout.LayoutParams size = new GridLayout.LayoutParams();
            size.width = look.px(70);
            size.height = look.px(70);
            swatches.addView(swatch, size);
        }
    }

    /** Round, with a ring around the chosen one. */
    private Drawable swatch(int colour, boolean isChosen) {
        GradientDrawable ring = new GradientDrawable(), paint = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setStroke(look.px(3), isChosen ? Look.GLOW : Color.TRANSPARENT);
        paint.setShape(GradientDrawable.OVAL);
        paint.setColor(colour);
        paint.setStroke(look.px(1.5f), Color.argb(70, 255, 255, 255)); // black is seen on a dark card
        return new LayerDrawable(new Drawable[]{new InsetDrawable(ring, look.px(3)), new InsetDrawable(paint, look.px(9))});
    }

    private View garage() {
        LinearLayout garage = new LinearLayout(getContext());
        garage.setOrientation(VERTICAL);
        garage.setGravity(Gravity.CENTER_HORIZONTAL);
        garage.setBackground(look.plate(CARD, 28));
        garage.setPadding(look.px(14), look.px(8), look.px(14), look.px(16));
        garage.addView(stage, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        garage.addView(swatches, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        return garage;
    }

    private LinearLayout list(int direction) {
        Context context = getContext();
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(VERTICAL);
        list.setLayoutDirection(direction);

        LinearLayout plate = new LinearLayout(context);
        plate.addView(plateValue, new LayoutParams(look.px(170), look.px(34)));
        plate.addView(plateEmpty);
        LinearLayout first = card(list);
        first.addView(row(R.drawable.ic_language, context.getString(R.string.language), null, languages(), null));
        line(first);
        first.addView(row(R.drawable.ic_plate, context.getString(R.string.plate), null, plate, actions::askPlate));

        LinearLayout second = card(list);
        second.addView(row(R.drawable.ic_house, context.getString(R.string.home_settings), context.getString(R.string.home_hint), null, actions::chooseHome));
        line(second);
        second.addView(row(R.drawable.ic_factory, context.getString(R.string.old_home), context.getString(R.string.old_home_hint), null, actions::openOldHome));

        LinearLayout third = card(list);
        third.addView(row(R.drawable.ic_update, context.getString(R.string.check),
                context.getString(R.string.version, Updater.installedName(context)), null, actions::checkUpdate));

        TextView credit = look.text(context.getString(R.string.credit), 16, Look.MUTED, false);
        credit.setPadding(look.px(8), 0, look.px(8), 0);
        list.addView(credit);
        return list;
    }

    private LinearLayout card(LinearLayout list) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(VERTICAL);
        card.setBackground(look.plate(CARD, 28));
        card.setClipToOutline(true); // a press stays inside the round corners
        LayoutParams below = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        below.bottomMargin = look.px(14);
        list.addView(card, below);
        return card;
    }

    private void line(LinearLayout card) {
        View line = new View(getContext());
        line.setBackgroundColor(LINE);
        LayoutParams thin = new LayoutParams(LayoutParams.MATCH_PARENT, Math.max(1, look.px(1)));
        thin.setMarginStart(look.px(88));
        card.addView(line, thin);
    }

    /** An icon, a name with an optional hint, an optional value; the whole row is the button when it has an action. */
    private View row(int icon, String name, String hint, View value, Runnable action) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(look.px(20), 0, look.px(20), 0);
        row.setMinimumHeight(look.px(90));
        ImageView sign = new ImageView(getContext());
        sign.setImageResource(icon);
        sign.setBackground(look.plate(Color.rgb(31, 50, 64), 16));
        sign.setPadding(look.px(11), look.px(11), look.px(11), look.px(11));
        row.addView(sign, new LayoutParams(look.px(52), look.px(52)));

        LinearLayout words = new LinearLayout(getContext());
        words.setOrientation(VERTICAL);
        words.addView(look.text(name, 25, Look.TEXT, true));
        if (hint != null) words.addView(look.text(hint, 18, Look.MUTED, false));
        LayoutParams middle = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        middle.setMarginStart(look.px(16));
        row.addView(words, middle);
        if (value != null) row.addView(value);
        if (action == null) return row;

        ImageView next = new ImageView(getContext());
        next.setImageResource(R.drawable.ic_next);
        LayoutParams end = new LayoutParams(look.px(28), look.px(28));
        end.setMarginStart(look.px(8));
        row.addView(next, end);
        row.setBackground(look.pressable(CARD, 0));
        row.setContentDescription(hint == null ? name : name + ", " + hint);
        row.setOnClickListener(tapped -> action.run());
        return row;
    }

    private View languages() {
        LinearLayout both = new LinearLayout(getContext());
        both.setBackground(look.plate(Look.INK, 20));
        both.setPadding(look.px(5), look.px(5), look.px(5), look.px(5));
        boolean isArabic = Language.isArabic(getContext());
        both.addView(language("العربية", isArabic));
        both.addView(language("English", !isArabic));
        return both;
    }

    private View language(String name, boolean isChosen) {
        TextView language = look.button(name, isChosen ? null : tapped -> actions.switchLanguage());
        language.setPadding(0, 0, 0, 0);
        language.setBackground(isChosen ? look.plate(Look.GLOW, 16) : look.pressable(Look.INK, 16));
        language.setTextColor(isChosen ? Look.INK : Look.TEXT);
        language.setSelected(isChosen);
        language.setLayoutParams(new LayoutParams(look.px(124), look.px(58)));
        return language;
    }
}
