package bd.amoltracker.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** ছোট উইজেট (২×১): পরের ওয়াক্ত + কাউন্টডাউন */
public class SmallWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { WidgetUpdater.updateAll(c); }
    @Override public void onEnabled(Context c) { WidgetUpdater.updateAll(c); }
    @Override public void onDisabled(Context c) { WidgetUpdater.updateAll(c); }
}
