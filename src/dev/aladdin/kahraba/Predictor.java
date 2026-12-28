package dev.aladdin.kahraba;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Learns when the power comes and goes from the changes that the person logs. Pure Java, tested without a phone.
 * Three ways: HOURS (a stretch lasts as long as those that began at about this hour, so nights and days differ), CYCLE (as long as the last ones,
 * whatever the hour) and CLOCK (changes come at the same hours each day).
 * Both are tried on the log itself, and the one that would have been closer is used.
 */
final class Predictor {
    static final long MIN = 60000L, HOUR = 60 * MIN, DAY = 24 * HOUR, GAP = 36 * HOUR; // a longer stretch is a pause in the log
    static final long LONG = 12 * HOUR; // so is one over this, until 2 of the last 5 of its kind were. Both are measured from the last "still" on
    static final int CYCLE = 0, CLOCK = 1, MANUAL = 2, HOURS = 3;

    /**
     * CHANGE: it changed to this state at t. STILL: at t it was still in the state of the change before, so that stretch goes on.
     * HOLE: an entry was deleted here, so nothing is learned from the stretch around it.
     * SEEN: at t it was in this state, and nobody knows since when. since is a guess, and no stretch is learned across it.
     */
    static final int CHANGE = 0, STILL = 1, SEEN = 2, HOLE = 3;

    static final class Event {
        final long t, since; final boolean on; final int kind;
        long sure; // the last time that a STILL mark confirmed this stretch, else t. Set by changes()
        Event(long t, boolean on) { this(t, on, CHANGE, t); }
        Event(long t, boolean on, int kind, long since) { this.t = t; this.on = on; this.kind = kind; this.since = since; sure = t; }
    }
    static final class Span { final long from, to; final boolean on; Span(long from, long to, boolean on) { this.from = from; this.to = to; this.on = on; } }

    static final class Forecast {
        boolean known;            // there is a log
        boolean on;               // the state now, logged or assumed
        boolean assumed;          // changes were expected since the last log, and none was logged
        boolean stale;            // the last log is too old
        long since, next = -1;    // the state's start, and its expected end. next is -1 with nothing learned yet
        int flips; long before;   // how many changes were assumed, and the start of the stretch before the last of them
        boolean sure;             // since is a logged time, not a guess
        long seen;                // the last time that this state was logged or confirmed
        boolean over;             // seen to last longer than usual
        boolean late;             // next has passed a short while ago with no log
        long error = -1;          // how far off the last guesses were, in ms. -1: too few to say
        int method = CYCLE;
        List<Span> spans = new ArrayList<>(); // from now on, 24 hours
    }

    final long manualOn, manualOff; final boolean onlyManual;
    Predictor(long manualOn, long manualOff, boolean onlyManual) { this.manualOn = manualOn; this.manualOff = manualOff; this.onlyManual = onlyManual && manualOn > 0 && manualOff > 0; }

    static long median(List<Long> v) {
        if (v.isEmpty()) return -1;
        List<Long> s = new ArrayList<>(v); Collections.sort(s); int n = s.size();
        return n % 2 == 1 ? s.get(n / 2) : (s.get(n / 2 - 1) + s.get(n / 2)) / 2;
    }

    /** The log without the STILL marks, each of which confirms the stretch that it stands in. All the learning works on this. */
    static List<Event> changes(List<Event> ev) {
        List<Event> out = new ArrayList<>(); Event a = null;
        for (Event e : ev) if (e.kind != STILL) { a = new Event(e.t, e.on, e.kind, e.since); out.add(a); } else if (a != null && a.kind != HOLE && a.on == e.on) a.sure = e.t;
        return out;
    }

    /** How long nobody said a word before the change b: only this part can hide forgotten taps. */
    private static long silent(Event a, Event b) { return b.t - a.sure; }

    private static boolean whole(Event a, Event b) { return a.kind == CHANGE && b.kind == CHANGE && a.on != b.on && silent(a, b) < GAP; }

    /** The longest stretch of this state that is believed among the first n events: 12 hours, or more once such long ones come again. */
    private static long limit(List<Event> ev, int n, boolean on) {
        int seen = 0, over = 0;
        for (int i = n - 2; i >= 0 && seen < 5; i--) if (ev.get(i).on == on && whole(ev.get(i), ev.get(i + 1))) { seen++; if (silent(ev.get(i), ev.get(i + 1)) > LONG) over++; }
        return over >= 2 ? GAP : LONG;
    }

    private static boolean fits(List<Event> ev, int i, long limit) { return whole(ev.get(i), ev.get(i + 1)) && silent(ev.get(i), ev.get(i + 1)) <= limit; }

