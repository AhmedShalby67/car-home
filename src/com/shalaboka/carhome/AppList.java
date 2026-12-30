package com.shalaboka.carhome;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Every app, over the home screen: to open one, or to choose one for a shortcut. */
final class AppList extends LinearLayout {
    private static final int COLUMNS = 6;

    private final Look look;
    private final TextView title;
    private List<Apps.App> apps = Collections.emptyList();
    private Consumer<Apps.App> onChosen = app -> {};

    AppList(Context context, Look look, View... actions) {
        super(context);
        this.look = look;
        setOrientation(VERTICAL);
        setBackgroundColor(Look.INK);
        setClickable(true); // taps must not reach the home screen below
        setPadding(look.px(36), look.px(20), look.px(36), 0);
        setLayoutDirection(getResources().getConfiguration().getLayoutDirection());

        LinearLayout top = new LinearLayout(context);
        top.setGravity(Gravity.CENTER_VERTICAL);
        title = look.text("", 32, Look.TEXT, true);
        top.addView(title, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        for (View action : actions) {
            LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, look.px(68));
            params.setMarginStart(look.px(12));
            top.addView(action, params);
        }
        addView(top);

        GridView grid = new GridView(context);
        grid.setNumColumns(COLUMNS);
        grid.setVerticalSpacing(look.px(8));
        grid.setPadding(0, look.px(16), 0, look.px(24));
        grid.setClipToPadding(false);
        grid.setAdapter(tiles);
        grid.setOnItemClickListener((parent, view, position, id) -> onChosen.accept(apps.get(position)));
        addView(grid, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        setVisibility(GONE);
    }

    void show(int titleText, Consumer<Apps.App> onChosen) {
        title.setText(titleText);
        this.onChosen = onChosen;
        setVisibility(VISIBLE);
    }

    void setApps(List<Apps.App> apps) {
        this.apps = apps;
        tiles.notifyDataSetChanged();
    }

    private final BaseAdapter tiles = new BaseAdapter() {
        @Override public int getCount() {
            return apps.size();
        }

        @Override public Object getItem(int position) {
            return apps.get(position);
        }

        @Override public long getItemId(int position) {
            return position;
        }

        @Override public View getView(int position, View reused, ViewGroup parent) {
            LinearLayout tile = reused == null ? look.tile(68, 20) : (LinearLayout) reused;
            tile.setMinimumHeight(look.px(148));
            Apps.App app = apps.get(position);
            Look.fill(tile, app.name, app.icon);
            return tile;
        }
    };
}
