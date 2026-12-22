package com.rhk.booster;

import android.app.*;

import android.content.*;
import android.content.pm.*;
import android.os.Bundle;
import android.view.Display;
import android.widget.*;
import java.io.*;
import java.util.*;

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

        button(root, "🔑  Copy ADB Command", 0xFF1B2030, 0xFF1B2030, this::copyCommand);
        button(root, "🎮  Select Game", 0xFF1B2030, 0xFF1B2030, this::pickGame);
        button(root, "🚀  BOOST + LAUNCH", 0xFF7C3AED, 0xFF2563EB, this::boost);
        button(root, "🔥  Thermal OFF (risk)", 0xFFB45309, 0xFFDC2626, this::thermalOff);
        button(root, "📊  FPS Overlay ON / OFF", 0xFF047857, 0xFF0D9488, this::toggleFps);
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
            } catch (ActivityNotFoundException e) { say("No browser or YouTube app found"); }
        });

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0xFF0A0C12);
        sv.addView(root);
        setContentView(sv);
        installScript();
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

    private File file(String name) { return new File(getExternalFilesDir(null), name); }

    private void write(String name, String text) {
        try (FileWriter w = new FileWriter(file(name))) { w.write(text); }
        catch (IOException e) { say("Error: " + e); }
    }

    private void installScript() {
        try (InputStream in = getAssets().open("booster.sh");
             OutputStream out = new FileOutputStream(file("booster.sh"))) {
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        } catch (IOException e) { say("Error: " + e); }
    }

    private void copyCommand() {
        String c = "adb shell \"nohup setsid sh " + "/sdcard/Android/data/" + getPackageName()
            + "/files/booster.sh >/dev/null 2>&1 &\"";
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
            .setPrimaryClip(ClipData.newPlainText("adb", c));
        say(c + "\n(copied)");
    }

    private boolean ready() {
        if (System.currentTimeMillis() - file("alive").lastModified() < 5000) return true;
        say("Service is not running. Run the ADB command.");
        return false;
    }

    private void send(String cmd) {
        write("cmd", cmd + "\n");
        say("Sent: " + cmd);
        log.postDelayed(() -> {
            try (BufferedReader r = new BufferedReader(new FileReader(file("log")))) {
                for (String l; (l = r.readLine()) != null; ) say(l);
            } catch (IOException e) { say("No reply from service"); }
        }, 2500);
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
        if (pkg == null) { say("Select a game first"); return; }
        if (!ready()) return;
        float max = 60;
        for (Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes())
            max = Math.max(max, m.getRefreshRate());
        send("boost " + pkg + " " + Math.round(max));
        log.postDelayed(() -> {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) startActivity(launch);
        }, 3000);
    }

    private void thermalOff() {
        if (!ready()) return;
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int temp = bat == null ? 0 : bat.getIntExtra("temperature", 0) / 10;
        if (temp >= 42) { say("Battery " + temp + "C. Let the phone cool down first."); return; }
        new AlertDialog.Builder(this).setTitle("Thermal OFF?")
            .setMessage("The phone may overheat and the battery may be damaged. Do not use while charging. Tap Restore after playing.")
            .setPositiveButton("ON", (d, w) -> send("thermal"))
            .setNegativeButton("Cancel", null).show();
    }

    private void restore() {
        if (ready()) send("restore " + prefs.getString("game", "none"));
    }

    private static TextView hud;

    private void toggleFps() {
        android.view.WindowManager wm = (android.view.WindowManager)
            getApplicationContext().getSystemService(WINDOW_SERVICE);
        if (hud != null) {
            wm.removeView(hud);
            hud = null;
            file("fps_on").delete();
            return;
        }
        String pkg = prefs.getString("game", null);
        if (pkg == null) { say("Select a game first"); return; }
        if (!ready()) return;
        if (!android.provider.Settings.canDrawOverlays(this)) {
            send("overlay");
            say("Granting overlay permission. Tap FPS Overlay again in 3 seconds.");
            return;
        }
        write("fps_on", pkg + "\n");
        TextView t = new TextView(getApplicationContext());
        t.setText("FPS --");
        t.setTextColor(0xFF4ADE80);
        t.setTextSize(14);
        t.setPadding(dp(10), dp(5), dp(10), dp(5));
        t.setBackground(box(0xCC000000, 0xCC000000, 10));
        android.view.WindowManager.LayoutParams lp = new android.view.WindowManager.LayoutParams(
            -2, -2, android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, -3);
        lp.gravity = android.view.Gravity.TOP | android.view.Gravity.LEFT;
        lp.x = dp(40);
        lp.y = dp(10);
        t.setOnTouchListener(new android.view.View.OnTouchListener() {
            float dx, dy;
            public boolean onTouch(android.view.View v, android.view.MotionEvent e) {
                if (e.getAction() == 0) { dx = e.getRawX() - lp.x; dy = e.getRawY() - lp.y; }
                else if (e.getAction() == 2) {
                    lp.x = (int) (e.getRawX() - dx);
                    lp.y = (int) (e.getRawY() - dy);
                    wm.updateViewLayout(v, lp);
                }
                return true;
            }
        });
        wm.addView(t, lp);
        hud = t;
        File f = file("fps");
        t.post(new Runnable() {
            public void run() {
                if (hud != t) return;
                String v = "--";
                try (BufferedReader r = new BufferedReader(new FileReader(f))) {
                    String l = r.readLine();
                    if (l != null && System.currentTimeMillis() - f.lastModified() < 4000) v = l;
                } catch (IOException ignored) { }
                t.setText("FPS " + v);
                t.postDelayed(this, 1000);
            }
        });
    }
}
