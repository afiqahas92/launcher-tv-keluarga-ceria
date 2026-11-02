package com.poknik910.launchertv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Selepas TV dihidupkan atau masa ditukar, jadualkan semula azan. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        PendingResult r = goAsync();
        new Thread(() -> {
            try {
                Solat.ensure(c);
                AzanScheduler.scheduleNext(c);
            } finally {
                r.finish();
            }
        }).start();
    }
}
