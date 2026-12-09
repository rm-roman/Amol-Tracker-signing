package bd.amoltracker.widget;

import android.app.Activity;
import android.app.KeyguardManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Random;

/**
 * লক-স্ক্রিনের উপর পূর্ণ পর্দার ফজর-অ্যালার্ম।
 * বন্ধ করতে ছোট একটা যোগ অঙ্ক মেলাতে হয় (ঘুমের ঘোরে বন্ধ করে আবার ঘুমিয়ে পড়া ঠেকাতে)।
 */
public class FajrAlarmActivity extends Activity {
    static final int DEEP = 0xFF06281A, GREEN = 0xFF0F7A4A, GOLD = 0xFFF3D98A;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout root; private boolean bn; private int a, b; private String shownMode;
    private TextView tClock;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); t.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(8); t.setLayoutParams(lp); return t;
    }
    private Button button(String s, int bg, int fg) {
        Button x = new Button(this); x.setText(s); x.setAllCaps(false); x.setTextSize(18); x.setTextColor(fg); x.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable(); g.setColor(bg); g.setCornerRadius(dp(18)); x.setBackground(g); x.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(14); x.setLayoutParams(lp); return x;
    }

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(DEEP); getWindow().setNavigationBarColor(DEEP);
        bn = !"en".equals(Cfg.load(this).lang);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setGravity(Gravity.CENTER);
        root.setPadding(dp(24), dp(32), dp(24), dp(32));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{DEEP, 0xFF0B4A2E, GREEN}));
        setContentView(root);
        build();
        h.post(tick);
    }

    @Override protected void onNewIntent(android.content.Intent i) { super.onNewIntent(i); build(); }

    private final Runnable tick = new Runnable() { @Override public void run() {
        String m = AlarmService.mode;
        if (m == null) { finish(); return; }            // অন্য কোথাও থেকে বন্ধ হয়েছে
        if (!m.equals(shownMode)) build();
        if (tClock != null) tClock.setText(clock());
        h.postDelayed(this, 1000);
    } };

    private String clock() {
        Calendar c = Calendar.getInstance(); int hh = c.get(Calendar.HOUR); if (hh == 0) hh = 12;
        return WidgetData.digits(hh + ":" + String.format(java.util.Locale.US, "%02d", c.get(Calendar.MINUTE)), bn);
    }

    private void build() {
        String m = AlarmService.mode == null ? AlarmService.MODE_ALARM : AlarmService.mode; shownMode = m;
        root.removeAllViews();
        tClock = text(clock(), 64, Color.WHITE, true); root.addView(tClock);
        if (AlarmService.MODE_CHECK.equals(m)) { buildCheck(); return; }

        root.addView(text(bn ? "ফজরের সময় হয়েছে" : "Time for Fajr", 26, Color.WHITE, true));
        TextView ar = text("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ", 30, GOLD, false); root.addView(ar);
        root.addView(text(bn ? "ঘুমের চেয়ে নামাজ উত্তম" : "Prayer is better than sleep", 16, 0xFFD8EADF, false));
        Cfg cfg = Cfg.load(this); long sr = Alerts.timesOn(cfg, System.currentTimeMillis(), 0).sunrise;
        if (sr != Long.MIN_VALUE && sr > System.currentTimeMillis()) {
            root.addView(text((bn ? "সূর্যোদয় " : "Sunrise ") + WidgetData.hm(sr, Alerts.tz(cfg), bn) + (bn ? " — তার আগেই পড়ে নিন" : " — pray before it"), 15, GOLD, true));
        }

        Random r = new Random(); a = 12 + r.nextInt(78); b = 11 + r.nextInt(78);
        TextView q = text((bn ? "বন্ধ করতে যোগফল লিখুন:  " : "To stop, solve:  ") + WidgetData.digits(a + " + " + b, bn) + " = ?", 20, Color.WHITE, true);
        ((LinearLayout.LayoutParams) q.getLayoutParams()).topMargin = dp(28); root.addView(q);
        EditText in = new EditText(this); in.setInputType(InputType.TYPE_CLASS_NUMBER); in.setTextSize(26); in.setGravity(Gravity.CENTER);
        in.setTextColor(Color.WHITE); in.setHintTextColor(0x88FFFFFF); in.setHint("…"); in.setImeOptions(EditorInfo.IME_ACTION_DONE);
        GradientDrawable g = new GradientDrawable(); g.setColor(0x33FFFFFF); g.setCornerRadius(dp(16)); g.setStroke(dp(2), 0x66FFFFFF); in.setBackground(g);
        in.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, -2); il.topMargin = dp(10); in.setLayoutParams(il); root.addView(in);
        Button stop = button(bn ? "অ্যালার্ম বন্ধ করুন" : "Stop alarm", Color.WHITE, GREEN); root.addView(stop);
        View.OnClickListener check = v -> {
            String s = in.getText().toString().trim();
            int val; try { val = Integer.parseInt(toAscii(s)); } catch (Exception e) { val = -1; }
            if (val == a + b) dismiss();
            else { Toast.makeText(this, bn ? "উত্তর মেলেনি — আবার চেষ্টা করুন" : "Not correct — try again", Toast.LENGTH_SHORT).show(); in.setText(""); }
        };
        stop.setOnClickListener(check);
        in.setOnEditorActionListener((v, id, e) -> { check.onClick(v); return true; });
        boolean test = AlarmService.MODE_TEST.equals(m);
        if (!test && Alerts.snoozes(this) < 1) {
            Button sn = button(bn ? "৫ মিনিট পরে (একবারই)" : "5 more minutes (once)", 0x33FFFFFF, Color.WHITE); root.addView(sn);
            sn.setOnClickListener(v -> { Alerts.snooze(this, 5); AlarmService.stop(this); finish(); });
        }
        if (test) root.addView(text(bn ? "এটা পরীক্ষা — আসল অ্যালার্মও ঠিক এভাবেই বাজবে।" : "This is a test — the real alarm looks exactly like this.", 13, 0xFFD8EADF, false));
    }

    private void buildCheck() {
        root.addView(text(bn ? "জেগে আছেন তো?" : "Are you awake?", 28, Color.WHITE, true));
        root.addView(text(bn ? "এক মিনিটের মধ্যে নিচের বোতাম না চাপলে অ্যালার্ম আবার জোরে বাজবে।" : "If you don't tap below within a minute, the alarm will ring loudly again.", 16, 0xFFD8EADF, false));
        Button ok = button(bn ? "হ্যাঁ, আমি জেগে আছি" : "Yes, I'm awake", GOLD, 0xFF3A2A05); root.addView(ok);
        ok.setOnClickListener(v -> {
            AlarmService.stop(this);
            Toast.makeText(this, bn ? "আলহামদুলিল্লাহ! ওযু করে নামাজে যান" : "Alhamdulillah! Make wudu and pray", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void dismiss() {
        boolean test = AlarmService.MODE_TEST.equals(AlarmService.mode);
        AlarmService.stop(this);
        if (!test && Alerts.fajrCheck(this)) {
            Alerts.scheduleWakeCheck(this, 5);
            Toast.makeText(this, bn ? "৫ মিনিট পর দেখব আপনি জেগে আছেন কিনা" : "I'll check in 5 minutes that you're awake", Toast.LENGTH_LONG).show();
        } else Toast.makeText(this, bn ? "আলহামদুলিল্লাহ! নামাজে যান" : "Alhamdulillah! Go and pray", Toast.LENGTH_SHORT).show();
        // লক থাকলে আনলক করতে বলি, যাতে সরাসরি ফোন ব্যবহার করা যায়
        try { KeyguardManager km = getSystemService(KeyguardManager.class); if (km != null && km.isKeyguardLocked() && Build.VERSION.SDK_INT >= 26) km.requestDismissKeyguard(this, null); } catch (Exception ignored) {}
        finish();
    }

    private static String toAscii(String s) {
        StringBuilder o = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch >= '০' && ch <= '৯') o.append((char) ('0' + (ch - '০')));
            else if (ch >= '٠' && ch <= '٩') o.append((char) ('0' + (ch - '٠')));
            else if (ch >= '0' && ch <= '9') o.append(ch);
        }
        return o.toString();
    }

    @Override public void onBackPressed() { /* অ্যালার্ম চলাকালীন পেছনে যাওয়া বন্ধ */ }
    @Override public boolean onKeyDown(int code, KeyEvent e) {
        // ভলিউম বোতাম চাপলে শব্দ বন্ধ নয় — শুধু পর্দায় থাকা
        if (code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_UP) return true;
        return super.onKeyDown(code, e);
    }
    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }
}
