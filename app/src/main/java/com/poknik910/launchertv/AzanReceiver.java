package com.poknik910.launchertv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Masuk waktu solat: buka skrin azan, kemudian jadualkan solat berikutnya. */
public class AzanReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        int index = intent.getIntExtra(AzanScheduler.EXTRA_INDEX, 2);
        Intent show = new Intent(c, AzanActivity.class)
                .putExtra(AzanScheduler.EXTRA_INDEX, index)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!KunciService.startFromService(show)) {
            try {
                c.startActivity(show);
            } catch (Exception ignored) {
            }
        }
        AzanScheduler.scheduleNext(c);
    }
}
