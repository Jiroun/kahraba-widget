package dev.aladdin.kahraba;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.List;

/** Draws the widget. All measures are in dp. The places of the 2 buttons match res/layout/widget.xml. */
final class Painter {
    static final class Look { int opacity = 100; float scale = 1; boolean dark = true, h24 = false; Typeface regular, bold; String name = ""; }

    static final float COMPACT = 92;
    private static final float PAD = 14;
    private final Canvas c; private final Look k; private final int bg, ink, soft, on, off, onAccent, line;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    private Painter(Canvas c, Look k) {
        this.c = c; this.k = k; boolean d = k.dark;
        bg = d ? 0x15181F : 0xFBF8F1; ink = d ? 0xFFF5F3EE : 0xFF1B1D22; soft = d ? 0xFFB9BDC7 : 0xFF50545E; on = d ? 0xFFFFC44D : 0xFF8F5A00; off = d ? 0xFF9DB6D6 : 0xFF3F5B7D; onAccent = d ? 0xFF15181F : 0xFFFFFFFF; line = d ? 0x33FFFFFF : 0x2B1B1D22;
    }

    /** Room for the row that answers the guess. */
    static boolean asks(float h, Predictor.Forecast f) { return h >= 160 && Predictor.asks(f); }

    /** Where the running clock goes: its right edge, its middle and its size, in dp. */
    static final class Spot { float x, y, size; int color; }

    private boolean live; private Spot spot;

    static void draw(Canvas c, float w, float h, Look k, Predictor.Forecast f, long now) { new Painter(c, k).all(w, h, f, now); }

    /** Leaves room for the running clock, which the widget lays over the picture. Returns null with no such place. */
    static Spot drawLive(Canvas c, float w, float h, Look k, Predictor.Forecast f, long now) { Painter p = new Painter(c, k); p.live = true; p.all(w, h, f, now); return p.spot; }

    private float widthOf(String s, float size, boolean bold) { p.setTypeface(bold ? k.bold : k.regular); p.setTextSize(size); return p.measureText(s); }

    /** Text with its middle at y. align: 1 right edge at x, 0 centered, -1 left edge. It shrinks to fit max. */
    private void text(String s, float x, float y, float size, boolean bold, int color, int align, float max, boolean shade) {
        float w = widthOf(s, size, bold); p.setStyle(Paint.Style.FILL); p.setColor(color);
        if (w > max && w > 0) { p.setTextSize(size * max / w); w = max; }
        p.setTextAlign(Paint.Align.LEFT);
        if (shade && k.opacity < 60) p.setShadowLayer(2.5f, 0, 0.5f, k.dark ? 0xB0000000 : 0xB0FFFFFF);
        c.drawText(s, align > 0 ? x - w : align == 0 ? x - w / 2 : x, y + p.getTextSize() * 0.35f, p);
        p.clearShadowLayer();
    }

    /** The line on the next change: the longest way to say it that stays readable in this width. */
    private void nextLine(Predictor.Forecast f, long now, float right, float y, float size, float max) {
        String s = Words.nextLeft(f, now, k.h24);
        if (Words.counts(f, now) && widthOf(s, size, false) > max * 1.1f) { s = Words.brief(f, now, k.h24); if (widthOf(s, size, false) > max * 1.3f) s = Words.next(f, now, k.h24); }
        text(s, right, y, size, false, ink, 1, max, true);
    }

    /** The running clock since the last change: its place in the widget, or its words in a picture that stands still. */
    private void clock(float x, float y, float size, String still, float max) {
        if (!live) { text(still, x, y, size, true, ink, 1, max, true); return; }
        spot = new Spot(); spot.x = x; spot.y = y; spot.size = size; spot.color = ink;
    }

