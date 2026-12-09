package bd.amoltracker.widget;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/**
 * ওয়েব অ্যাপের "আমার নামাজের সেটিং উইজেটে পাঠান" বোতাম থেকে আসে:
 * amoltracker://widget?place=dhaka&lat=..&lng=..&tz=..&method=Karachi&madhab=hanafi&adj=0,0,0,0,0,0&hadj=0&lang=bn&name=..&rem=21:00|*|নাম
 */
public class DeepLinkActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Uri u = getIntent() != null ? getIntent().getData() : null;
        if (u != null && "amoltracker".equals(u.getScheme())) {
            Cfg c = Cfg.load(this);
            try {
                String place = u.getQueryParameter("place");
                c.placeId = place == null ? "" : place.trim();
                if (c.placeId.isEmpty()) {
                    c.lat = Double.parseDouble(u.getQueryParameter("lat"));
                    c.lng = Double.parseDouble(u.getQueryParameter("lng"));
                    c.tz = nz(u.getQueryParameter("tz"));
                    c.placeName = nz(u.getQueryParameter("name"));
                    if (c.placeName.isEmpty()) c.placeName = "আমার লোকেশন";
                } else if (Places.index(c.placeId) == 0 && !"dhaka".equals(c.placeId)) {
                    c.placeId = "dhaka"; // অজানা জায়গা
                }
                String m = u.getQueryParameter("method"); if (m != null) for (String x : SettingsActivity.METHODS) if (x.equals(m)) c.method = m;
                c.hanafi = !"shafi".equals(u.getQueryParameter("madhab"));
                String adj = u.getQueryParameter("adj");
                if (adj != null) { String[] a = adj.split(","); for (int i = 0; i < 6 && i < a.length; i++) c.adj[i] = Math.max(-60, Math.min(60, Integer.parseInt(a[i].trim()))); }
                String h = u.getQueryParameter("hadj"); if (h != null) c.hijriAdj = Math.max(-2, Math.min(2, Integer.parseInt(h)));
                c.lang = "en".equals(u.getQueryParameter("lang")) ? "en" : "bn";
                c.save(this);
                // নিজস্ব আমলের রিমাইন্ডার: "HH:MM|দিন|নাম;..."
                String rem = u.getQueryParameter("rem");
                if (rem != null) { rem = rem.replace('+', ' '); Alerts.setReminders(this, rem.length() > 2000 ? rem.substring(0, 2000) : rem); }
                WidgetUpdater.updateAll(this);
                Alerts.scheduleAll(this);
                Toast.makeText(this, "bn".equals(c.lang) ? "উইজেটে আপনার সেটিং চলে গেছে ✓" : "Settings sent to the widget ✓", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "সেটিং পড়া গেল না", Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
    private static String nz(String s) { return s == null ? "" : s; }
}
