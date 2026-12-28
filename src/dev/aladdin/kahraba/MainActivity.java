package dev.aladdin.kahraba;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The log, the schedule and the look, with a live preview. */
public final class MainActivity extends Activity {
    private static final int INK = 0xFF1B1D22, SOFT = 0xFF50545E, ON = 0xFF8F5A00, OFF = 0xFF3F5B7D;
    private LinearLayout list, log; private ImageView preview; private TextView learned; private Button undo; private EditText name; private Button watch, always; private TextView watching; private boolean asking; private LinearLayout ask; private Button yes, no;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private SharedPreferences prefs() { return Store.prefs(this); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFF15181F);
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(0xFFFBF8F1); scroll.setFitsSystemWindows(true);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); list.setPadding(dp(20), dp(20), dp(20), dp(32)); list.setFocusableInTouchMode(true);
        scroll.addView(list); setContentView(scroll);

        label("كهربا", 24, true, 0);
        preview = new ImageView(this); preview.setPadding(dp(14), dp(18), dp(14), dp(18)); preview.setAdjustViewBounds(true); preview.setMaxHeight(dp(300));
        GradientDrawable wall = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF3A6EA5, 0xFF7C5AA6, 0xFFD9825B}); wall.setCornerRadius(dp(20)); preview.setBackground(wall); add(preview, 12);
        learned = label("", 14, false, 10);
        ask = new LinearLayout(this); LinearLayout.LayoutParams ya = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1), na = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1); na.setMarginStart(dp(10));
        yes = make("إي، صح", INK, new View.OnClickListener() { @Override public void onClick(View v) { say(Store.answer(MainActivity.this, true)); changed(true); } });
        no = make("", INK, new View.OnClickListener() { @Override public void onClick(View v) { say(Store.answer(MainActivity.this, false)); changed(true); } });
        ask.addView(yes, ya); ask.addView(no, na); add(ask, 10);
        pair("إجت الآن", "انقطعت الآن", new Pick() { @Override public void on(boolean on) { say(Store.said(Store.tap(MainActivity.this, on), on)); changed(true); } });
        button("إضافة الودجت للشاشة الرئيسية", INK, 10, new View.OnClickListener() { @Override public void onClick(View v) { pin(); } });

        label("وأنا نايم", 17, true, 24);
        label("اشبك الموبايل على الشاحن بفيش كهربا عادي، مو فيش البطارية أو الأمبير، وشغّل المراقبة قبل ما تنام. الانقطاع الأقصر من دقيقة ونص ما بينحسب.", 14, false, 2);
        watch = make("", INK, new View.OnClickListener() { @Override public void onClick(View v) { if (WatchService.active(MainActivity.this)) wake(); else sleep(false); } }); add(watch, 10);
        watching = label("", 14, false, 6);
        label("عندك موبايل بيضل دايماً على الشاحن؟ شغّل عليه المراقبة الدائمة: بتسجّل كل قطع ووصل فوراً، بدون سؤال. لا تشغّلها على موبايل بتفصله وبتشبكه أنت، لأن كل فصلة بتنحسب انقطاع.", 14, false, 14);
        always = make("", INK, new View.OnClickListener() { @Override public void onClick(View v) { if (WatchService.active(MainActivity.this)) wake(); else sleep(true); } }); add(always, 10);
        button("السماح بالعمل بالخلفية", OFF, 6, new View.OnClickListener() { @Override public void onClick(View v) { battery(); } });

        label("نسيت تسجّل؟ أضف بوقت سابق", 17, true, 24);
        pair("إجت الساعة…", "انقطعت الساعة…", new Pick() { @Override public void on(boolean on) { past(on); } });

        label("اسم الخط", 17, true, 24);
        name = new EditText(this); name.setText(prefs().getString("name", "خطي")); name.setHint("مثلاً: البيت، خط السوق"); name.setSingleLine(true); name.setTextSize(16); name.setTextColor(INK); name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(30)});
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int n, int m) { }
            @Override public void onTextChanged(CharSequence s, int a, int n, int m) { }
            @Override public void afterTextChanged(Editable e) { prefs().edit().putString("name", e.toString().trim()).apply(); changed(true); }
        });
        add(name, 4);

        label("جدول تقريبي", 17, true, 24);
        label("إذا بتعرف الساعات، التوقع بيبدأ منها لحد ما يتعلّم من تسجيلك.", 14, false, 2);
        hours("ساعات الوصل", "mon"); hours("ساعات القطع", "moff");
        CheckBox only = check("اعتمد على هالجدول فقط، بدون تعلّم", prefs().getBoolean("manual", false));
        only.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { @Override public void onCheckedChanged(CompoundButton v, boolean on) { prefs().edit().putBoolean("manual", on).apply(); changed(true); } });

        label("آخر التسجيلات", 17, true, 24);
        label("اضغط على أي تسجيل لتعدّل وقته.", 14, false, 2);
        log = new LinearLayout(this); log.setOrientation(LinearLayout.VERTICAL); add(log, 4);

        label("مشاركة البيانات", 17, true, 24);
        label("جارك على نفس الخط بيقدر يستورد تسجيلاتك وبيبدأ التوقع عنده جاهز. بينبعت اسم الخط وأوقات الوصل والقطع، ومنها ممكن ينعرف وين خطك.", 14, false, 2);
        button("مشاركة بياناتي", ON, 10, new View.OnClickListener() { @Override public void onClick(View v) { send(); } });
        button("حفظها بملف", ON, 10, new View.OnClickListener() { @Override public void onClick(View v) { file(true); } });
        button("استيراد من النص المنسوخ", OFF, 10, new View.OnClickListener() { @Override public void onClick(View v) { paste(); } });
        button("استيراد من ملف", OFF, 10, new View.OnClickListener() { @Override public void onClick(View v) { file(false); } });
        undo = make("تراجع عن آخر استيراد", INK, new View.OnClickListener() { @Override public void onClick(View v) { back(); } }); add(undo, 10);

        slider("شفافية الخلفية", "opacity", 0, 100, 85, true);
        slider("حجم الخط", "size", 80, 130, 100, false);
        label("نوع الخط", 17, true, 24); RadioGroup fonts = new RadioGroup(this); String now = prefs().getString("font", "cairo");
        for (String[] f : Store.FONTS) radio(fonts, f[1] + "  الكهربا 5:20", "font", f[0], f[0].equals(now)).setTypeface(Store.font(this, f[0], false));
        add(fonts, 4);
        label("اللون", 17, true, 24); RadioGroup themes = new RadioGroup(this); String theme = prefs().getString("theme", "auto");
        radio(themes, "حسب الجهاز", "theme", "auto", theme.equals("auto")); radio(themes, "فاتح", "theme", "light", theme.equals("light")); radio(themes, "داكن", "theme", "dark", theme.equals("dark"));
        add(themes, 4);
        label("كل شي محفوظ على موبايلك فقط، والتطبيق ما بيستخدم الإنترنت.", 13, false, 24);
        list.requestFocus();
        if (b == null) received(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); received(i); }

    // The watch by the charger.

    /** fixed: a phone that stays on its charger. All goes straight into the log. */
    private void sleep(final boolean fixed) {
        if (!WatchService.plugged(this)) {
            new AlertDialog.Builder(this).setMessage("الموبايل مو عم يشحن هلأ. إذا الكهربا مقطوعة والشاحن مشبوك بالفيش، كمّل. وإذا الشاحن مو مشبوك، اشبكه أول.").setNegativeButton("إلغاء", null)
                    .setPositiveButton("كمّل", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) { watchNow(fixed); } }).show();
        } else watchNow(fixed);
    }

    private void watchNow(boolean fixed) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 9);
        WatchService.begin(this, fixed); changed(true);
    }

    private void wake() { WatchService.end(this); if (prefs().getBoolean("always", false)) { prefs().edit().putBoolean("always", false).putString("night", "").commit(); say("وقفت المراقبة الدائمة، وكل شي مسجّل"); } else review(); changed(true); }

    /** Nothing goes into the log before the person has looked at it. */
    private void review() {
        final List<Night.Entry> l = Night.read(prefs().getString("night", "")); if (asking) return;
        if (l.isEmpty()) { say("ما تغيّر شي بوقت المراقبة"); return; }
        asking = true; int n = l.size(); String[] words = new String[n]; final boolean[] take = new boolean[n]; boolean h24 = Store.look(this).h24; SimpleDateFormat day = new SimpleDateFormat("d/M", Locale.US);
        for (int i = 0; i < n; i++) { Night.Entry e = l.get(i); take[i] = !e.doubt; words[i] = (e.on ? "إجت " : "انقطعت ") + Words.clock(e.t, h24) + "  " + day.format(new Date(e.t)) + (e.doubt ? "\nغير مؤكد: يمكن أنت حركت الشاحن" : ""); }
        new AlertDialog.Builder(this).setTitle("شو صار وأنت نايم؟").setCancelable(false).setMultiChoiceItems(words, take, new DialogInterface.OnMultiChoiceClickListener() { @Override public void onClick(DialogInterface d, int i, boolean on) { take[i] = on; } })
                .setPositiveButton("إضافة المحدد", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                    List<Predictor.Event> add = new ArrayList<>(); for (int i = 0; i < take.length; i++) if (take[i]) add.add(new Predictor.Event(l.get(i).t, l.get(i).on));
                    Store.save(MainActivity.this, Share.merge(Store.events(MainActivity.this), add)); done(); } })
                .setNegativeButton("إهمال الكل", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) { done(); } }).show();
    }

    private void done() { asking = false; prefs().edit().putString("night", "").commit(); changed(true); }

    private void battery() { try { startActivity(new Intent("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS")); say("اختر كل التطبيقات، ثم كهربا، ثم عدم التحسين"); } catch (android.content.ActivityNotFoundException e) { say("افتح إعدادات البطارية واسمح لكهربا بالعمل بالخلفية"); } }

    // Sharing. The code itself is in Share.java.

    private String code() {
        Share.Data d = new Share.Data(); d.name = prefs().getString("name", "خطي"); d.on = prefs().getInt("mon", 0); d.off = prefs().getInt("moff", 0); d.events = Store.events(this);
        if (d.events.isEmpty()) { say("ما في تسجيلات لتتشارك بعد"); return null; }
        return "بيانات الكهربا، " + d.name + " (" + d.events.size() + " تسجيل). انسخ الرسالة كاملة، وبتطبيق كهربا اضغط: استيراد من النص المنسوخ\n\n" + Share.write(d);
    }

    private void send() { String s = code(); if (s != null) startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s), "مشاركة بيانات الكهربا")); }

    private void file(boolean save) {
        if (save && Store.events(this).isEmpty()) { say("ما في تسجيلات لتتحفظ بعد"); return; }
        Intent i = new Intent(save ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(save ? "text/plain" : "*/*"); if (save) i.putExtra(Intent.EXTRA_TITLE, "kahraba-data.txt");
        try { startActivityForResult(i, save ? 1 : 2); } catch (android.content.ActivityNotFoundException e) { say("ما في تطبيق ملفات على الجهاز"); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        if (request == 2) { bring(textOf(data.getData())); return; }
        String s = code(); if (s == null) return;
        try (OutputStream o = getContentResolver().openOutputStream(data.getData())) { o.write(s.getBytes("UTF-8")); say("انحفظ الملف"); } catch (Exception e) { say("ما انحفظ الملف"); }
    }

    private String textOf(Uri u) {
        try (InputStream in = getContentResolver().openInputStream(u)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) { out.write(b, 0, n); if (out.size() > 200000) return null; }
            return out.toString("UTF-8");
        } catch (Exception e) { return null; }
    }

    private void paste() {
        ClipData c = ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).getPrimaryClip();
        CharSequence s = c == null || c.getItemCount() == 0 ? null : c.getItemAt(0).coerceToText(this); bring(s == null ? null : s.toString());
    }

    private void received(Intent i) {
        if (i != null && "wake".equals(i.getAction())) { setIntent(new Intent(Intent.ACTION_MAIN)); if (WatchService.active(this)) wake(); return; }
        if (i == null || !Intent.ACTION_SEND.equals(i.getAction())) return;
        CharSequence s = i.getCharSequenceExtra(Intent.EXTRA_TEXT); Object u = i.getParcelableExtra(Intent.EXTRA_STREAM);
        setIntent(new Intent(Intent.ACTION_MAIN)); bring(s != null ? s.toString() : u instanceof Uri && "content".equals(((Uri) u).getScheme()) ? textOf((Uri) u) : null);
    }

    /** Shows what came, and changes nothing before a choice. */
    private void bring(String text) {
        final Share.Data d = Share.read(text, System.currentTimeMillis());
        if (d == null) { new AlertDialog.Builder(this).setMessage("ما لقيت بيانات كهربا سليمة. انسخ الرسالة كاملة، من أولها لآخر كلمة END، وجرّب مرة تانية.").setPositiveButton("تمام", null).show(); return; }
        SimpleDateFormat day = new SimpleDateFormat("d/M/yyyy", Locale.US); int n = d.events.size(); long last = d.events.get(n - 1).t;
        String words = "الخط: " + (d.name.isEmpty() ? "بدون اسم" : d.name) + "\nالتسجيلات: " + n + "\nمن " + day.format(new Date(d.events.get(0).t)) + " لـ " + day.format(new Date(last)) + "\n\nاستوردها فقط إذا كنت على نفس الخط." + (System.currentTimeMillis() - last > 3 * Predictor.DAY ? "\nآخر تسجيل فيها قديم، فالتوقع بيرجع بعد أول كبسة منك." : "");
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle("استيراد البيانات").setMessage(words).setNegativeButton("إلغاء", null);
        if (Store.events(this).isEmpty()) b.setPositiveButton("استيراد", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface x, int w) { take(d, false); } });
        else b.setPositiveButton("دمج مع تسجيلاتي", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface x, int w) { take(d, true); } })
                .setNeutralButton("استبدال تسجيلاتي", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface x, int w) { take(d, false); } });
        b.show();
    }

    private void take(Share.Data d, boolean merge) {
        SharedPreferences p = prefs(); List<Predictor.Event> mine = Store.events(this); boolean hours = p.getInt("mon", 0) == 0 && p.getInt("moff", 0) == 0;
        SharedPreferences.Editor e = p.edit().putString("before_log", Predictor.save(mine)).putString("before_name", p.getString("name", "خطي")).putInt("before_mon", p.getInt("mon", 0)).putInt("before_moff", p.getInt("moff", 0));
        if (hours) e.putInt("mon", d.on).putInt("moff", d.off);
        e.commit(); Store.save(this, merge ? Share.merge(mine, d.events) : d.events);
        if (!merge && !d.name.isEmpty()) name.setText(d.name);
        say("تم الاستيراد"); recreate();
    }

    private void back() {
        SharedPreferences p = prefs(); if (!p.contains("before_log")) return;
        p.edit().putString("log", p.getString("before_log", "")).putString("name", p.getString("before_name", "خطي")).putInt("mon", p.getInt("before_mon", 0)).putInt("moff", p.getInt("before_moff", 0)).remove("before_log").commit();
        name.setText(p.getString("name", "خطي")); say("رجعت تسجيلاتك متل ما كانت قبل الاستيراد"); recreate();
    }

    @Override protected void onResume() { super.onResume(); PowerWidget.schedule(this); changed(true);
        if (WatchService.active(this)) WatchService.start(this); else if (!prefs().getString("night", "").isEmpty()) review();
    }

    private void changed(boolean all) {
        int[] ids = PowerWidget.ids(this); float[] s = ids.length > 0 ? PowerWidget.sizeOf(this, ids[0]) : new float[]{330, 170};
        preview.setImageBitmap(PowerWidget.paint(this, s[0], s[1]));
        if (!all) return;
        final List<Predictor.Event> ev = Store.events(this); int n = ev.size(); List<Predictor.Event> ch = Predictor.changes(ev); long on = Predictor.usual(ch, ch.size(), true), off = Predictor.usual(ch, ch.size(), false); Predictor.Forecast f = Store.forecast(this, System.currentTimeMillis());
        ask.setVisibility(Predictor.asks(f) ? View.VISIBLE : View.GONE); yes.setVisibility(f.assumed ? View.VISIBLE : View.GONE); no.setText(Words.no(f));
        learned.setText(on > 0 && off > 0 ? usual(ch, on, off) + (f.method == Predictor.CLOCK ? "\nخطك ماشي على ساعات ثابتة باليوم." : "") : "بيبدأ التعلّم بعد أول دورة كاملة: وصل وقطع ووصل. وبيتحسن بعد يومين أو تلاتة.");
        boolean on1 = WatchService.active(this); int seen = Night.read(prefs().getString("night", "")).size();
        boolean fix = prefs().getBoolean("always", false); watch.setVisibility(on1 && fix ? View.GONE : View.VISIBLE); always.setVisibility(on1 && !fix ? View.GONE : View.VISIBLE); always.setText(on1 ? "إيقاف المراقبة الدائمة" : "مراقبة دائمة، بدون سؤال");
        watch.setText(on1 ? "صحيت، فرجيني شو صار" : "رح نام، راقب الكهربا");
        watching.setText(on1 ? "المراقبة شغالة من " + Words.clock(prefs().getLong("watch_from", 0), Store.look(this).h24) + ". عدد التغييرات: " + seen : "المراقبة واقفة.");
        undo.setVisibility(prefs().contains("before_log") ? View.VISIBLE : View.GONE);
        log.removeAllViews();
        if (n == 0) { TextView t = text("ما في تسجيلات بعد", 15, SOFT); log.addView(t); }
        SimpleDateFormat day = new SimpleDateFormat("d/M", Locale.US); boolean h24 = Store.look(this).h24;
        for (int i = n - 1; i >= 0 && i >= n - 20; i--) {
            final Predictor.Event e = ev.get(i); if (e.kind == Predictor.HOLE) continue; LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); final String words = Words.entry(e) + "  " + Words.clock(e.t, h24) + "  " + day.format(new Date(e.t));
            TextView line = text(words, 16, e.on ? ON : OFF);
            if (e.kind != Predictor.STILL) { line.setMinHeight(dp(48)); line.setGravity(Gravity.CENTER_VERTICAL); line.setContentDescription(words + "، تعديل الوقت"); line.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { retime(e); } }); }
            row.addView(line, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView x = text("حذف", 15, 0xFFA3261B); x.setGravity(Gravity.CENTER); x.setMinHeight(dp(48)); x.setMinWidth(dp(64)); x.setContentDescription("حذف " + words);
            x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { remove(e, words); } });
            row.addView(x); log.addView(row);
        }
        PowerWidget.redraw(this);
    }

    private void retime(final Predictor.Event e) {
        final Calendar c = Calendar.getInstance(); c.setTimeInMillis(e.t);
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override public void onTimeSet(TimePicker v, int h, int m) {
                c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, m); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
                List<Predictor.Event> ev = Store.events(MainActivity.this);
                if (Predictor.move(ev, e.t, c.getTimeInMillis(), System.currentTimeMillis())) { Store.save(MainActivity.this, ev); say("تعدّل الوقت"); changed(true); } else say("الوقت لازم يكون بعد التسجيل اللي قبله، وقبل اللي بعده");
            }
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), Store.look(this).h24).show();
    }

    /** By day and by night, once there is a whole stretch of supply in both. */
    private static String usual(List<Predictor.Event> ch, long on, long off) {
        java.util.TimeZone z = java.util.TimeZone.getDefault(); long dayOn = Predictor.usual(ch, true, false, z), nightOn = Predictor.usual(ch, true, true, z);
        if (dayOn <= 0 || nightOn <= 0) return "المعتاد مؤخراً: وصل " + Words.length(on) + "، قطع " + Words.length(off) + ".";
        return part("المعتاد بالنهار", dayOn, Predictor.usual(ch, false, false, z)) + "\n" + part("المعتاد بالليل", nightOn, Predictor.usual(ch, false, true, z));
    }
    private static String part(String when, long on, long off) { return when + ": وصل " + Words.length(on) + (off > 0 ? "، قطع " + Words.length(off) : "") + "."; }

    private void remove(final Predictor.Event e, String words) {
        new AlertDialog.Builder(this).setMessage("حذف هالتسجيل؟\n" + words).setNegativeButton("إلغاء", null).setPositiveButton("حذف", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { List<Predictor.Event> ev = Store.events(MainActivity.this); Predictor.delete(ev, e.t); Store.save(MainActivity.this, ev); changed(true); }
        }).show();
    }

    private void past(final boolean on) {
        final Calendar c = Calendar.getInstance();
        DatePickerDialog d = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override public void onDateSet(DatePicker v, final int y, final int m, final int day) {
                new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override public void onTimeSet(TimePicker v, int h, int min) {
                        c.set(y, m, day, h, min, 0); c.set(Calendar.MILLISECOND, 0);
                        if (c.getTimeInMillis() > System.currentTimeMillis()) { say("هالوقت لسا ما إجا"); return; }
                        List<Predictor.Event> ev = Store.events(MainActivity.this); Predictor.insert(ev, c.getTimeInMillis(), on); Store.save(MainActivity.this, ev); changed(true);
                    }
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), Store.look(MainActivity.this).h24).show();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMaxDate(System.currentTimeMillis()); d.show();
    }

    /** requestPinAppWidget came with Android 8, after the platform that this is compiled against. */
    private void pin() {
        boolean ok = false;
        try { ok = (Boolean) AppWidgetManager.class.getMethod("requestPinAppWidget", ComponentName.class, Bundle.class, android.app.PendingIntent.class).invoke(AppWidgetManager.getInstance(this), new ComponentName(this, PowerWidget.class), null, null); } catch (Exception e) { /* below */ }
        if (!ok) say("اضغط مطوّلاً على الشاشة الرئيسية، ثم الودجت، ثم كهربا");
    }

    private interface Pick { void on(boolean on); }
    private void say(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private void add(View v, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); p.topMargin = dp(top); list.addView(v, p); }
    private TextView text(String s, int size, int color) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setTypeface(Store.font(this, "cairo", false)); return t; }
    private TextView label(String s, int size, boolean bold, int top) { TextView t = text(s, size, bold ? INK : SOFT); t.setTypeface(Store.font(this, "cairo", bold)); add(t, top); return t; }

    private Button make(String s, int color, View.OnClickListener l) {
        Button b = new Button(this); b.setText(s); b.setTextSize(16); b.setTextColor(0xFFFFFFFF); b.setTypeface(Store.font(this, "cairo", true)); b.setAllCaps(false); b.setMinHeight(dp(48));
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(24)); b.setBackground(g); b.setStateListAnimator(null); b.setOnClickListener(l); return b;
    }
    private void button(String s, int color, int top, View.OnClickListener l) { add(make(s, color, l), top); }

    private void pair(String on, String off, final Pick pick) {
        LinearLayout row = new LinearLayout(this); LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1), b = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1); b.setMarginStart(dp(10));
        row.addView(make(on, ON, new View.OnClickListener() { @Override public void onClick(View v) { pick.on(true); } }), a);
        row.addView(make(off, OFF, new View.OnClickListener() { @Override public void onClick(View v) { pick.on(false); } }), b);
        add(row, 10);
    }

    private CheckBox check(String s, boolean on) { CheckBox b = new CheckBox(this); b.setText(s); b.setTextSize(16); b.setTextColor(INK); b.setMinHeight(dp(48)); b.setChecked(on); add(b, 4); return b; }

    private RadioButton radio(RadioGroup g, String s, final String key, final String value, boolean on) {
        RadioButton r = new RadioButton(this); r.setId(View.generateViewId()); r.setText(s); r.setTextSize(16); r.setTextColor(INK); r.setMinHeight(dp(44));
        g.addView(r, new RadioGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)); if (on) g.check(r.getId());
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { prefs().edit().putString(key, value).apply(); changed(true); } }); return r;
    }

    private static String halves(int n) { return n == 0 ? "غير محدد" : (n % 2 == 0 ? "" + n / 2 : n / 2 + ".5") + " ساعة"; }

    /** Kept in half hours. 0: not set. */
    private void hours(final String title, final String key) {
        final TextView t = text(title + ": " + halves(prefs().getInt(key, 0)), 16, INK); add(t, 10); SeekBar s = new SeekBar(this); s.setMax(48); s.setProgress(prefs().getInt(key, 0)); s.setMinimumHeight(dp(44)); s.setContentDescription(title);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) { t.setText(title + ": " + halves(v)); if (user) prefs().edit().putInt(key, v).apply(); }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { changed(true); }
        });
        add(s, 2);
    }

    /** inverse: the slider shows how clear it is, and the setting keeps how solid it is. */
    private void slider(final String title, final String key, final int from, int to, int first, final boolean inverse) {
        int now = prefs().getInt(key, first), shown = inverse ? 100 - now : now;
        final TextView t = label(title + ": " + shown + "%", 17, true, 24); SeekBar s = new SeekBar(this); s.setMax(to - from); s.setProgress(shown - from); s.setMinimumHeight(dp(44)); s.setContentDescription(title);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) { if (!user) return; int n = v + from; t.setText(title + ": " + n + "%"); prefs().edit().putInt(key, inverse ? 100 - n : n).apply(); changed(false); }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { changed(true); }
        });
        add(s, 4);
    }
}
