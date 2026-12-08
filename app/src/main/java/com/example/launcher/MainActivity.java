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
import android.provider.Settings;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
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
import java.util.*;

public class MainActivity extends Activity {
    private static final int[] ACC = {0xFF5FD39A, 0xFFF2B84B, 0xFF6AA8FF, 0xFFFF8FB1, 0xFFB79CFF,
            0xFFFF7A5C, 0xFF4FD1D9, 0xFFC6E377, 0xFFFF5C6C};
    private static final String[] THEME_NAMES = {"Черный", "Графит", "Серый", "Белый", "Полночь", "Кофе"};
    private static final int[] THEME_BG = {0xFF000000, 0xFF1B1D21, 0xFF2B2D31, 0xFFFAFAF8, 0xFF0B1020, 0xFF1E1713};
    private static final int[] THEME_CARD = {0xFF141416, 0xFF262A30, 0xFF373A40, 0xFFFFFFFF, 0xFF161D33, 0xFF2A211B};
    private static final int[] THEME_FG = {0xFFFFFFFF, 0xFFEDEFF2, 0xFFF0F0F2, 0xFF1A1A1A, 0xFFE6ECFF, 0xFFF3E9DD};
    private static final String[] CLOCK_NAMES = {"Тонкие", "Жирные", "Компактные", "Акцентные"};
    private static final String[] SIZE_NAMES = {"Мелкий", "Средний", "Крупный"};
    private static final float[] SCALE = {0.85f, 1f, 1.2f};
    private static final String SEP = "|§|";
    private static final int ITEM = 18;

