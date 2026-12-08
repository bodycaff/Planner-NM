package com.nm.planner;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Recebe do Android a entrada/saída da zona do escritório, mesmo com a app fechada. */
public class GeofenceReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        GeofencingEvent ev = GeofencingEvent.fromIntent(intent);
        if (ev == null || ev.hasError()) return;
        int tr = ev.getGeofenceTransition();
        String type = tr == Geofence.GEOFENCE_TRANSITION_ENTER ? "enter"
                    : tr == Geofence.GEOFENCE_TRANSITION_EXIT ? "exit" : null;
        if (type == null) return;
        long t = System.currentTimeMillis();
        GeoStore.addEvent(c, type, t, GeoStore.ssid(c));
        notifyUser(c, type, t);
    }

    private void notifyUser(Context c, String type, long t) {
        try {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(c, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel("work", "Registo de trabalho", NotificationManager.IMPORTANCE_LOW));
            }
            String hm = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(t));
            String text = "enter".equals(type) ? "Entrada no trabalho registada às " + hm : "Saída do trabalho registada às " + hm;
            NotificationCompat.Builder b = new NotificationCompat.Builder(c, "work")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("Planner NM")
                .setContentText(text)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_LOW);
            nm.notify("enter".equals(type) ? 7101 : 7102, b.build());
        } catch (Exception ignored) {}
    }
}
