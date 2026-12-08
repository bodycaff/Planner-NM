package com.nm.planner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** O Android apaga as geovedações ao reiniciar e ao atualizar a app: voltamos a registá-la. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        GeoStore.register(c, null);
    }
}
