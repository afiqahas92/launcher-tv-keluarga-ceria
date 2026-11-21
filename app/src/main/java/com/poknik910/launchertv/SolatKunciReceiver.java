package com.poknik910.launchertv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SolatKunciReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            T.load(context);
            SolatKunci.masukWaktu(context, intent.getIntExtra("index", 2), intent.getLongExtra("at", 0L));
        } catch (Exception ignored) {
        }
        SolatKunci.jadual(context);
    }
}
