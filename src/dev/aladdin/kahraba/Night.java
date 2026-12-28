package dev.aladdin.kahraba;

import java.util.ArrayList;
import java.util.List;

/** What the charger saw while nobody looked. Pure Java, tested without a phone. */
final class Night {
    static final class Entry { final long t; final boolean on, doubt; Entry(long t, boolean on, boolean doubt) { this.t = t; this.on = on; this.doubt = doubt; } }

    static final long FLICKER = 90000L;

    /**
     * Takes in what the charger says now. base: the state when the watch began.
     * doubt: the phone was in use, so a hand may have moved the cable.
     * Returns the entry that is new, or one that a flicker took back, or null with no change.
     */
    static Entry add(List<Entry> list, boolean base, long t, boolean on, boolean doubt) {
        int n = list.size(); boolean now = n == 0 ? base : list.get(n - 1).on;
        if (on == now) return null;
        if (n > 0 && t - list.get(n - 1).t < FLICKER) return list.remove(n - 1);
        Entry e = new Entry(t, on, doubt); list.add(e);
        while (list.size() > 400) list.remove(0);
        return e;
    }

    static String save(List<Entry> l) { StringBuilder b = new StringBuilder(); for (Entry e : l) b.append(e.t).append(e.on ? ",1" : ",0").append(e.doubt ? ",1;" : ",0;"); return b.toString(); }

    static List<Entry> read(String s) {
        List<Entry> out = new ArrayList<>();
        for (String p : s.split(";")) { String[] x = p.split(","); if (x.length == 3) out.add(new Entry(Long.parseLong(x[0]), x[1].equals("1"), x[2].equals("1"))); }
        return out;
    }
}
