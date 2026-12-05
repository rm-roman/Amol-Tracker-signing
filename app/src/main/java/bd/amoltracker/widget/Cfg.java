package bd.amoltracker.widget;

import android.content.Context;
import android.content.SharedPreferences;

/** উইজেটের সেটিং (ফোনে সংরক্ষিত) — ডিফল্ট: ঢাকা, করাচি পদ্ধতি, হানাফি আসর */
public final class Cfg {
    public String placeId = "dhaka";   // খালি হলে GPS/নিজস্ব অবস্থান
    public double lat = 23.8103, lng = 90.4125;
    public String tz = "";              // খালি = ফোনের টাইমজোন
    public String placeName = "";
    public String method = "Karachi";
    public boolean hanafi = true;
    public int[] adj = new int[6];
    public int hijriAdj = 0;
    public String lang = "bn";

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("amol_widget", Context.MODE_PRIVATE); }

    public static Cfg load(Context c) {
        SharedPreferences p = sp(c); Cfg x = new Cfg();
        x.placeId = p.getString("placeId", "dhaka");
        x.lat = Double.longBitsToDouble(p.getLong("lat", Double.doubleToLongBits(23.8103)));
        x.lng = Double.longBitsToDouble(p.getLong("lng", Double.doubleToLongBits(90.4125)));
        x.tz = p.getString("tz", "");
        x.placeName = p.getString("placeName", "");
        x.method = p.getString("method", "Karachi");
        x.hanafi = p.getBoolean("hanafi", true);
        String[] a = p.getString("adj", "0,0,0,0,0,0").split(",");
        for (int i = 0; i < 6 && i < a.length; i++) { try { x.adj[i] = Integer.parseInt(a[i].trim()); } catch (Exception ignored) {} }
        x.hijriAdj = p.getInt("hijriAdj", 0);
        x.lang = p.getString("lang", "bn");
        if (x.placeId != null && x.placeId.length() > 0) { // তালিকার জায়গা হলে অবস্থান তালিকা থেকেই
            String[] pl = Places.find(x.placeId);
            x.lat = Double.parseDouble(pl[3]); x.lng = Double.parseDouble(pl[4]); x.tz = pl[5];
            x.placeName = "en".equals(x.lang) ? pl[2] : pl[1];
        }
        return x;
    }

    public void save(Context c) {
        StringBuilder a = new StringBuilder();
        for (int i = 0; i < 6; i++) { if (i > 0) a.append(','); a.append(adj[i]); }
        sp(c).edit().putString("placeId", placeId == null ? "" : placeId)
            .putLong("lat", Double.doubleToLongBits(lat)).putLong("lng", Double.doubleToLongBits(lng))
            .putString("tz", tz == null ? "" : tz).putString("placeName", placeName == null ? "" : placeName)
            .putString("method", method).putBoolean("hanafi", hanafi).putString("adj", a.toString())
            .putInt("hijriAdj", hijriAdj).putString("lang", lang).putBoolean("configured", true).apply();
    }

    public static boolean configured(Context c) { return sp(c).getBoolean("configured", false); }
}
