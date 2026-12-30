package com.shalaboka.carhome;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The home screen of the car: the car on the road, with its speed and limit on the driver's side. */
public final class MainActivity extends Activity implements LocationListener {
    static final String PREFS = "home";
    private static final String DIPLAY = "com.shihab.diplay";
    private static final String KEY_PLACE = "place", KEY_COLOUR = "colour", KEY_CODE = "plateCode", KEY_NUMBER = "plateNumber", KEY_LAT = "lat", KEY_LON = "lon";
    /** Abu Dhabi, until the first position. */
    private static final float FIRST_LAT = 24.45f, FIRST_LON = 54.4f;
    /** Sent by Speed Limit with every position: the limit of this road and the trip, never where the car is. */
    private static final String ACTION_DRIVE = "com.shalaboka.speedlimit.DRIVE";
    private static final int ASK_LOCATION = 1;
    private static final long FIX_EVERY_MS = 500, TICK_MS = 1_000, NANOS_PER_MS = 1_000_000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Runnable tick = this::tick;
    private final List<LinearLayout> places = new ArrayList<>();
    private List<Apps.App> apps = Collections.emptyList();
    private Location lastFix;
    private Look look;
    private Road road;
    private TextView speed;
    private TextView caption;
    private Sign sign;
    private LinearLayout trip;
    private TextView tripKm;
    private TextView tripTime;
    private Drive drive = Drive.NONE;
    private final Turn turn = new Turn();
    private volatile Emirates emirates;
    private float heading;
    /** The satellites' clock minus the time since boot; the head unit's own clock can be wrong. */
    private long clockOffset;
    private TextView date;
    private TextView carPlay;
    private AppList appList;
    /** Outlives a change of language: the pictures take a moment to make. */
    private static Car car;
    private SettingsPanel settings;
    private UpdateCard update;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Language.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        look = new Look(this);
        FrameLayout screen = new FrameLayout(this);
        screen.addView(home());
        appList = new AppList(this, look, look.button(getString(R.string.close), tapped -> appList.setVisibility(View.GONE)));
        screen.addView(appList);
        settings = settingsPanel();
        screen.addView(settings);
        setContentView(screen);
        if (state == null && !mayLocate()) askLocation();
    }

    private SettingsPanel settingsPanel() {
        return new SettingsPanel(this, look)
                .row(getString(R.string.language), R.string.other_language, () -> {
                    Language.switchOver(this);
                    recreate();
                })
                .row(getString(R.string.colour), R.string.choose, this::askColour)
                .row(getString(R.string.plate), R.string.write, this::askPlate)
                .row(getString(R.string.home_settings), R.string.choose, () -> openScreen(new Intent(Settings.ACTION_HOME_SETTINGS)))
                .row(getString(R.string.old_home), R.string.open, this::openOldHome)
                .row(getString(R.string.version, Updater.installedName(this)), R.string.check, () -> {
                    update.checkNow();
                    closePanels(); // the offer shows on the home screen
                })
                .note(getString(R.string.credit));
    }

    private void showPlate() {
        road.setPlate(new Plate(prefs().getString(KEY_CODE, ""), prefs().getString(KEY_NUMBER, "")));
    }

    /** An empty number takes the plate off. */
    private void askPlate() {
        EditText code = plateField(R.string.plate_code, 2, KEY_CODE), number = plateField(R.string.plate_number, 5, KEY_NUMBER);
        LinearLayout fields = new LinearLayout(this);
        fields.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); // as on the plate
        fields.setPadding(look.px(40), look.px(16), look.px(40), 0);
        fields.addView(code, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        fields.addView(number, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 2));
        AlertDialog asked = new AlertDialog.Builder(this).setTitle(R.string.plate_title).setView(fields)
                .setNegativeButton(R.string.close, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    prefs().edit().putString(KEY_CODE, code.getText().toString())
                            .putString(KEY_NUMBER, number.getText().toString()).apply();
                    showPlate();
                    closePanels(); // to see it
                }).show();
        asked.getWindow().setGravity(Gravity.TOP); // Save stays above the keyboard
        for (int button : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE}) {
            asked.getButton(button).setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(28)); // to hit in a car
        }
    }

    private EditText plateField(int hint, int longest, String key) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(40));
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI); // both fields stay visible
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(longest)});
        field.setText(prefs().getString(key, ""));
        return field;
    }

    private void closePanels() {
        appList.setVisibility(View.GONE);
        settings.setVisibility(View.GONE);
    }

    /** Placed from the corners, so another shape of screen only moves them apart. */
    private View home() {
        FrameLayout home = new FrameLayout(this);
        home.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); // the driver sits on the left, whatever the language
        road = new Road(this);
        home.addView(road);
        home.addView(carTouch(), at(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 720 - Road.CAR.bottom, Road.CAR.width(), Road.CAR.height()));
        home.addView(speedBlock(), at(Gravity.TOP | Gravity.LEFT, 38, 18, WRAP, WRAP));
        sign = new Sign(this);
        home.addView(sign, at(Gravity.TOP | Gravity.LEFT, 56, 290, 112, 112));

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
        side.addView(clock());
        date = look.text("", 24, Look.TEXT, true);
        look.shade(date);
        side.addView(date);
        side.addView(tripCard());
        home.addView(side, at(Gravity.TOP | Gravity.RIGHT, 48, 40, 232, WRAP));

        carPlay = look.text(getString(R.string.carplay), 36, Look.INK, true);
        carPlay.setGravity(Gravity.CENTER);
        carPlay.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        carPlay.setBackground(look.pressable(Look.GLOW, 22));
        carPlay.setOnClickListener(tapped -> openCarPlay());
        home.addView(carPlay, at(Gravity.BOTTOM | Gravity.RIGHT, 48, 36, 300, 112));
        update = new UpdateCard(this, look);
        home.addView(update, at(Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 28, 480, WRAP));
        home.addView(shortcuts(), at(Gravity.BOTTOM | Gravity.LEFT, 48, 36, WRAP, 112));
        return home;
    }

    private static final float WRAP = FrameLayout.LayoutParams.WRAP_CONTENT;

    private FrameLayout.LayoutParams at(int corner, float side, float edge, float width, float height) {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width == WRAP ? (int) WRAP : look.px(width),
                height == WRAP ? (int) WRAP : look.px(height), corner);
        params.setMargins(look.px(side), look.px(edge), look.px(side), look.px(edge));
        return params;
    }

    /** A tap on the car changes its colour. */
    private View carTouch() {
        View touch = new View(this);
        touch.setContentDescription(getString(R.string.car_colour));
        showCar();
        showPlate();
        touch.setOnClickListener(tapped -> askColour());
        return touch;
    }

    private void showCar() {
        int colour = prefs().getInt(KEY_COLOUR, Car.COLOURS[0]);
        if (car != null) road.setCar(car); // until the new colour is ready
        if (car != null && car.colour == colour) return;
        background.execute(() -> {
            try {
                Car painted = new Car(getAssets(), colour);
                main.post(() -> {
                    car = painted;
                    road.setCar(painted);
                });
            } catch (IOException | RuntimeException broken) {
                Log.e("CarHome", "No pictures of the car", broken);
            }
        });
    }

    private void askColour() {
        int chosen = prefs().getInt(KEY_COLOUR, Car.COLOURS[0]), columns = 5;
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(columns);
        grid.setPadding(look.px(24), look.px(20), look.px(24), 0);
        AlertDialog asked = new AlertDialog.Builder(this).setTitle(R.string.colour).setView(grid)
                .setNegativeButton(R.string.close, null).create();
        for (int colour : Car.COLOURS) {
            TextView swatch = look.text(colour == chosen ? "✓" : "", 44, Car.isLight(colour) ? Look.INK : Look.TEXT, true);
            swatch.setGravity(Gravity.CENTER);
            swatch.setBackground(look.pressable(colour, 20));
            swatch.setContentDescription(getString(R.string.colour) + " " + (grid.getChildCount() + 1));
            swatch.setOnClickListener(tapped -> {
                prefs().edit().putInt(KEY_COLOUR, colour).apply();
                showCar();
                asked.dismiss();
                closePanels(); // to see it
            });
            GridLayout.LayoutParams size = new GridLayout.LayoutParams();
            size.width = look.px(104);
            size.height = look.px(88);
            size.setMargins(look.px(8), look.px(8), look.px(8), look.px(8));
            grid.addView(swatch, size);
        }
        asked.show();
        asked.getWindow().setLayout(look.px(680), LayoutParams.WRAP_CONTENT);
        asked.getButton(AlertDialog.BUTTON_NEGATIVE).setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(28));
    }

    private View speedBlock() {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        speed = look.text("", 176, Look.TEXT, true);
        speed.setLetterSpacing(-0.04f);
        speed.setIncludeFontPadding(false);
        speed.setPadding(look.px(14), 0, look.px(20), 0);
        speed.setBackground(look.plate(Look.RED, 24));
        look.shade(speed);
        block.addView(speed, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        caption = look.text("", 25, Look.TEXT, true);
        caption.setPadding(look.px(20), 0, 0, 0);
        look.shade(caption);
        LayoutParams close = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        close.topMargin = look.px(2);
        block.addView(caption, close);
        block.setOnClickListener(tapped -> fixLocation());
        return block;
    }

    private View clock() {
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("H:mm");
        clock.setTextLocale(Locale.ENGLISH);
        clock.setTextColor(Look.TEXT);
        clock.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, look.px(76));
        clock.setIncludeFontPadding(false);
        look.shade(clock);
        return clock;
    }

    private View tripCard() {
        trip = new LinearLayout(this);
        trip.setOrientation(LinearLayout.VERTICAL);
        trip.setBackground(look.pressable(Look.RAISED, 22));
        trip.setPadding(look.px(22), look.px(16), look.px(22), look.px(18));
        trip.addView(look.text(getString(R.string.this_trip), 19, Look.MUTED, false));
        tripKm = look.text("", 34, Look.TEXT, true);
        trip.addView(tripKm);
        tripTime = look.text("", 20, Look.MUTED, false);
        trip.addView(tripTime);
        trip.setVisibility(View.GONE);
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = look.px(24);
        trip.setLayoutParams(params);
        return trip;
    }

    private View shortcuts() {
        LinearLayout row = new LinearLayout(this);
        for (int place = 0; place < Shortcuts.COUNT; place++) {
            int at = place;
            LinearLayout tile = shortcutTile(row);
            tile.setOnClickListener(tapped -> openPlace(at));
            tile.setOnLongClickListener(held -> choosePlace(at));
            places.add(tile);
        }
        LinearLayout all = shortcutTile(row);
        Look.fill(all, getString(R.string.all_apps), getDrawable(R.drawable.ic_apps));
        all.setOnClickListener(tapped -> appList.show(R.string.all_apps, this::openApp));
        LinearLayout options = shortcutTile(row);
        Look.fill(options, getString(R.string.settings), getDrawable(R.drawable.ic_settings));
        options.setOnClickListener(tapped -> settings.setVisibility(View.VISIBLE));
        return row;
    }

    private LinearLayout shortcutTile(LinearLayout row) {
        LinearLayout tile = look.tile(46, 16);
        tile.setBackground(look.pressable(Look.RAISED, 22));
        LayoutParams size = new LayoutParams(look.px(108), LayoutParams.MATCH_PARENT);
        if (row.getChildCount() > 0) size.leftMargin = look.px(12);
        row.addView(tile, size);
        return tile;
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(driveReceiver, new IntentFilter(ACTION_DRIVE));
        startGps();
        update.start();
        tick();
        background.execute(() -> {
            loadEmirates();
            List<Apps.App> found = Apps.all(this);
            main.post(() -> showApps(found));
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        main.removeCallbacks(tick);
        unregisterReceiver(driveReceiver);
        update.stop();
        road.setSpeed(Speed.UNKNOWN); // nothing moves behind another app
        getSystemService(LocationManager.class).removeUpdates(this);
        if (lastFix != null) prefs().edit().putFloat(KEY_LAT, (float) lastFix.getLatitude()).putFloat(KEY_LON, (float) lastFix.getLongitude()).apply();
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        background.shutdownNow();
        super.onDestroy();
    }

    /** The home key, also while the app list is open. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        closePanels();
    }

    /** Never leaves: there is nothing behind a home screen. */
    @Override
    public void onBackPressed() {
        closePanels();
    }

    private void tick() {
        main.removeCallbacks(tick);
        date.setText(new SimpleDateFormat("EEEE d MMMM", Language.locale(this)).format(new Date()));
        showSpeed();
        showSky();
        main.postDelayed(tick, TICK_MS);
    }

    private void loadEmirates() {
        if (emirates != null) return;
        try {
            emirates = new Emirates(getAssets().open("emirates.txt"));
        } catch (IOException | NumberFormatException broken) {
            Log.e("CarHome", "No borders, so no landmarks", broken);
        }
    }

    /** The sky and landmarks of here and now; before the first position, of where the car last was. */
    private void showSky() {
        double lat = lastFix != null ? lastFix.getLatitude() : prefs().getFloat(KEY_LAT, FIRST_LAT);
        double lon = lastFix != null ? lastFix.getLongitude() : prefs().getFloat(KEY_LON, FIRST_LON);
        long now = clockOffset != 0 ? clockOffset + SystemClock.elapsedRealtime() : System.currentTimeMillis();
        road.setSun(Sun.at(lat, lon, now));
        if (emirates != null) road.setPlace(emirates.at(lat, lon));
    }

    // Apps

    private void showApps(List<Apps.App> found) {
        apps = found;
        appList.setApps(found);
        carPlay.setText(diPlay() == null ? R.string.carplay_missing : R.string.carplay);
        List<String> ids = new ArrayList<>();
        for (Apps.App app : found) ids.add(app.id);
        List<String> defaults = Shortcuts.defaults(ids);
        for (int place = 0; place < places.size(); place++) {
            Apps.App app = find(prefs().getString(KEY_PLACE + place, defaults.get(place)));
            places.get(place).setTag(app);
            Look.fill(places.get(place), app == null ? getString(R.string.add) : app.name,
                    app == null ? getDrawable(R.drawable.ic_add) : app.icon);
        }
    }

    private Apps.App find(String id) {
        for (Apps.App app : apps) if (app.id.equals(id)) return app;
        return null;
    }

    private void openPlace(int place) {
        Apps.App app = (Apps.App) places.get(place).getTag();
        if (app == null) choosePlace(place);
        else openApp(app);
    }

    private boolean choosePlace(int place) {
        appList.show(R.string.pick, app -> {
            prefs().edit().putString(KEY_PLACE + place, app.id).apply();
            appList.setVisibility(View.GONE);
            showApps(apps);
        });
        return true;
    }

    private void openApp(Apps.App app) {
        ComponentName screen = ComponentName.unflattenFromString(app.id);
        if (screen == null || !Apps.open(this, screen, Intent.CATEGORY_LAUNCHER)) say(R.string.cannot_open);
    }

    private Intent diPlay() {
        return getPackageManager().getLaunchIntentForPackage(DIPLAY);
    }

    private void openCarPlay() {
        Intent open = diPlay();
        if (open == null) say(R.string.carplay_missing);
        else openScreen(open);
    }

    private void openOldHome() {
        ComponentName old = Apps.oldHome(this);
        if (old == null || !Apps.open(this, old, Intent.CATEGORY_HOME)) say(R.string.cannot_open);
    }

    /** For screens some head units leave out. */
    private void openScreen(Intent intent) {
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException | SecurityException missing) {
            Log.w("CarHome", "cannot open " + intent, missing);
            say(R.string.cannot_open);
        }
    }

    // Speed

    private boolean mayLocate() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void askLocation() {
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, ASK_LOCATION);
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        startGps();
        showSpeed();
        // Refused for good: Android no longer asks, only its settings can allow it.
        boolean isAnswered = results.length > 0;
        if (isAnswered && !mayLocate() && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
            openScreen(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
        }
    }

    private void startGps() {
        LocationManager locations = getSystemService(LocationManager.class);
        if (!mayLocate() || !locations.getAllProviders().contains(LocationManager.GPS_PROVIDER)) return;
        locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, FIX_EVERY_MS, 0, this);
    }

    private boolean isGpsOn() {
        return getSystemService(LocationManager.class).isProviderEnabled(LocationManager.GPS_PROVIDER);
    }

    /** A tap on the speed settles whatever keeps it empty. */
    private void fixLocation() {
        if (!mayLocate()) askLocation();
        else if (!isGpsOn()) openScreen(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    private void showSpeed() {
        long age = lastFix == null ? -1
                : (SystemClock.elapsedRealtimeNanos() - lastFix.getElapsedRealtimeNanos()) / NANOS_PER_MS;
        int now = lastFix == null ? Speed.UNKNOWN : Speed.shown(lastFix.hasSpeed(), lastFix.getSpeed(), age);
        speed.setText(now == Speed.UNKNOWN ? "–" : String.valueOf(now));
        speed.setContentDescription(now == Speed.UNKNOWN ? null : getString(R.string.speed_is, now));
        caption.setText(!mayLocate() ? R.string.allow_location : !isGpsOn() ? R.string.gps_off
                : now == Speed.UNKNOWN ? R.string.gps_waiting : R.string.unit);
        road.setSpeed(now);
        update.tick(now);

        int limit = drive.limitAt(SystemClock.elapsedRealtime());
        boolean isOver = limit != Drive.NO_LIMIT && now > limit && drive.isOver;
        speed.getBackground().setAlpha(isOver ? 235 : 0); // a red plate reads against any sky
        sign.setVisibility(limit == Drive.NO_LIMIT ? View.GONE : View.VISIBLE);
        if (limit != Drive.NO_LIMIT) sign.set(limit);
        trip.setVisibility(drive.hasTrip() ? View.VISIBLE : View.GONE);
        if (!drive.hasTrip()) return;
        tripKm.setText(getString(R.string.trip_km, drive.kilometres()));
        tripTime.setText(getString(R.string.trip_time, drive.minutes() < 60 ? getString(R.string.minutes, String.valueOf(drive.minutes())) : drive.time(), String.valueOf(drive.average())));
    }

    private final BroadcastReceiver driveReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            drive = new Drive(intent.getIntExtra("limit", Drive.NO_LIMIT), intent.getBooleanExtra("over", false),
                    intent.getIntExtra("metres", 0), intent.getLongExtra("millis", 0), SystemClock.elapsedRealtime());
            showSpeed();
        }
    };

    @Override
    public void onLocationChanged(Location fix) {
        lastFix = fix;
        long at = fix.getElapsedRealtimeNanos() / NANOS_PER_MS;
        clockOffset = fix.getTime() - at;
        float bend = turn.add(fix.hasBearing(), fix.getBearing(), fix.getSpeed(), at);
        if (fix.hasBearing() && fix.getSpeed() >= 2) heading = fix.getBearing(); // a standing car has no heading
        road.setCourse(heading, bend);
        showSpeed();
    }

    @Override public void onProviderEnabled(String provider) {
        showSpeed();
    }

    @Override public void onProviderDisabled(String provider) {
        showSpeed();
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void say(int text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
