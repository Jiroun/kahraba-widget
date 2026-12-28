package dev.aladdin.kahraba;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.IBinder;
import java.util.List;

/** Watches the charger while the person sleeps. Calls newer than the platform that this is compiled against go by reflection. */
public final class WatchService extends Service {
    private static final String CHANNEL = "watch";
    private BroadcastReceiver receiver;

    static boolean plugged(Context c) { Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); return i != null && i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0; }
    static boolean active(Context c) { return Store.prefs(c).getBoolean("watch", false); }

    static void begin(Context c, boolean fixed) {
        Store.prefs(c).edit().putBoolean("watch", true).putBoolean("always", fixed).putLong("watch_from", System.currentTimeMillis()).putBoolean("watch_base", plugged(c)).putString("night", "").commit();
        start(c);
    }

    /** Returns false if the system did not let it start. */
    static boolean start(Context c) {
        try { Context.class.getMethod("startForegroundService", Intent.class).invoke(c, new Intent(c, WatchService.class)); return true; } catch (Exception e) { return false; }
    }

    static void end(Context c) { Store.prefs(c).edit().putBoolean("watch", false).commit(); c.stopService(new Intent(c, WatchService.class)); }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        startForeground(1, note());
        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                boolean used = !((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked();
                see(Intent.ACTION_POWER_CONNECTED.equals(i.getAction()), used, true);
            }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_POWER_CONNECTED); f.addAction(Intent.ACTION_POWER_DISCONNECTED);
        registerReceiver(receiver, f);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (!active(this)) { stopSelf(); return START_NOT_STICKY; }
        see(plugged(this), true, false); // after a restart: a change that was missed has no sure time
        return START_STICKY;
    }

    @Override public void onDestroy() { if (receiver != null) unregisterReceiver(receiver); super.onDestroy(); }

    /** timed: it was seen to change just now. */
    private void see(boolean on, boolean doubt, boolean timed) {
        SharedPreferences p = Store.prefs(this); if (!active(this)) return;
        List<Night.Entry> l = Night.read(p.getString("night", ""));
        Night.Entry e = Night.add(l, p.getBoolean("watch_base", true), System.currentTimeMillis(), on, doubt);
        if (e == null) return;
        p.edit().putString("night", Night.save(l)).commit();
        if (p.getBoolean("always", false)) {
            List<Predictor.Event> ev = Store.events(this); Night.log(ev, e, l.contains(e), timed); Store.save(this, ev); PowerWidget.redraw(this);
        }
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, note());
    }

    private Notification note() {
        NotificationManager m = (NotificationManager) getSystemService(NOTIFICATION_SERVICE); Notification.Builder b;
        try {
            Class<?> k = Class.forName("android.app.NotificationChannel");
            Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance(CHANNEL, "مراقبة الكهربا", 2); // 2: low, no sound
            NotificationManager.class.getMethod("createNotificationChannel", k).invoke(m, ch);
            b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(this, CHANNEL);
        } catch (Exception e) { b = new Notification.Builder(this); }
        int n = Night.read(Store.prefs(this).getString("night", "")).size(); int keep = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent open = PendingIntent.getActivity(this, 5, new Intent(this, MainActivity.class), keep), wake = PendingIntent.getActivity(this, 6, new Intent(this, MainActivity.class).setAction("wake"), keep);
        b.setSmallIcon(R.drawable.ic_fg).setContentTitle(Store.prefs(this).getBoolean("always", false) ? "مراقبة دائمة للكهربا من الشاحن" : "عم راقب الكهربا من الشاحن").setContentText(n == 0 ? "ما تغيّر شي لهلأ" : "عدد التغييرات: " + n).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true);
        b.addAction(new Notification.Action.Builder(null, Store.prefs(this).getBoolean("always", false) ? "إيقاف" : "إيقاف وعرض النتيجة", wake).build());
        return b.build();
    }
}
