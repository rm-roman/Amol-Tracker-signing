package bd.amoltracker.widget;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * ফজরের অ্যালার্ম বাজানো (ফোরগ্রাউন্ড সার্ভিস) — লক-স্ক্রিনে পূর্ণ পর্দার পাতা খোলে,
 * শব্দ ধীরে ধীরে বাড়ে, ১০ মিনিট সাড়া না পেলে নিজে থামে।
 * "check" মোড: অ্যালার্ম বন্ধের ৫ মিনিট পর আস্তে বাজে; ১ মিনিটে সাড়া না পেলে আবার পুরো অ্যালার্ম।
 */
public class AlarmService extends Service {
    public static final String MODE_ALARM = "alarm", MODE_CHECK = "check", MODE_TEST = "test";
    static final String EXTRA_MODE = "mode", ACTION_STOP = "bd.amoltracker.widget.STOP";
    static final int NOTIF_ID = 77;
    static final long ALARM_MAX = 10 * 60_000L, CHECK_WAIT = 60_000L;

    /** পূর্ণ পর্দার পাতা এখান থেকে অবস্থা পড়ে */
    public static volatile String mode = null;
    public static volatile long startedAt = 0;

    private MediaPlayer mp; private Vibrator vib; private PowerManager.WakeLock wl;
    private final Handler h = new Handler(Looper.getMainLooper());
    private float vol = 0.25f; private int savedAlarmVol = -1;

