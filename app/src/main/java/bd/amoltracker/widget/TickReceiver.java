package bd.amoltracker.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** অ্যালার্ম, ফোন চালু, সময়/টাইমজোন বদল — সবক্ষেত্রে উইজেট আবার আঁকা */
public class TickReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { WidgetUpdater.updateAll(c); }
}
