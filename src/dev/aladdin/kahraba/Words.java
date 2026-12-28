package dev.aladdin.kahraba;

import java.util.Calendar;
import java.util.Locale;

/** What the widget says. */
final class Words {
    static String clock(long t, boolean h24) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(t); int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        return h24 ? String.format(Locale.US, "%02d:%02d", h, m) : String.format(Locale.US, "%d:%02d", (h + 11) % 12 + 1, m) + (h < 12 ? " ص" : " م");
    }

    /** A guess is shown to the nearest 5 minutes. */
    static long round(long t) { return (t + 150000) / 300000 * 300000; }

    static int days(long t, long now) { return (int) Math.round((midnight(t) - midnight(now)) / 86400000.0); }
    private static long midnight(long t) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(t); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }

    static String state(Predictor.Forecast f) {
        if (!f.known) return "ما في بيانات بعد";
        return f.assumed ? (f.on ? "غالباً في كهربا" : "غالباً مقطوعة") : f.on ? "في كهربا" : "مقطوعة";
    }

    /** The time that is left, to 5 minutes, as people say it. */
    static String left(long ms) {
        long m = Math.round(ms / 300000.0) * 5; if (m < 5) return "باقي دقايق";
        if (m < 60) return "باقي " + (m == 30 ? "نص ساعة" : m == 15 ? "ربع ساعة" : m + " دقيقة");
        long h = m / 60, r = m % 60; String tail = r == 0 ? "" : r == 15 ? " وربع" : r == 30 ? " ونص" : r == 45 ? " إلا ربع" : " و" + r + " د"; if (r == 45) h++;
        return "باقي " + (h == 1 ? "ساعة" : h == 2 ? "ساعتين" : h <= 10 ? h + " ساعات" : h + " ساعة") + tail;
    }

    static boolean counts(Predictor.Forecast f, long now) { return f.known && !f.stale && f.next >= 0 && !f.late && round(f.next) > now; }

    /** The same with what is left, all in words. */
    static String nextLeft(Predictor.Forecast f, long now, boolean h24) { return next(f, now, h24) + (counts(f, now) ? " (" + left(round(f.next) - now) + ")" : ""); }

    /** A shorter way to say it, for a narrow widget. */
    static String brief(Predictor.Forecast f, long now, boolean h24) { long at = round(f.next); return (f.on ? "بتنقطع " : "بتجي ") + clock(at, h24) + "، باقي " + length(Math.max(300000, at - now)); }

    static String timer(long ms) { long s = Math.max(0, ms / 1000); return s < 3600 ? String.format(Locale.US, "%02d:%02d", s / 60, s % 60) : String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60); }

    static String next(Predictor.Forecast f, long now, boolean h24) {
        if (!f.known) return "اضغط لما تجي أو تنقطع";
        if (f.stale) return "سجّل من جديد ليرجع التوقع";
        if (f.next < 0) return "من " + clock(f.since, h24) + "، عم اتعلّم النمط";
        String at = clock(round(f.next), h24);
        if (f.late) return "كان المفروض " + (f.on ? "تنقطع " : "تجي ") + at;
        if (f.over) return (f.on ? "طوّلت، ممكن تنقطع حوالي " : "تأخرت، ممكن تجي حوالي ") + at;
        return (f.on ? "بتنقطع حوالي " : "بتجي حوالي ") + at + (days(round(f.next), now) > 0 ? " بكرا" : "");
    }

    /** When this state began. With a sure time, what follows is how long it has lasted. */
    static String since(Predictor.Forecast f, boolean h24) {
        if (!f.known || f.stale) return "";
        if (f.sure) return (f.on ? "إجت " : "انقطعت ") + clock(f.since, h24) + "، صرلها";
        return f.assumed ? (f.on ? "إجت تقريباً " : "انقطعت تقريباً ") + clock(round(f.since), h24) : (f.on ? "تأكدت إنها واصلة " : "تأكدت إنها مقطوعة ") + clock(f.seen, h24);
    }

    static String ago(long ms) { long m = Math.max(0, ms / 60000); return m < 1 ? "أقل من دقيقة" : m < 60 ? m + " د" : m / 60 + ":" + String.format(Locale.US, "%02d", m % 60) + " س"; }

    /** The answer that says no to the guess, or that a late change has not come. */
    static String no(Predictor.Forecast f) {
        if (!f.assumed) return f.on ? "لسا في كهربا" : "لسا مقطوعة";
        return (f.flips == 1 ? "لأ، لسا " : "لأ، هلأ ") + (f.on ? "مقطوعة" : "في كهربا");
    }

    static String entry(Predictor.Event e) { return e.kind == Predictor.CHANGE ? (e.on ? "إجت" : "انقطعت") : (e.kind == Predictor.STILL ? "كانت لسا " : "كانت ") + (e.on ? "واصلة" : "مقطوعة"); }

    static String trust(Predictor.Forecast f) {
        if (!f.known || f.stale || f.next < 0) return "";
        if (f.method == Predictor.MANUAL) return "حسب جدولك";
        if (f.error < 0) return "توقع أولي";
        long m = Math.max(5, Math.round(f.error / 300000.0) * 5);
        return m < 60 ? "±" + m + " د" : "±" + String.format(Locale.US, "%.1f", m / 60.0).replace(".0", "") + " س";
    }

    static String length(long ms) {
        long m = Math.round(ms / 300000.0) * 5; if (m < 60) return m + " د";
        return m % 60 == 0 ? m / 60 + " س" : m / 60 + ":" + String.format(Locale.US, "%02d", m % 60) + " س";
    }
}