    public static void start(Context c, String m) {
        Intent i = new Intent(c, AlarmService.class).putExtra(EXTRA_MODE, m);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
        } catch (Exception e) {
            // কোনো কারণে সার্ভিস চালু না হলে অন্তত নোটিফিকেশন দেখাই
            Cfg cfg = Cfg.load(c); boolean bn = !"en".equals(cfg.lang);
            AlertReceiver.post(c, NOTIF_ID + 1, Alerts.CH_ALARM, bn ? "ফজরের সময় হয়েছে" : "Time for Fajr", bn ? "আস-সালাতু খাইরুম মিনান নাওম — ঘুমের চেয়ে নামাজ উত্তম" : "Prayer is better than sleep");
            if (!MODE_TEST.equals(m)) Alerts.alarmFinished(c);
        }
    }

    public static void stop(Context c) {
        c.startService(new Intent(c, AlarmService.class).setAction(ACTION_STOP));
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int id) {
        if (in != null && ACTION_STOP.equals(in.getAction())) { finish(); return START_NOT_STICKY; }
        String m = in != null && in.getStringExtra(EXTRA_MODE) != null ? in.getStringExtra(EXTRA_MODE) : MODE_ALARM;
        Alerts.channels(this);
        boolean already = mode != null;
        mode = m; startedAt = System.currentTimeMillis();
        startFg(m);
        h.removeCallbacksAndMessages(null);
        if (MODE_CHECK.equals(m)) { vol = 0.35f; h.postDelayed(this::escalate, CHECK_WAIT); }
        else { vol = 0.25f; h.postDelayed(this::timeout, ALARM_MAX); }
        if (!already) { acquire(); play(); } else applyVolume();
        h.postDelayed(this::ramp, 3000);
        openScreen();
        return START_NOT_STICKY;
    }

    private void startFg(String m) {
        Cfg cfg = Cfg.load(this); boolean bn = !"en".equals(cfg.lang);
        Intent full = new Intent(this, FajrAlarmActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
        PendingIntent fp = PendingIntent.getActivity(this, 50, full, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        boolean check = MODE_CHECK.equals(m);
        String title = check ? (bn ? "জেগে আছেন তো?" : "Are you awake?") : (bn ? "ফজরের সময় হয়েছে" : "Time for Fajr");
        String body = check ? (bn ? "চেপে জানান যে আপনি জেগে আছেন" : "Tap to confirm you are awake") : (bn ? "আস-সালাতু খাইরুম মিনান নাওম — ঘুমের চেয়ে নামাজ উত্তম। বন্ধ করতে চাপুন।" : "Prayer is better than sleep. Tap to stop.");
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, Alerts.CH_ALARM) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(body).setColor(0xFF0F7A4A)
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(fp).setFullScreenIntent(fp, true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_MAX);
        Notification n = b.build(); n.flags |= Notification.FLAG_INSISTENT;
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(NOTIF_ID, n);
    }

    private void openScreen() {
        // Android ১০+ এ পটভূমি থেকে পাতা খোলা যায় না — তখন নোটিফিকেশনের full-screen intent খোলে
        try { startActivity(new Intent(this, FajrAlarmActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION)); } catch (Exception ignored) {}
    }

    private void acquire() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "amol:fajr"); wl.acquire(ALARM_MAX + CHECK_WAIT + 60_000L);
        } catch (Exception ignored) {}
    }

    private void play() {
        // অ্যালার্মের ভলিউম একেবারে শূন্য থাকলে অর্ধেকে তুলি (পরে আগের মতো ফিরিয়ে দিই)
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            int cur = am.getStreamVolume(AudioManager.STREAM_ALARM), max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            if (cur < max / 3) { savedAlarmVol = cur; am.setStreamVolume(AudioManager.STREAM_ALARM, Math.max(1, max / 2), 0); }
        } catch (Exception ignored) {}
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            mp.setDataSource(this, Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.tone_fajr));
            mp.setLooping(true); mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            mp.prepare(); applyVolume(); mp.start();
        } catch (Exception e) { mp = null; }
        try {
            vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                long[] pat = {0, 700, 600, 700, 1500};
                if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createWaveform(pat, 0), new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
                else vib.vibrate(pat, 0);
            }
        } catch (Exception ignored) {}
    }

    private void applyVolume() { try { if (mp != null) mp.setVolume(vol, vol); } catch (Exception ignored) {} }

    private void ramp() {
        if (mode == null) return;
        float max = MODE_CHECK.equals(mode) ? 0.6f : 1f;
        if (vol < max) { vol = Math.min(max, vol + 0.08f); applyVolume(); }
        h.postDelayed(this::ramp, 3000);
    }

    /** জেগে আছেন কিনা — সাড়া নেই, তাই আবার পুরো অ্যালার্ম */
    private void escalate() {
        if (!MODE_CHECK.equals(mode)) return;
        mode = MODE_ALARM; startedAt = System.currentTimeMillis(); vol = 0.7f; applyVolume();
        startFg(MODE_ALARM); openScreen();
        h.postDelayed(this::timeout, ALARM_MAX);
    }

    private void timeout() {
        Cfg cfg = Cfg.load(this); boolean bn = !"en".equals(cfg.lang);
        AlertReceiver.post(this, NOTIF_ID + 2, Alerts.CH_INFO, bn ? "ফজরের অ্যালার্ম থেমে গেছে" : "Fajr alarm stopped", bn ? "১০ মিনিট সাড়া পাওয়া যায়নি। এখনো সময় থাকলে নামাজ পড়ে নিন।" : "No response for 10 minutes. Pray if there is still time.");
        finish();
    }

    private void finish() {
        boolean test = MODE_TEST.equals(mode);
        mode = null; h.removeCallbacksAndMessages(null);
        try { if (mp != null) { mp.stop(); mp.release(); } } catch (Exception ignored) {} mp = null;
        try { if (vib != null) vib.cancel(); } catch (Exception ignored) {}
        if (savedAlarmVol >= 0) { try { ((AudioManager) getSystemService(AUDIO_SERVICE)).setStreamVolume(AudioManager.STREAM_ALARM, savedAlarmVol, 0); } catch (Exception ignored) {} savedAlarmVol = -1; }
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Exception ignored) {}
        if (!test && Alerts.sp(this).getLong("snoozeAt", 0) <= System.currentTimeMillis()) Alerts.alarmFinished(this);
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE); else stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        if (mode != null) { mode = null; try { if (mp != null) mp.release(); } catch (Exception ignored) {} try { if (vib != null) vib.cancel(); } catch (Exception ignored) {} }
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
