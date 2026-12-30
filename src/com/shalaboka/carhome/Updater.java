package com.shalaboka.carhome;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Finds and installs new versions from the project's GitHub releases. Never on the main thread. */
final class Updater {
    private static final String LATEST = "https://github.com/AhmedShalby67/car-home/releases/latest/download/";
    private static final int TIMEOUT_MS = 20_000;
    private static final long MAX_JSON = 64 * 1024, MAX_APK = 100L * 1024 * 1024;

    static final class Version {
        final String name, arabic, english;

        Version(JSONObject json) throws JSONException {
            name = json.getString("versionName");
            arabic = json.optString("ar");
            english = json.optString("en");
        }
    }

    private Updater() {}

    /** The version on GitHub if it is newer than this one, or null. */
    static Version find(Context context) throws IOException {
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        download("app.json", text, MAX_JSON);
        try {
            JSONObject json = new JSONObject(new String(text.toByteArray(), StandardCharsets.UTF_8));
            int installed = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
            return json.getInt("versionCode") > installed ? new Version(json) : null;
        } catch (JSONException broken) {
            throw new IOException("bad app.json", broken);
        } catch (PackageManager.NameNotFoundException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static String installedName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Hands the new version to Android, which asks the driver and refuses a damaged file or another signer. */
    static void install(Context context) throws IOException {
        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(context.getPackageName());
        int id = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(id)) {
            try (OutputStream out = session.openWrite("apk", 0, -1)) {
                download("CarHome.apk", out, MAX_APK);
                session.fsync(out);
            }
            session.commit(PendingIntent.getBroadcast(context, id, new Intent(context, InstallReceiver.class),
                    PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
        } catch (IOException | RuntimeException failed) {
            installer.abandonSession(id); // or its half of the file stays on the head unit
            throw failed;
        }
    }

    private static void download(String file, OutputStream out, long max) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(LATEST + file).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setUseCaches(false);
        try {
            int code = connection.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code + ": " + file);
            try (InputStream in = connection.getInputStream()) {
                byte[] buffer = new byte[64 * 1024];
                long total = 0;
                for (int n; (n = in.read(buffer)) > 0; ) {
                    if ((total += n) > max) throw new IOException("too large: " + file);
                    out.write(buffer, 0, n);
                }
            }
        } finally {
            connection.disconnect();
        }
    }
}
