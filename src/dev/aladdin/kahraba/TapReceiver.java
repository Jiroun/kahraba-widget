package dev.aladdin.kahraba;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** The 2 buttons of the widget, and its clock. */
public final class TapReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if ("on".equals(a) || "off".equals(a)) Toast.makeText(c.getApplicationContext(), Store.said(Store.tap(c, "on".equals(a)), "on".equals(a)), Toast.LENGTH_SHORT).show();
        if ("yes".equals(a) || "no".equals(a)) Toast.makeText(c.getApplicationContext(), Store.answer(c, "yes".equals(a)), Toast.LENGTH_SHORT).show();
        PowerWidget.redraw(c);
    }
}
