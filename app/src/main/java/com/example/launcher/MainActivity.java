package com.example.launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private final List<String[]> apps = new ArrayList<>();   // {название, пакет}
    private FrameLayout root;
    private ScrollView homeView, drawerView, feedView, settingsView;
    private LinearLayout homeBox, pinnedBox, drawerBox, drawerList, feedBox, settingsBox;
    private TextView clock, date;
    private EditText search;
    private GestureDetector gestures;
    private String screen = "home";
    private int textSp;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        textSp = new int[]{20, 26, 32}[prefs.getInt("size", 1)];
        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null) return false;
                float dx = e2.getX() - e1.getX(), dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > dp(100)) {
                    if (dx > 0 && screen.equals("home")) show("feed");
                    else if (dx < 0 && screen.equals("feed")) show("home");
                } else if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > dp(100)) {
                    if (dy < 0 && screen.equals("home")) show("drawer");
                    else if (dy > 0 && screen.equals("drawer")) show("home");
                }
                return true;
            }
        });
        loadApps();
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        homeBox = column();     homeView = scroll(homeBox);
        drawerBox = column();   drawerView = scroll(drawerBox);
        feedBox = column();     feedView = scroll(feedBox);
        settingsBox = column(); settingsView = scroll(settingsBox);
        buildHome();
        buildDrawer();
        buildSettings();
        setContentView(root);
        show("home");
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        gestures.onTouchEvent(ev);
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        show("home");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen.equals("home")) refreshHome();
    }

    @Override
    public void onBackPressed() {
        if (!screen.equals("home")) show("home");
    }

    private void show(String name) {
        screen = name;
        homeView.setVisibility(name.equals("home") ? View.VISIBLE : View.GONE);
        drawerView.setVisibility(name.equals("drawer") ? View.VISIBLE : View.GONE);
        feedView.setVisibility(name.equals("feed") ? View.VISIBLE : View.GONE);
        settingsView.setVisibility(name.equals("settings") ? View.VISIBLE : View.GONE);
        if (name.equals("home")) refreshHome();
        if (name.equals("drawer")) { search.setText(""); fillDrawer(""); }
        if (name.equals("feed")) refreshFeed();
    }

    // ---------- главный экран ----------
    private void buildHome() {
        clock = row("", 72, Color.WHITE);
        date = row("", 16, Color.GRAY);
        pinnedBox = vlist();
        pinnedBox.setPadding(0, dp(40), 0, 0);
        homeBox.addView(clock);
        homeBox.addView(date);
        homeBox.addView(pinnedBox);
        homeBox.addView(btn("Все приложения", () -> show("drawer")));
        homeBox.addView(btn("Настройки", () -> show("settings")));
    }

    private void refreshHome() {
        Date now = new Date();
        clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
        date.setText(new SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("ru")).format(now));
        pinnedBox.removeAllViews();
        for (String pkg : pinned()) {
            String label = labelOf(pkg);
            if (label == null) continue;
            TextView t = row(label, textSp, Color.WHITE);
            t.setOnClickListener(v -> launch(pkg));
            t.setOnLongClickListener(v -> { togglePin(pkg); refreshHome(); return true; });
            pinnedBox.addView(t);
        }
    }

    // ---------- все приложения ----------
    private void buildDrawer() {
        search = new EditText(this);
        search.setHint("Поиск");
        search.setHintTextColor(Color.DKGRAY);
        search.setTextColor(Color.WHITE);
        search.setSingleLine(true);
        search.setBackgroundColor(Color.TRANSPARENT);
        drawerBox.addView(search);
        drawerList = vlist();
        drawerBox.addView(drawerList);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) { fillDrawer(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });
    }

    private void fillDrawer(String q) {
        drawerList.removeAllViews();
        String lq = q.toLowerCase(Locale.ROOT);
        Set<String> pin = new HashSet<>(pinned());
        for (String[] a : apps) {
            if (!a[0].toLowerCase(Locale.ROOT).contains(lq)) continue;
            TextView t = row(a[0] + (pin.contains(a[1]) ? "  ·" : ""), textSp - 4, Color.WHITE);
            t.setOnClickListener(v -> launch(a[1]));
            t.setOnLongClickListener(v -> {
                togglePin(a[1]);
                fillDrawer(search.getText().toString());
                Toast.makeText(this, "Главный экран обновлён", Toast.LENGTH_SHORT).show();
                return true;
            });
            drawerList.addView(t);
        }
    }

    // ---------- лента (свайп вправо) ----------
    private void refreshFeed() {
        feedBox.removeAllViews();
        feedBox.addView(row("Главное", textSp + 8, Color.WHITE));
        if (on("w_cal")) feedBox.addView(btn("Календарь",
                () -> startActivity(new Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI))));
        if (on("w_screen")) feedBox.addView(btn("Экранное время: настроить доступ",
                () -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        if (on("w_notes")) {
            feedBox.addView(row("Заметки", 16, Color.GRAY));
            EditText in = new EditText(this);
            in.setHint("Новая заметка");
            in.setHintTextColor(Color.DKGRAY);
            in.setTextColor(Color.WHITE);
            feedBox.addView(in);
            feedBox.addView(btn("Добавить", () -> {
                String t = in.getText().toString().trim();
                if (t.isEmpty()) return;
                List<String> l = notes();
                l.add(0, t);
                saveNotes(l);
                refreshFeed();
            }));
            for (String n : notes()) {
                TextView t = row(n, 17, Color.WHITE);
                t.setOnClickListener(v -> {
                    List<String> l = notes();
                    l.remove(n);
                    saveNotes(l);
                    refreshFeed();
                });
                feedBox.addView(t);
            }
        }
    }

    // ---------- настройки ----------
    private void buildSettings() {
        settingsBox.addView(row("Настройки", textSp + 8, Color.WHITE));
        settingsBox.addView(btn("Сделать лаунчером по умолчанию", this::openHomeSettings));
        settingsBox.addView(btn("Не выгружать лаунчер (EMUI)", this::openHuaweiSettings));
        settingsBox.addView(row("Блоки на экране «Главное»", 16, Color.GRAY));
        settingsBox.addView(toggle("Заметки", "w_notes"));
        settingsBox.addView(toggle("Календарь", "w_cal"));
        settingsBox.addView(toggle("Экранное время", "w_screen"));
        settingsBox.addView(row("Размер шрифта", 16, Color.GRAY));
        String[] names = {"Мелкий", "Средний", "Крупный"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            settingsBox.addView(btn(names[i], () -> {
                prefs.edit().putInt("size", idx).apply();
                textSp = new int[]{20, 26, 32}[idx];
                refreshHome();
            }));
        }
        settingsBox.addView(btn("Очистить заметки", () -> {
            prefs.edit().remove("notes").apply();
            Toast.makeText(this, "Заметки удалены", Toast.LENGTH_SHORT).show();
        }));
        settingsBox.addView(btn("Назад", () -> show("home")));
    }

    private TextView toggle(String name, String key) {
        return btn(name + ": " + (on(key) ? "вкл" : "выкл"), () -> {
            prefs.edit().putBoolean(key, !on(key)).apply();
            settingsBox.removeAllViews();
            buildSettings();
        });
    }

    private void openHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void openHuaweiSettings() {
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName("com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmanager.StartupNormalAppListActivity"));
            startActivity(i);
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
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
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) startActivity(i);
    }

    private List<String> pinned() {
        List<String> l = new ArrayList<>();
        String s = prefs.getString("pinned", "");
        if (!s.isEmpty()) l.addAll(Arrays.asList(s.split("\n")));
        return l;
    }

    private void togglePin(String pkg) {
        List<String> l = pinned();
        if (!l.remove(pkg)) l.add(pkg);
        prefs.edit().putString("pinned", String.join("\n", l)).apply();
    }

    private List<String> notes() {
        List<String> l = new ArrayList<>();
        String s = prefs.getString("notes", "");
        if (!s.isEmpty()) l.addAll(Arrays.asList(s.split("\\|§\\|")));
        return l;
    }

    private void saveNotes(List<String> l) {
        prefs.edit().putString("notes", String.join("|§|", l)).apply();
    }

    private boolean on(String key) {
        return prefs.getBoolean(key, true);
    }

    // ---------- разметка ----------
    private LinearLayout column() {
        LinearLayout l = vlist();
        l.setPadding(dp(28), dp(48), dp(28), dp(48));
        return l;
    }

    private LinearLayout vlist() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private ScrollView scroll(View child) {
        ScrollView s = new ScrollView(this);
        s.addView(child);
        s.setVisibility(View.GONE);
        root.addView(s, new FrameLayout.LayoutParams(-1, -1));
        return s;
    }

    private TextView row(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setPadding(0, dp(10), 0, dp(10));
        return t;
    }

    private TextView btn(String s, Runnable r) {
        TextView t = row(s, 17, Color.WHITE);
        t.setPadding(0, dp(14), 0, dp(14));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
