package bd.amoltracker.widget;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.TimeZone;

/** ঠিক সময়ে AlarmManager এখানে জাগায়: ওয়াক্তের নোটিফিকেশন, রিমাইন্ডার, ফজরের অ্যালার্ম, জেগে আছেন কিনা দেখা */
public class AlertReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        String a = in.getAction(); if (a == null) return;
        long now = System.currentTimeMillis();
        Cfg cfg = Cfg.load(c); boolean bn = !"en".equals(cfg.lang);
        Alerts.channels(c);
        try {
            switch (a) {
                case Alerts.ACTION_WAQT: waqt(c, cfg, bn, now); break;
                case Alerts.ACTION_REM: reminder(c, cfg, bn, now); break;
                case Alerts.ACTION_FAJR: AlarmService.start(c, AlarmService.MODE_ALARM); return; // সার্ভিস শেষে নিজেই পরেরটা বসাবে
                case Alerts.ACTION_CHECK: AlarmService.start(c, AlarmService.MODE_CHECK); return;
            }
        } finally {
            if (Alerts.ACTION_WAQT.equals(a) || Alerts.ACTION_REM.equals(a)) Alerts.scheduleAll(c);
        }
    }

    private void waqt(Context c, Cfg cfg, boolean bn, long now) {
        if (!Alerts.notifOn(c)) return;
        // কোন ওয়াক্তের জন্য বাজলো: এখন থেকে (আগে জানানোর মিনিট + ২ মিনিট) পরের মধ্যে যে ওয়াক্ত শুরু
        int before = Alerts.notifBefore(c);
        PrayerCalc.Times t = Alerts.timesOn(cfg, now, 0), tm = Alerts.timesOn(cfg, now, 1);
        int wi = -1; long wAt = 0;
        for (int d = 0; d < 2 && wi < 0; d++) {
            PrayerCalc.Times x = d == 0 ? t : tm;
            for (int i = 0; i < 5; i++) {
                long w = x.get(WidgetData.FIVE[i]); if (w == Long.MIN_VALUE || !Alerts.waqtOn(c, i)) continue;
                long diff = w - before * 60_000L - now;
                if (diff > -10 * 60_000L && diff < 2 * 60_000L) { wi = i; wAt = w; break; }
            }
        }
        if (wi < 0) return; // দেরিতে জেগেছে (ফোন বন্ধ ছিল) — পুরনো নোটিফিকেশন দেখাবো না
        TimeZone tz = Alerts.tz(cfg);
        String name = WidgetData.name(WidgetData.FIVE[wi], bn), time = WidgetData.hm(wAt, tz, bn);
        String title, body;
        boolean fri = wi == 1 && java.util.Calendar.getInstance(tz).get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.FRIDAY;
        if (fri) name = bn ? "জুমা" : "Jumu'ah";
        if (before > 0 && wAt > now + 60_000L) {
            String m = WidgetData.digits(String.valueOf(before), bn);
            title = bn ? m + " মিনিট পর " + gen(name) + " ওয়াক্ত" : name + " in " + before + " minutes";
            body = bn ? name + " শুরু হবে " + time + "-এ। ওযু করে প্রস্তুত হোন।" : name + " begins at " + time + ". Make wudu and get ready.";
        } else {
            title = bn ? gen(name) + " ওয়াক্ত শুরু হয়েছে" : name + " time has begun";
            body = bn ? "সময় " + time + " · আমল ট্র্যাকারে টিক দিতে ভুলবেন না" : "At " + time + " · remember to tick it in Amol Tracker";
        }
        post(c, 100 + wi, Alerts.CH_WAQT, title, body);
    }

    private void reminder(Context c, Cfg cfg, boolean bn, long now) {
        if (!Alerts.notifOn(c)) return;
        // যেটার সময় এইমাত্র হলো সেটা খুঁজি (২ মিনিটের মধ্যে)
        String[] items = Alerts.reminders(c).split(";");
        java.util.Calendar cal = java.util.Calendar.getInstance(Alerts.tz(cfg)); cal.setTimeInMillis(now);
        int hm = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE);
        int wd = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1;
        for (int k = 0; k < items.length; k++) {
            String[] p = items[k].split("\\|", -1); if (p.length < 1 || !p[0].matches("\\d\\d:\\d\\d")) continue;
            int m = Integer.parseInt(p[0].substring(0, 2)) * 60 + Integer.parseInt(p[0].substring(3, 5));
            String days = p.length > 1 ? p[1] : "*";
            if (!"*".equals(days) && !days.isEmpty() && days.indexOf((char) ('0' + wd)) < 0) continue;
            int diff = hm - m; if (diff < 0 || diff > 10) continue;
            String name = p.length > 2 && !p[2].isEmpty() ? p[2] : (bn ? "আপনার আমল" : "Your amal");
            post(c, 200 + k, Alerts.CH_REM, name, bn ? "আপনার নিজস্ব আমলের সময় হয়েছে — করে আমল ট্র্যাকারে টিক দিন" : "Time for your amal — tick it in Amol Tracker when done");
        }
    }

    /** বাংলা ষষ্ঠী বিভক্তি: ফজর → ফজরের, ইশা → ইশার */
    static String gen(String n) { return n.endsWith("া") ? n + "র" : n + "ের"; }

    static void post(Context c, int id, String ch, String title, String body) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || !nm.areNotificationsEnabled()) return;
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, ch) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(body)
            .setStyle(new Notification.BigTextStyle().bigText(body))
            .setColor(0xFF0F7A4A).setAutoCancel(true).setShowWhen(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(Alerts.openSite(c, 40 + (id % 50)));
        try { nm.notify(id, b.build()); } catch (SecurityException ignored) {}
    }
}
