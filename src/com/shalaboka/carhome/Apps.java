package com.shalaboka.carhome;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;

/** The installed apps that can be opened. */
final class Apps {
    static final class App {
        final String id;
        final String name;
        final Drawable icon;

        App(String id, String name, Drawable icon) {
            this.id = id;
            this.name = name;
            this.icon = icon;
        }
    }

    private Apps() {}

    /** Slow (reads every icon): not for the main thread. */
    static List<App> all(Context context) {
        PackageManager packages = context.getPackageManager();
        List<App> apps = new ArrayList<>();
        for (ResolveInfo info : packages.queryIntentActivities(main(Intent.CATEGORY_LAUNCHER), 0)) {
            if (info.activityInfo.packageName.equals(context.getPackageName())) continue;
            apps.add(new App(id(info), info.loadLabel(packages).toString(), info.loadIcon(packages)));
        }
        Collator byName = Collator.getInstance(Language.locale(context));
        apps.sort((a, b) -> byName.compare(a.name, b.name));
        return apps;
    }

    /** The screen the head unit came with, or null. */
    static ComponentName oldHome(Context context) {
        for (ResolveInfo info : context.getPackageManager().queryIntentActivities(main(Intent.CATEGORY_HOME), 0)) {
            String name = info.activityInfo.packageName;
            // Settings has an empty home of its own, only for the first seconds of a boot.
            if (!name.equals(context.getPackageName()) && !name.equals("com.android.settings")) {
                return new ComponentName(name, info.activityInfo.name);
            }
        }
        return null;
    }

    static boolean open(Context context, ComponentName screen, String category) {
        try {
            context.startActivity(main(category).setComponent(screen)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            return true;
        } catch (ActivityNotFoundException | SecurityException removedOrPrivate) {
            return false; // the caller tells the driver
        }
    }

    private static Intent main(String category) {
        return new Intent(Intent.ACTION_MAIN).addCategory(category);
    }

    private static String id(ResolveInfo info) {
        return new ComponentName(info.activityInfo.packageName, info.activityInfo.name).flattenToString();
    }
}
