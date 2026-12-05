package bd.amoltracker.widget;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;
import java.util.Calendar;
import java.util.TimeZone;

/** উইজেটে কী দেখাবে — সব হিসাব এখানে (ইন্টারনেট ছাড়া) */
public final class WidgetData {
    public static final String[] FIVE = {"fajr", "dhuhr", "asr", "maghrib", "isha"};

    public String hijri, greg, place, curName, nextName, nextTime, msg, msgKind;
    public long nextAt;            // পরের ওয়াক্তের সময় (মিলিসেকেন্ড)
    public long refreshAt;         // এর পরে আবার আঁকতে হবে
    public String cur;             // এখনকার ওয়াক্ত (fajr/sunrise/...)
    public String[] rowNames = new String[5], rowTimes = new String[5];
    public int rowCur = -1, rowNext = -1;
    public boolean bn;

    static final String[] H_BN = {"মুহাররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ"};
    static final String[] H_EN = {"Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"};
    static final String[] M_BN = {"জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"};
    static final String[] M_EN = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
    static final String[] W_BN = {"রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"};
    static final String[] W_EN = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};

    static String name(String w, boolean bn) {
        switch (w) {
            case "fajr": return bn ? "ফজর" : "Fajr";
            case "sunrise": return bn ? "সূর্যোদয়" : "Sunrise";
            case "dhuhr": return bn ? "যোহর" : "Dhuhr";
            case "asr": return bn ? "আসর" : "Asr";
            case "maghrib": return bn ? "মাগরিব" : "Maghrib";
            default: return bn ? "ইশা" : "Isha";
        }
    }

    /** ইংরেজি অঙ্ক → বাংলা অঙ্ক */
    public static String digits(String s, boolean bn) {
        if (!bn || s == null) return s;
        StringBuilder b = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? (char) ('০' + (ch - '0')) : ch);
        return b.toString();
    }

    static String hm(long ms, TimeZone tz, boolean bn) {
        if (ms == Long.MIN_VALUE) return "—";
        Calendar c = Calendar.getInstance(tz); c.setTimeInMillis(ms);
        int h = c.get(Calendar.HOUR); if (h == 0) h = 12;
        return digits(h + ":" + String.format(java.util.Locale.US, "%02d", c.get(Calendar.MINUTE)), bn);
    }

    static PrayerCalc.Times times(Cfg cfg, Calendar day) {
        PrayerCalc.Params p = PrayerCalc.params(cfg.method, cfg.hanafi, cfg.adj, cfg.lat);
        return PrayerCalc.compute(day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH), cfg.lat, cfg.lng, p);
    }

    public static WidgetData compute(Cfg cfg, long now) {
        WidgetData d = new WidgetData(); d.bn = !"en".equals(cfg.lang); boolean bn = d.bn;
        TimeZone tz = cfg.tz != null && cfg.tz.length() > 0 ? TimeZone.getTimeZone(cfg.tz) : TimeZone.getDefault();
        Calendar today = Calendar.getInstance(tz); today.setTimeInMillis(now);
        Calendar tmr = (Calendar) today.clone(); tmr.add(Calendar.DAY_OF_MONTH, 1);
        PrayerCalc.Times t = times(cfg, today), n = times(cfg, tmr);

        String[] seqW = {"fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha", "fajr"};
        long[] seqT = {t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha, n.fajr};
        String cur = "isha"; int ni = 0;
        for (int i = 0; i < seqT.length - 1; i++) if (seqT[i] != Long.MIN_VALUE && now >= seqT[i]) { cur = seqW[i]; ni = i + 1; }
        d.cur = cur; d.curName = name(cur, bn);
        d.nextName = name(seqW[ni], bn); d.nextAt = seqT[ni]; d.nextTime = hm(d.nextAt, tz, bn);

        // ইশার পরে নিচের সারিতে আগামীকালের সময়
        boolean afterIsha = t.isha != Long.MIN_VALUE && now >= t.isha;
        PrayerCalc.Times row = afterIsha ? n : t;
        for (int i = 0; i < 5; i++) {
            d.rowNames[i] = name(FIVE[i], bn); d.rowTimes[i] = hm(row.get(FIVE[i]), tz, bn);
            if (!afterIsha && FIVE[i].equals(cur)) d.rowCur = i;
            if (FIVE[i].equals(seqW[ni])) d.rowNext = i;
        }

        // তারিখ
        int wd = today.get(Calendar.DAY_OF_WEEK) - 1; // 0 = রবিবার
        LocalDate ld = LocalDate.of(today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH));
        int hd = 1, hm = 1, hy = 1448;
        try {
            HijrahDate h = HijrahDate.from(ld.plusDays(cfg.hijriAdj));
            hd = h.get(ChronoField.DAY_OF_MONTH); hm = h.get(ChronoField.MONTH_OF_YEAR); hy = h.get(ChronoField.YEAR);
        } catch (Exception ignored) {}
        d.hijri = digits(hd + " ", bn) + (bn ? H_BN : H_EN)[hm - 1] + digits(" " + hy, bn);
        d.greg = (bn ? W_BN : W_EN)[wd] + ", " + digits(String.valueOf(ld.getDayOfMonth()), bn) + " " + (bn ? M_BN : M_EN)[ld.getMonthValue() - 1];
        d.place = cfg.placeName == null ? "" : cfg.placeName;

        // নিচের বার্তা: রমজান > ঈদ > জুমা
        if (hm == 9) {
            long sehri = now > t.fajr ? n.fajr : t.fajr;
            d.msg = (bn ? "রমজান " : "Ramadan ") + digits(String.valueOf(hd), bn) + " · " + (bn ? "সেহরি শেষ " : "Sehri ends ") + hm(sehri, tz, bn) + " · " + (bn ? "ইফতার " : "Iftar ") + hm(t.maghrib, tz, bn);
            d.msgKind = "gold";
        } else if ((hm == 10 && hd == 1) || (hm == 12 && hd == 10)) {
            d.msg = bn ? "ঈদ মোবারক" : "Eid Mubarak"; d.msgKind = "gold";
        } else if (wd == 5) {
            boolean dua = t.maghrib != Long.MIN_VALUE && now >= t.maghrib - 3600_000L && now < t.maghrib;
            d.msg = dua ? (bn ? "দোয়া কবুলের সময় চলছে — মাগরিব পর্যন্ত" : "Hour of acceptance — until Maghrib")
                        : (bn ? "আজ জুমা — সূরা কাহফ · বেশি বেশি দরুদ" : "Jumu'ah today — Al-Kahf · much durood");
            d.msgKind = "gold";
        } else if (wd == 4 && t.maghrib != Long.MIN_VALUE && now >= t.maghrib) {
            d.msg = bn ? "আজ জুমার রাত — সূরা কাহফ ও দরুদ" : "Jumu'ah night — Al-Kahf & durood"; d.msgKind = "gold";
        } else if (wd == 4) {
            d.msg = bn ? "আগামীকাল জুমা" : "Jumu'ah tomorrow"; d.msgKind = "dark";
        } else {
            int left = (5 - wd + 7) % 7;
            d.msg = bn ? "পরের জুমা: " + digits(String.valueOf(left), true) + " দিন পর" : "Next Jumu'ah in " + left + " days"; d.msgKind = "dark";
        }

        // কখন আবার আঁকতে হবে: পরের ওয়াক্ত, মাগরিবের এক ঘণ্টা আগে (শুক্রবার), বা মধ্যরাত — যেটা আগে
        Calendar mid = (Calendar) today.clone(); mid.set(Calendar.HOUR_OF_DAY, 0); mid.set(Calendar.MINUTE, 0); mid.set(Calendar.SECOND, 5); mid.set(Calendar.MILLISECOND, 0); mid.add(Calendar.DAY_OF_MONTH, 1);
        long r = mid.getTimeInMillis();
        if (d.nextAt != Long.MIN_VALUE && d.nextAt > now) r = Math.min(r, d.nextAt + 1000);
        if (t.maghrib != Long.MIN_VALUE && t.maghrib - 3600_000L > now) r = Math.min(r, t.maghrib - 3600_000L + 1000);
        d.refreshAt = r;
        return d;
    }
}
