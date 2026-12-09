package bd.amoltracker.widget;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * ওয়াক্তের নোটিফিকেশন, নিজস্ব আমলের রিমাইন্ডার আর ফজরের অ্যালার্ম — সেটিং ও সময়সূচি।
 * সব হিসাব ফোনেই হয়; অ্যাপ বন্ধ থাকলেও AlarmManager ঠিক সময়ে AlertReceiver-কে জাগায়।
 */
public final class Alerts {
    private Alerts() {}

    public static final String ACTION_WAQT = "bd.amoltracker.widget.WAQT";
    public static final String ACTION_REM = "bd.amoltracker.widget.REM";
    public static final String ACTION_FAJR = "bd.amoltracker.widget.FAJR";
    public static final String ACTION_CHECK = "bd.amoltracker.widget.CHECK";

    public static final String CH_WAQT = "waqt_v2", CH_REM = "rem_v2", CH_ALARM = "alarm_v2", CH_INFO = "info_v2";
    static final int RC_WAQT = 20, RC_REM = 21, RC_FAJR = 22, RC_CHECK = 23;
    public static final int[] OFFSETS_BEFORE = {0, 5, 10, 15, 20, 30};
    public static final int[] FAJR_AFTER = {0, 10, 20, 30, 45, 60};

    // ---------------------------------------------------------------- সেটিং
    static SharedPreferences sp(Context c) { return c.getSharedPreferences("amol_widget", Context.MODE_PRIVATE); }

    public static boolean notifOn(Context c) { return sp(c).getBoolean("nOn", false); }
    /** পাঁচ ওয়াক্তের কোনগুলোতে নোটিফিকেশন: "11111" */
    public static boolean waqtOn(Context c, int i) { String s = sp(c).getString("nW", "11111"); return i < s.length() && s.charAt(i) == '1'; }
    public static int notifBefore(Context c) { return sp(c).getInt("nOff", 0); }
    public static boolean fajrOn(Context c) { return sp(c).getBoolean("fOn", false); }
    public static int fajrAfter(Context c) { return sp(c).getInt("fOff", 10); }
    public static boolean fajrCheck(Context c) { return sp(c).getBoolean("fCheck", true); }
    public static String reminders(Context c) { return sp(c).getString("rem", ""); }

    public static void setNotifOn(Context c, boolean v) { sp(c).edit().putBoolean("nOn", v).apply(); }
    public static void setWaqt(Context c, int i, boolean v) {
        char[] s = sp(c).getString("nW", "11111").toCharArray(); if (i < s.length) s[i] = v ? '1' : '0';
        sp(c).edit().putString("nW", new String(s)).apply();
    }
    public static void setNotifBefore(Context c, int m) { sp(c).edit().putInt("nOff", m).apply(); }
    public static void setFajrOn(Context c, boolean v) { sp(c).edit().putBoolean("fOn", v).apply(); }
    public static void setFajrAfter(Context c, int m) { sp(c).edit().putInt("fOff", m).apply(); }
    public static void setFajrCheck(Context c, boolean v) { sp(c).edit().putBoolean("fCheck", v).apply(); }
    public static void setReminders(Context c, String v) { sp(c).edit().putString("rem", v == null ? "" : v).apply(); }

