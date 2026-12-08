package com.example.launcher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.provider.CalendarContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int[] ACC = {0xFF5FD39A, 0xFFF2B84B, 0xFF6AA8FF, 0xFFFF8FB1, 0xFFB79CFF, 0xFFFF7A5C};
    private static final float[] SCALE = {0.85f, 1f, 1.2f};
    private static final String SEP = "|§|";

    private SharedPreferences prefs;
    private final List<String[]> apps = new ArrayList<>();
    private final Map<String, View> heads = new LinkedHashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private ScrollView homeV, drawerV, feedV, setV;
    private LinearLayout homeB, pinnedB, drawerB, drawerList, feedB, setB, strip, pauseV;
    private TextView clock, date, bubble;
    private EditText search;
    private String screen = "home";
    private float sc, x0, y0;
    private int accent;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        sc = SCALE[prefs.getInt("size", 1)];
        accent = ACC[prefs.getInt("accent", 0)];
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        loadApps();
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        homeB = col();   homeV = scroll(homeB);
        drawerB = col(); drawerV = scroll(drawerB);
        feedB = col();   feedV = scroll(feedB);
        setB = col();    setV = scroll(setB);
        buildHome();
        buildDrawer();
        buildSettings();
        buildOverlay();
        setContentView(root);
        boolean reopen = prefs.getBoolean("reopen", false);
        prefs.edit().putBoolean("reopen", false).apply();
        show(reopen ? "settings" : "home");
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            x0 = e.getX();
            y0 = e.getY();
        } else if (e.getAction() == MotionEvent.ACTION_UP && pauseV.getVisibility() != View.VISIBLE) {
            float dx = e.getX() - x0, dy = e.getY() - y0, t = dp(90);
            if (Math.abs(dx) > Math.abs(dy)) {
                if (dx > t && screen.equals("home")) show("feed");
                else if (dx < -t && screen.equals("feed")) show("home");
            } else if (dy < -t && screen.equals("home")) {
                show("drawer");
            }
        }
        return super.dispatchTouchEvent(e);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        pauseV.setVisibility(View.GONE);
        show("home");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen.equals("home")) refreshHome();
    }

    @Override
    public void onBackPressed() {
        if (pauseV.getVisibility() == View.VISIBLE) pauseV.setVisibility(View.GONE);
        else if (!screen.equals("home")) show("home");
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (screen.equals("feed")) refreshFeed();
    }

    private void show(String n) {
        screen = n;
        View[] vs = {homeV, drawerV, feedV, setV};
        String[] ns = {"home", "drawer", "feed", "settings"};
        View cur = homeV;
        for (int i = 0; i < 4; i++) {
            boolean on = ns[i].equals(n);
            vs[i].setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) cur = vs[i];
        }
        strip.setVisibility(n.equals("drawer") ? View.VISIBLE : View.GONE);
        if (n.equals("home")) refreshHome();
        if (n.equals("drawer")) { search.setText(""); fillDrawer(""); drawerV.scrollTo(0, 0); }
        if (n.equals("feed")) refreshFeed();
        cur.setAlpha(0);
        cur.setTranslationX(n.equals("feed") ? -dp(40) : 0);
        cur.setTranslationY(n.equals("drawer") ? dp(40) : 0);
        cur.animate().alpha(1).translationX(0).translationY(0).setDuration(220).start();
    }

    // ---------- главный экран ----------
    private void buildHome() {
        clock = row("", 76, Color.WHITE);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clock.setOnLongClickListener(v -> { show("settings"); return true; });
        date = row("", 16, accent);
        pinnedB = vl();
        pinnedB.setPadding(0, dp(36), 0, 0);
        homeB.addView(clock);
        homeB.addView(date);
        homeB.addView(pinnedB);
        homeB.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));
        TextView all = btn("Все приложения  ↑", () -> show("drawer"));
        all.setTextColor(accent);
        homeB.addView(all);
        LinearLayout dock = new LinearLayout(this);
        dock.addView(pill("Телефон", () -> open(new Intent(Intent.ACTION_DIAL))));
        dock.addView(pill("Сообщения", () -> open(Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING))));
        dock.addView(pill("Камера", () -> open(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))));
        homeB.addView(dock);
    }

    private void refreshHome() {
        Date now = new Date();
        clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
        String d = new SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("ru")).format(now);
        date.setText(d.substring(0, 1).toUpperCase(Locale.ROOT) + d.substring(1));
        pinnedB.removeAllViews();
        for (String pkg : list("pinned")) {
            String label = labelOf(pkg);
            if (label == null) continue;
            TextView t = row(label, 24, Color.WHITE);
            t.setPadding(0, dp(9), 0, dp(9));
            t.setOnClickListener(v -> launch(pkg));
            t.setOnLongClickListener(v -> { menu(pkg); return true; });
            pinnedB.addView(t);
        }
    }

    // ---------- все приложения ----------
    private void buildDrawer() {
        search = new EditText(this);
        search.setHint("Поиск приложений");
        search.setHintTextColor(0xFF666666);
        search.setTextColor(Color.WHITE);
        search.setSingleLine(true);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * sc);
        search.setPadding(dp(18), dp(12), dp(18), dp(12));
        search.setBackground(shape(0xFF1C1C1F, dp(26)));
        drawerB.addView(search);
        drawerList = vl();
        drawerList.setPadding(0, dp(12), dp(24), 0);
        drawerB.addView(drawerList);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) { fillDrawer(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });

        strip = vl();
        strip.setGravity(Gravity.CENTER_HORIZONTAL);
        strip.setPadding(0, dp(90), 0, dp(24));
        root.addView(strip, new FrameLayout.LayoutParams(dp(30), -1, Gravity.END));
        bubble = row("", 48, accent);
        bubble.setGravity(Gravity.CENTER);
        bubble.setPadding(dp(32), dp(16), dp(32), dp(16));
        bubble.setBackground(shape(0xDD1C1C1F, dp(24)));
        bubble.setVisibility(View.GONE);
        root.addView(bubble, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        strip.setOnTouchListener((v, e) -> {
            int n = strip.getChildCount();
            if (n == 0) return true;
            if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                bubble.setVisibility(View.GONE);
                return true;
            }
            float hh = strip.getHeight() - strip.getPaddingTop() - strip.getPaddingBottom();
            int i = Math.max(0, Math.min(n - 1, (int) ((e.getY() - strip.getPaddingTop()) / hh * n)));
            String l = ((TextView) strip.getChildAt(i)).getText().toString();
            if (bubble.getVisibility() != View.VISIBLE || !l.equals(bubble.getText().toString())) {
                bubble.setText(l);
                bubble.setVisibility(View.VISIBLE);
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
            View hd = heads.get(l);
            if (hd != null) drawerV.scrollTo(0, hd.getTop() + drawerList.getTop());
            return true;
        });
    }

    private void fillDrawer(String q) {
        drawerList.removeAllViews();
        heads.clear();
        strip.removeAllViews();
        String lq = q.toLowerCase(Locale.ROOT), last = "";
        List<String> pin = list("pinned"), slow = list("slow");
        for (String[] a : apps) {
            if (!a[0].toLowerCase(Locale.ROOT).contains(lq)) continue;
            String l = letter(a[0]);
            if (!l.equals(last)) {
                last = l;
                TextView hd = row(l, 13, accent);
                hd.setPadding(0, dp(16), 0, dp(2));
                drawerList.addView(hd);
                heads.put(l, hd);
                TextView s = new TextView(this);
                s.setText(l);
                s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                s.setTextColor(accent);
                s.setGravity(Gravity.CENTER);
                strip.addView(s, new LinearLayout.LayoutParams(-1, 0, 1f));
            }
            TextView t = row(a[0] + (pin.contains(a[1]) ? "  ●" : "") + (slow.contains(a[1]) ? "  ◦" : ""),
                    19, Color.WHITE);
            t.setOnClickListener(v -> launch(a[1]));
            t.setOnLongClickListener(v -> { menu(a[1]); return true; });
            drawerList.addView(t);
        }
    }

    private String letter(String s) {
        if (s.isEmpty()) return "#";
        String c = s.substring(0, 1).toUpperCase(Locale.getDefault());
        return Character.isLetter(c.charAt(0)) ? c : "#";
    }

    private void menu(String pkg) {
        boolean p = list("pinned").contains(pkg), s = list("slow").contains(pkg);
        String[] items = {p ? "Убрать с главного экрана" : "Закрепить на главном экране",
                s ? "Не ставить паузу" : "Пауза перед запуском", "О приложении"};
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(labelOf(pkg))
                .setItems(items, (dlg, i) -> {
                    if (i == 0) flip(pkg, "pinned");
                    else if (i == 1) flip(pkg, "slow");
                    else open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
                    refreshHome();
                    fillDrawer(search.getText().toString());
                }).show();
    }

    // ---------- пауза перед запуском ----------
    private void buildOverlay() {
        pauseV = vl();
        pauseV.setGravity(Gravity.CENTER);
        pauseV.setBackgroundColor(0xF2000000);
        pauseV.setPadding(dp(32), 0, dp(32), 0);
        pauseV.setClickable(true);
        pauseV.setVisibility(View.GONE);
        root.addView(pauseV, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showPause(String pkg) {
        pauseV.removeAllViews();
        pauseV.setVisibility(View.VISIBLE);
        TextView q = row("Открыть «" + labelOf(pkg) + "»?", 24, Color.WHITE);
        q.setGravity(Gravity.CENTER);
        TextView c = row("5", 64, accent);
        c.setGravity(Gravity.CENTER);
        TextView go = btn("Всё равно открыть", () -> {});
        go.setGravity(Gravity.CENTER);
        go.setAlpha(0.3f);
        TextView no = btn("Передумал(а)", () -> pauseV.setVisibility(View.GONE));
        no.setGravity(Gravity.CENTER);
        no.setTextColor(accent);
        pauseV.addView(q);
        pauseV.addView(c);
        pauseV.addView(go);
        pauseV.addView(no);
        final int[] n = {5};
        handler.postDelayed(new Runnable() {
            public void run() {
                if (pauseV.getVisibility() != View.VISIBLE) return;
                n[0]--;
                if (n[0] > 0) {
                    c.setText(String.valueOf(n[0]));
                    handler.postDelayed(this, 1000);
                } else {
                    c.setText("–");
                    go.setAlpha(1f);
                    go.setOnClickListener(v -> { pauseV.setVisibility(View.GONE); start(pkg); });
                }
            }
        }, 1000);
    }

    // ---------- лента: свои виджеты ----------
    private void refreshFeed() {
        feedB.removeAllViews();
        feedB.addView(row("Главное", 30, Color.WHITE));
        if (on("w_batt")) {
            int pct = ((BatteryManager) getSystemService(BATTERY_SERVICE))
                    .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            LinearLayout c = card(feedB);
            c.addView(label("Заряд"));
            c.addView(row(pct + "%", 28, Color.WHITE));
            c.addView(bar(pct / 100f));
        }
        if (on("w_cal")) calCard();
        if (on("w_screen")) screenCard();
        if (on("w_tasks")) listCard("Задачи", "t_tasks", true, "Новая задача");
        if (on("w_notes")) listCard("Заметки", "t_notes", false, "Новая заметка");
        feedB.addView(btn("Настройки", () -> show("settings")));
    }

    private void calCard() {
        LinearLayout c = card(feedB);
        c.addView(label("Календарь"));
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            c.addView(btn("Разрешить доступ к календарю", () ->
                    requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, 1)));
            return;
        }
        Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
        long now = System.currentTimeMillis();
        ContentUris.appendId(b, now);
        ContentUris.appendId(b, now + 36L * 3600 * 1000);
        int n = 0;
        try (Cursor cur = getContentResolver().query(b.build(),
                new String[]{CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN},
                null, null, CalendarContract.Instances.BEGIN + " ASC")) {
            SimpleDateFormat f = new SimpleDateFormat("EEE HH:mm", Locale.forLanguageTag("ru"));
            while (cur != null && cur.moveToNext() && n < 4) {
                c.addView(row(f.format(new Date(cur.getLong(1))) + "   " + cur.getString(0), 16, Color.WHITE));
                n++;
            }
        } catch (Exception e) {
            n = -1;
        }
        if (n <= 0) c.addView(row(n < 0 ? "Не удалось прочитать календарь" : "Ближайших событий нет", 16, Color.GRAY));
    }

    private boolean usageOk() {
        AppOpsManager a = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        return a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName())
                == AppOpsManager.MODE_ALLOWED;
    }

    private void screenCard() {
        LinearLayout c = card(feedB);
        c.addView(label("Экранное время"));
        if (!usageOk()) {
            c.addView(btn("Выдать доступ", () ->
                    startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
            return;
        }
        Calendar d = Calendar.getInstance();
        d.set(Calendar.HOUR_OF_DAY, 0);
        d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0);
        UsageStatsManager u = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        List<UsageStats> l = u.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,
                d.getTimeInMillis(), System.currentTimeMillis());
        Map<String, Long> m = new HashMap<>();
        long total = 0;
        if (l != null) for (UsageStats s : l) {
            long t = s.getTotalTimeInForeground();
            if (t <= 0 || labelOf(s.getPackageName()) == null) continue;
            Long o = m.get(s.getPackageName());
            m.put(s.getPackageName(), (o == null ? 0 : o) + t);
            total += t;
        }
        c.addView(row(fmt(total), 28, Color.WHITE));
        List<Map.Entry<String, Long>> es = new ArrayList<>(m.entrySet());
        es.sort((x, y) -> Long.compare(y.getValue(), x.getValue()));
        for (int i = 0; i < Math.min(3, es.size()); i++) {
            Map.Entry<String, Long> e = es.get(i);
            c.addView(row(labelOf(e.getKey()) + "  ·  " + fmt(e.getValue()), 15, Color.GRAY));
            c.addView(bar(e.getValue() / (float) es.get(0).getValue()));
        }
    }

    private String fmt(long ms) {
        long m = ms / 60000;
        return m >= 60 ? (m / 60) + " ч " + String.format(Locale.US, "%02d", m % 60) + " мин" : m + " мин";
    }

    private void listCard(String title, String key, boolean check, String hint) {
        LinearLayout c = card(feedB);
        c.addView(label(title));
        List<String> items = list(key);
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            String s = items.get(i);
            boolean done = s.startsWith("1|");
            String txt = s.substring(2);
            TextView t = row((check ? (done ? "●  " : "○  ") : "–  ") + txt, 16, done ? Color.GRAY : Color.WHITE);
            if (done) t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            t.setOnClickListener(v -> {
                if (!check) return;
                items.set(idx, (done ? "0|" : "1|") + txt);
                save(key, items);
                refreshFeed();
            });
            t.setOnLongClickListener(v -> { items.remove(idx); save(key, items); refreshFeed(); return true; });
            c.addView(t);
        }
        EditText in = new EditText(this);
        in.setHint(hint);
        in.setHintTextColor(0xFF666666);
        in.setTextColor(Color.WHITE);
        in.setSingleLine(true);
        in.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * sc);
        c.addView(in);
        TextView add = btn("+ Добавить", () -> {
            String t = in.getText().toString().trim();
            if (t.isEmpty()) return;
            items.add(0, "0|" + t);
            save(key, items);
            refreshFeed();
        });
        add.setTextColor(accent);
        c.addView(add);
    }

    // ---------- настройки ----------
    private void buildSettings() {
        setB.removeAllViews();
        setB.addView(row("Настройки", 30, Color.WHITE));

        LinearLayout c1 = card(setB);
        c1.addView(label("Система"));
        c1.addView(btn("Сделать лаунчером по умолчанию", this::homeSettings));
        c1.addView(btn("Не выгружать лаунчер (EMUI)", this::huawei));

        LinearLayout c2 = card(setB);
        c2.addView(label("Акцентный цвет"));
        LinearLayout dots = new LinearLayout(this);
        for (int i = 0; i < ACC.length; i++) {
            final int k = i;
            TextView d = new TextView(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(ACC[i]);
            if (ACC[i] == accent) g.setStroke(dp(3), Color.WHITE);
            d.setBackground(g);
            d.setOnClickListener(v -> restyle("accent", k));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(38), dp(38));
            p.setMargins(0, dp(8), dp(12), dp(4));
            dots.addView(d, p);
        }
        c2.addView(dots);

        LinearLayout c3 = card(setB);
        c3.addView(label("Размер текста"));
        String[] names = {"Мелкий", "Средний", "Крупный"};
        int cur = prefs.getInt("size", 1);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            c3.addView(btn((i == cur ? "●  " : "○  ") + names[i], () -> restyle("size", k)));
        }

        LinearLayout c4 = card(setB);
        c4.addView(label("Блоки ленты"));
        c4.addView(tog("Заряд", "w_batt"));
        c4.addView(tog("Календарь", "w_cal"));
        c4.addView(tog("Экранное время", "w_screen"));
        c4.addView(tog("Задачи", "w_tasks"));
        c4.addView(tog("Заметки", "w_notes"));

        setB.addView(btn("Назад", () -> show("home")));
    }

    private void restyle(String key, int v) {
        prefs.edit().putInt(key, v).putBoolean("reopen", true).apply();
        recreate();
    }

    private TextView tog(String name, String key) {
        return btn((on(key) ? "●  " : "○  ") + name, () -> {
            prefs.edit().putBoolean(key, !on(key)).apply();
            buildSettings();
        });
    }

    private void homeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            open(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void huawei() {
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName("com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmanager.StartupNormalAppListActivity"));
            startActivity(i);
        } catch (Exception e) {
            open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        }
    }

    // ---------- данные ----------
    private void loadApps() {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(i, 0)) {
            String pkg = r.activityInfo.packageName;
            if (!pkg.equals(getPackageName()))
                apps.add(new String[]{r.loadLabel(getPackageManager()).toString(), pkg});
        }
        apps.sort((x, y) -> x[0].compareToIgnoreCase(y[0]));
    }

    private String labelOf(String pkg) {
        for (String[] a : apps) if (a[1].equals(pkg)) return a[0];
        return null;
    }

    private void launch(String pkg) {
        if (list("slow").contains(pkg)) showPause(pkg);
        else start(pkg);
    }

    private void start(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) open(i);
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть", Toast.LENGTH_SHORT).show();
        }
    }

    private List<String> list(String k) {
        List<String> l = new ArrayList<>();
        String s = prefs.getString(k, "");
        if (!s.isEmpty()) l.addAll(Arrays.asList(s.split("\\|§\\|")));
        return l;
    }

    private void save(String k, List<String> l) {
        prefs.edit().putString(k, String.join(SEP, l)).apply();
    }

    private void flip(String pkg, String k) {
        List<String> l = list(k);
        if (!l.remove(pkg)) l.add(pkg);
        save(k, l);
    }

    private boolean on(String k) {
        return prefs.getBoolean(k, true);
    }

    // ---------- разметка ----------
    private LinearLayout col() {
        LinearLayout l = vl();
        l.setPadding(dp(24), dp(40), dp(24), dp(28));
        return l;
    }

    private LinearLayout vl() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private ScrollView scroll(View child) {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(child);
        s.setVisibility(View.GONE);
        root.addView(s, new FrameLayout.LayoutParams(-1, -1));
        return s;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = vl();
        c.setBackground(shape(0xFF141416, dp(22)));
        c.setPadding(dp(18), dp(14), dp(18), dp(16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, dp(12));
        parent.addView(c, p);
        return c;
    }

    private TextView label(String s) {
        TextView t = row(s.toUpperCase(Locale.getDefault()), 12, accent);
        t.setLetterSpacing(0.12f);
        return t;
    }

    private View bar(float f) {
        LinearLayout b = new LinearLayout(this);
        b.setBackground(shape(0xFF2A2A2E, dp(4)));
        View fill = new View(this);
        fill.setBackground(shape(accent, dp(4)));
        b.addView(fill, new LinearLayout.LayoutParams(0, dp(6), Math.max(0.02f, f)));
        b.addView(new View(this), new LinearLayout.LayoutParams(0, dp(6), Math.max(0.001f, 1 - f)));
        return b;
    }

    private TextView pill(String s, Runnable r) {
        TextView t = row(s, 15, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(6), dp(14), dp(6), dp(14));
        t.setBackground(shape(0xFF1C1C1F, dp(30)));
        t.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(4), dp(20), dp(4), 0);
        t.setLayoutParams(p);
        return t;
    }

    private TextView row(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * sc);
        t.setTextColor(color);
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
    }

    private TextView btn(String s, Runnable r) {
        TextView t = row(s, 17, Color.WHITE);
        t.setPadding(0, dp(13), 0, dp(13));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
