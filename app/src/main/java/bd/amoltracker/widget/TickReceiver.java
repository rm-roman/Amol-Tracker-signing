package bd.amoltracker.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** উইজেটের টিক, ফোন চালু, সময়/টাইমজোন বদল — সবক্ষেত্রে উইজেট আবার আঁকা */
public class TickReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        WidgetUpdater.updateAll(c);
        // ফোন চালু/সময় বদল/অ্যাপ আপডেটের পরে নোটিফিকেশন ও অ্যালার্ম আবার বসানো (প্রতিটা টিকে নয়)
        if (!WidgetUpdater.ACTION_TICK.equals(i.getAction())) Alerts.scheduleAll(c);
    }
}