    /** The usual length of a state: the median of its last 5 whole stretches among the first n events. */
    static long usual(List<Event> ev, int n, boolean on) {
        List<Long> v = new ArrayList<>(); long limit = limit(ev, n, on);
        for (int i = n - 2; i >= 0 && v.size() < 5; i--) if (ev.get(i).on == on && fits(ev, i, limit)) v.add(ev.get(i + 1).t - ev.get(i).t);
        return median(v);
    }

    private long byCycle(List<Event> ev, int n, long t, boolean on) {
        long d = onlyManual ? -1 : usual(ev, n, on);
        if (d <= 0) d = on ? manualOn : manualOff;
        return d > 0 ? t + d : -1;
    }

    /** How much a past stretch says about one that begins at t: more if it began near this hour of the day, and more if it is recent. */
    private static double weight(long began, long t) {
        double h = (Math.abs(t - began) % DAY) / (double) HOUR; if (h > 12) h = 24 - h;
        return (0.01 + Math.exp(-h * h / (2 * 2.5 * 2.5))) * Math.pow(0.5, (t - began) / (4.0 * DAY));
    }

    private long byHours(List<Event> ev, int n, long t, boolean on) {
        List<long[]> d = new ArrayList<>(); List<Double> w = new ArrayList<>(); double all = 0; long limit = limit(ev, n, on);
        for (int i = n - 2; i >= 0 && d.size() < 60; i--) if (ev.get(i).on == on && fits(ev, i, limit)) {
            long len = ev.get(i + 1).t - ev.get(i).t; double x = weight(ev.get(i).t, t); int at = 0; while (at < d.size() && d.get(at)[0] < len) at++;
            d.add(at, new long[]{len}); w.add(at, x); all += x;
        }
        if (d.isEmpty()) return -1;
        // the weighted median, sliding between its 2 neighbors
        double before = 0, half = all / 2, lastMid = 0; long lastLen = d.get(0)[0];
        for (int i = 0; i < d.size(); i++) {
            double mid = before + w.get(i) / 2;
            if (mid >= half) return t + (i == 0 ? d.get(0)[0] : lastLen + Math.round((d.get(i)[0] - lastLen) * (half - lastMid) / (mid - lastMid)));
            before += w.get(i); lastMid = mid; lastLen = d.get(i)[0];
        }
        return t + lastLen;
    }

    /** The usual length by night (its middle between 22:00 and 6:00) or by day, of the last 5 days. */
    static long usual(List<Event> ev, boolean on, boolean night, java.util.TimeZone z) {
        List<Long> v = new ArrayList<>(); int n = ev.size(); long limit = limit(ev, n, on);
        for (int i = n - 2; i >= 0 && ev.get(n - 1).t - ev.get(i).t < 5 * DAY; i--) if (ev.get(i).on == on && fits(ev, i, limit)) {
            long mid = (ev.get(i).t + ev.get(i + 1).t) / 2; long h = ((mid + z.getOffset(mid)) % DAY) / HOUR;
            if ((h >= 22 || h < 6) == night) v.add(ev.get(i + 1).t - ev.get(i).t);
        }
        return median(v);
    }

    /** The next change of this kind on each of the last 7 days after the same hour. */
    private long byClock(List<Event> ev, int n, long t, boolean on) {
        List<Long> v = new ArrayList<>();
        for (int d = 1; d <= 7 && v.size() < 5; d++) {
            long s = t - d * DAY;
            if (ev.get(0).t > s + HOUR) break;
            for (int i = 0; i < n; i++) { Event e = ev.get(i); if (e.kind == HOLE && e.t > s) break; if (e.kind == CHANGE && e.on != on && e.t > s + 10 * MIN) { if (e.t <= s + DAY) v.add(e.t + d * DAY); break; } }
        }
        return v.size() >= 2 ? median(v) : -1;
    }

    private long guess(List<Event> ev, int n, long t, boolean on, int method) {
        long g = onlyManual ? -1 : method == CLOCK ? byClock(ev, n, t, on) : -1;
        if (g <= 0 && !onlyManual && method != CYCLE) g = byHours(ev, n, t, on);
        return g > 0 ? g : byCycle(ev, n, t, on);
    }

    /** The errors that a way would have made on the last 16 changes, the newest first, knowing only what came before each. -1: no guess. */
    private List<Long> errors(List<Event> ev, int method) {
        List<Long> v = new ArrayList<>();
        for (int i = ev.size() - 1; i >= 2 && v.size() < 16; i--) {
            Event a = ev.get(i - 1), b = ev.get(i);
            if (!fits(ev, i - 1, limit(ev, ev.size(), a.on))) continue;
            long g = method == CLOCK ? byClock(ev, i, a.t, a.on) : method == HOURS ? byHours(ev, i, a.t, a.on) : byCycle(ev, i, a.t, a.on);
            v.add(g > 0 ? Math.abs(g - b.t) : -1L);
        }
        return v;
    }

