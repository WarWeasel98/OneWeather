package dev.oneweather.trial;

import android.app.BroadcastOptions;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Reads Samsung Weather's Room SQLite database (WeatherClock) directly from inside
 * com.sec.android.daemonapp so OneWeather receives background updates whenever
 * Samsung Weather refreshes — without opening the Samsung Weather screen.
 */
final class SamsungDb {
    static final long MAX_AGE_MS = 1800000L; // 30 minutes
    private static final String ACTION_AUTOREFRESH_END = "com.samsung.android.weather.widget.action.DAEMON_AUTOREFRESH_END";
    private static final String ACTION_CURRENT_DATA = "com.sec.android.widgetapp.ap.accuweatherdaemon.action.CURRENT_LOCATION_WEATHER_DATA";
    private static final String ACTION_WIDGET_UPDATE = "com.sec.android.widgetapp.ap.hero.accuweather.widget.action.APPWIDGET_UPDATE";
    private static final String ACTION_SYNC = "dev.oneweather.trial.CONTROL_WEATHER.SYNC";
    static final String ACTION_POLL = "dev.oneweather.trial.CONTROL_WEATHER.POLL";
    private static volatile boolean watching = false;
    private static volatile Context savedApp = null;

    static void watch(final Context ctx) {
        if (ctx == null || watching) return;
        watching = true;
        final Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        savedApp = app;
        try {
            BroadcastReceiver r = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    push(c != null ? c : app);
                }
            };
            IntentFilter f = new IntentFilter();
            f.addAction(ACTION_AUTOREFRESH_END);
            f.addAction(ACTION_CURRENT_DATA);
            f.addAction(ACTION_WIDGET_UPDATE);
            f.addAction(ACTION_POLL);
            Handler h = new Handler(Looper.getMainLooper());
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(r, f, null, h, Context.RECEIVER_EXPORTED);
            } else {
                app.registerReceiver(r, f, null, h);
            }
        } catch (Throwable ignored) {
        }
        push(app);
    }

    static Bundle read(Context ctx) {
        if (ctx == null) return null;
        SQLiteDatabase db = null;
        Cursor c = null;
        Cursor s = null;
        try {
            File dbFile = ctx.getDatabasePath("WeatherClock");
            if (dbFile == null || !dbFile.exists() || !dbFile.canRead()) return null;
            db = SQLiteDatabase.openDatabase(dbFile.getPath(), null, SQLiteDatabase.OPEN_READONLY);

            int tempScale = 0; // 0 = Fahrenheit (Samsung default in US), 1 = Celsius
            int windUnit = -1; // COL_SETTING_WIND_SPEED_UNIT if present
            try {
                s = db.rawQuery("SELECT COL_SETTING_TEMP_SCALE, COL_SETTING_WIND_SPEED_UNIT FROM TABLE_SETTING_INFO LIMIT 1", null);
                if (s != null && s.moveToFirst()) {
                    if (!s.isNull(0)) tempScale = s.getInt(0);
                    if (!s.isNull(1)) windUnit = s.getInt(1);
                }
            } catch (Throwable ignored) {
                if (s != null) { try { s.close(); } catch (Throwable ignored2) {} s = null; }
                try {
                    s = db.rawQuery("SELECT COL_SETTING_TEMP_SCALE FROM TABLE_SETTING_INFO LIMIT 1", null);
                    if (s != null && s.moveToFirst() && !s.isNull(0)) tempScale = s.getInt(0);
                } catch (Throwable ignored2) {}
            } finally {
                if (s != null) { try { s.close(); } catch (Throwable ignored) {} s = null; }
            }

            String weatherKey = "";
            try {
                c = db.rawQuery(
                    "SELECT COL_WEATHER_KEY, COL_WEATHER_NAME, COL_WEATHER_WEATHER_TEXT, COL_WEATHER_CURRENT_TEMP, " +
                    "COL_WEATHER_TIME, COL_WEATHER_UPDATE_TIME " +
                    "FROM TABLE_WEATHER_INFO " +
                    "ORDER BY CASE WHEN COL_WEATHER_KEY = 'cityId:current' THEN 0 ELSE 1 END, COL_WEATHER_ORDER ASC LIMIT 1",
                    null
                );
                if (c == null || !c.moveToFirst()) return null;
                weatherKey = safe(c.getString(0));
            } catch (Throwable ignored) {
                if (c != null) { try { c.close(); } catch (Throwable ignored2) {} c = null; }
                c = db.rawQuery(
                    "SELECT '', COL_WEATHER_NAME, COL_WEATHER_WEATHER_TEXT, COL_WEATHER_CURRENT_TEMP, " +
                    "COL_WEATHER_TIME, COL_WEATHER_UPDATE_TIME " +
                    "FROM TABLE_WEATHER_INFO ORDER BY COL_WEATHER_ORDER ASC LIMIT 1",
                    null
                );
                if (c == null || !c.moveToFirst()) return null;
            }

            String city = safe(c.getString(1));
            String sky = safe(c.getString(2));
            if (sky.isEmpty() || c.isNull(3)) return null;

            double rawTempC = c.getDouble(3);
            double displayTemp = (tempScale == 1) ? rawTempC : (rawTempC * 9.0 / 5.0 + 32.0);
            int rounded = (int) Math.round(displayTemp);
            String tempStr = rounded + (tempScale == 1 ? "°C" : "°F");

            long now = System.currentTimeMillis();
            long obsTime = c.isNull(4) ? 0L : normalizeMillis(c.getLong(4));
            long updTime = c.isNull(5) ? 0L : normalizeMillis(c.getLong(5));
            if (obsTime <= 0L) {
                Cursor p = null;
                try {
                    p = weatherKey.isEmpty()
                        ? db.rawQuery("SELECT COL_WEATHER_PUBLISH_TIME FROM TABLE_WEATHER_INFO ORDER BY COL_WEATHER_ORDER ASC LIMIT 1", null)
                        : db.rawQuery("SELECT COL_WEATHER_PUBLISH_TIME FROM TABLE_WEATHER_INFO WHERE COL_WEATHER_KEY = ? LIMIT 1", new String[]{weatherKey});
                    if (p != null && p.moveToFirst() && !p.isNull(0)) obsTime = normalizeMillis(p.getLong(0));
                } catch (Throwable ignored) {
                } finally {
                    if (p != null) try { p.close(); } catch (Throwable ignored) {}
                }
            }
            long scanAt = (updTime > 0L && updTime <= now) ? updTime : ((obsTime > 0L && obsTime <= now) ? obsTime : 0L);
            if (scanAt <= 0L || now - scanAt >= MAX_AGE_MS) return null;

            SimpleDateFormat fmt = new SimpleDateFormat("MMM d HH:mm", Locale.US);
            String obsStr = obsTime > 0L ? fmt.format(new Date(obsTime)) : "";
            String updStr = updTime > 0L ? fmt.format(new Date(updTime)) : "";

            String[] windTag = new String[]{""};
            double windKph = weatherKey.isEmpty() ? -1.0 : readWindKph(db, weatherKey, windUnit, now, windTag);

            Bundle b = new Bundle();
            b.putString("sky", sky);
            b.putString("temp", tempStr);
            b.putString("owCity", city);
            b.putString("owObserved", obsStr);
            b.putString("owUpdated", updStr);
            if (windKph >= 0.0 && windKph < 600.0) {
                b.putDouble("owWindKph", windKph);
            }
            b.putLong("scanAt", scanAt);
            b.putLong("at", scanAt);
            b.putString("diag", "WeatherClock DB · 1 sky · 1 temp" + (windKph >= 0.0 ? " · wind " + Math.round(windKph / 1.609344) + " mph" + (windTag[0].isEmpty() ? "" : " (" + windTag[0] + ")") : ""));
            return b;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (s != null) try { s.close(); } catch (Throwable ignored) {}
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
            if (db != null) try { db.close(); } catch (Throwable ignored) {}
        }
    }

    /**
     * Travel-safe sustained wind reader (converted to km/h for WindProfile.select):
     * Strictly scoped to the active city's COL_WEATHER_KEY so saved cities never cross-contaminate.
     * 1) TABLE_LIFE_INDEX_INFO where explicit unit text (mph, km/h, m/s, kt) is present
     * 2) TABLE_HOURLY_INFO picking the row whose COL_HOURLY_TIME is closest to `now`
     */
    private static double readWindKph(SQLiteDatabase db, String weatherKey, int windUnit, long now, String[] tag) {
        String[] args = new String[]{weatherKey};

        Cursor l = null;
        try {
            l = db.rawQuery(
                "SELECT COL_LIFE_INDEX_VALUE, COL_LIFE_INDEX_UNIT, COL_LIFE_INDEX_TEXT " +
                "FROM TABLE_LIFE_INDEX_INFO WHERE COL_WEATHER_KEY = ? AND COL_LIFE_INDEX_UNIT IS NOT NULL LIMIT 30",
                args
            );
            while (l != null && l.moveToNext()) {
                String unit = safe(l.getString(1)).toLowerCase(Locale.ROOT);
                String text = safe(l.getString(2)).toLowerCase(Locale.ROOT);
                if (unit.contains("mph") || unit.contains("km/h") || unit.contains("kph") || unit.contains("m/s") || unit.contains("kt") || text.contains("wind")) {
                    double v = parseNum(safe(l.getString(0)));
                    if (v < 0.0) v = parseNum(text);
                    if (v >= 0.0 && v < 400.0) {
                        tag[0] = "L:" + (v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v)) + (unit.isEmpty() ? "" : " " + unit);
                        return toKph(v, unit, windUnit);
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (l != null) try { l.close(); } catch (Throwable ignored) {}
        }

        Cursor h = null;
        try {
            h = db.rawQuery(
                "SELECT COL_HOURLY_TIME, COL_HOURLY_WIND_SPEED " +
                "FROM TABLE_HOURLY_INFO WHERE COL_WEATHER_KEY = ? AND COL_HOURLY_WIND_SPEED IS NOT NULL LIMIT 48",
                args
            );
            long bestDiff = Long.MAX_VALUE;
            double bestKph = -1.0;
            while (h != null && h.moveToNext()) {
                double v = parseNum(safe(h.getString(1)));
                if (v < 0.0 || v >= 400.0) continue;
                long rowMs = h.isNull(0) ? 0L : normalizeMillis(h.getLong(0));
                long diff = rowMs > 0L ? Math.abs(rowMs - now) : Long.MAX_VALUE - 1L;
                if (diff < bestDiff) {
                    bestDiff = diff;
                    bestKph = v; // WeatherClock stores hourly wind in km/h internally (same convention as °C temp)
                    tag[0] = "H:" + (v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v)) + " u" + windUnit;
                }
            }
            if (bestKph >= 0.0 && bestDiff <= 10800000L) { // within 3 hours of now
                return bestKph;
            }
        } catch (Throwable ignored) {
        } finally {
            if (h != null) try { h.close(); } catch (Throwable ignored) {}
        }
        return -1.0;
    }

    private static double toKph(double v, String unit, int windUnit) {
        if (unit.contains("mph")) return v * 1.609344;
        if (unit.contains("m/s")) return v * 3.6;
        if (unit.contains("kt") || unit.contains("knot")) return v * 1.852;
        if (unit.contains("km/h") || unit.contains("kph")) return v;
        if (windUnit == 1) return v * 1.609344;
        if (windUnit == 2) return v * 3.6;
        return v;
    }

    private static double parseNum(String s) {
        if (s == null || s.isEmpty()) return -1.0;
        StringBuilder num = new StringBuilder();
        boolean dot = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') num.append(ch);
            else if (ch == '.' && !dot && num.length() > 0) { num.append(ch); dot = true; }
            else if (num.length() > 0) break;
        }
        if (num.length() == 0) return -1.0;
        try { return Double.parseDouble(num.toString()); } catch (Throwable ignored) { return -1.0; }
    }

    private static long normalizeMillis(long t) {
        if (t <= 0L) return 0L;
        if (t > 10000000000L) return t;
        if (t > 1000000000L) return t * 1000L;
        return 0L;
    }

    static Bundle refreshLatest(Bundle existing) {
        return refreshLatest(savedApp, existing);
    }

    static Bundle refreshLatest(Context ctx, Bundle existing) {
        Bundle fresh = read(ctx);
        if (fresh == null) return existing;
        String oldCity = existing != null ? safe(existing.getString("owCity")) : "";
        String newCity = safe(fresh.getString("owCity"));
        boolean cityChanged = !newCity.isEmpty() && !oldCity.isEmpty() && !newCity.equalsIgnoreCase(oldCity);
        if (cityChanged) return fresh;
        long oldAt = existing != null ? existing.getLong("scanAt", 0L) : 0L;
        long newAt = fresh.getLong("scanAt", 0L);
        return (newAt >= oldAt) ? fresh : existing;
    }

    static void requestPoll(Context ctx) {
        if (ctx == null || Build.VERSION.SDK_INT < 34) return;
        try {
            Intent i = new Intent(ACTION_POLL);
            i.setPackage("com.sec.android.daemonapp");
            ctx.sendBroadcast(i);
        } catch (Throwable ignored) {
        }
    }

    static void push(Context ctx) {
        if (ctx == null || Build.VERSION.SDK_INT < 34) return;
        Bundle b = read(ctx);
        if (b == null) return;
        try {
            Intent i = new Intent(ACTION_SYNC);
            i.setClassName("dev.oneweather.trial", "dev.oneweather.trial.Sync");
            i.putExtras(b);
            Bundle opts = BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle();
            ctx.sendBroadcast(i, null, opts);
        } catch (Throwable ignored) {
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
