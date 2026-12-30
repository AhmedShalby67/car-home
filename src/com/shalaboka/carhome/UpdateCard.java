package com.shalaboka.carhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;

/** Looks for a new version as soon as the head unit is online, and offers it on the home screen. */
final class UpdateCard extends LinearLayout {
    /** Retries soon: right after a start the clock can still be wrong, and then no web site is trusted. */
    private static final long RETRY_MS = 60_000, CHECK_EVERY_MS = 6 * 3_600_000, LATER_MS = 8 * 3_600_000;
    /** Nothing to read or press while driving. */
    private static final int MOVING_KMH = 10;

    // Static, so they outlive a change of language. Times are since the start of the head unit.
    private static Updater.Version found;
    private static Network lastNetwork;
    private static long nextCheck, hiddenUntil;
    private static boolean isChecking, isInstalling;

    private final Activity screen;
    private final TextView title, notes, install;
    private boolean isOnline;

    UpdateCard(Activity screen, Look look) {
        super(screen);
        this.screen = screen;
        setOrientation(VERTICAL);
        setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
        setBackground(look.plate(Look.INK, 22));
        setClickable(true); // taps must not reach the road below
        setPadding(look.px(26), look.px(18), look.px(26), look.px(20));
        title = look.text("", 28, Look.TEXT, true);
        addView(title);
        notes = look.text("", 21, Look.MUTED, false);
        notes.setMaxLines(3);
        notes.setEllipsize(TextUtils.TruncateAt.END);
        addView(notes);

        LinearLayout buttons = new LinearLayout(screen);
        install = look.button("", tapped -> install());
        install.setTextColor(Look.INK);
        install.setBackground(look.pressable(Look.GLOW, 16));
        buttons.addView(install, new LayoutParams(0, look.px(72), 1));
        LayoutParams beside = new LayoutParams(0, look.px(72), 1);
        beside.setMarginStart(look.px(12));
        buttons.addView(look.button(screen.getString(R.string.later), tapped -> {
            hiddenUntil = SystemClock.elapsedRealtime() + LATER_MS;
            setVisibility(GONE);
        }), beside);
        LayoutParams below = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        below.topMargin = look.px(14);
        addView(buttons, below);
        setVisibility(GONE);
    }

    void start() {
        screen.getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(network, new Handler(Looper.getMainLooper()));
    }

    void stop() {
        screen.getSystemService(ConnectivityManager.class).unregisterNetworkCallback(network);
        isOnline = false;
    }

    private final ConnectivityManager.NetworkCallback network = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network now) {
            isOnline = true;
            if (!now.equals(lastNetwork)) nextCheck = 0; // connected anew, not only back on this screen
            lastNetwork = now;
        }

        @Override public void onLost(Network gone) {
            isOnline = false;
        }
    };

    /** Every second while the home screen shows. */
    void tick(int speed) {
        long now = SystemClock.elapsedRealtime();
        if (isOnline && !isChecking && !isInstalling && now >= nextCheck) check();
        boolean isShown = found != null && now >= hiddenUntil && speed < MOVING_KMH;
        setVisibility(isShown ? VISIBLE : GONE);
        if (!isShown) return;
        title.setText(screen.getString(R.string.update_ready, found.name));
        String news = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? found.arabic : found.english;
        notes.setText(news);
        notes.setVisibility(news.isEmpty() ? GONE : VISIBLE);
        install.setText(isInstalling ? R.string.downloading : R.string.update);
        install.setEnabled(!isInstalling);
    }

    private void check() {
        isChecking = true;
        nextCheck = SystemClock.elapsedRealtime() + RETRY_MS;
        new Thread(() -> {
            try {
                Updater.Version newer = Updater.find(screen);
                screen.runOnUiThread(() -> {
                    found = newer;
                    nextCheck = SystemClock.elapsedRealtime() + CHECK_EVERY_MS;
                    isChecking = false;
                });
            } catch (IOException | RuntimeException failed) {
                Log.w("CarHome", "Could not look for a new version", failed);
                screen.runOnUiThread(() -> isChecking = false);
            }
        }, "check").start();
    }

    private void install() {
        if (isInstalling || asksToInstall()) return;
        isInstalling = true;
        install.setText(R.string.downloading);
        install.setEnabled(false);
        new Thread(() -> {
            try {
                Updater.install(screen.getApplicationContext());
            } catch (IOException | RuntimeException failed) {
                Log.w("CarHome", "Could not download the new version", failed);
                screen.runOnUiThread(() -> Toast.makeText(screen, R.string.no_download, Toast.LENGTH_LONG).show());
            }
            screen.runOnUiThread(() -> isInstalling = false);
        }, "install").start();
    }

    /** True when the driver was sent to allow installs first. */
    private boolean asksToInstall() {
        if (screen.getPackageManager().canRequestPackageInstalls()) return false;
        try {
            screen.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", screen.getPackageName(), null)));
            Toast.makeText(screen, R.string.allow_installs, Toast.LENGTH_LONG).show();
            return true;
        } catch (ActivityNotFoundException missing) {
            return false; // Android asks by itself where this screen is left out
        }
    }
}