    private SharedPreferences prefs;
    private final List<String[]> apps = new ArrayList<>();
    private final Map<String, ScrollView> screens = new HashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private LinearLayout homeB, pinnedB, drawerB, drawerList, feedB, setB, favB, strip, pauseV;
    private TextView greet, clock, date, bubble, drawerHint;
    private EditText search;
    private String screen = "home";
    private boolean pickMode;
    private float sc, x0, y0;
    private int accent, BG, CARD, FG, MUTE, lastIdx = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        int t = prefs.getInt("theme", 0);
        BG = THEME_BG[t];
        CARD = THEME_CARD[t];
        FG = THEME_FG[t];
        MUTE = (FG & 0x00FFFFFF) | 0x99000000;
        sc = SCALE[prefs.getInt("size", 1)];
        accent = ACC[prefs.getInt("accent", 0)];
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(t == 3
                ? (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : 0);
        loadApps();

        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        homeB = col();
        drawerB = col();
        feedB = col();
        setB = col();
        favB = col();
        addScreen("home", homeB);
        addScreen("drawer", drawerB);
        addScreen("feed", feedB);
        addScreen("settings", setB);
        addScreen("favs", favB);
        buildHome();
        buildDrawer();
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
                pickMode = false;
                show("drawer");
            }
        }
        return super.dispatchTouchEvent(e);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        pauseV.setVisibility(View.GONE);
        pickMode = false;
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
        else if (screen.equals("drawer") && pickMode) { pickMode = false; show("favs"); }
        else if (screen.equals("favs")) show("settings");
        else if (!screen.equals("home")) show("home");
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (screen.equals("feed")) refreshFeed();
    }

    private void show(String n) {
        screen = n;
        for (Map.Entry<String, ScrollView> e : screens.entrySet())
            e.getValue().setVisibility(e.getKey().equals(n) ? View.VISIBLE : View.GONE);
        strip.setVisibility(n.equals("drawer") ? View.VISIBLE : View.GONE);
        bubble.setVisibility(View.GONE);
        if (n.equals("home")) refreshHome();
        if (n.equals("drawer")) { search.setText(""); fillDrawer(""); }
        if (n.equals("feed")) refreshFeed();
        if (n.equals("favs")) refreshFavs();
        if (n.equals("settings")) buildSettings();
        ScrollView cur = screens.get(n);
        cur.setAlpha(0);
        cur.setTranslationY(dp(16));
        cur.animate().alpha(1).translationY(0).setDuration(200).start();
    }

    // ---------- главный экран ----------
    private void buildHome() {
        greet = row("", 14, MUTE);
        clock = row("", 84, FG);
        date = row("", 16, accent);
        pinnedB = vl();
        pinnedB.setPadding(0, dp(28), 0, 0);
        homeB.addView(greet);
        homeB.addView(clock);
        homeB.addView(date);
        homeB.addView(pinnedB);
        homeB.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));
        TextView all = btn("Все приложения  ↑", () -> { pickMode = false; show("drawer"); });
        all.setTextColor(accent);
        homeB.addView(all);
        TextView st = btn("Настройки", () -> show("settings"));
        st.setTextColor(MUTE);
        homeB.addView(st);
        clock.setOnLongClickListener(v -> { show("settings"); return true; });
    }

    private void refreshHome() {
        Date now = new Date();
        String hh = new SimpleDateFormat("HH", Locale.US).format(now);
        String mm = new SimpleDateFormat("mm", Locale.US).format(now);
        int h = Integer.parseInt(hh);
        greet.setText(h < 5 ? "Доброй ночи" : h < 12 ? "Доброе утро" : h < 18 ? "Добрый день" : "Добрый вечер");
        int st = prefs.getInt("clock", 0);
        if (st == 1) {
            clock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 80 * sc);
            clock.setLineSpacing(0, 0.9f);
            clock.setText(hh + "\n" + mm);
        } else if (st == 2) {
            clock.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34 * sc);
            clock.setText(hh + ":" + mm);
        } else {
            clock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 84 * sc);
            SpannableString s = new SpannableString(hh + ":" + mm);
            if (st == 3) s.setSpan(new ForegroundColorSpan(accent), 2, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            clock.setText(s);
        }
        clock.setTextColor(FG);
        String d = new SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("ru")).format(now);
        date.setText(d.substring(0, 1).toUpperCase(Locale.ROOT) + d.substring(1));
        date.setTextColor(accent);

        pinnedB.removeAllViews();
        List<String> p = list("pinned");
        if (p.isEmpty()) pinnedB.addView(row("Добавьте избранное в Настройки → Избранное", 14, MUTE));
        for (String pkg : p) {
            String label = labelOf(pkg);
            if (label == null) continue;
            TextView t = row(label, 26, FG);
            t.setPadding(0, dp(9), 0, dp(9));
            t.setOnClickListener(v -> launch(pkg));
            t.setOnLongClickListener(v -> { menu(pkg); return true; });
            pinnedB.addView(t);
        }
    }

    // ---------- все приложения ----------
    private void buildDrawer() {
        drawerB.setPadding(dp(24), dp(40), dp(44), dp(24));
        drawerHint = row("", 13, MUTE);
        drawerB.addView(drawerHint);
        search = new EditText(this);
        search.setHint("Поиск");
        search.setHintTextColor(MUTE);
        search.setTextColor(FG);
        search.setSingleLine(true);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * sc);
        search.setPadding(dp(18), dp(12), dp(18), dp(12));
        search.setBackground(shape(CARD, dp(24)));
        drawerB.addView(search);
        drawerList = vl();
        drawerB.addView(drawerList);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) { fillDrawer(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });

        strip = vl();
        strip.setGravity(Gravity.CENTER_HORIZONTAL);
        strip.setPadding(0, dp(6), 0, dp(6));
        strip.setBackground(shape(CARD, dp(14)));
        strip.setVisibility(View.GONE);
        root.addView(strip, new FrameLayout.LayoutParams(dp(28), dp(ITEM) + dp(12), Gravity.END | Gravity.CENTER_VERTICAL));

        bubble = row("", 36, BG);
        bubble.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        bubble.setGravity(Gravity.CENTER);
        bubble.setPadding(0, 0, 0, 0);
        bubble.setBackground(shape(accent, dp(40)));
        bubble.setVisibility(View.GONE);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(76), dp(76), Gravity.END | Gravity.CENTER_VERTICAL);
        bp.setMargins(0, 0, dp(48), 0);
        root.addView(bubble, bp);

        strip.setOnTouchListener((v, e) -> {
            int n = strip.getChildCount();
            int act = e.getActionMasked();
            if (n == 0) return true;
            if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                bubble.setVisibility(View.GONE);
                lastIdx = -1;
                for (int i = 0; i < n; i++) ((TextView) strip.getChildAt(i)).setTextColor(MUTE);
                return true;
            }
            int idx = (int) ((e.getY() - dp(6)) / dp(ITEM));
            idx = Math.max(0, Math.min(n - 1, idx));
            TextView t = (TextView) strip.getChildAt(idx);
            bubble.setText(t.getText());
            bubble.setVisibility(View.VISIBLE);
            for (int i = 0; i < n; i++) ((TextView) strip.getChildAt(i)).setTextColor(i == idx ? accent : MUTE);
            if (idx != lastIdx) {
                lastIdx = idx;
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                View hd = (View) t.getTag();
                if (hd != null)
                    screens.get("drawer").scrollTo(0, hd.getTop() + drawerList.getTop() + drawerB.getTop());
            }
            return true;
        });
    }

    private void fillDrawer(String q) {
        drawerList.removeAllViews();
        strip.removeAllViews();
        drawerHint.setText(pickMode ? "Нажмите приложение, чтобы закрепить его на главном экране" : "");
        String lq = q.toLowerCase(Locale.ROOT), last = "";
        List<String> pin = list("pinned"), slow = list("slow");
        for (String[] a : apps) {
            if (!a[0].toLowerCase(Locale.ROOT).contains(lq)) continue;
            String l = letter(a[0]);
            if (!l.equals(last)) {
                last = l;
                TextView hd = row(l, 12, accent);
                hd.setLetterSpacing(0.2f);
                hd.setPadding(dp(4), dp(20), 0, dp(4));
                drawerList.addView(hd);
                TextView s = row(l, 10, MUTE);
                s.setGravity(Gravity.CENTER);
                s.setPadding(0, 0, 0, 0);
                s.setTag(hd);
                strip.addView(s, new LinearLayout.LayoutParams(dp(24), dp(ITEM)));
            }
            boolean isPinned = pin.contains(a[1]);
            TextView t = row((isPinned ? "●  " : "") + a[0] + (slow.contains(a[1]) ? "  ◦" : ""),
                    18, isPinned ? accent : FG);
            t.setPadding(0, dp(11), 0, dp(11));
            t.setOnClickListener(v -> {
                if (pickMode) {
                    flip(a[1], "pinned");
                    fillDrawer(search.getText().toString());
                } else {
                    launch(a[1]);
                }
            });
            t.setOnLongClickListener(v -> { menu(a[1]); return true; });
            drawerList.addView(t);
        }
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(28), dp(ITEM) * strip.getChildCount() + dp(12),
                Gravity.END | Gravity.CENTER_VERTICAL);
        p.setMargins(0, 0, dp(6), 0);
        strip.setLayoutParams(p);
    }

    private String letter(String s) {
        if (s.isEmpty()) return "#";
        String c = s.substring(0, 1).toUpperCase(Locale.getDefault());
        return Character.isLetter(c.charAt(0)) ? c : "#";
    }

    private void menu(String pkg) {
        boolean p = list("pinned").contains(pkg), s = list("slow").contains(pkg);
        String[] items = {p ? "Убрать с главного экрана" : "Закрепить на главном экране",
                s ? "Выключить паузу перед запуском" : "Пауза перед запуском", "О приложении"};
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(labelOf(pkg))
                .setItems(items, (dlg, i) -> {
                    if (i == 0) flip(pkg, "pinned");
                    else if (i == 1) flip(pkg, "slow");
                    else open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + pkg)));
                    refreshHome();
                    if (screen.equals("drawer")) fillDrawer(search.getText().toString());
                    if (screen.equals("favs")) refreshFavs();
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

    // ---------- лента ----------
    private void refreshFeed() {
        feedB.removeAllViews();
        feedB.addView(row("Главное", 30, FG));
        feedB.addView(row(new SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("ru")).format(new Date()),
                14, MUTE));
        if (on("w_batt")) {
            int pct = ((BatteryManager) getSystemService(BATTERY_SERVICE))
                    .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            LinearLayout c = card(feedB);
            c.addView(label("Заряд"));
            c.addView(row(pct + "%", 34, FG));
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
                c.addView(row(f.format(new Date(cur.getLong(1))) + "   " + cur.getString(0), 16, FG));
                n++;
            }
        } catch (Exception e) {
            n = -1;
        }
        if (n <= 0) c.addView(row(n < 0 ? "Не удалось прочитать календарь" : "Ближайших событий нет", 15, MUTE));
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
        c.addView(row(fmt(total), 34, FG));
        List<Map.Entry<String, Long>> es = new ArrayList<>(m.entrySet());
        es.sort((x, y) -> Long.compare(y.getValue(), x.getValue()));
        for (int i = 0; i < Math.min(3, es.size()); i++) {
            Map.Entry<String, Long> e = es.get(i);
            c.addView(row(labelOf(e.getKey()) + "  ·  " + fmt(e.getValue()), 15, MUTE));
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
            TextView t = row((check ? (done ? "●  " : "○  ") : "–  ") + txt, 16, done ? MUTE : FG);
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
        in.setHintTextColor(MUTE);
        in.setTextColor(FG);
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

    // ---------- избранное ----------
    private void refreshFavs() {
        favB.removeAllViews();
        favB.addView(row("Избранное", 30, FG));
        favB.addView(row("Приложения на главном экране, сверху вниз", 14, MUTE));
        LinearLayout c = card(favB);
        List<String> p = list("pinned");
        if (p.isEmpty()) c.addView(row("Пока пусто", 16, MUTE));
        for (int i = 0; i < p.size(); i++) {
            final int idx = i;
            String pkg = p.get(i);
            String name = labelOf(pkg) == null ? pkg : labelOf(pkg);
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView tv = row(name, 17, FG);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(tv);
            r.addView(mini("↑", () -> move(idx, -1)));
            r.addView(mini("↓", () -> move(idx, 1)));
            r.addView(mini("✕", () -> { flip(pkg, "pinned"); refreshFavs(); }));
            c.addView(r);
        }
        TextView add = btn("+ Добавить приложения", () -> { pickMode = true; show("drawer"); });
        add.setTextColor(accent);
        c.addView(add);
        favB.addView(btn("Назад", () -> show("settings")));
    }

    private TextView mini(String s, Runnable r) {
        TextView t = row(s, 18, accent);
        t.setPadding(dp(14), dp(4), dp(4), dp(4));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private void move(int i, int d) {
        List<String> l = list("pinned");
        int j = i + d;
        if (j < 0 || j >= l.size()) return;
        Collections.swap(l, i, j);
        save("pinned", l);
        refreshFavs();
    }

    // ---------- настройки ----------
    private void buildSettings() {
        setB.removeAllViews();
        setB.addView(row("Настройки", 30, FG));

        LinearLayout c1 = card(setB);
        c1.addView(label("Система"));
        c1.addView(btn("Сделать лаунчером по умолчанию", this::homeSettings));
        c1.addView(btn("Не выгружать лаунчер (EMUI)", this::huawei));

        LinearLayout c2 = card(setB);
        c2.addView(label("Фон"));
        int th = prefs.getInt("theme", 0);
        for (int i = 0; i < THEME_NAMES.length; i++) {
            final int k = i;
            c2.addView(btn((i == th ? "●  " : "○  ") + THEME_NAMES[i], () -> restyle("theme", k)));
        }

        LinearLayout c3 = card(setB);
        c3.addView(label("Акцент"));
        int acc = prefs.getInt("accent", 0);
        LinearLayout dotRow = new LinearLayout(this);
        for (int i = 0; i < ACC.length; i++) {
            final int k = i;
            View d = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(ACC[i]);
            if (i == acc) g.setStroke(dp(3), FG);
            d.setBackground(g);
            d.setOnClickListener(v -> restyle("accent", k));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(30), dp(30));
            p.setMargins(0, dp(8), dp(12), dp(6));
            dotRow.addView(d, p);
        }
        c3.addView(dotRow);

        LinearLayout c4 = card(setB);
        c4.addView(label("Часы на главном"));
        int ck = prefs.getInt("clock", 0);
        for (int i = 0; i < CLOCK_NAMES.length; i++) {
            final int k = i;
            c4.addView(btn((i == ck ? "●  " : "○  ") + CLOCK_NAMES[i], () -> restyle("clock", k)));
        }

        LinearLayout c5 = card(setB);
        c5.addView(label("Размер текста"));
        choice(c5, SIZE_NAMES, prefs.getInt("size", 1), "size");

        LinearLayout c6 = card(setB);
        c6.addView(label("Главный экран"));
        c6.addView(btn("Избранное и порядок", () -> show("favs")));

        LinearLayout c7 = card(setB);
        c7.addView(label("Лента"));
        c7.addView(tog("Заряд", "w_batt"));
        c7.addView(tog("Календарь", "w_cal"));
        c7.addView(tog("Экранное время", "w_screen"));
        c7.addView(tog("Задачи", "w_tasks"));
        c7.addView(tog("Заметки", "w_notes"));

        setB.addView(btn("Назад", () -> show("home")));
    }

    private void choice(LinearLayout parent, String[] names, int sel, String key) {
        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, dp(6), 0, dp(4));
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            TextView t = row(names[i], 14, i == sel ? BG : FG);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(4), dp(12), dp(4), dp(12));
            t.setBackground(shape(i == sel ? accent : 0x33808080, dp(20)));
            t.setOnClickListener(v -> restyle(key, k));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
            p.setMargins(dp(3), 0, dp(3), 0);
            r.addView(t, p);
        }
        parent.addView(r);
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

    private void addScreen(String name, View content) {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(content);
        s.setVisibility(View.GONE);
        screens.put(name, s);
        root.addView(s, new FrameLayout.LayoutParams(-1, -1));
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = vl();
        c.setBackground(shape(CARD, dp(22)));
        c.setPadding(dp(18), dp(14), dp(18), dp(16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(12), 0, 0);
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
        b.setBackground(shape(0x33808080, dp(4)));
        View fill = new View(this);
        fill.setBackground(shape(accent, dp(4)));
        b.addView(fill, new LinearLayout.LayoutParams(0, dp(6), Math.max(0.02f, f)));
        b.addView(new View(this), new LinearLayout.LayoutParams(0, dp(6), Math.max(0.001f, 1 - f)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(p);
        return b;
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
        TextView t = row(s, 17, FG);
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
