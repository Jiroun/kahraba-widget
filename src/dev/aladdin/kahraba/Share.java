package dev.aladdin.kahraba;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/**
 * The log as a line of plain text, to send in any chat or keep in a file:
 * KAHRABA1;n=name;h=on,off half hours;t=first minute;e=minutes since the change before, then N (on) or F (off), ...;c=check;END
 * With states of which nobody knows the start (S on, Z off) it is KAHRABA2, which apps before 1.3 do not read. A hole goes as such a state too. Of the STILL marks only those go along that vouch for
 * a long stretch (T on, Y off). Then it is KAHRABA3, which apps before 1.12 do not read.
 * Numbers are in base 36. Pure Java, tested without a phone.
 */
final class Share {
    static final class Data { String name = ""; int on, off; List<Predictor.Event> events = new ArrayList<>(); }

    private static final Pattern CODE = Pattern.compile("KAHRABA[123];n=([^;]*);h=(\\d{1,2}),(\\d{1,2});t=([0-9a-z]{1,8});e=((?:[0-9a-z]{1,6}[NFSZTY])*);c=([0-9a-z]{1,8});END");

    private static String check(String s) { CRC32 c = new CRC32(); try { c.update(s.getBytes("UTF-8")); } catch (UnsupportedEncodingException e) { throw new IllegalStateException(e); } return Long.toString(c.getValue(), 36); }

    static String write(Data d) {
        StringBuilder e = new StringBuilder(); List<Predictor.Event> ev = new ArrayList<>(); boolean two = false, three = false;
        for (Predictor.Event c : Predictor.changes(d.events)) { ev.add(c); if (c.sure - c.t > Predictor.LONG / 2) { ev.add(new Predictor.Event(c.sure, c.on, Predictor.STILL, c.sure)); three = true; } }
         long first = ev.isEmpty() ? 0 : ev.get(0).t / Predictor.MIN, last = first;
        for (Predictor.Event x : ev) { long m = x.t / Predictor.MIN; e.append(Long.toString(m - last, 36)).append(x.kind == Predictor.STILL ? (x.on ? 'T' : 'Y') : x.kind != Predictor.CHANGE ? (x.on ? 'S' : 'Z') : x.on ? 'N' : 'F'); two |= x.kind != Predictor.CHANGE; last = m; }
        String name; try { name = URLEncoder.encode(d.name, "UTF-8"); } catch (UnsupportedEncodingException x) { throw new IllegalStateException(x); }
        String body = (three ? "KAHRABA3" : two ? "KAHRABA2" : "KAHRABA1") + ";n=" + name + ";h=" + d.on + "," + d.off + ";t=" + Long.toString(first, 36) + ";e=" + e;
        return body + ";c=" + check(body) + ";END";
    }

    /** Finds the code in any text, also when a chat has wrapped its line. Returns null if it is missing, changed or empty. */
    static Data read(String text, long now) {
        if (text == null || text.length() > 200000) return null;
        Matcher m = CODE.matcher(text.replaceAll("[\\s\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]", ""));
        if (!m.find()) return null;
        String all = m.group(); if (!check(all.substring(0, all.lastIndexOf(";c="))).equals(m.group(6))) return null;
        Data d = new Data();
        try { d.name = URLDecoder.decode(m.group(1), "UTF-8").replaceAll("\\p{Cntrl}", " ").trim(); } catch (UnsupportedEncodingException | IllegalArgumentException e) { return null; }
        if (d.name.length() > 30) d.name = d.name.substring(0, 30);
        d.on = Math.min(48, Integer.parseInt(m.group(2))); d.off = Math.min(48, Integer.parseInt(m.group(3)));
        long t = Long.parseLong(m.group(4), 36); Matcher e = Pattern.compile("([0-9a-z]+)([NFSZTY])").matcher(m.group(5));
        while (e.find()) { t += Long.parseLong(e.group(1), 36); long at = t * Predictor.MIN; String k = e.group(2); if (at <= now) d.events.add(new Predictor.Event(at, "NST".contains(k), "TY".contains(k) ? Predictor.STILL : "SZ".contains(k) ? Predictor.SEEN : Predictor.CHANGE, at)); }
        trim(d.events);
        return d.events.isEmpty() ? null : d;
    }

    private static void trim(List<Predictor.Event> ev) { while (ev.size() > 400) ev.remove(0); }

    /** Both logs in one. The same change, logged by 2 people within 30 minutes, is kept once, as mine has it. */
    static List<Predictor.Event> merge(List<Predictor.Event> mine, List<Predictor.Event> other) {
        List<Predictor.Event> out = new ArrayList<>(mine);
        for (Predictor.Event o : other) {
            boolean twin = false; for (Predictor.Event x : mine) if (x.kind == o.kind && x.on == o.on && Math.abs(x.t - o.t) <= 30 * Predictor.MIN) { twin = true; break; }
            if (!twin) Predictor.insert(out, o);
        }
        trim(out); return out;
    }
}
