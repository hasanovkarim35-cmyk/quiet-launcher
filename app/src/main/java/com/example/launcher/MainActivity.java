package com.example.launcher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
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
    private static final String[] CLOCK_NAMES = {"Цифры", "Римские", "Словами", "Двоичные", "Полосы"};
    private static final String[] SIZE_NAMES = {"Мелкий", "Средний", "Крупный"};
    private static final float[] SCALE = {0.85f, 1f, 1.2f};
    private static final String SEP = "|§|";
    private static final int ITEM = 20;
    private static final String[] U = {"ноль", "один", "два", "три", "четыре", "пять", "шесть", "семь",
            "восемь", "девять", "десять", "одиннадцать", "двенадцать", "тринадцать", "четырнадцать",
            "пятнадцать", "шестнадцать", "семнадцать", "восемнадцать", "девятнадцать"};
    private static final String[] T = {"", "", "двадцать", "тридцать", "сорок", "пятьдесят"};

    private SharedPreferences prefs;
    private final List<String[]> apps = new ArrayList<>();
    private final Map<String, ScrollView> screens = new HashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private LinearLayout homeB, pinnedB, drawerB, drawerList, shortRow, indexB, feedB, optB, favB, pauseV;
    private TextView clock, date, drawerHint;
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
        MUTE = (FG & 0x00FFFFFF) | 0x88000000;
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
        optB = col();
        favB = col();
        addScreen("home", homeB);
        addScreen("drawer", drawerB);
        addScreen("feed", feedB);
        addScreen("options", optB);
        addScreen("favs", favB);
        buildHome();
        buildDrawer();
        buildOverlay();
        setContentView(root);

        boolean reopen = prefs.getBoolean("reopen", false);
        prefs.edit().putBoolean("reopen", false).apply();
        show(reopen ? "options" : "home");
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            x0 = e.getX();
            y0 = e.getY();
        } else if (e.getAction() == MotionEvent.ACTION_UP && pauseV.getVisibility() != View.VISIBLE) {
            float dx = e.getX() - x0, dy = e.getY() - y0, t = dp(90);
            boolean notIndex = x0 < getResources().getDisplayMetrics().widthPixels - dp(50);
            if (Math.abs(dx) > Math.abs(dy)) {
                if (dx > t && screen.equals("home")) show("feed");
                else if (dx < -t && screen.equals("home")) show("options");
                else if (dx < -t && screen.equals("feed")) show("home");
                else if (dx > t && screen.equals("options")) show("home");
            } else if (dy < -t && screen.equals("home")) {
                pickMode = false;
                show("drawer");
            } else if (dy > t && screen.equals("drawer") && notIndex
                    && screens.get("drawer").getScrollY() == 0) {
                show("home");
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
        else if (screen.equals("favs")) show("options");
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
        indexB.setVisibility(n.equals("drawer") ? View.VISIBLE : View.GONE);
        if (n.equals("home")) refreshHome();
        if (n.equals("drawer")) { search.setText(""); fillDrawer(""); }
        if (n.equals("feed")) refreshFeed();
        if (n.equals("favs")) refreshFavs();
        if (n.equals("options")) buildOptions();
        ScrollView cur = screens.get(n);
        cur.setAlpha(0);
        cur.setTranslationY(dp(14));
        cur.animate().alpha(1).translationY(0).setDuration(200).start();
    }

    // ---------- главный экран ----------
    private void buildHome() {
        clock = row("", 84, FG);
        date = row("", 15, accent);
        pinnedB = vl();
        pinnedB.setPadding(0, dp(30), 0, 0);
        homeB.addView(clock);
        homeB.addView(date);
        homeB.addView(pinnedB);
        homeB.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));
        clock.setOnLongClickListener(v -> { show("options"); return true; });
    }

    private void refreshHome() {
        Date now = new Date();
        String hh = ft("HH", now), mm = ft("mm", now);
        int h = Integer.parseInt(hh), m = Integer.parseInt(mm);
        int st = prefs.getInt("clock", 0);
        clock.setTextColor(FG);
        clock.setLineSpacing(0, 1f);
        if (st == 1) {
            clock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 60 * sc);
            clock.setText(roman(h) + ":" + roman(m));
        } else if (st == 2) {
            clock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30 * sc);
            clock.setLineSpacing(0, 0.95f);
            clock.setText(up(words(h)) + "\n" + up(m == 0 ? "ровно" : words(m)));
        } else if (st == 3) {
            clock.setTypeface(Typeface.MONOSPACE);
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20 * sc);
            clock.setText(bits(h, m));
        } else if (st == 4) {
            clock.setTypeface(Typeface.MONOSPACE);
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13 * sc);
            clock.setText("ЧАС  " + bar(h, 24, 16) + "\nМИН  " + bar(m, 60, 16));
        } else {
            clock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 84 * sc);
            clock.setText(hh + ":" + mm);
        }
        String d = ft("EEEE, d MMMM", now);
        date.setText(up(d.substring(0, 1)) + d.substring(1));
        date.setTextColor(accent);

        pinnedB.removeAllViews();
        List<String> p = list("pinned");
        if (p.isEmpty()) pinnedB.addView(row("Проведите вверх, чтобы выбрать приложения", 14, MUTE));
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

    // ---------- все приложения (свайп вверх) ----------
    private void buildDrawer() {
        drawerB.setPadding(dp(22), dp(40), dp(56), dp(24));
        search = new EditText(this);
        search.setHint("Поиск");
        search.setHintTextColor(MUTE);
        search.setTextColor(FG);
        search.setSingleLine(true);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * sc);
        search.setPadding(dp(22), dp(12), dp(22), dp(12));
        search.setBackground(shape(CARD, dp(30)));
        drawerB.addView(search);

        shortRow = new LinearLayout(this);
        shortRow.setPadding(0, dp(18), 0, dp(6));
        drawerB.addView(shortRow);

        drawerHint = row("", 13, MUTE);
        drawerB.addView(drawerHint);
        drawerList = vl();
        drawerB.addView(drawerList);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) { fillDrawer(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });

        indexB = vl();
        indexB.setGravity(Gravity.CENTER_HORIZONTAL);
        indexB.setVisibility(View.GONE);
        root.addView(indexB, new FrameLayout.LayoutParams(dp(20), dp(ITEM), Gravity.END | Gravity.CENTER_VERTICAL));
        indexB.setOnTouchListener((v, e) -> {
            int n = indexB.getChildCount();
            if (n == 0) return true;
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                lastIdx = -1;
                for (int i = 0; i < n; i++) ((TextView) indexB.getChildAt(i)).setTextColor(MUTE);
                return true;
            }
            int idx = Math.max(0, Math.min(n - 1, (int) (e.getY() / dp(ITEM))));
            for (int i = 0; i < n; i++) ((TextView) indexB.getChildAt(i)).setTextColor(i == idx ? accent : MUTE);
            if (idx != lastIdx) {
                lastIdx = idx;
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                View hd = (View) indexB.getChildAt(idx).getTag();
                if (hd != null)
                    screens.get("drawer").scrollTo(0, hd.getTop() + drawerList.getTop() + drawerB.getTop());
            }
            return true;
        });
    }

    private void refreshShortcuts() {
        shortRow.removeAllViews();
        int n = 0;
        for (String pkg : list("pinned")) {
            if (n >= 5 || labelOf(pkg) == null) continue;
            n++;
            LinearLayout col = vl();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            FrameLayout circle = new FrameLayout(this);
            circle.setBackground(shape(CARD, dp(40)));
            ImageView iv = new ImageView(this);
            try {
                iv.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
            } catch (Exception e) {
                iv.setImageDrawable(null);
            }
            circle.addView(iv, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER));
            col.addView(circle, new LinearLayout.LayoutParams(dp(60), dp(60)));
            TextView lbl = row(up(labelOf(pkg)), 9, MUTE);
            lbl.setSingleLine(true);
            lbl.setEllipsize(TextUtils.TruncateAt.END);
            lbl.setGravity(Gravity.CENTER);
            lbl.setLetterSpacing(0.08f);
            lbl.setPadding(0, dp(6), 0, 0);
            col.addView(lbl, new LinearLayout.LayoutParams(-1, -2));
            col.setOnClickListener(v -> launch(pkg));
            col.setOnLongClickListener(v -> { menu(pkg); return true; });
            shortRow.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        }
    }

    private void fillDrawer(String q) {
        drawerList.removeAllViews();
        indexB.removeAllViews();
        refreshShortcuts();
        drawerHint.setText(pickMode ? "Нажмите приложение, чтобы закрепить или убрать с главного экрана" : "");
        String lq = q.toLowerCase(Locale.ROOT), last = "";
        List<String> pin = list("pinned"), slow = list("slow");
        for (String[] a : apps) {
            if (!a[0].toLowerCase(Locale.ROOT).contains(lq)) continue;
            String l = letter(a[0]);
            if (!l.equals(last)) {
                last = l;
                TextView hd = row(l, 12, accent);
                hd.setLetterSpacing(0.2f);
                hd.setPadding(0, dp(20), 0, dp(4));
                drawerList.addView(hd);
                TextView s = row(l, 11, MUTE);
                s.setGravity(Gravity.CENTER);
                s.setPadding(0, 0, 0, 0);
                s.setTag(hd);
                indexB.addView(s, new LinearLayout.LayoutParams(dp(20), dp(ITEM)));
            }
            boolean isPinned = pin.contains(a[1]);
            TextView t = row(a[0] + (slow.contains(a[1]) ? "  ◦" : ""), 20, isPinned ? accent : FG);
            t.setPadding(0, dp(9), 0, dp(9));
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
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(20), dp(ITEM) * indexB.getChildCount(),
                Gravity.END | Gravity.CENTER_VERTICAL);
        p.setMargins(0, 0, dp(6), 0);
        indexB.setLayoutParams(p);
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

    // ---------- лента (свайп вправо) ----------
    private void refreshFeed() {
        feedB.removeAllViews();
        int h = Integer.parseInt(ft("HH", new Date()));
        String g = h < 5 ? "Доброй ночи" : h < 12 ? "Доброе утро" : h < 18 ? "Добрый день" : "Добрый вечер";
        TextView title = row(up(g), 26, FG);
        title.setLetterSpacing(0.03f);
        feedB.addView(title);
        TextView pill = row(up(ft("EEEE, d MMMM", new Date())), 11, MUTE);
        pill.setLetterSpacing(0.15f);
        pill.setPadding(dp(14), dp(8), dp(14), dp(8));
        pill.setBackground(shape(CARD, dp(12)));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
        pp.setMargins(0, dp(8), 0, 0);
        feedB.addView(pill, pp);
        listSection("Заметки", "t_notes", "Новая заметка");
        if (on("w_screen")) screenSection();
    }

    private LinearLayout section(String title) {
        LinearLayout s = vl();
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(30), 0, 0);
        feedB.addView(s, p);
        s.addView(label(title));
        return s;
    }

    private void listSection(String title, String key, String hint) {
        LinearLayout s = section(title);
        List<String> items = list(key);
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            TextView t = row(items.get(i), 18, FG);
            t.setOnLongClickListener(v -> { items.remove(idx); save(key, items); refreshFeed(); return true; });
            s.addView(t);
        }
        EditText in = new EditText(this);
        in.setHint(hint);
        in.setHintTextColor(MUTE);
        in.setTextColor(FG);
        in.setSingleLine(true);
        in.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * sc);
        in.setBackground(null);
        s.addView(in);
        TextView add = btn("+ Добавить", () -> {
            String t = in.getText().toString().trim();
            if (t.isEmpty()) return;
            items.add(0, t);
            save(key, items);
            refreshFeed();
        });
        add.setTextColor(accent);
        s.addView(add);
    }

    private void screenSection() {
        LinearLayout s = section("Экранное время");
        if (!usageOk()) {
            s.addView(btn("Выдать доступ", () ->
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
        if (l != null) for (UsageStats x : l) {
            long t = x.getTotalTimeInForeground();
            if (t <= 0 || labelOf(x.getPackageName()) == null) continue;
            Long o = m.get(x.getPackageName());
            m.put(x.getPackageName(), (o == null ? 0 : o) + t);
            total += t;
        }
        s.addView(row(fmtMs(total), 40, FG));
        List<Map.Entry<String, Long>> es = new ArrayList<>(m.entrySet());
        es.sort((x, y) -> Long.compare(y.getValue(), x.getValue()));
        for (int i = 0; i < Math.min(4, es.size()); i++) {
            Map.Entry<String, Long> e = es.get(i);
            LinearLayout line = vl();
            line.addView(row(labelOf(e.getKey()) + "   " + fmtMs(e.getValue()), 14, MUTE));
            line.addView(bar(e.getValue() / (float) es.get(0).getValue()));
            s.addView(line);
        }
    }

    private boolean usageOk() {
        AppOpsManager a = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        return a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName())
                == AppOpsManager.MODE_ALLOWED;
    }

    private String fmtMs(long ms) {
        long m = ms / 60000;
        return m >= 60 ? (m / 60) + " ч " + String.format(Locale.US, "%02d", m % 60) + " мин" : m + " мин";
    }

    // ---------- настройки (свайп влево) ----------
    private void buildOptions() {
        optB.removeAllViews();
        TextView t = row("Настройки", 38, FG);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(-0.01f);
        optB.addView(t);

        optSection("Главный экран");
        optB.addView(opt("Избранное и порядок", false, () -> show("favs")));

        optSection("Часы");
        int ck = prefs.getInt("clock", 0);
        for (int i = 0; i < CLOCK_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt(CLOCK_NAMES[i], i == ck, () -> restyle("clock", k)));
        }

        optSection("Фон");
        int th = prefs.getInt("theme", 0);
        for (int i = 0; i < THEME_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt(THEME_NAMES[i], i == th, () -> restyle("theme", k)));
        }

        optSection("Акцент");
        int acc = prefs.getInt("accent", 0);
        LinearLayout dots = new LinearLayout(this);
        dots.setPadding(0, dp(6), 0, dp(6));
        for (int i = 0; i < ACC.length; i++) {
            final int k = i;
            View d = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(ACC[i]);
            if (i == acc) g.setStroke(dp(3), FG);
            d.setBackground(g);
            d.setOnClickListener(v -> restyle("accent", k));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(28), dp(28));
            p.setMargins(0, 0, dp(12), 0);
            dots.addView(d, p);
        }
        optB.addView(dots);

        optSection("Размер текста");
        int sz = prefs.getInt("size", 1);
        for (int i = 0; i < SIZE_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt(SIZE_NAMES[i], i == sz, () -> restyle("size", k)));
        }

        optSection("Система");
        optB.addView(opt("Сделать лаунчером по умолчанию", false, this::homeSettings));
        optB.addView(opt("Не выгружать лаунчер (EMUI)", false, this::huawei));

        TextView foot = row("ТИХИЙ  ·  МИНИМАЛИЗМ", 11, MUTE);
        foot.setLetterSpacing(0.15f);
        foot.setPadding(0, dp(40), 0, 0);
        optB.addView(foot);
    }

    private void optSection(String title) {
        TextView t = row(up(title), 11, accent);
        t.setLetterSpacing(0.2f);
        t.setPadding(0, dp(28), 0, dp(6));
        optB.addView(t);
    }

    private LinearLayout opt(String name, boolean sel, Runnable r) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(12), 0, dp(12));
        TextView t = row(name, 18, sel ? FG : MUTE);
        t.setPadding(0, 0, 0, 0);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        l.addView(t);
        TextView d = row(sel ? "●" : "", 12, accent);
        d.setPadding(0, 0, 0, 0);
        l.addView(d);
        l.setOnClickListener(v -> r.run());
        return l;
    }

    private void restyle(String key, int v) {
        prefs.edit().putInt(key, v).putBoolean("reopen", true).apply();
        recreate();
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

    // ---------- избранное ----------
    private void refreshFavs() {
        favB.removeAllViews();
        TextView t = row("Избранное", 32, FG);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        favB.addView(t);
        favB.addView(row("Сверху вниз. Первые пять показываются кружками в ленте приложений.", 13, MUTE));
        List<String> p = list("pinned");
        if (p.isEmpty()) favB.addView(row("Пока пусто", 16, MUTE));
        for (int i = 0; i < p.size(); i++) {
            final int idx = i;
            String pkg = p.get(i);
            String name = labelOf(pkg) == null ? pkg : labelOf(pkg);
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView tv = row(name, 18, FG);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(tv);
            r.addView(mini("↑", () -> move(idx, -1)));
            r.addView(mini("↓", () -> move(idx, 1)));
            r.addView(mini("✕", () -> { flip(pkg, "pinned"); refreshFavs(); }));
            favB.addView(r);
        }
        TextView add = btn("+ Добавить приложения", () -> { pickMode = true; show("drawer"); });
        add.setTextColor(accent);
        favB.addView(add);
        favB.addView(btn("← Назад", () -> show("options")));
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

    // ---------- часы: форматы ----------
    private String ft(String pattern, Date d) {
        return new SimpleDateFormat(pattern, pattern.contains("EEEE") ? Locale.forLanguageTag("ru") : Locale.US).format(d);
    }

    private String roman(int n) {
        if (n == 0) return "N";
        int[] v = {50, 40, 10, 9, 5, 4, 1};
        String[] s = {"L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < v.length; i++)
            while (n >= v[i]) { n -= v[i]; b.append(s[i]); }
        return b.toString();
    }

    private String words(int n) {
        if (n < 20) return U[n];
        return T[n / 10] + (n % 10 == 0 ? "" : " " + U[n % 10]);
    }

    private String up(String s) {
        return s.toUpperCase(Locale.getDefault());
    }

    private String dot(int v, int i) {
        return ((v >> i) & 1) == 1 ? "●" : "○";
    }

    private String bits(int h, int m) {
        int ht = h / 10, hu = h % 10, mt = m / 10, mu = m % 10;
        StringBuilder sb = new StringBuilder();
        for (int i = 3; i >= 0; i--) {
            sb.append(i < 2 ? dot(ht, i) : " ").append("   ");
            sb.append(dot(hu, i)).append("   ");
            sb.append(i < 3 ? dot(mt, i) : " ").append("   ");
            sb.append(dot(mu, i));
            if (i > 0) sb.append("\n");
        }
        return sb.toString();
    }

    private String bar(int v, int max, int len) {
        int f = v * len / max;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < len; i++) b.append(i < f ? "█" : "░");
        return b.toString();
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

    private TextView label(String s) {
        TextView t = row(up(s), 12, accent);
        t.setLetterSpacing(0.15f);
        t.setPadding(0, 0, 0, dp(6));
        return t;
    }

    private View bar(float f) {
        LinearLayout b = new LinearLayout(this);
        b.setBackground(shape(0x33808080, dp(3)));
        View fill = new View(this);
        fill.setBackground(shape(accent, dp(3)));
        b.addView(fill, new LinearLayout.LayoutParams(0, dp(5), Math.max(0.02f, f)));
        b.addView(new View(this), new LinearLayout.LayoutParams(0, dp(5), Math.max(0.001f, 1 - f)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(10));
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
