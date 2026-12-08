package com.nm.planner;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

@CapacitorPlugin(
    name = "Geofence",
    permissions = {
        @Permission(alias = "location", strings = { Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION }),
        @Permission(alias = "background", strings = { "android.permission.ACCESS_BACKGROUND_LOCATION" }),
        @Permission(alias = "notifications", strings = { "android.permission.POST_NOTIFICATIONS" })
    }
)
public class GeofencePlugin extends Plugin {

    private String state(String alias, int minSdk) {
        if (Build.VERSION.SDK_INT < minSdk) return "granted";
        PermissionState s = getPermissionState(alias);
        return s == null ? "prompt" : s.toString();
    }

    private JSObject statusObj() {
        JSObject r = new JSObject();
        r.put("location", state("location", 0));
        r.put("background", state("background", 29));
        r.put("notifications", state("notifications", 33));
        r.put("active", GeoStore.prefs(getContext()).getBoolean("active", false));
        r.put("ssid", GeoStore.ssid(getContext()));
        return r;
    }

    @PluginMethod
    public void status(PluginCall call) { call.resolve(statusObj()); }

    @PluginMethod
    public void requestLocation(PluginCall call) {
        if ("granted".equals(state("location", 0))) { call.resolve(statusObj()); return; }
        requestPermissionForAlias("location", call, "permCb");
    }

    @PluginMethod
    public void requestBackground(PluginCall call) {
        if ("granted".equals(state("background", 29))) { call.resolve(statusObj()); return; }
        requestPermissionForAlias("background", call, "permCb");
    }

    @PluginMethod
    public void requestNotifications(PluginCall call) {
        if ("granted".equals(state("notifications", 33))) { call.resolve(statusObj()); return; }
        requestPermissionForAlias("notifications", call, "permCb");
    }

    @PermissionCallback
    private void permCb(PluginCall call) { call.resolve(statusObj()); }

    @PluginMethod
    public void openSettings(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getContext().getPackageName(), null));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    @SuppressLint("MissingPermission")
    @PluginMethod
    public void currentPosition(PluginCall call) {
        if (!"granted".equals(state("location", 0))) { call.reject("permission"); return; }
        try {
            LocationServices.getFusedLocationProviderClient(getContext())
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(loc -> {
                    if (loc == null) { call.reject("no-location"); return; }
                    JSObject r = new JSObject();
                    r.put("lat", loc.getLatitude());
                    r.put("lng", loc.getLongitude());
                    r.put("accuracy", loc.getAccuracy());
                    call.resolve(r);
                })
                .addOnFailureListener(e -> call.reject(String.valueOf(e.getMessage())));
        } catch (SecurityException e) {
            call.reject("permission");
        }
    }

    @PluginMethod
    public void start(PluginCall call) {
        Double lat = call.getDouble("lat"), lng = call.getDouble("lng");
        Float radius = call.getFloat("radius", 150f);
        if (lat == null || lng == null) { call.reject("missing-position"); return; }
        GeoStore.save(getContext(), lat, lng, radius == null ? 150f : radius);
        GeoStore.register(getContext(), (ok, err) -> {
            if (ok) call.resolve(statusObj()); else call.reject(err == null ? "error" : err);
        });
    }

    @PluginMethod
    public void stop(PluginCall call) {
        GeoStore.unregister(getContext());
        call.resolve(statusObj());
    }

    @PluginMethod
    public void drain(PluginCall call) {
        JSObject r = new JSObject();
        try { r.put("events", new JSArray(GeoStore.drain(getContext()))); }
        catch (Exception e) { r.put("events", new JSArray()); }
        call.resolve(r);
    }
}
