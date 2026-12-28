package dev.aladdin.kahraba;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import java.util.List;

/** Settings and the log. All stays on the phone. */
final class Store {
    static final String[][] FONTS = {{"system", "خط الجهاز"}, {"cairo", "Cairo"}, {"tajawal", "Tajawal"}, {"almarai", "Almarai"}, {"plex", "IBM Plex"}, {"changa", "Changa"}};

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("kahraba", Context.MODE_PRIVATE); }

    static Typeface font(Context c, String id, boolean bold) {
        if (!"system".equals(id)) try { return Typeface.createFromAsset(c.getAssets(), "fonts/" + id + (bold ? "-bold" : "-regular") + ".ttf"); } catch (RuntimeException e) { /* the system's font */ }
        return Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL);
    }

    static Painter.Look look(Context c) {
        SharedPreferences p = prefs(c); Painter.Look k = new Painter.Look(); String theme = p.getString("theme", "auto"), f = p.getString("font", "cairo");
        k.opacity = p.getInt("opacity", 85); k.scale = p.getInt("size", 100) / 100f; k.h24 = DateFormat.is24HourFormat(c); k.name = p.getString("name", "خطي");
        k.dark = theme.equals("dark") || theme.equals("auto") && (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        k.regular = font(c, f, false); k.bold = font(c, f, true);
        return k;
    }

    static Predictor predictor(Context c) { SharedPreferences p = prefs(c); return new Predictor(p.getInt("mon", 0) * 30 * Predictor.MIN, p.getInt("moff", 0) * 30 * Predictor.MIN, p.getBoolean("manual", false)); }

    static List<Predictor.Event> events(Context c) { return Predictor.read(prefs(c).getString("log", "")); }

    static void save(Context c, List<Predictor.Event> ev) { prefs(c).edit().putString("log", Predictor.save(ev)).commit(); }

    static Predictor.Forecast forecast(Context c, long now) { return predictor(c).forecast(events(c), now); }

    static int tap(Context c, boolean on) {
        List<Predictor.Event> ev = events(c); int r = predictor(c).tap(ev, System.currentTimeMillis(), on);
        if (r != Predictor.SAME) save(c, ev);
        return r;
    }

    static String answer(Context c, boolean right) {
        List<Predictor.Event> ev = events(c); if (!predictor(c).answer(ev, System.currentTimeMillis(), right)) return "ما في توقع بحاجة جواب هلأ";
        save(c, ev); return right ? "تمام، تأكدت الحالة" : "تصلّحت، وانحسب التوقع من جديد";
    }

    static String said(int result, boolean on) { return result == Predictor.SAME ? "مسجّلة من قبل" : result == Predictor.CORRECTED ? "رجّعت الضغطة الغلط" : on ? "تسجّلت: إجت الكهربا" : "تسجّلت: انقطعت الكهربا"; }
}
