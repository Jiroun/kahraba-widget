package dev.aladdin.kahraba;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

public final class PowerWidget extends AppWidgetProvider {
    private static final int KEEP = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

    static int[] ids(Context c) { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, PowerWidget.class)); }

    static Bitmap paint(Context c, float w, float h) { return paint(c, w, h, null); }

    /** spots: takes the place of the running clock. With null the time is painted. */
    private static Bitmap paint(Context c, float w, float h, Painter.Spot[] spots) {
        float d = Math.min(c.getResources().getDisplayMetrics().density, (float) Math.sqrt(1600000 / (w * h))); // a widget's picture has a limit
        Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(w * d)), Math.max(1, Math.round(h * d)), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b); canvas.scale(d, d); long now = System.currentTimeMillis();
        if (spots == null) Painter.draw(canvas, w, h, Store.look(c), Store.forecast(c, now), now); else spots[0] = Painter.drawLive(canvas, w, h, Store.look(c), Store.forecast(c, now), now);
        return b;
    }

    static float[] sizeOf(Context c, int id) {
        Bundle o = AppWidgetManager.getInstance(c).getAppWidgetOptions(id);
        boolean wide = c.getResources().getDisplayMetrics().widthPixels > c.getResources().getDisplayMetrics().heightPixels;
        int w = o.getInt(wide ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = o.getInt(wide ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        return new float[]{w > 0 ? Math.max(w, 100) : 320, h > 0 ? Math.max(h, 40) : 170};
    }

    private static PendingIntent tap(Context c, String action, int code) { return PendingIntent.getBroadcast(c, code, new Intent(c, TapReceiver.class).setAction(action), KEEP); }

    static void redraw(Context c) { for (int id : ids(c)) redraw(c, id); schedule(c); }

    private static void redraw(Context c, int id) {
        float[] s = sizeOf(c, id); boolean compact = s[1] < Painter.COMPACT; long now = System.currentTimeMillis(); Predictor.Forecast f = Store.forecast(c, now);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        Painter.Spot[] spots = new Painter.Spot[1]; v.setImageViewBitmap(R.id.image, paint(c, s[0], s[1], spots));
        clock(c, v, R.id.clock_box, R.id.clock, spots[0], s[0], now - f.since);
        v.setContentDescription(R.id.image, Words.state(f) + "، " + Words.nextLeft(f, now, Store.look(c).h24) + "، " + Words.since(f, Store.look(c).h24) + (f.sure ? " " + Words.ago(now - f.since) : ""));
        v.setViewVisibility(R.id.bottom, compact ? View.GONE : View.VISIBLE); v.setViewVisibility(R.id.side, compact ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.ask, Painter.asks(s[1], f) ? View.VISIBLE : View.GONE);
        v.setOnClickPendingIntent(R.id.no, tap(c, "no", 7)); v.setOnClickPendingIntent(R.id.yes, tap(c, f.assumed ? "yes" : "no", f.assumed ? 8 : 7));
        v.setContentDescription(R.id.no, Words.no(f)); v.setContentDescription(R.id.yes, f.assumed ? "إي، صح" : Words.no(f));
        PendingIntent on = tap(c, "on", 1), off = tap(c, "off", 2);
        v.setOnClickPendingIntent(R.id.on1, on); v.setOnClickPendingIntent(R.id.on2, on); v.setOnClickPendingIntent(R.id.off1, off); v.setOnClickPendingIntent(R.id.off2, off);
        v.setOnClickPendingIntent(R.id.image, PendingIntent.getActivity(c, 3, new Intent(c, MainActivity.class), KEEP));
        AppWidgetManager.getInstance(c).updateAppWidget(id, v);
    }

    /** The home screen itself runs this clock, so it goes on while the app sleeps. ago: how long since its zero. */
    private static void clock(Context c, RemoteViews v, int box, int id, Painter.Spot at, float w, long ago) {
        v.setViewVisibility(box, at == null ? View.GONE : View.VISIBLE); long zero = android.os.SystemClock.elapsedRealtime();
        if (at == null) { v.setChronometer(id, zero, null, false); return; }
        float d = c.getResources().getDisplayMetrics().density;
        v.setViewPadding(box, 0, Math.round((at.y - at.size * 0.586f) * d), Math.round((w - at.x) * d), 0);
        v.setTextViewTextSize(id, android.util.TypedValue.COMPLEX_UNIT_DIP, at.size); v.setTextColor(id, at.color);
        v.setChronometer(id, zero - ago, null, true);
    }

    /** Sets the next drawing: when the state is due to change, and at least every 5 minutes. It does not wake the phone. */
    static void schedule(Context c) {
        AlarmManager a = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); PendingIntent tick = tap(c, "tick", 4);
        a.cancel(tick); if (ids(c).length == 0) return;
        long now = System.currentTimeMillis(), at = now + 5 * Predictor.MIN; Predictor.Forecast f = Store.forecast(c, now);
        for (long due : new long[]{f.next, Words.round(f.next)}) if (due > now) at = Math.min(at, due + 1000);
        try { a.setExact(AlarmManager.RTC, at, tick); } catch (SecurityException e) { a.set(AlarmManager.RTC, at, tick); }
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { redraw(c); schedule(c); }
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { redraw(c, id); }
    @Override public void onDisabled(Context c) { schedule(c); }
}
