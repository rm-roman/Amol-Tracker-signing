package bd.amoltracker.widget;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.app.NotificationManager;
import android.os.PowerManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

/** অ্যাপ খুললে এই পাতা: জায়গা, হিসাবের পদ্ধতি, উইজেট যোগ করা */
public class SettingsActivity extends Activity {
    static final String[] METHODS = {"Karachi", "MuslimWorldLeague", "UmmAlQura", "Egyptian", "NorthAmerica", "Dubai", "Qatar", "Kuwait", "Singapore", "Turkey"};
    static final String[] METHODS_BN = {"করাচি (বাংলাদেশে প্রচলিত)", "মুসলিম ওয়ার্ল্ড লীগ", "উম্মুল কুরা (মক্কা)", "মিশরীয়", "উত্তর আমেরিকা (ISNA)", "দুবাই", "কাতার", "কুয়েত", "সিঙ্গাপুর", "তুরস্ক"};
    static final int GREEN = 0xFF0F7A4A, DEEP = 0xFF0B4A2E, INK = 0xFF12211A, MUTED = 0xFF5D6F66;

    private Cfg cfg; private Spinner sPlace, sMethod, sMadhab, sHijri; private TextView tPlace, tPreview; private LinearLayout root;
    private boolean gpsMode; private LinearLayout alertBox, healthBox; private boolean building;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); t.setLineSpacing(dp(2), 1f); return t;
    }
    private Button button(String s, boolean primary) {
        Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(15);
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(14));
        if (primary) { g.setColor(GREEN); b.setTextColor(Color.WHITE); } else { g.setColor(0xFFE6F2EA); b.setTextColor(DEEP); }
        b.setBackground(g); b.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(10); b.setLayoutParams(lp);
        return b;
    }
    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(14), dp(16), dp(16));
        GradientDrawable g = new GradientDrawable(); g.setColor(Color.WHITE); g.setCornerRadius(dp(18)); g.setStroke(dp(1), 0xFFE2EBE5); c.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(12); c.setLayoutParams(lp);
        root.addView(c); return c;
    }
    private Spinner spinner(LinearLayout parent, String label, String[] items, int sel) {
        TextView l = text(label, 13, MUTED, true); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.topMargin = dp(10); l.setLayoutParams(lp); parent.addView(l);
        Spinner s = new Spinner(this); ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); s.setAdapter(a); s.setSelection(sel); parent.addView(s);
        return s;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 21) getWindow().setStatusBarColor(DEEP);
        cfg = Cfg.load(this); gpsMode = cfg.placeId == null || cfg.placeId.isEmpty();
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(0xFFF3F7F4); sv.setFillViewport(true);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(16), dp(18), dp(16), dp(28));
        sv.addView(root); setContentView(sv);

        // মাথা
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.VERTICAL); head.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable hg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{DEEP, GREEN}); hg.setCornerRadius(dp(22)); head.setBackground(hg);
        head.addView(text("আমল ট্র্যাকার", 22, Color.WHITE, true));
        head.addView(text("হোম স্ক্রিনে পরের নামাজের উইজেট, ওয়াক্তের নোটিফিকেশন আর শক্তিশালী ফজরের অ্যালার্ম — ইন্টারনেট ছাড়াই, অ্যাপ বন্ধ থাকলেও।", 14, 0xFFE8F3EC, false));
        tPreview = text("", 15, 0xFFF3D98A, true); LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2); pl.topMargin = dp(10); tPreview.setLayoutParams(pl); head.addView(tPreview);
        root.addView(head);

        // উইজেট যোগ
        LinearLayout add = card();
        add.addView(text("১. হোম স্ক্রিনে উইজেট বসান", 17, INK, true));
        add.addView(text("হোম স্ক্রিনের খালি জায়গায় চেপে ধরুন → উইজেট → \"আমল ট্র্যাকার\"। অথবা নিচের বোতাম চাপুন।", 14, MUTED, false));
        Button bBig = button("বড় উইজেট যোগ করুন (৪×২)", true); bBig.setOnClickListener(v -> pin(LargeWidget.class)); add.addView(bBig);
        Button bSmall = button("ছোট উইজেট যোগ করুন (২×১)", false); bSmall.setOnClickListener(v -> pin(SmallWidget.class)); add.addView(bSmall);

        // জায়গা ও হিসাব
        LinearLayout set = card();
        set.addView(text("২. আপনার জায়গা ও নামাজের হিসাব", 17, INK, true));
        set.addView(text("সহজ উপায়: ফোনের ব্রাউজারে আমল ট্র্যাকার খুলে মেনু → \"উইজেট\" → \"আমার নামাজের সেটিং উইজেটে পাঠান\" চাপুন। সব নিজে থেকে মিলে যাবে।", 14, MUTED, false));
        String[] names = new String[Places.ALL.length]; for (int i = 0; i < names.length; i++) names[i] = Places.ALL[i][1] + " — " + Places.ALL[i][2];
        sPlace = spinner(set, "জেলা / শহর", names, Places.index(gpsMode ? "dhaka" : cfg.placeId));
        tPlace = text("", 13, GREEN, true); set.addView(tPlace);
        sPlace.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            boolean first = true;
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { if (first) { first = false; return; } gpsMode = false; showPlace(); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        Button bGps = button("আমার বর্তমান লোকেশন ব্যবহার করুন", false); bGps.setOnClickListener(v -> useGps()); set.addView(bGps);
        int mi = 0; for (int i = 0; i < METHODS.length; i++) if (METHODS[i].equals(cfg.method)) mi = i;
        sMethod = spinner(set, "হিসাবের পদ্ধতি", METHODS_BN, mi);
        sMadhab = spinner(set, "আসরের হিসাব", new String[]{"হানাফি", "শাফেয়ি / অন্যান্য"}, cfg.hanafi ? 0 : 1);
        String[] hs = {"−২ দিন", "−১ দিন", "০ (যেমন আছে)", "+১ দিন", "+২ দিন"};
        sHijri = spinner(set, "হিজরি তারিখ ঠিক করা", hs, Math.max(0, Math.min(4, cfg.hijriAdj + 2)));
        Button bSave = button("সংরক্ষণ করুন", true); bSave.setOnClickListener(v -> save()); set.addView(bSave);
        showPlace();

        // নোটিফিকেশন ও ফজরের অ্যালার্ম
        alertBox = card();
        healthBox = card();
        renderAlerts();

        LinearLayout op = card();
        op.addView(text("পুরো অ্যাপ", 17, INK, true));
        op.addView(text("আমল ট্র্যাকারের সব ফিচার (চেকলিস্ট, কুরআন, যিকির, জুমা…) ওয়েব অ্যাপে।", 14, MUTED, false));
        Button bOpen = button("আমল ট্র্যাকার খুলুন", false); bOpen.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(WidgetUpdater.SITE)))); op.addView(bOpen);

        TextView foot = text("সব হিসাব ফোনেই হয়, কোনো তথ্য কোথাও পাঠানো হয় না। সবসময় ফ্রি।", 12, MUTED, false);
        foot.setGravity(Gravity.CENTER); LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, -2); fl.topMargin = dp(16); foot.setLayoutParams(fl); root.addView(foot);
        refreshPreview();
    }


    // ================================================================= নোটিফিকেশন ও ফজরের অ্যালার্ম
    private Switch sw(LinearLayout parent, String label, boolean on, CompoundButton.OnCheckedChangeListener l) {
        Switch x = new Switch(this); x.setText(label); x.setTextSize(15); x.setTextColor(INK); x.setChecked(on);
        x.setPadding(0, dp(8), 0, dp(8)); x.setOnCheckedChangeListener(l); parent.addView(x); return x;
    }
    private static String gen(String n) { return n.endsWith("া") ? n + "র" : n + "ের"; }
    private String fmt(long ms) { return WidgetData.hm(ms, Alerts.tz(Cfg.load(this)), true); }

    private void renderAlerts() {
        building = true;
        LinearLayout a = alertBox; a.removeAllViews();
        a.addView(text("৩. নোটিফিকেশন ও ফজরের অ্যালার্ম", 17, INK, true));
        a.addView(text("অ্যাপ বন্ধ থাকলেও, ইন্টারনেট ছাড়াও ঠিক সময়ে জানাবে।", 14, MUTED, false));

        boolean nOn = Alerts.notifOn(this) && Alerts.canPost(this);
        sw(a, "ওয়াক্তের নোটিফিকেশন", nOn, (v, on) -> { if (building) return;
            if (on && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 8); return; }
            if (on && !Alerts.canPost(this)) { openNotifSettings(); }
            Alerts.setNotifOn(this, on); Alerts.scheduleAll(this); alertBox.post(this::renderAlerts); });
        if (nOn) {
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(dp(12), 0, 0, 0); a.addView(row);
            for (int i = 0; i < 5; i++) { final int k = i;
                sw(row, WidgetData.name(WidgetData.FIVE[i], true), Alerts.waqtOn(this, i), (v, on) -> { if (building) return; Alerts.setWaqt(this, k, on); Alerts.scheduleAll(this); alertBox.post(this::renderAlerts); }); }
            String[] offs = new String[Alerts.OFFSETS_BEFORE.length]; int sel = 0;
            for (int i = 0; i < offs.length; i++) { int m = Alerts.OFFSETS_BEFORE[i]; offs[i] = m == 0 ? "ওয়াক্ত শুরু হওয়ার সময়" : WidgetData.digits(String.valueOf(m), true) + " মিনিট আগে"; if (m == Alerts.notifBefore(this)) sel = i; }
            Spinner sp = spinner(row, "কখন জানাবে", offs, sel);
            sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { if (Alerts.OFFSETS_BEFORE[pos] != Alerts.notifBefore(SettingsActivity.this)) { Alerts.setNotifBefore(SettingsActivity.this, Alerts.OFFSETS_BEFORE[pos]); Alerts.scheduleAll(SettingsActivity.this); alertBox.post(SettingsActivity.this::renderAlerts); } }
                @Override public void onNothingSelected(AdapterView<?> p) {}
            });
            String rem = Alerts.reminders(this); int rn = rem.isEmpty() ? 0 : rem.split(";").length;
            row.addView(text(rn > 0 ? "নিজস্ব আমলের রিমাইন্ডার: " + WidgetData.digits(String.valueOf(rn), true) + "টি (ওয়েব অ্যাপ থেকে পাঠানো)" : "নিজস্ব আমলের রিমাইন্ডার পেতে: ওয়েব অ্যাপে আমলে সময় দিন, তারপর মেনু → উইজেট → \"সেটিং পাঠান\" চাপুন।", 13, MUTED, false));
            long[] n = Alerts.nextWaqt(this, Cfg.load(this), System.currentTimeMillis());
            if (n != null) row.addView(text("পরের নোটিফিকেশন: " + WidgetData.name(WidgetData.FIVE[(int) n[1]], true) + " — " + fmt(n[0]), 13, GREEN, true));
        }

        // ফজরের অ্যালার্ম
        View line = new View(this); line.setBackgroundColor(0xFFE2EBE5); LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, dp(1)); ll.topMargin = dp(12); ll.bottomMargin = dp(4); line.setLayoutParams(ll); a.addView(line);
        boolean fOn = Alerts.fajrOn(this);
        sw(a, "ফজরের শক্তিশালী অ্যালার্ম", fOn, (v, on) -> { if (building) return;
            if (on && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 9);
            Alerts.setFajrOn(this, on); Alerts.scheduleAll(this); alertBox.post(this::renderAlerts); });
        a.addView(text("লক-স্ক্রিনেও পুরো পর্দায় বাজবে, শব্দ ধীরে ধীরে বাড়বে। বন্ধ করতে ছোট একটা যোগ অঙ্ক মেলাতে হবে — যাতে ঘুমের ঘোরে বন্ধ করে আবার ঘুমিয়ে না পড়েন।", 13, MUTED, false));
        if (fOn) {
            String[] fo = new String[Alerts.FAJR_AFTER.length]; int fs = 0;
            for (int i = 0; i < fo.length; i++) { int m = Alerts.FAJR_AFTER[i]; fo[i] = m == 0 ? "ফজরের ওয়াক্ত শুরু হতেই" : "ফজর শুরুর " + WidgetData.digits(String.valueOf(m), true) + " মিনিট পর"; if (m == Alerts.fajrAfter(this)) fs = i; }
            Spinner sf = spinner(a, "কখন বাজবে", fo, fs);
            sf.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { if (Alerts.FAJR_AFTER[pos] != Alerts.fajrAfter(SettingsActivity.this)) { Alerts.setFajrAfter(SettingsActivity.this, Alerts.FAJR_AFTER[pos]); Alerts.scheduleAll(SettingsActivity.this); alertBox.post(SettingsActivity.this::renderAlerts); } }
                @Override public void onNothingSelected(AdapterView<?> p) {}
            });
            sw(a, "৫ মিনিট পর আবার দেখবে জেগে আছেন কিনা", Alerts.fajrCheck(this), (v, on) -> { if (building) return; Alerts.setFajrCheck(this, on); });
            long[] f = Alerts.nextFajr(this, Cfg.load(this), System.currentTimeMillis());
            if (f != null) a.addView(text("পরের অ্যালার্ম: " + fmt(f[0]) + "  ·  ফজর শুরু " + fmt(f[1]) + (f[2] != Long.MIN_VALUE ? "  ·  সূর্যোদয় " + fmt(f[2]) : ""), 13, GREEN, true));
            Button t = button("এখনই একবার বাজিয়ে দেখুন", false);
            t.setOnClickListener(v -> AlarmService.start(this, AlarmService.MODE_TEST)); a.addView(t);
        }
        building = false;
        renderHealth();
    }

    /** অ্যালার্ম যেন ঠিকমতো বাজে — ফোনের যে অনুমতিগুলো লাগে */
    private void renderHealth() {
        LinearLayout hb = healthBox; hb.removeAllViews();
        boolean any = Alerts.notifOn(this) || Alerts.fajrOn(this);
        boolean post = Alerts.canPost(this), full = Alerts.canFullScreen(this), exact = Alerts.canExact(this);
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean batt = pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
        if (!any && exact) { hb.setVisibility(View.GONE); return; }
        hb.setVisibility(View.VISIBLE);
        hb.addView(text("৪. ঠিকমতো বাজার জন্য ফোনের অনুমতি", 17, INK, true));
        if (any) row(hb, post, "নোটিফিকেশন দেখানোর অনুমতি", "চালু করুন", this::openNotifSettings);
        if (Alerts.fajrOn(this)) row(hb, full, "লক-স্ক্রিনে পুরো পর্দায় অ্যালার্ম", "অনুমতি দিন", () -> {
            try { startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName()))); } catch (Exception e) { openNotifSettings(); } });
        row(hb, exact, "ঠিক সময়ে বাজার অনুমতি (উইজেটও সাথে সাথে বদলাবে)", "অনুমতি দিন", () -> {
            try { startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()))); } catch (Exception e) { Toast.makeText(this, "সেটিংস খোলা গেল না", Toast.LENGTH_SHORT).show(); } });
        if (any) row(hb, batt, "ব্যাটারি সেভারের বাইরে রাখা (Xiaomi, Oppo, Vivo, Samsung ফোনে জরুরি)", "সেটিংস খুলুন", () -> {
            try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); } catch (Exception e) { Toast.makeText(this, "সেটিংস খোলা গেল না", Toast.LENGTH_SHORT).show(); } });
        if (any) hb.addView(text("কিছু ফোনে (Xiaomi/Redmi, Oppo, Vivo, Realme) সেটিংস → অ্যাপ → আমল ট্র্যাকার → \"Autostart\" চালু করুন আর ব্যাটারি \"No restrictions\" দিন। তারপর \"এখনই একবার বাজিয়ে দেখুন\" দিয়ে পরীক্ষা করে নিন।", 13, MUTED, false));
    }

    private void row(LinearLayout parent, boolean ok, String label, String btn, Runnable fix) {
        TextView t = text((ok ? "✓  " : "⚠  ") + label, 14, ok ? GREEN : 0xFFB45309, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(10); t.setLayoutParams(lp); parent.addView(t);
        if (!ok) { Button b = button(btn, true); b.setOnClickListener(v -> fix.run()); parent.addView(b); }
    }

    private void openNotifSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception ignored) {}
        }
    }

    private void showPlace() {
        tPlace.setText(gpsMode ? "এখন ব্যবহার হচ্ছে: আপনার লোকেশন (" + String.format(java.util.Locale.US, "%.3f, %.3f", cfg.lat, cfg.lng) + ")" : "");
    }

    private void refreshPreview() {
        WidgetData d = WidgetData.compute(Cfg.load(this), System.currentTimeMillis());
        tPreview.setText(d.hijri + "  ·  পরের: " + d.nextName + " " + d.nextTime);
    }

    private void save() {
        if (!gpsMode) {
            String[] p = Places.ALL[sPlace.getSelectedItemPosition()];
            cfg.placeId = p[0]; cfg.lat = Double.parseDouble(p[3]); cfg.lng = Double.parseDouble(p[4]); cfg.tz = p[5]; cfg.placeName = p[1];
        } else { cfg.placeId = ""; cfg.tz = ""; cfg.placeName = "আমার লোকেশন"; }
        cfg.method = METHODS[sMethod.getSelectedItemPosition()];
        cfg.hanafi = sMadhab.getSelectedItemPosition() == 0;
        cfg.hijriAdj = sHijri.getSelectedItemPosition() - 2;
        cfg.save(this);
        WidgetUpdater.updateAll(this); Alerts.scheduleAll(this); refreshPreview(); if (alertBox != null) renderAlerts();
        Toast.makeText(this, "সংরক্ষণ হয়েছে — উইজেট আপডেট হলো", Toast.LENGTH_SHORT).show();
    }

    private void pin(Class<?> cls) {
        AppWidgetManager m = getSystemService(AppWidgetManager.class);
        if (m != null && m.isRequestPinAppWidgetSupported()) m.requestPinAppWidget(new ComponentName(this, cls), null, null);
        else Toast.makeText(this, "হোম স্ক্রিনে চেপে ধরে \"উইজেট\" থেকে যোগ করুন", Toast.LENGTH_LONG).show();
    }

    private void useGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 7); return;
        }
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;
        Location best = null;
        try {
            for (String p : lm.getProviders(true)) { Location l = lm.getLastKnownLocation(p); if (l != null && (best == null || l.getTime() > best.getTime())) best = l; }
        } catch (SecurityException ignored) {}
        if (best != null) { gotLocation(best); return; }
        Toast.makeText(this, "লোকেশন খোঁজা হচ্ছে…", Toast.LENGTH_SHORT).show();
        try {
            // পুরনো Android (৮-১০)-এ সব মেথড লাগে, তাই ল্যাম্বডা নয়
            LocationListener ll = new LocationListener() {
                @Override public void onLocationChanged(Location loc) { lm.removeUpdates(this); gotLocation(loc); }
                @Override public void onStatusChanged(String p, int st, Bundle e) {}
                @Override public void onProviderEnabled(String p) {}
                @Override public void onProviderDisabled(String p) {}
            };
            String prov = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
            lm.requestLocationUpdates(prov, 0L, 0f, ll, Looper.getMainLooper());
        } catch (Exception e) { Toast.makeText(this, "লোকেশন চালু করে আবার চেষ্টা করুন", Toast.LENGTH_LONG).show(); }
    }

    private void gotLocation(Location l) {
        cfg.lat = l.getLatitude(); cfg.lng = l.getLongitude(); gpsMode = true; showPlace(); save();
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == 8) { if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) { Alerts.setNotifOn(this, true); Alerts.scheduleAll(this); } else Toast.makeText(this, "অনুমতি ছাড়া নোটিফিকেশন দেখানো যাবে না — ফোনের সেটিংস থেকে চালু করতে পারেন", Toast.LENGTH_LONG).show(); renderAlerts(); return; }
        if (code == 9) { renderAlerts(); return; }
        if (code == 7 && res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) useGps();
        else if (code == 7) Toast.makeText(this, "অনুমতি ছাড়া লোকেশন নেওয়া যাবে না — তালিকা থেকে জেলা বেছে নিন", Toast.LENGTH_LONG).show();
    }

    @Override protected void onResume() { super.onResume(); if (tPreview != null) refreshPreview(); if (alertBox != null) renderAlerts(); }
}