    /** Is way a clearly better than way b, on the changes that both could guess? */
    private static boolean better(List<Long> a, List<Long> b) {
        double x = 0, y = 0; int n = 0;
        for (int i = 0; i < a.size(); i++) if (a.get(i) >= 0 && b.get(i) >= 0) { x += a.get(i); y += b.get(i); n++; }
        return n >= 4 && x < 0.85 * y;
    }

    /** The end of a stretch that was seen to last until seen, past its usual end: what longer ones of the past did,
     * else as long again as it is over, from half an hour to 3 hours. So the questions come further and further apart. */
    private long overrun(List<Event> ev, int n, long start, long seen, boolean on, long usualEnd) {
        List<Long> longer = new ArrayList<>();
        for (int i = n - 2; i >= 0 && longer.size() < 5; i--) if (ev.get(i).on == on && whole(ev.get(i), ev.get(i + 1)) && ev.get(i + 1).t - ev.get(i).t > seen - start + 5 * MIN) longer.add(ev.get(i + 1).t - ev.get(i).t);
        return longer.isEmpty() ? seen + Math.max(30 * MIN, Math.min(3 * HOUR, Math.max((usualEnd - start) / 6, seen - usualEnd))) : start + median(longer);
    }

    Forecast forecast(List<Event> log, long now) {
        Forecast f = new Forecast(); List<Event> ev = changes(log); int n = ev.size();
        if (n == 0) return f;
        Event last = ev.get(n - 1); long start = last.kind == SEEN ? last.since : last.t, seen = last.t;
        for (Event e : log) if (e.kind == STILL && e.on == last.on && e.t > seen) seen = e.t;
        f.known = true; f.on = last.on; f.since = start; f.seen = last.t; f.sure = last.kind == CHANGE;
        if (now - seen > 3 * DAY) { f.stale = true; return f; }
        List<Long> used = errors(ev, onlyManual ? CYCLE : HOURS);
        if (onlyManual) f.method = MANUAL;
        else {
            f.method = HOURS; List<Long> cycle = errors(ev, CYCLE), clock = errors(ev, CLOCK);
            if (better(cycle, used)) { f.method = CYCLE; used = cycle; }
            if (better(clock, used)) { f.method = CLOCK; used = clock; }
        }
        List<Long> known = new ArrayList<>(); for (long x : used) if (x >= 0) known.add(x); used = known;
        if (used.size() >= 4) f.error = median(used);
        long grace = Math.max(20 * MIN, Math.min(f.error, HOUR)), t = start; boolean on = last.on;
        long next = guess(ev, n, t, on, f.method);
        if (next <= 0) return f;
        next = Math.max(next, t + 10 * MIN); f.before = t;
        if (seen > t && next <= seen + 5 * MIN) { next = overrun(ev, n, t, seen, on, next); f.over = true; }
        for (int i = 0; i < 80 && now - next > grace; i++) {
            f.flips++; f.over = false; f.sure = false; f.before = t; t = next; on = !on; next = guess(ev, n, t, on, f.method);
            if (next <= 0) return f;
            next = Math.max(next, t + 10 * MIN); f.assumed = true;
        }
        f.on = on; f.since = t; f.next = next; f.late = next <= now;
        long from = now, end = now + DAY; if (f.late) next = now + 5 * MIN;
        for (int i = 0; i < 80 && from < end; i++) {
            f.spans.add(new Span(from, Math.min(next, end), on));
            from = next; on = !on; next = guess(ev, n, from, on, f.method);
            if (next <= 0) break;
            next = Math.max(next, from + 10 * MIN);
        }
        return f;
    }

    static final int ADDED = 0, SAME = 1, CORRECTED = 2;

    /** A tap. The other button within 3 minutes takes a wrong tap back. The same state again counts only if a change was missed. */
    int tap(List<Event> ev, long now, boolean on) {
        List<Event> ch = changes(ev); Event last = ch.isEmpty() ? null : ch.get(ch.size() - 1);
        if (last != null && last.on == on) {
            Forecast f = forecast(ev, now);
            if (now - last.t < 20 * MIN || !f.assumed && !f.stale) return SAME;
        } else if (last != null && last.kind == CHANGE && now - last.t < 3 * MIN) {
            for (int i = ev.size() - 1; i >= 0; i--) if (ev.get(i).t == last.t && ev.get(i).kind == CHANGE) { ev.remove(i); break; }
            trim(ev); ch = changes(ev);
            if (!ch.isEmpty() && ch.get(ch.size() - 1).on == on) return CORRECTED;
        }
        put(ev, new Event(now, on));
        return ADDED;
    }