    // ---------------------------------------------------------------- চ্যানেল
    public static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class); if (nm == null) return;
        boolean bn = bn(c);
        AudioAttributes notifAttr = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        Uri bell = Uri.parse("android.resource://" + c.getPackageName() + "/" + R.raw.tone_bell);

        NotificationChannel w = new NotificationChannel(CH_WAQT, bn ? "ওয়াক্তের নোটিফিকেশন" : "Prayer times", NotificationManager.IMPORTANCE_HIGH);
        w.setDescription(bn ? "প্রতি ওয়াক্ত শুরু হলে জানাবে" : "Tells you when each prayer time begins");
        w.setSound(bell, notifAttr); w.enableVibration(true);
        NotificationChannel r = new NotificationChannel(CH_REM, bn ? "নিজস্ব আমলের রিমাইন্ডার" : "Amal reminders", NotificationManager.IMPORTANCE_HIGH);
        r.setSound(bell, notifAttr);
        // অ্যালার্মের শব্দ সার্ভিস নিজে বাজায় — চ্যানেলে আলাদা শব্দ নয়
        NotificationChannel a = new NotificationChannel(CH_ALARM, bn ? "ফজরের অ্যালার্ম" : "Fajr alarm", NotificationManager.IMPORTANCE_HIGH);
        a.setSound(null, null); a.enableVibration(false); a.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC); a.setBypassDnd(true);
        NotificationChannel i = new NotificationChannel(CH_INFO, bn ? "অন্যান্য" : "Other", NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(w); nm.createNotificationChannel(r); nm.createNotificationChannel(a); nm.createNotificationChannel(i);
    }

    static boolean bn(Context c) { return !"en".equals(Cfg.load(c).lang); }

    public static boolean canPost(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        return nm != null && nm.areNotificationsEnabled();
    }
    public static boolean canFullScreen(Context c) {
        if (Build.VERSION.SDK_INT < 34) return true;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        return nm != null && nm.canUseFullScreenIntent();
    }
    public static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return am != null && am.canScheduleExactAlarms();
    }

    // ---------------------------------------------------------------- সময় বের করা
    static TimeZone tz(Cfg cfg) { return cfg.tz != null && cfg.tz.length() > 0 ? TimeZone.getTimeZone(cfg.tz) : TimeZone.getDefault(); }

    static PrayerCalc.Times timesOn(Cfg cfg, long now, int addDays) {
        Calendar d = Calendar.getInstance(tz(cfg)); d.setTimeInMillis(now); d.add(Calendar.DAY_OF_MONTH, addDays);
        return WidgetData.times(cfg, d);
    }

    /** পরের ওয়াক্ত-নোটিফিকেশন: {সময়, ওয়াক্তের ক্রম} — না থাকলে null */
    static long[] nextWaqt(Context c, Cfg cfg, long now) {
        int before = notifBefore(c);
        for (int day = 0; day <= 2; day++) {
            PrayerCalc.Times t = timesOn(cfg, now, day);
            long best = Long.MAX_VALUE; int bi = -1;
            for (int i = 0; i < 5; i++) {
                if (!waqtOn(c, i)) continue;
                long w = t.get(WidgetData.FIVE[i]); if (w == Long.MIN_VALUE) continue;
                long at = w - before * 60_000L;
                if (at > now + 5000 && at < best) { best = at; bi = i; }
            }
            if (bi >= 0) return new long[]{best, bi};
        }
        return null;
    }

    /** পরের ফজর-অ্যালার্ম: {সময়, ফজর শুরু, সূর্যোদয়} */
    public static long[] nextFajr(Context c, Cfg cfg, long now) {
        int after = fajrAfter(c);
        for (int day = 0; day <= 2; day++) {
            PrayerCalc.Times t = timesOn(cfg, now, day);
            if (t.fajr == Long.MIN_VALUE) continue;
            long at = t.fajr + after * 60_000L;
            // সূর্যোদয়ের অন্তত ২০ মিনিট আগে যেন বাজে
            if (t.sunrise != Long.MIN_VALUE) at = Math.min(at, t.sunrise - 20 * 60_000L);
            at = Math.max(at, t.fajr);
            if (at > now + 5000) return new long[]{at, t.fajr, t.sunrise};
        }
        return null;
    }

    /** নিজস্ব রিমাইন্ডার: "HH:MM|দিন|নাম;..." → পরেরটা {সময়, ক্রম} */
    static long[] nextReminder(Context c, Cfg cfg, long now) {
        String[] items = reminders(c).split(";");
        long best = Long.MAX_VALUE; int bi = -1;
        for (int k = 0; k < items.length; k++) {
            String[] p = items[k].split("\\|", -1); if (p.length < 1 || !p[0].matches("\\d\\d:\\d\\d")) continue;
            int h = Integer.parseInt(p[0].substring(0, 2)), m = Integer.parseInt(p[0].substring(3, 5));
            if (h > 23 || m > 59) continue;
            String days = p.length > 1 ? p[1] : "*";
            for (int day = 0; day <= 7; day++) {
                Calendar d = Calendar.getInstance(tz(cfg)); d.setTimeInMillis(now); d.add(Calendar.DAY_OF_MONTH, day);
                d.set(Calendar.HOUR_OF_DAY, h); d.set(Calendar.MINUTE, m); d.set(Calendar.SECOND, 0); d.set(Calendar.MILLISECOND, 0);
                int wd = d.get(Calendar.DAY_OF_WEEK) - 1;
                if (!"*".equals(days) && !days.isEmpty() && days.indexOf((char) ('0' + wd)) < 0) continue;
                long at = d.getTimeInMillis();
                if (at > now + 5000) { if (at < best) { best = at; bi = k; } break; }
            }
        }
        return bi < 0 ? null : new long[]{best, bi};
    }
    static String reminderTitle(Context c, int k) {
        String[] items = reminders(c).split(";");
        if (k < 0 || k >= items.length) return "";
        String[] p = items[k].split("\\|", -1);
        return p.length > 2 ? p[2] : "";
    }

    // ---------------------------------------------------------------- সময়সূচি
    static PendingIntent pi(Context c, String action, int rc) {
        Intent i = new Intent(c, AlertReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, rc, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void setExact(Context c, long at, PendingIntent p) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); if (am == null) return;
        try {
            if (canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        } catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p); }
    }

    /** অ্যালার্ম-ঘড়ি হিসেবে (সবচেয়ে নির্ভরযোগ্য; স্ট্যাটাস বারে ঘড়ির চিহ্ন দেখায়) */
    static void setClock(Context c, long at, PendingIntent p) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); if (am == null) return;
        Intent show = new Intent(c, SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent sp = PendingIntent.getActivity(c, 30, show, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            if (canExact(c)) am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, sp), p);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        } catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p); }
    }

    /** সব কিছু নতুন করে ঠিক করা — সেটিং বদলালে, ফোন চালু হলে, প্রতিটা নোটিফিকেশনের পরে */
    public static void scheduleAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); if (am == null) return;
        Cfg cfg = Cfg.load(c); long now = System.currentTimeMillis();
        channels(c);

        PendingIntent pw = pi(c, ACTION_WAQT, RC_WAQT); am.cancel(pw);
        if (notifOn(c)) { long[] n = nextWaqt(c, cfg, now); if (n != null) setExact(c, n[0], pw); }

        PendingIntent pr = pi(c, ACTION_REM, RC_REM); am.cancel(pr);
        if (notifOn(c)) { long[] n = nextReminder(c, cfg, now); if (n != null) setExact(c, n[0], pr); }

        PendingIntent pf = pi(c, ACTION_FAJR, RC_FAJR);
        long snooze = sp(c).getLong("snoozeAt", 0);
        if (snooze > now) { setClock(c, snooze, pf); }
        else {
            am.cancel(pf);
            if (fajrOn(c)) { long[] f = nextFajr(c, cfg, now); if (f != null) { setClock(c, f[0], pf); sp(c).edit().putLong("fajrNext", f[0]).apply(); } }
            else sp(c).edit().remove("fajrNext").apply();
        }
    }

    public static void snooze(Context c, int minutes) {
        long at = System.currentTimeMillis() + minutes * 60_000L;
        sp(c).edit().putLong("snoozeAt", at).putInt("snoozes", sp(c).getInt("snoozes", 0) + 1).apply();
        setClock(c, at, pi(c, ACTION_FAJR, RC_FAJR));
    }
    public static int snoozes(Context c) { return sp(c).getInt("snoozes", 0); }
    /** অ্যালার্ম শেষ — স্নুজ গণনা মুছে পরের দিনেরটা বসানো */
    public static void alarmFinished(Context c) {
        sp(c).edit().remove("snoozeAt").putInt("snoozes", 0).apply();
        scheduleAll(c);
    }

    public static void scheduleWakeCheck(Context c, int minutes) {
        setClock(c, System.currentTimeMillis() + minutes * 60_000L, pi(c, ACTION_CHECK, RC_CHECK));
    }
    public static void cancelWakeCheck(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pi(c, ACTION_CHECK, RC_CHECK));
    }

    static PendingIntent openSite(Context c, int rc) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(WidgetUpdater.SITE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, rc, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
