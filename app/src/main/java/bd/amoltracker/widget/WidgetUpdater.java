package bd.amoltracker.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.widget.RemoteViews;

/** সব উইজেট আঁকা আর পরের বার আঁকার অ্যালার্ম ঠিক করা */
public final class WidgetUpdater {
    public static final String SITE = "https://amol-tracker-bd.netlify.app/";
    public static final String ACTION_TICK = "bd.amoltracker.widget.TICK";
    private WidgetUpdater() {}

    private static final int[] CELL = {R.id.c0, R.id.c1, R.id.c2, R.id.c3, R.id.c4};
    private static final int[] CELL_N = {R.id.c0n, R.id.c1n, R.id.c2n, R.id.c3n, R.id.c4n};
    private static final int[] CELL_T = {R.id.c0t, R.id.c1t, R.id.c2t, R.id.c3t, R.id.c4t};

    public static void updateAll(Context ctx) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        Cfg cfg = Cfg.load(ctx);
        long now = System.currentTimeMillis();
        WidgetData d = WidgetData.compute(cfg, now);
        for (int id : m.getAppWidgetIds(new ComponentName(ctx, SmallWidget.class))) m.updateAppWidget(id, small(ctx, d, now));
        for (int id : m.getAppWidgetIds(new ComponentName(ctx, LargeWidget.class))) m.updateAppWidget(id, large(ctx, d, now));
        schedule(ctx, d.refreshAt);
    }

    static PendingIntent openApp(Context ctx) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(SITE));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent openSettings(Context ctx) {
        Intent i = new Intent(ctx, SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, 2, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void countdown(RemoteViews v, int id, long nextAt, long now) {
        long left = nextAt == Long.MIN_VALUE ? 0 : Math.max(0, nextAt - now);
        v.setChronometer(id, SystemClock.elapsedRealtime() + left, null, true);
        v.setChronometerCountDown(id, true);
    }

    static RemoteViews small(Context ctx, WidgetData d, long now) {
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_small);
        v.setTextViewText(R.id.s_label, (d.bn ? "পরের ওয়াক্ত · " : "Next · ") + d.hijri);
        v.setTextViewText(R.id.s_next, d.nextName + "  " + d.nextTime);
        v.setTextViewText(R.id.s_left, d.bn ? "বাকি" : "left");
        countdown(v, R.id.s_cd, d.nextAt, now);
        v.setOnClickPendingIntent(R.id.root, openApp(ctx));
        return v;
    }

    static RemoteViews large(Context ctx, WidgetData d, long now) {
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_large);
        v.setTextViewText(R.id.l_hijri, d.hijri);
        v.setTextViewText(R.id.l_greg, d.greg + (d.place.isEmpty() ? "" : "  ·  " + d.place));
        v.setTextViewText(R.id.l_now, (d.bn ? "এখন: " : "Now: ") + d.curName + (d.bn ? " · পরের ওয়াক্ত" : " · Next"));
        v.setTextViewText(R.id.l_next, d.nextName);
        v.setTextViewText(R.id.l_next_t, d.nextTime);
        v.setTextViewText(R.id.l_left, d.bn ? "বাকি" : "left");
        countdown(v, R.id.l_cd, d.nextAt, now);
        for (int i = 0; i < 5; i++) {
            v.setTextViewText(CELL_N[i], d.rowNames[i]);
            v.setTextViewText(CELL_T[i], d.rowTimes[i]);
            int bg = i == d.rowCur ? R.drawable.bg_cell_on : (i == d.rowNext ? R.drawable.bg_cell_next : R.drawable.bg_cell);
            v.setInt(CELL[i], "setBackgroundResource", bg);
        }
        v.setTextViewText(R.id.l_msg, d.msg);
        boolean gold = "gold".equals(d.msgKind);
        v.setInt(R.id.l_msg, "setBackgroundResource", gold ? R.drawable.bg_msg_gold : R.drawable.bg_msg_dark);
        v.setTextColor(R.id.l_msg, gold ? 0xFF3A2A05 : 0xFFFFFFFF);
        v.setOnClickPendingIntent(R.id.root, openApp(ctx));
        v.setOnClickPendingIntent(R.id.l_settings, openSettings(ctx));
        return v;
    }

    static void schedule(Context ctx, long at) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, TickReceiver.class).setAction(ACTION_TICK);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (!hasAnyWidget(ctx)) return;
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static boolean hasAnyWidget(Context ctx) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        return m.getAppWidgetIds(new ComponentName(ctx, SmallWidget.class)).length > 0
            || m.getAppWidgetIds(new ComponentName(ctx, LargeWidget.class)).length > 0;
    }
}
