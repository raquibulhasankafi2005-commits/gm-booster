package com.rhk.booster;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.Bundle;
import android.view.Display;
import android.widget.*;
import java.io.*;
import java.lang.reflect.Method;
import java.util.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private TextView log;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("booster", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(48), dp(20), dp(24));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(22), dp(26), dp(22), dp(26));
        head.setBackground(box(0xFF6D28D9, 0xFF0EA5E9, 24));
        head.addView(label("GAME BOOSTER", 28, 0xFFFFFFFF));
        head.addView(label("iQOO / vivo  •  RHK TECH", 13, 0xCCFFFFFF));
        root.addView(head, space(8));

        button(root, "🔑  Shizuku Permission", 0xFF1B2030, 0xFF1B2030, () -> { if (ready()) say("Shizuku ready"); });
        button(root, "🎮  Select Game", 0xFF1B2030, 0xFF1B2030, this::pickGame);
        button(root, "🚀  BOOST + LAUNCH", 0xFF7C3AED, 0xFF2563EB, this::boost);
        button(root, "🔥  Thermal OFF (risk)", 0xFFB45309, 0xFFDC2626, this::thermalOff);
        button(root, "♻️  Restore Normal", 0xFF1B2030, 0xFF1B2030, this::restore);

        log = label("Game: " + prefs.getString("game", "none") + "\n", 12, 0xFF7DD3FC);
        log.setTypeface(android.graphics.Typeface.MONOSPACE);
        log.setPadding(dp(16), dp(16), dp(16), dp(16));
        log.setMinHeight(dp(120));
        log.setBackground(box(0xFF121622, 0xFF121622, 16));
        root.addView(log, space(16));

        button(root, "▶  SUBSCRIBE  @rhk_tech", 0xFFFF0000, 0xFFCC0000, () -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://www.youtube.com/@rhk_tech?sub_confirmation=1")));
            } catch (ActivityNotFoundException e) { say("Browser ba YouTube paoa jay ni"); }
        });

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0xFF0A0C12);
        sv.addView(root);
        setContentView(sv);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private android.graphics.drawable.GradientDrawable box(int from, int to, int radius) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{from, to});
        g.setCornerRadius(dp(radius));
        return g;
    }

    private TextView label(String text, int size, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private LinearLayout.LayoutParams space(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        return p;
    }

    private void button(LinearLayout root, String text, int from, int to, Runnable r) {
        TextView x = label(text, 16, 0xFFFFFFFF);
        x.setGravity(android.view.Gravity.CENTER);
        x.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        x.setPadding(dp(16), dp(17), dp(16), dp(17));
        x.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x55FFFFFF), box(from, to, 18), null));
        x.setOnClickListener(v -> r.run());
        root.addView(x, space(12));
    }

    private void say(String s) { runOnUiThread(() -> log.append(s + "\n")); }

    private boolean ready() {
        if (!Shizuku.pingBinder()) { say("Shizuku cholche na. Age Shizuku start koro."); return false; }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(1);
            return false;
        }
        return true;
    }

    private String sh(String cmd) {
        try {
            Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process p = (Process) m.invoke(null, new String[]{"sh", "-c", cmd + " 2>&1"}, null, null);
            BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder out = new StringBuilder();
            for (String line; (line = in.readLine()) != null; ) out.append(line).append('\n');
            int code = p.waitFor();
            if (code != 0) say("FAILED (" + code + "): " + cmd);
            return out.toString().trim();
        } catch (Exception e) {
            say("Error: " + e);
            return "";
        }
    }

    private void run(String cmd) {
        String out = sh(cmd);
        say("> " + cmd + (out.isEmpty() ? "" : "\n" + out));
    }

    private void pickGame() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(i, 0);
        apps.sort(Comparator.comparing(a -> a.loadLabel(pm).toString().toLowerCase()));
        String[] names = apps.stream().map(a -> a.loadLabel(pm).toString()).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle("Game").setItems(names, (d, w) -> {
            String pkg = apps.get(w).activityInfo.packageName;
            prefs.edit().putString("game", pkg).apply();
            say("Game: " + pkg);
        }).show();
    }

    private void boost() {
        String pkg = prefs.getString("game", null);
        if (pkg == null) { say("Age game select koro"); return; }
        if (!ready()) return;
        float max = 60;
        for (Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes())
            max = Math.max(max, m.getRefreshRate());
        int hz = Math.round(max);
        new Thread(() -> {
            if (!prefs.getBoolean("boosted", false)) {
                prefs.edit().putBoolean("boosted", true)
                    .putString("peak", sh("settings get system peak_refresh_rate"))
                    .putString("min", sh("settings get system min_refresh_rate")).apply();
            }
            run("settings put system peak_refresh_rate " + hz);
            run("settings put system min_refresh_rate " + hz);
            run("cmd power set-fixed-performance-mode-enabled true");
            run("cmd game mode performance " + pkg);
            run("am kill-all");
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) runOnUiThread(() -> startActivity(launch));
        }).start();
    }

    private void thermalOff() {
        if (!ready()) return;
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int temp = bat == null ? 0 : bat.getIntExtra("temperature", 0) / 10;
        if (temp >= 42) { say("Battery " + temp + "C. Age thanda hote dao."); return; }
        new AlertDialog.Builder(this).setTitle("Thermal OFF?")
            .setMessage("Phone beshi gorom hote pare, battery-r khoti hote pare. Charge dite dite use koro na. Khela shesh-e Restore chapo.")
            .setPositiveButton("ON", (d, w) -> new Thread(() -> run("cmd thermalservice override-status 0")).start())
            .setNegativeButton("Cancel", null).show();
    }

    private void restore() {
        if (!ready()) return;
        String pkg = prefs.getString("game", null);
        new Thread(() -> {
            if (prefs.getBoolean("boosted", false)) {
                put("peak_refresh_rate", prefs.getString("peak", "null"));
                put("min_refresh_rate", prefs.getString("min", "null"));
                prefs.edit().putBoolean("boosted", false).apply();
            }
            run("cmd thermalservice reset");
            run("cmd power set-fixed-performance-mode-enabled false");
            if (pkg != null) run("cmd game mode standard " + pkg);
        }).start();
    }

    private void put(String key, String v) {
        boolean none = v.isEmpty() || v.equals("null");
        run(none ? "settings delete system " + key : "settings put system " + key + " " + v);
    }
}
