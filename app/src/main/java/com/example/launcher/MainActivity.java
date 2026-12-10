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
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final String[] THEME_NAMES = {"Классика", "Material 3", "Liquid glass", "Неон", "Бумага", "Терминал"};
    private static final int[] THEME_BG = {0xFF000000, 0xFF141218, 0xFF14102A, 0xFF05010D, 0xFFF4EEDF, 0xFF000000};
    private static final int[] THEME_CARD = {0xFF141416, 0xFF211F26, 0x26FFFFFF, 0xFF120A22, 0xFFFFFBF2, 0xFF0A1A0A};
    private static final int[] THEME_FG = {0xFFFFFFFF, 0xFFE6E0E9, 0xFFFFFFFF, 0xFFE8E6FF, 0xFF2B2418, 0xFF39FF14};
    private static final int[] THEME_RAD = {22, 28, 28, 14, 6, 0};
    private static final int[] THEME_STROKE = {0, 0, 0x55FFFFFF, 0xFF00E5FF, 0, 0xFF39FF14};
    private static final String[] CLOCK_NAMES = {"Тонкие", "Жирные", "Римские", "Словами", "Двоичные", "Полосы", "Крупные", "Моно"};
    private static final String[] SIZE_NAMES = {"Мелкий", "Средний", "Крупный"};
    private static final float[] SCALE = {0.85f, 1f, 1.2f};
    private static final int[] PAUSE_SEC = {0, 3, 5, 10, 15, 30};
    private static final String[] ICON_STYLE = {"Оригинал", "Ч/Б", "Акцент", "Инверсия"};
    private static final int[] ICON_DP = {24, 32, 40};
    private static final String[] ANIM_NAMES = {"Нет", "Плавно", "Слайд", "Масштаб"};
    private static final String[] SPEED_NAMES = {"Быстро", "Обычно", "Медленно"};
    private static final int[] SPEED_MS = {120, 220, 380};
    private static final String[] LAUNCH_NAMES = {"Нет", "Затухание", "Сжатие"};
    private static final String[] QUOTES = {
            "Мы то, что делаем постоянно. Совершенство — это привычка.",
            "Путь в тысячу ли начинается с первого шага.",
            "Капля камень точит не силой, а частым падением.",
            "Сначала мы создаём привычки, потом привычки создают нас.",
            "Не то беда, что мало времени, а то, что мы много его теряем.",
            "Лучшее время посадить дерево было двадцать лет назад. Следующее — сейчас.",
            "Делай что должно, и будь что будет.",
            "Всё великое начинается с малого."};
    private static final String SEP = "|§|";
    private static final int ITEM = 20;
    private static final int FOCUS_LEN = 25 * 60;
    private static final String[] U = {"ноль", "один", "два", "три", "четыре", "пять", "шесть", "семь",
            "восемь", "девять", "десять", "одиннадцать", "двенадцать", "тринадцать", "четырнадцать",
            "пятнадцать", "шестнадцать", "семнадцать", "восемнадцать", "девятнадцать"};
    private static final String[] T = {"", "", "двадцать", "тридцать", "сорок", "пятьдесят"};

    private SharedPreferences prefs;
    private final List<String[]> apps = new ArrayList<>();
    private final Map<String, ScrollView> screens = new HashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root, onb;
    private LinearLayout homeB, pinnedB, drawerB, drawerList, indexB, feedB, optB, favB, pauseV;
    private TextView clock, date, drawerHint, focusTv, focusBtn;
    private EditText search;
    private String screen = "home";
    private boolean pickMode, focusRun;
    private int focusSec = FOCUS_LEN, obPage;
    private float sc, x0, y0;
    private int accent, BG, CARD, FG, MUTE, RAD, STROKE, theme, lastIdx = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        theme = prefs.getInt("theme", 0);
        BG = THEME_BG[theme];
        CARD = THEME_CARD[theme];
        FG = THEME_FG[theme];
        RAD = THEME_RAD[theme];
        STROKE = THEME_STROKE[theme];
        MUTE = (FG & 0x00FFFFFF) | 0x88000000;
        sc = SCALE[prefs.getInt("size", 1)];
        accent = prefs.getInt("accentC", 0xFF5FD39A);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        int ui = theme == 4 ? (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : 0;
        if (prefs.getBoolean("hide_bar", false)) ui |= View.SYSTEM_UI_FLAG_FULLSCREEN;
        getWindow().getDecorView().setSystemUiVisibility(ui);
        loadApps();

        root = new FrameLayout(this);
        if (theme == 2)
            root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xFF2A1B4D, 0xFF0D1B3A, 0xFF05070F}));
        else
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
        buildOnboarding();
        setContentView(root);

        boolean reopen = prefs.getBoolean("reopen", false);
        prefs.edit().putBoolean("reopen", false).apply();
        show(reopen ? "options" : "home");
        if (!prefs.getBoolean("onboarded", false)) showOnboarding(0);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        boolean busy = pauseV.getVisibility() == View.VISIBLE || onb.getVisibility() == View.VISIBLE;
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            x0 = e.getX();
            y0 = e.getY();
        } else if (e.getAction() == MotionEvent.ACTION_UP && !busy) {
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
        root.setAlpha(1f);
        root.setScaleX(1f);
        root.setScaleY(1f);
        if (screen.equals("home")) refreshHome();
    }

    @Override
    public void onBackPressed() {
        if (onb.getVisibility() == View.VISIBLE) finishOnboarding();
        else if (pauseV.getVisibility() == View.VISIBLE) pauseV.setVisibility(View.GONE);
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
        animateScreen(screens.get(n), n);
    }

    // ---------- анимация переходов (настраивается) ----------
    private long speed() {
        return SPEED_MS[prefs.getInt("anim_speed", 1)];
    }

    private void animateScreen(ScrollView cur, String n) {
        int anim = prefs.getInt("anim", 1);
        long dur = speed();
        cur.setAlpha(1f);
        cur.setTranslationX(0);
        cur.setTranslationY(0);
        cur.setScaleX(1f);
        cur.setScaleY(1f);
        if (anim == 0) return;
        float w = getResources().getDisplayMetrics().widthPixels;
        if (anim == 1) {
            cur.setAlpha(0);
        } else if (anim == 2) {
            if (n.equals("feed")) cur.setTranslationX(-w * 0.25f);
            else if (n.equals("options")) cur.setTranslationX(w * 0.25f);
            else if (n.equals("drawer")) cur.setTranslationY(dp(80));
            else cur.setTranslationX(0);
            cur.setAlpha(0);
        } else {
            cur.setScaleX(0.92f);
            cur.setScaleY(0.92f);
            cur.setAlpha(0);
        }
        cur.animate().alpha(1f).translationX(0).translationY(0).scaleX(1f).scaleY(1f)
                .setDuration(dur).start();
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
        clock.setGravity(Gravity.START);
        switch (st) {
            case 1:
                clock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 84 * sc);
                clock.setText(hh + ":" + mm);
                break;
            case 2:
                clock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 60 * sc);
                clock.setText(roman(h) + ":" + roman(m));
                break;
            case 3:
                clock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30 * sc);
                clock.setLineSpacing(0, 0.95f);
                clock.setText(up(words(h)) + "\n" + up(m == 0 ? "ровно" : words(m)));
                break;
            case 4:
                clock.setTypeface(Typeface.MONOSPACE);
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20 * sc);
                clock.setText(bits(h, m));
                break;
            case 5:
                clock.setTypeface(Typeface.MONOSPACE);
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13 * sc);
                clock.setText("ЧАС  " + bar(h, 24, 16) + "\nМИН  " + bar(m, 60, 16));
                break;
            case 6:
                clock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 110 * sc);
                clock.setLineSpacing(0, 0.8f);
                clock.setText(hh + "\n" + mm);
                break;
            case 7:
                clock.setTypeface(Typeface.MONOSPACE);
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44 * sc);
                clock.setText(hh + ":" + mm);
                break;
            default:
                clock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
                clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 84 * sc);
                clock.setText(hh + ":" + mm);
        }
        String d = ft("EEEE, d MMMM", now);
        date.setText(up(d.substring(0, 1)) + d.substring(1));
        date.setTextColor(accent);

        pinnedB.removeAllViews();
        List<String> p = list("pinned");
        if (p.isEmpty()) pinnedB.addView(row("Проведите вверх и удерживайте приложение, чтобы добавить его сюда", 14, MUTE));
        for (String pkg : p) {
            String label = labelOf(pkg);
            if (label == null) continue;
            View v = appRow(label, pkg, 26, FG);
            v.setOnClickListener(x -> launch(pkg));
            v.setOnLongClickListener(x -> { menu(pkg); return true; });
            pinnedB.addView(v);
        }
    }

    // ---------- иконки (настраиваются) ----------
    private Drawable styledIcon(String pkg) {
        try {
            Drawable d = getPackageManager().getApplicationIcon(pkg).mutate();
            int st = prefs.getInt("icon_style", 0);
            if (st == 1) {
                ColorMatrix m = new ColorMatrix();
                m.setSaturation(0);
                d.setColorFilter(new ColorMatrixColorFilter(m));
            } else if (st == 2) {
                d.setColorFilter(accent, PorterDuff.Mode.SRC_IN);
            } else if (st == 3) {
                ColorMatrix m = new ColorMatrix(new float[]{
                        -1, 0, 0, 0, 255,
                        0, -1, 0, 0, 255,
                        0, 0, -1, 0, 255,
                        0, 0, 0, 1, 0});
                d.setColorFilter(new ColorMatrixColorFilter(m));
            }
            return d;
        } catch (Exception e) {
            return null;
        }
    }

    private View appRow(String label, String pkg, int sp, int color) {
        TextView t = row(label, sp, color);
        if (!on("icons")) {
            t.setPadding(0, dp(9), 0, dp(9));
            return t;
        }
        Drawable d = styledIcon(pkg);
        if (d == null) {
            t.setPadding(0, dp(9), 0, dp(9));
            return t;
        }
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(7), 0, dp(7));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(d);
        int s = dp(ICON_DP[prefs.getInt("icon_size", 1)]);
        l.addView(iv, new LinearLayout.LayoutParams(s, s));
        t.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f);
        tp.setMargins(dp(14), 0, 0, 0);
        l.addView(t, tp);
        return l;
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
        search.setBackground(shape(CARD, dp(RAD > 14 ? 30 : RAD)));
        drawerB.addView(search);

        drawerHint = row("", 13, MUTE);
        drawerB.addView(drawerHint);
        drawerList = vl();
        drawerList.setPadding(0, dp(10), 0, 0);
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

    private void fillDrawer(String q) {
        drawerList.removeAllViews();
        indexB.removeAllViews();
        drawerHint.setText(pickMode ? "Нажмите приложение, чтобы закрепить или убрать с главного экрана" : "");
        String lq = q.toLowerCase(Locale.ROOT), last = "";
        List<String> slow = list("slow");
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
            View v = appRow(a[0] + (slow.contains(a[1]) ? "  ◦" : ""), a[1], 20, FG);
            v.setOnClickListener(x -> {
                if (pickMode) {
                    flip(a[1], "pinned");
                    fillDrawer(search.getText().toString());
                } else {
                    launch(a[1]);
                }
            });
            v.setOnLongClickListener(x -> { menu(a[1]); return true; });
            drawerList.addView(v);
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
        int total = prefs.getInt("pause", 5);
        pauseV.removeAllViews();
        pauseV.setVisibility(View.VISIBLE);
        TextView kicker = row("ПОДУМАЙТЕ", 12, accent);
        kicker.setGravity(Gravity.CENTER);
        kicker.setLetterSpacing(0.25f);
        TextView name = row(labelOf(pkg), 22, Color.WHITE);
        name.setGravity(Gravity.CENTER);
        TextView count = row(String.valueOf(total), 96, accent);
        count.setGravity(Gravity.CENTER);
        count.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        View fill = new View(this);
        fill.setBackground(shape(accent, dp(3)));
        View track = new View(this);
        LinearLayout barRow = new LinearLayout(this);
        barRow.setBackground(shape(0x33FFFFFF, dp(3)));
        barRow.addView(fill, new LinearLayout.LayoutParams(0, dp(4), 0.001f));
        barRow.addView(track, new LinearLayout.LayoutParams(0, dp(4), 0.999f));
        LinearLayout.LayoutParams brp = new LinearLayout.LayoutParams(dp(220), dp(4));
        brp.setMargins(0, dp(10), 0, dp(30));
        TextView go = pill("Открыть", accent, BG, () -> {});
        go.setAlpha(0.25f);
        TextView no = pill("Передумал(а)", 0x00000000, FG, () -> pauseV.setVisibility(View.GONE));
        pauseV.addView(kicker);
        pauseV.addView(name);
        pauseV.addView(count);
        pauseV.addView(barRow, brp);
        pauseV.addView(go);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2);
        np.setMargins(0, dp(14), 0, 0);
        pauseV.addView(no, np);
        final int[] left = {total};
        handler.postDelayed(new Runnable() {
            int tick = 0;
            public void run() {
                if (pauseV.getVisibility() != View.VISIBLE) return;
                tick++;
                float f = Math.min(1f, tick / (float) (total * 10));
                ((LinearLayout.LayoutParams) fill.getLayoutParams()).weight = Math.max(0.001f, f);
                ((LinearLayout.LayoutParams) track.getLayoutParams()).weight = Math.max(0.001f, 1 - f);
                fill.requestLayout();
                track.requestLayout();
                if (tick % 10 == 0) {
                    left[0]--;
                    count.setText(String.valueOf(Math.max(0, left[0])));
                }
                if (tick < total * 10) {
                    handler.postDelayed(this, 100);
                } else {
                    count.setText("0");
                    go.setAlpha(1f);
                    go.setOnClickListener(v -> { pauseV.setVisibility(View.GONE); start(pkg); });
                }
            }
        }, 100);
    }

    // ---------- онбординг: знакомство при первом запуске ----------
    private void buildOnboarding() {
        onb = new FrameLayout(this);
        onb.setBackgroundColor(BG);
        onb.setClickable(true);
        onb.setVisibility(View.GONE);
        root.addView(onb, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showOnboarding(int page) {
        obPage = page;
        onb.removeAllViews();
        onb.setAlpha(1f);
        onb.setVisibility(View.VISIBLE);
        String[] titles = {"Привет!", "Главный экран", "Жесты", "Сделайте лаунчером"};
        String[] bodies = {
                "Это Тихий. Он помогает меньше залипать в телефоне: только ваши приложения и ничего лишнего.",
                "Здесь только избранное. Чтобы добавить приложение, проведите вверх и удерживайте его в списке.",
                "↑  все приложения\n→  лента: заметки, фокус, вода, экранное время\n←  настройки\nДолгое нажатие на часы тоже открывает настройки.",
                "Выберите «Тихий» как главный экран в настройках телефона. Тогда он будет открываться по кнопке «Домой»."};

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.END);
        top.setPadding(dp(20), dp(48), dp(20), 0);
        TextView skip = row(page < 3 ? "Пропустить" : "", 14, MUTE);
        skip.setOnClickListener(v -> finishOnboarding());
        top.addView(skip);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        onb.addView(top, tp);

        LinearLayout box = vl();
        box.setPadding(dp(32), dp(40), dp(32), dp(40));
        box.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = row("", 36, FG);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        TextView body = row(bodies[page], 18, MUTE);
        body.setLineSpacing(0, 1.25f);
        box.addView(title);
        box.addView(body);
        if (page == 0) typeText(title, titles[0], 0);
        else title.setText(titles[page]);
        onb.addView(box, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        box.setAlpha(0);
        box.setTranslationY(dp(30));
        box.animate().alpha(1).translationY(0).setStartDelay(page == 0 ? 900 : 0).setDuration(500).start();

        LinearLayout dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < 4; i++) {
            View d = new View(this);
            GradientDrawable g = shape(i == page ? accent : 0x44808080, dp(4));
            d.setBackground(g);
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(i == page ? dp(22) : dp(8), dp(8));
            dp.setMargins(dp(4), 0, dp(4), 0);
            dots.addView(d, dp);
        }
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        LinearLayout bottom = vl();
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        bottom.setPadding(dp(32), 0, dp(32), dp(48));
        bottom.addView(dots);
        if (page < 3) {
            TextView next = pill("Далее", accent, BG, () -> showOnboarding(obPage + 1));
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
            np.setMargins(0, dp(24), 0, 0);
            bottom.addView(next, np);
        } else {
            TextView go = pill("Выбрать «Тихий»", accent, BG, () -> {
                finishOnboarding();
                homeSettings();
            });
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
            np.setMargins(0, dp(24), 0, 0);
            bottom.addView(go, np);
            TextView later = row("Позже", 15, MUTE);
            later.setGravity(Gravity.CENTER);
            later.setOnClickListener(v -> finishOnboarding());
            bottom.addView(later);
        }
        onb.addView(bottom, bp);
    }

    private void typeText(final TextView tv, final String s, final int i) {
        if (obPage != 0 || onb.getVisibility() != View.VISIBLE) return;
        if (i > s.length()) return;
        tv.setText(s.substring(0, i));
        handler.postDelayed(() -> typeText(tv, s, i + 1), 90);
    }

    private void finishOnboarding() {
        prefs.edit().putBoolean("onboarded", true).apply();
        onb.animate().alpha(0).setDuration(300).withEndAction(() -> onb.setVisibility(View.GONE)).start();
    }

    // ---------- лента ----------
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
        pill.setBackground(shape(CARD, dp(RAD > 12 ? 14 : 4)));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
        pp.setMargins(0, dp(8), 0, 0);
        feedB.addView(pill, pp);

        if (on("w_focus")) focusSection();
        if (on("w_water")) waterSection();
        if (on("w_quote")) quoteSection();
        if (on("w_tasks")) listSection("Задачи", "t_tasks", "Новая задача", true);
        if (on("w_notes")) listSection("Заметки", "t_notes", "Новая заметка", false);
        if (on("w_screen")) screenSection();
    }

    private LinearLayout section(String title) {
        LinearLayout s = vl();
        s.setBackground(shape(CARD, dp(RAD)));
        s.setPadding(dp(18), dp(14), dp(18), dp(16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(14), 0, 0);
        feedB.addView(s, p);
        s.addView(label(title));
        return s;
    }

    private void focusSection() {
        LinearLayout s = section("Фокус");
        focusTv = row("", 56, FG);
        focusTv.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        focusTv.setGravity(Gravity.CENTER);
        s.addView(focusTv);
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER);
        focusBtn = pill(focusRun ? "Пауза" : "Старт", accent, BG, this::focusToggle);
        r.addView(focusBtn);
        TextView reset = pill("Сброс", 0x00000000, FG, () -> {
            focusRun = false;
            handler.removeCallbacks(focusTick);
            focusSec = FOCUS_LEN;
            updateFocus();
        });
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
        rp.setMargins(dp(10), 0, 0, 0);
        r.addView(reset, rp);
        s.addView(r);
        updateFocus();
    }

    private final Runnable focusTick = new Runnable() {
        public void run() {
            if (!focusRun) return;
            focusSec--;
            if (focusSec <= 0) {
                focusRun = false;
                focusSec = FOCUS_LEN;
                Toast.makeText(MainActivity.this, "Фокус завершён. Отдохните 5 минут", Toast.LENGTH_LONG).show();
            } else {
                handler.postDelayed(this, 1000);
            }
            updateFocus();
        }
    };

    private void focusToggle() {
        focusRun = !focusRun;
        if (focusRun) handler.postDelayed(focusTick, 1000);
        else handler.removeCallbacks(focusTick);
        updateFocus();
    }

    private void updateFocus() {
        if (focusTv != null) focusTv.setText(String.format(Locale.US, "%02d:%02d", focusSec / 60, focusSec % 60));
        if (focusBtn != null) focusBtn.setText(focusRun ? "Пауза" : "Старт");
    }

    private void waterSection() {
        String key = "water_" + ft("yyyyMMdd", new Date());
        int n = prefs.getInt(key, 0);
        LinearLayout s = section("Вода");
        s.addView(row(n + " из 8 стаканов", 22, FG));
        LinearLayout bar = new LinearLayout(this);
        bar.setBackground(shape(0x33808080, dp(3)));
        View fill = new View(this);
        fill.setBackground(shape(accent, dp(3)));
        float f = Math.min(1f, n / 8f);
        bar.addView(fill, new LinearLayout.LayoutParams(0, dp(5), Math.max(0.001f, f)));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, dp(5), Math.max(0.001f, 1 - f)));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(0, dp(8), 0, dp(10));
        s.addView(bar, bp);
        LinearLayout r = new LinearLayout(this);
        TextView minus = pill("−", 0x00000000, FG, () -> {
            prefs.edit().putInt(key, Math.max(0, n - 1)).apply();
            refreshFeed();
        });
        TextView plus = pill("+ стакан", accent, BG, () -> {
            prefs.edit().putInt(key, n + 1).apply();
            refreshFeed();
        });
        r.addView(minus);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
        pp.setMargins(dp(10), 0, 0, 0);
        r.addView(plus, pp);
        s.addView(r);
    }

    private void quoteSection() {
        LinearLayout s = section("Цитата дня");
        int idx = (int) ((System.currentTimeMillis() / 86400000L) % QUOTES.length);
        TextView q = row("«" + QUOTES[idx] + "»", 18, FG);
        q.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        q.setLineSpacing(0, 1.15f);
        s.addView(q);
    }

    private void listSection(String title, String key, String hint, boolean check) {
        LinearLayout s = section(title);
        List<String> items = list(key);
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            String raw = items.get(i);
            boolean done = check && raw.startsWith("1|");
            String txt = check ? raw.substring(2) : raw;
            TextView t = row((check ? (done ? "●  " : "○  ") : "") + txt, 17, done ? MUTE : FG);
            if (done) t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            if (check) t.setOnClickListener(v -> {
                items.set(idx, (done ? "0|" : "1|") + txt);
                save(key, items);
                refreshFeed();
            });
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
            items.add(0, check ? "0|" + t : t);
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
        s.addView(row(fmtMs(total), 36, FG));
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
        optB.addView(opt("Скрыть верхнюю панель", prefs.getBoolean("hide_bar", false),
                () -> restyle("hide_bar", !prefs.getBoolean("hide_bar", false))));

        optSection("Иконки");
        optB.addView(opt("Показывать иконки", on("icons"), () -> toggleFlag("icons")));
        int is = prefs.getInt("icon_style", 0);
        for (int i = 0; i < ICON_STYLE.length; i++) {
            final int k = i;
            optB.addView(opt(ICON_STYLE[i], i == is, () -> setInt("icon_style", k)));
        }
        int iz = prefs.getInt("icon_size", 1);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            optB.addView(opt("Размер: " + new String[]{"маленький", "средний", "большой"}[i], i == iz,
                    () -> setInt("icon_size", k)));
        }

        optSection("Анимации");
        int an = prefs.getInt("anim", 1);
        for (int i = 0; i < ANIM_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt("Переходы: " + ANIM_NAMES[i], i == an, () -> setInt("anim", k)));
        }
        int sp = prefs.getInt("anim_speed", 1);
        for (int i = 0; i < SPEED_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt("Скорость: " + SPEED_NAMES[i], i == sp, () -> setInt("anim_speed", k)));
        }
        int la = prefs.getInt("launch_anim", 1);
        for (int i = 0; i < LAUNCH_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt("Открытие приложения: " + LAUNCH_NAMES[i], i == la, () -> setInt("launch_anim", k)));
        }

        optSection("Часы");
        int ck = prefs.getInt("clock", 0);
        for (int i = 0; i < CLOCK_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt(CLOCK_NAMES[i], i == ck, () -> restyle("clock", k)));
        }

        optSection("Тема");
        int th = prefs.getInt("theme", 0);
        for (int i = 0; i < THEME_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt(THEME_NAMES[i], i == th, () -> restyle("theme", k)));
        }

        optSection("Цвет акцента");
        int[] pal = palette();
        int cur = prefs.getInt("accentC", 0xFF5FD39A);
        for (int r = 0; r < pal.length; r += 7) {
            LinearLayout row = new LinearLayout(this);
            row.setPadding(0, dp(4), 0, dp(4));
            for (int i = r; i < Math.min(r + 7, pal.length); i++) {
                final int c = pal[i];
                View d = new View(this);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(c);
                if (c == cur) g.setStroke(dp(3), FG);
                d.setBackground(g);
                d.setOnClickListener(v -> restyle("accentC", c));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(34), 1f);
                p.setMargins(dp(2), 0, dp(2), 0);
                row.addView(d, p);
            }
            optB.addView(row);
        }

        optSection("Размер текста");
        int sz = prefs.getInt("size", 1);
        for (int i = 0; i < SIZE_NAMES.length; i++) {
            final int k = i;
            optB.addView(opt(SIZE_NAMES[i], i == sz, () -> restyle("size", k)));
        }

        optSection("Пауза перед запуском");
        int ps = prefs.getInt("pause", 5);
        for (int sec : PAUSE_SEC) {
            final int v = sec;
            optB.addView(opt(sec == 0 ? "Выключена" : sec + " сек", ps == sec, () -> setInt("pause", v)));
        }

        optSection("Виджеты ленты");
        optB.addView(opt("Фокус-таймер", on("w_focus"), () -> toggleFlag("w_focus")));
        optB.addView(opt("Вода", on("w_water"), () -> toggleFlag("w_water")));
        optB.addView(opt("Цитата дня", on("w_quote"), () -> toggleFlag("w_quote")));
        optB.addView(opt("Задачи", on("w_tasks"), () -> toggleFlag("w_tasks")));
        optB.addView(opt("Заметки", on("w_notes"), () -> toggleFlag("w_notes")));
        optB.addView(opt("Экранное время", on("w_screen"), () -> toggleFlag("w_screen")));

        optSection("Система");
        optB.addView(opt("Показать знакомство снова", false, () -> showOnboarding(0)));
        optB.addView(opt("Сделать лаунчером по умолчанию", false, this::homeSettings));
        optB.addView(opt("Не выгружать лаунчер (EMUI)", false, this::huawei));

        TextView foot = row("ТИХИЙ  ·  v6", 11, MUTE);
        foot.setLetterSpacing(0.15f);
        foot.setPadding(0, dp(40), 0, 0);
        optB.addView(foot);
    }

    private int[] palette() {
        int[] p = new int[28];
        int i = 0;
        for (int h = 0; h < 360; h += 30) p[i++] = Color.HSVToColor(new float[]{h, 0.75f, 1f});
        for (int h = 0; h < 360; h += 30) p[i++] = Color.HSVToColor(new float[]{h, 0.35f, 1f});
        p[i++] = 0xFFFFFFFF;
        p[i++] = 0xFFBDBDBD;
        p[i++] = 0xFF777777;
        p[i] = 0xFF333333;
        return p;
    }

    private void toggleFlag(String key) {
        prefs.edit().putBoolean(key, !on(key)).apply();
        if (screen.equals("options")) buildOptions();
    }

    private void setInt(String key, int v) {
        prefs.edit().putInt(key, v).apply();
        if (screen.equals("options")) buildOptions();
    }

    private void optSection(String title) {
        TextView t = row(up(title), 11, accent);
        t.setLetterSpacing(0.2f);
        t.setPadding(0, dp(26), 0, dp(6));
        optB.addView(t);
    }

    private LinearLayout opt(String name, boolean sel, Runnable r) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(11), 0, dp(11));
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

    private void restyle(String key, Object v) {
        SharedPreferences.Editor e = prefs.edit();
        if (v instanceof Boolean) e.putBoolean(key, (Boolean) v);
        else e.putInt(key, (Integer) v);
        e.putBoolean("reopen", true).apply();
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
        favB.addView(row("Сверху вниз, как на главном экране", 13, MUTE));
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
        if (prefs.getInt("pause", 5) > 0 && list("slow").contains(pkg)) {
            showPause(pkg);
            return;
        }
        int la = prefs.getInt("launch_anim", 1);
        if (la == 0) {
            start(pkg);
            return;
        }
        root.animate()
                .alpha(0f)
                .scaleX(la == 2 ? 0.92f : 1f)
                .scaleY(la == 2 ? 0.92f : 1f)
                .setDuration(speed())
                .withEndAction(() -> start(pkg))
                .start();
    }

    private void start(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) open(i);
        else root.setAlpha(1f);
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            root.setAlpha(1f);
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

    // ---------- лента: виджеты ----------
    private void screenSectionPlaceholder() {}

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
        if (theme == 5) t.setTypeface(Typeface.MONOSPACE);
        return t;
    }

    private TextView btn(String s, Runnable r) {
        TextView t = row(s, 17, FG);
        t.setPadding(0, dp(13), 0, dp(13));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private TextView pill(String s, int bgColor, int textColor, Runnable r) {
        TextView t = row(s, 15, textColor);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(20), dp(10), dp(20), dp(10));
        t.setBackground(shape2(bgColor, dp(30), bgColor == 0x00000000 ? FG : 0));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private GradientDrawable shape(int color, int radius) {
        return shape2(color, radius, 0);
    }

    private GradientDrawable shape2(int color, int radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = vl();
        c.setBackground(shape(CARD, dp(RAD)));
        c.setPadding(dp(18), dp(14), dp(18), dp(16));
        parent.addView(c);
        return c;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
