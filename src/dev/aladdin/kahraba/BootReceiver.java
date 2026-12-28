package dev.aladdin.kahraba;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Goes on watching after a restart of the phone or an update of the app. */
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { PowerWidget.schedule(c); PowerWidget.redraw(c); if (WatchService.active(c)) WatchService.start(c); }
}
