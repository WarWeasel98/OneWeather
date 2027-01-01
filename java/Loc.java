package dev.oneweather.trial;

import android.content.Context;
import android.content.res.Resources;

final class Loc {
 static String get(Context c, String key, String fallback) {
  if (c == null || key == null || key.isEmpty()) return fallback;
  try {
   Resources r = c.getResources();
   int id = r.getIdentifier(key, "string", c.getPackageName());
   if (id != 0) return r.getString(id);
  } catch (Throwable ignored) {}
  return fallback;
 }

 static String fmt(Context c, String key, String fallback, Object... args) {
  String t = get(c, key, fallback);
  try { return String.format(t, args); } catch (Throwable ignored) {}
  try { return String.format(fallback, args); } catch (Throwable ignored) {}
  return fallback;
 }

 static String effect(Context c, int mode) {
  if (mode >= 0 && mode < Weather.NAMES.length) {
   return get(c, "fx_" + mode, Weather.NAMES[mode]);
  }
  return get(c, "waiting_weather", "Waiting for weather");
 }
}
