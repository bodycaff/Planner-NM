package com.nm.planner;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;
import android.os.Build;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Guarda a configuração da geovedação do escritório e a fila de eventos (entrada/saída). */
public class GeoStore {
    static final String PREFS = "planner_geo";

    interface OnDone { void done(boolean ok, String err); }

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static PendingIntent pendingIntent(Context c) {
        Intent i = new Intent(c.getApplicationContext(), GeofenceReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
        return PendingIntent.getBroadcast(c.getApplicationContext(), 0, i, flags);
    }

    static void save(Context c, double lat, double lng, float radius) {
        prefs(c).edit()
            .putLong("lat", Double.doubleToRawLongBits(lat))
            .putLong("lng", Double.doubleToRawLongBits(lng))
            .putFloat("radius", radius)
            .putBoolean("active", true)
            .apply();
    }

    @SuppressLint("MissingPermission")
    static void register(Context c, OnDone cb) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("active", false)) { if (cb != null) cb.done(false, "inactive"); return; }
        double lat = Double.longBitsToDouble(p.getLong("lat", 0));
        double lng = Double.longBitsToDouble(p.getLong("lng", 0));
        float r = p.getFloat("radius", 150f);
        Geofence g = new Geofence.Builder()
            .setRequestId("office")
            .setCircularRegion(lat, lng, r)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER | Geofence.GEOFENCE_TRANSITION_EXIT)
            .setNotificationResponsiveness(60000)
            .build();
        GeofencingRequest req = new GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(g)
            .build();
        try {
            LocationServices.getGeofencingClient(c.getApplicationContext())
                .addGeofences(req, pendingIntent(c))
                .addOnSuccessListener(v -> { if (cb != null) cb.done(true, null); })
                .addOnFailureListener(e -> { if (cb != null) cb.done(false, String.valueOf(e.getMessage())); });
        } catch (SecurityException e) {
            if (cb != null) cb.done(false, "permission");
        }
    }

    static void unregister(Context c) {
        prefs(c).edit().putBoolean("active", false).apply();
        try { LocationServices.getGeofencingClient(c.getApplicationContext()).removeGeofences(pendingIntent(c)); }
        catch (Exception ignored) {}
    }

    static synchronized void addEvent(Context c, String type, long t, String ssid) {
        SharedPreferences p = prefs(c);
        try {
            JSONArray a = new JSONArray(p.getString("events", "[]"));
            JSONObject o = new JSONObject();
            o.put("type", type);
            o.put("t", t);
            o.put("ssid", ssid == null ? "" : ssid);
            a.put(o);
            p.edit().putString("events", a.toString()).commit();
        } catch (JSONException ignored) {}
    }

    static synchronized String drain(Context c) {
        SharedPreferences p = prefs(c);
        String s = p.getString("events", "[]");
        p.edit().putString("events", "[]").commit();
        return s;
    }

    @SuppressWarnings("deprecation")
    static String ssid(Context c) {
        try {
            WifiManager w = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (w == null || w.getConnectionInfo() == null) return "";
            String s = w.getConnectionInfo().getSSID();
            if (s == null || s.contains("unknown ssid")) return "";
            return s.replace("\"", "");
        } catch (Exception e) {
            return "";
        }
    }
}
