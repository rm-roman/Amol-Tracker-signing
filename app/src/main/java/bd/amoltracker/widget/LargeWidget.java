package bd.amoltracker.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** বড় উইজেট (৪×২): হিজরি তারিখ, পরের ওয়াক্ত, পাঁচ ওয়াক্তের সময়, জুমা/রমজানের বার্তা */
public class LargeWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { WidgetUpdater.updateAll(c); }
    @Override public void onEnabled(Context c) { WidgetUpdater.updateAll(c); }
    @Override public void onDisabled(Context c) { WidgetUpdater.updateAll(c); }
}
