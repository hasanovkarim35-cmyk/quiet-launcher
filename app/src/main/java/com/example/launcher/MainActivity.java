package com.example.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PREFS = "launcher";
    private static final String KEY_PINNED = "pinned";

    static class AppInfo {
        final String label, pkg;
        final Drawable icon;
        AppInfo(String l, String p, Drawable i) { label = l; pkg = p; icon = i; }
    }

    private SharedPreferences prefs;
    private final List<AppInfo> all = new ArrayList<>();
    private FrameLayout root;
    private LinearLayout home, pinnedBox, drawer, drawerBox;
    private TextView clock;
    private EditText search;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        loadApps();
        buildUi();
        showHome();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        showHome();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (drawer.getVisibility() != View.VISIBLE) refreshHome();
    }

    @Override
    public void onBackPressed() {
        if (drawer.getVisibility() == View.VISIBLE) showHome();
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN, null);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
        all.clear();
        for (ResolveInfo r : list) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            all.add(new AppInfo(r.loadLabel(pm).toString(), pkg, r.loadIcon(pm)));
        }
        Collections.sort(all, (x, y) -> x.label.compareToIgnoreCase(y.label));
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setFitsSystemWindows(true);

        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setPadding(dp(32), dp(40), dp(32), dp(40));

        clock = text("", 56, Color.WHITE);
        clock.setPadding(0, dp(24), 0, dp(32));
        home.addView(clock);

        pinnedBox = new LinearLayout(this);
        pinnedBox.setOrientation(LinearLayout.VERTICAL);
        home.addView(pinnedBox);

        View spacer = new View(this);
        home.addView(spacer, new LinearLayout.LayoutParams(0, 0, 1f));

        TextView allBtn = text("Все приложения", 16, Color.GRAY);
        allBtn.setPadding(0, dp(12), 0, dp(12));
        allBtn.setOnClickListener(v -> showDrawer());
        home.addView(allBtn);

        drawer = new LinearLayout(this);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setPadding(dp(24), dp(40), dp(24), dp(24));

        search = new EditText(this);
        search.setHint("Поиск");
        search.setHintTextColor(Color.DKGRAY);
        search.setTextColor(Color.WHITE);
        search.setSingleLine(true);
        search.setBackgroundColor(Color.TRANSPARENT);
        drawer.addView(search, new LinearLayout.LayoutParams(-1, -2));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) { fillDrawer(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });

        ScrollView sv = new ScrollView(this);
        drawerBox = new LinearLayout(this);
        drawerBox.setOrientation(LinearLayout.VERTICAL);
        sv.addView(drawerBox);
        drawer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        root.addView(home, new FrameLayout.LayoutParams(-1, -1));
        root.addView(drawer, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private void showHome() {
        drawer.setVisibility(View.GONE);
        home.setVisibility(View.VISIBLE);
        refreshHome();
    }

    private void showDrawer() {
        home.setVisibility(View.GONE);
        drawer.setVisibility(View.VISIBLE);
        search.setText("");
        fillDrawer("");
    }

    private void refreshHome() {
        clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
        pinnedBox.removeAllViews();
        Set<String> pin = pinned();
        for (AppInfo a : all) {
            if (!pin.contains(a.pkg)) continue;
            TextView t = text(a.label, 22, Color.WHITE);
            t.setPadding(0, dp(10), 0, dp(10));
            t.setOnClickListener(v -> launch(a.pkg));
            t.setOnLongClickListener(v -> { togglePin(a.pkg); refreshHome(); return true; });
            pinnedBox.addView(t);
        }
    }

    private void fillDrawer(String q) {
        drawerBox.removeAllViews();
        String lq = q.toLowerCase(Locale.ROOT);
        Set<String> pin = pinned();
        for (AppInfo a : all) {
            if (!a.label.toLowerCase(Locale.ROOT).contains(lq)) continue;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(12), 0, dp(12));

            ImageView icon = new ImageView(this);
            Drawable d = a.icon.mutate();
            ColorMatrix m = new ColorMatrix();
            m.setSaturation(0);
            d.setColorFilter(new ColorMatrixColorFilter(m));
            icon.setImageDrawable(d);
            row.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(36)));

            TextView name = text(a.label + (pin.contains(a.pkg) ? "  ●" : ""), 18, Color.WHITE);
            name.setPadding(dp(16), 0, 0, 0);
            row.addView(name);

            row.setOnClickListener(v -> launch(a.pkg));
            row.setOnLongClickListener(v -> {
                togglePin(a.pkg);
                fillDrawer(search.getText().toString());
                return true;
            });
            drawerBox.addView(row);
        }
    }

    private void launch(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) startActivity(i);
    }

    private Set<String> pinned() {
        return new HashSet<>(prefs.getStringSet(KEY_PINNED, new HashSet<String>()));
    }

    private void togglePin(String pkg) {
        Set<String> s = pinned();
        if (!s.remove(pkg)) s.add(pkg);
        prefs.edit().putStringSet(KEY_PINNED, s).apply();
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
          }