    private static void put(List<Event> ev, Event e) { ev.add(e); while (ev.size() > 400) ev.remove(0); }

    /** Is there a guess to answer: a state that is only assumed, or a change that is late? */
    static boolean asks(Forecast f) { return f.known && !f.stale && (f.assumed || f.late); }

    /** The answer to the guess. right: it is as the widget says. No time of a change is made up. */
    boolean answer(List<Event> ev, long now, boolean right) {
        Forecast f = forecast(ev, now); if (!asks(f)) return false;
        Event e;
        if (!f.assumed) e = new Event(now, f.on, STILL, now);                      // late: it has not changed yet
        else if (right) e = new Event(now, f.on, SEEN, f.since);
        else if (f.flips == 1) e = new Event(now, !f.on, STILL, now);              // the assumed change has not come
        else e = new Event(now, !f.on, SEEN, f.before);
        if (e.kind == STILL && ev.get(ev.size() - 1).kind == STILL) ev.remove(ev.size() - 1); // only the newest counts
        put(ev, e); return true;
    }

    /** A change typed in later, put in its place by time. */
    static void insert(List<Event> ev, long t, boolean on) { insert(ev, new Event(t, on)); }

    static void insert(List<Event> ev, Event e) {
        long t = e.t; if (e.kind == CHANGE) fill(ev, t);
        for (int i = ev.size() - 1; i >= 0; i--) if (Math.abs(ev.get(i).t - t) < MIN) ev.remove(i);
        int i = 0; while (i < ev.size() && ev.get(i).t < t) i++;
        ev.add(i, e);
    }

    /** Deletes the entry at t. Between 2 others it leaves a hole, so that the stretches around it do not become one long false one. */
    static void delete(List<Event> ev, long t) {
        for (int i = 0; i < ev.size(); i++) if (ev.get(i).t == t && ev.get(i).kind != HOLE) {
            Event e = ev.get(i); if (e.kind == STILL) ev.remove(i); else ev.set(i, new Event(t, e.on, HOLE, t));
            trim(ev); return;
        }
    }

    /** A hole at either end of the log says nothing. */
    private static void trim(List<Event> ev) {
        while (!ev.isEmpty() && ev.get(0).kind == HOLE) ev.remove(0);
        while (!ev.isEmpty() && ev.get(ev.size() - 1).kind == HOLE) ev.remove(ev.size() - 1);
    }

    /** An entry typed in at t fills the holes between its neighbors. */
    private static void fill(List<Event> ev, long t) {
        long a = Long.MIN_VALUE, b = Long.MAX_VALUE;
        for (Event e : ev) if (e.kind != HOLE) { if (e.t <= t) a = Math.max(a, e.t); else b = Math.min(b, e.t); }
        for (int i = ev.size() - 1; i >= 0; i--) if (ev.get(i).kind == HOLE && ev.get(i).t > a && ev.get(i).t < b) ev.remove(i);
    }

    /** Moves an entry to its right time, between its neighbors. A state seen by chance becomes a change with a time. Returns false if it does not fit. */
    static boolean move(List<Event> ev, long from, long to, long now) {
        Event it = null, before = null, after = null;
        for (Event e : ev) if (e.kind != HOLE) { if (e.t == from) it = e; else if (it == null) before = e; else if (after == null) after = e; }
        if (it == null || to > now || before != null && to <= before.t || after != null && to >= after.t) return false;
        // a hole stays on its side of the entry
        for (int i = 0; i < ev.size(); i++) { Event e = ev.get(i); if (e.kind == HOLE && (e.t < from) != (e.t < to)) { long t = e.t < from ? (before == null ? to - 1 : (before.t + to) / 2) : (after == null ? to + 1 : (after.t + to) / 2); ev.set(i, new Event(t, e.on, HOLE, t)); } }
        ev.set(ev.indexOf(it), new Event(to, it.on)); return true;
    }

    static String save(List<Event> ev) { StringBuilder b = new StringBuilder(); for (Event e : ev) { b.append(e.t).append(e.on ? ",1" : ",0"); if (e.kind != CHANGE) b.append(',').append(e.kind).append(',').append(e.since); b.append(';'); } return b.toString(); }

    static List<Event> read(String s) {
        List<Event> out = new ArrayList<>();
        for (String p : s.split(";")) { String[] x = p.split(","); if (x.length == 2) out.add(new Event(Long.parseLong(x[0]), x[1].equals("1"))); else if (x.length == 4) out.add(new Event(Long.parseLong(x[0]), x[1].equals("1"), Integer.parseInt(x[2]), Long.parseLong(x[3]))); }
        return out;
    }
}