    private void bolt(float x, float y, float s, int color, boolean cut) {
        Path b = new Path(); b.moveTo(x + .12f * s, y - .5f * s); b.lineTo(x - .36f * s, y + .1f * s); b.lineTo(x - .04f * s, y + .1f * s); b.lineTo(x - .12f * s, y + .5f * s); b.lineTo(x + .36f * s, y - .12f * s); b.lineTo(x + .04f * s, y - .12f * s); b.lineTo(x + .12f * s, y - .5f * s);
        p.setColor(color); p.setStyle(Paint.Style.FILL); if (cut) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setStrokeCap(Paint.Cap.ROUND); }
        c.drawPath(b, p);
        if (cut) { p.setStrokeWidth(2); c.drawLine(x - .42f * s, y - .42f * s, x + .42f * s, y + .42f * s, p); }
    }

    private void button(float x, float y, float w, float h, String s, int color, boolean full) {
        p.setColor(color); p.setStyle(full ? Paint.Style.FILL : Paint.Style.STROKE); p.setStrokeWidth(1.5f);
        c.drawRoundRect(new RectF(x + .75f, y + .75f, x + w - .75f, y + h - .75f), h / 2, h / 2, p);
        text(s, x + w / 2, y + h / 2, Math.min(15 * k.scale, h * 0.45f), true, full ? onAccent : color, 0, w - 14, !full);
    }

    private void answer(float x, float y, float w, String s) {
        p.setStyle(Paint.Style.FILL); p.setColor(line); c.drawRoundRect(new RectF(x, y, x + w, y + 34), 12, 12, p);
        text(s, x + w / 2, y + 17, Math.min(14 * k.scale, 16), false, ink, 0, w - 12, true);
    }

    private void all(float w, float h, Predictor.Forecast f, long now) {
        p.setStyle(Paint.Style.FILL); p.setColor(bg | (Math.round(k.opacity * 2.55f) << 24));
        float r = Math.min(22, h / 2); c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
        int color = !f.known ? ink : f.on ? on : off; float s = k.scale, right = w - PAD, iw = w - 2 * PAD;
        String state = Words.state(f), trust = Words.trust(f);
        // The button for the change that comes next is the full one.
        boolean wantOn = !f.known || !f.on, wantOff = f.known && f.on;
        if (h < COMPACT) {
            float bh = Math.min(38, h - 16), y = h / 2, room = w - 124 - PAD - 6; float z = Math.min(s, h / 52);
            button(8, y - bh / 2, 55, bh, "انقطعت", off, wantOff); button(67, y - bh / 2, 55, bh, "إجت", on, wantOn);
            text(state, right, y - 10 * z, 16 * z, true, color, 1, room, true);
            nextLine(f, now, right, y + 11 * z, 12 * z, room);
            return;
        }
        float by = h - 8 - 40, bw = (w - 24) / 2;
        button(8, by, bw, 40, "انقطعت", off, wantOff); button(16 + bw, by, bw, 40, "إجت", on, wantOn);
        boolean ask = asks(h, f);
        if (ask) {
            String no = f.assumed && w < 240 ? "لأ" : Words.no(f);
            if (f.assumed) { answer(8, by - 40, bw, no); answer(16 + bw, by - 40, bw, "إي، صح"); } else answer(8, by - 40, w - 16, no);
        }
        float top = PAD - 2, room = by - (ask ? 48 : 8) - top;
        String since = Words.since(f, k.h24); boolean hasSince = !since.isEmpty() && room >= 72 * s;
        float unit = hasSince ? 73 : 52, head = 22 * s, words = unit * s, bar = 34;
        boolean hasHead = room >= head + words, hasBar = !f.spans.isEmpty() && room >= (hasHead ? head : 0) + words + bar;
        float rest = room - (hasHead ? head : 0) - words - (hasBar ? bar : 0); List<Predictor.Span> ups = new ArrayList<>();
        for (Predictor.Span x : f.spans) if (x.on && x.from > now && x.to < now + Predictor.DAY) ups.add(x);
        float pitch = 24 * s; int rows = hasBar ? Math.min(ups.size(), (int) ((rest - 24 * s) / pitch)) : 0; if (rows < 1) rows = 0;
        float list = rows > 0 ? rows * pitch + 24 * s : 0, slack = rest - list, y = top;
        if (hasHead) {
            float tw = trust.isEmpty() ? 0 : Math.min(widthOf(trust, 12 * s, false), iw * 0.4f);
            text(k.name, right, y + head / 2, 13 * s, false, soft, 1, iw - tw - 10, true);
            if (tw > 0) text(trust, PAD, y + head / 2, 12 * s, false, soft, -1, tw, true);
            y += head;
        }
        float z = hasHead ? s * Math.min(1.35f, 1 + Math.max(0, slack) / (words * 2)) : Math.min(s, room / unit), wordsH = unit * z, spare = hasHead ? Math.max(0, slack - (wordsH - words)) : 0; y += spare / 2;
        bolt(right - 9 * z, y + 15 * z, 24 * z, color, f.known && !f.on);
        text(state, right - 25 * z, y + 15 * z, 23 * z, true, color, 1, iw - 25 * z, true);
        nextLine(f, now, right, y + 41 * z, 15 * z, iw);
        if (hasSince) {
            float size = 13.5f * z, sy = y + 63 * z, clock = f.sure ? 4.4f * size : 0; if (f.sure && iw < 210) since = "صرلها";
            float sw = Math.min(widthOf(since, size, false), iw - clock); text(since, right, sy, size, false, soft, 1, iw - clock, true);
            if (f.sure) clock(right - sw - 5, sy, size, Words.timer(now - f.since), iw - sw - 5);
        }
        y += wordsH + spare / 2;
        if (hasBar) { bar(PAD, y + 6, iw, f, now); y += bar; }
        if (rows > 0) {
            text("الوصل المتوقع", right, y + 13 * s, 12 * s, false, soft, 1, iw, true); y += 24 * s;
            for (int i = 0; i < rows; i++) {
                Predictor.Span u = ups.get(i); float cy = y + pitch * (i + 0.5f), len = 52 * s;
                text(Words.clock(Words.round(u.from), k.h24) + " – " + Words.clock(Words.round(u.to), k.h24), right, cy, 14.5f * s, false, ink, 1, iw - len - 8, true);
                text(Words.length(u.to - u.from), PAD, cy, 13 * s, false, on, -1, len, true);
            }
        }
    }

    /** The next 24 hours, from now at the right. */
    private void bar(float x, float y, float w, Predictor.Forecast f, long now) {
        for (Predictor.Span u : f.spans) {
            float a = (u.from - now) / (float) Predictor.DAY * w, b = (u.to - now) / (float) Predictor.DAY * w; if (b - a < 2) continue;
            p.setStyle(Paint.Style.FILL); p.setColor(u.on ? on : line); float bh = u.on ? 10 : 4;
            c.drawRoundRect(new RectF(x + w - b + 1, y + 5 - bh / 2, x + w - a - 1, y + 5 + bh / 2), 3, 3, p);
        }
        text("هلأ", x + w, y + 20, 11, false, soft, 1, 40, true);
        for (int i = 1; i < 4; i++) { long t = now + i * 6 * Predictor.HOUR; t = (t + Predictor.HOUR / 2) / Predictor.HOUR * Predictor.HOUR; String s = Words.clock(t, k.h24).replace(":00", ""); text(k.h24 ? s + ":00" : s, x + w - (t - now) / (float) Predictor.DAY * w, y + 20, 11, false, soft, 0, 50, true); }
    }
}
