package bd.amoltracker.widget;

/*
 * নামাজের সময়ের হিসাব — adhan-js 4.4.3 (MIT, Batoul Apps) থেকে হুবহু Java-তে আনা,
 * যাতে ওয়েব অ্যাপ আর উইজেটের সময় এক মিনিটও না নড়ে। ইন্টারনেট লাগে না।
 *
 * The MIT License (MIT) — Copyright (c) 2016 Batoul Apps
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software
 * and associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions: The above copyright notice and this
 * permission notice shall be included in all copies or substantial portions of the Software.
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND.
 */
public final class PrayerCalc {
    private PrayerCalc() {}

    /** ফলাফল: UTC মিলিসেকেন্ড (NaN হলে Long.MIN_VALUE) */
    public static final class Times {
        public long fajr, sunrise, dhuhr, asr, maghrib, isha;
        public long get(String w) {
            switch (w) {
                case "fajr": return fajr; case "sunrise": return sunrise; case "dhuhr": return dhuhr;
                case "asr": return asr; case "maghrib": return maghrib; default: return isha;
            }
        }
    }

    public static final class Params {
        String method; double fajrAngle, ishaAngle; int ishaInterval; double maghribAngle;
        boolean hanafi = false; boolean seventh = false; boolean roundUp = false;
        int[] methodAdj = new int[6]; int[] adj = new int[6]; // fajr, sunrise, dhuhr, asr, maghrib, isha
    }

    public static Params params(String method, boolean hanafi, int[] adj, double lat) {
        Params p = new Params();
        p.method = method == null ? "Karachi" : method;
        switch (p.method) {
            case "MuslimWorldLeague": p.fajrAngle = 18; p.ishaAngle = 17; p.methodAdj[2] = 1; break;
            case "Egyptian": p.fajrAngle = 19.5; p.ishaAngle = 17.5; p.methodAdj[2] = 1; break;
            case "UmmAlQura": p.fajrAngle = 18.5; p.ishaAngle = 0; p.ishaInterval = 90; break;
            case "Dubai": p.fajrAngle = 18.2; p.ishaAngle = 18.2; p.methodAdj = new int[]{0, -3, 3, 3, 3, 0}; break;
            case "NorthAmerica": p.fajrAngle = 15; p.ishaAngle = 15; p.methodAdj[2] = 1; break;
            case "Kuwait": p.fajrAngle = 18; p.ishaAngle = 17.5; break;
            case "Qatar": p.fajrAngle = 18; p.ishaAngle = 0; p.ishaInterval = 90; break;
            case "Singapore": p.fajrAngle = 20; p.ishaAngle = 18; p.methodAdj[2] = 1; p.roundUp = true; break;
            case "Turkey": p.fajrAngle = 18; p.ishaAngle = 17; p.methodAdj = new int[]{0, -7, 5, 4, 7, 0}; break;
            default: p.method = "Karachi"; p.fajrAngle = 18; p.ishaAngle = 18; p.methodAdj[2] = 1; break;
        }
        p.hanafi = hanafi;
        p.seventh = lat > 48; // HighLatitudeRule.recommended
        if (adj != null && adj.length == 6) p.adj = adj.clone();
        return p;
    }

    // ------------------------------------------------------------------ MathUtils
    private static double rad(double d) { return d * Math.PI / 180.0; }
    private static double deg(double r) { return r * 180.0 / Math.PI; }
    private static double normalize(double num, double max) { return num - max * Math.floor(num / max); }
    private static double unwind(double a) { return normalize(a, 360.0); }
    private static double quadrantShift(double a) { if (a >= -180 && a <= 180) return a; return a - 360 * jsRound(a / 360); }
    private static double jsRound(double x) { return Math.floor(x + 0.5); }

    // ------------------------------------------------------------------ Astronomical
    private static double meanSolarLongitude(double T) { return unwind(280.4664567 + 36000.76983 * T + 0.0003032 * T * T); }
    private static double meanLunarLongitude(double T) { return unwind(218.3165 + 481267.8813 * T); }
    private static double ascendingLunarNode(double T) { return unwind(125.04452 - 1934.136261 * T + 0.0020708 * T * T + Math.pow(T, 3) / 450000); }
    private static double meanSolarAnomaly(double T) { return unwind(357.52911 + 35999.05029 * T - 0.0001537 * T * T); }
    private static double equationOfCenter(double T, double M) {
        double m = rad(M);
        return (1.914602 - 0.004817 * T - 0.000014 * T * T) * Math.sin(m) + (0.019993 - 0.000101 * T) * Math.sin(2 * m) + 0.000289 * Math.sin(3 * m);
    }
    private static double apparentSolarLongitude(double T, double L0) {
        double lon = L0 + equationOfCenter(T, meanSolarAnomaly(T));
        double om = 125.04 - 1934.136 * T;
        return unwind(lon - 0.00569 - 0.00478 * Math.sin(rad(om)));
    }
    private static double meanObliquity(double T) { return 23.439291 - 0.013004167 * T - 0.0000001639 * T * T + 0.0000005036 * Math.pow(T, 3); }
    private static double apparentObliquity(double T, double e0) { return e0 + 0.00256 * Math.cos(rad(125.04 - 1934.136 * T)); }
    private static double meanSiderealTime(double T) {
        double JD = T * 36525 + 2451545.0;
        return unwind(280.46061837 + 360.98564736629 * (JD - 2451545) + 0.000387933 * T * T - Math.pow(T, 3) / 38710000);
    }
    private static double nutationLon(double L0, double Lp, double om) {
        return (-17.2 / 3600) * Math.sin(rad(om)) - (1.32 / 3600) * Math.sin(2 * rad(L0)) - (0.23 / 3600) * Math.sin(2 * rad(Lp)) + (0.21 / 3600) * Math.sin(2 * rad(om));
    }
    private static double nutationObl(double L0, double Lp, double om) {
        return (9.2 / 3600) * Math.cos(rad(om)) + (0.57 / 3600) * Math.cos(2 * rad(L0)) + (0.1 / 3600) * Math.cos(2 * rad(Lp)) - (0.09 / 3600) * Math.cos(2 * rad(om));
    }
    private static double altitude(double phi, double delta, double H) {
        return deg(Math.asin(Math.sin(rad(phi)) * Math.sin(rad(delta)) + Math.cos(rad(phi)) * Math.cos(rad(delta)) * Math.cos(rad(H))));
    }
    private static double interpolate(double y2, double y1, double y3, double n) { double a = y2 - y1, b = y3 - y2, c = b - a; return y2 + (n / 2) * (a + b + n * c); }
    private static double interpolateAngles(double y2, double y1, double y3, double n) { double a = unwind(y2 - y1), b = unwind(y3 - y2), c = b - a; return y2 + (n / 2) * (a + b + n * c); }
    private static double julianDay(int y, int m, int d) {
        double Y = m > 2 ? y : y - 1; double M = m > 2 ? m : m + 12;
        double A = Math.floor(Y / 100); double B = Math.floor(2 - A + Math.floor(A / 4));
        double i0 = Math.floor(365.25 * (Y + 4716)); double i1 = Math.floor(30.6001 * (M + 1));
        return i0 + i1 + d + B - 1524.5;
    }

    private static final class Solar {
        final double decl, ra, ast;
        Solar(double jd) {
            double T = (jd - 2451545.0) / 36525;
            double L0 = meanSolarLongitude(T), Lp = meanLunarLongitude(T), om = ascendingLunarNode(T);
            double lambda = rad(apparentSolarLongitude(T, L0));
            double theta0 = meanSiderealTime(T);
            double dPsi = nutationLon(L0, Lp, om), dEps = nutationObl(L0, Lp, om);
            double e0 = meanObliquity(T); double eApp = rad(apparentObliquity(T, e0));
            decl = deg(Math.asin(Math.sin(eApp) * Math.sin(lambda)));
            ra = unwind(deg(Math.atan2(Math.cos(eApp) * Math.sin(lambda), Math.cos(lambda))));
            ast = theta0 + (dPsi * 3600 * Math.cos(rad(e0 + dEps))) / 3600;
        }
    }

    private static final class SolarTime {
        final double lat, lng; final Solar s, prev, next; final double m0, transit, sunrise, sunset;
        SolarTime(int y, int m, int d, double lat, double lng) {
            this.lat = lat; this.lng = lng;
            double jd = julianDay(y, m, d);
            s = new Solar(jd); prev = new Solar(jd - 1); next = new Solar(jd + 1);
            m0 = normalize((s.ra + (-lng) - s.ast) / 360, 1);
            transit = correctedTransit();
            sunrise = hourAngle(-50.0 / 60.0, false);
            sunset = hourAngle(-50.0 / 60.0, true);
        }
        double correctedTransit() {
            double Lw = -lng;
            double theta = unwind(s.ast + 360.985647 * m0);
            double a = unwind(interpolateAngles(s.ra, prev.ra, next.ra, m0));
            double H = quadrantShift(theta - Lw - a);
            return (m0 + H / -360) * 24;
        }
        double hourAngle(double h0, boolean after) {
            double Lw = -lng;
            double t1 = Math.sin(rad(h0)) - Math.sin(rad(lat)) * Math.sin(rad(s.decl));
            double t2 = Math.cos(rad(lat)) * Math.cos(rad(s.decl));
            double H0 = deg(Math.acos(t1 / t2));
            double m = after ? m0 + H0 / 360 : m0 - H0 / 360;
            double theta = unwind(s.ast + 360.985647 * m);
            double a = unwind(interpolateAngles(s.ra, prev.ra, next.ra, m));
            double delta = interpolate(s.decl, prev.decl, next.decl, m);
            double H = theta - Lw - a;
            double h = altitude(lat, delta, H);
            double dm = (h - h0) / (360 * Math.cos(rad(delta)) * Math.cos(rad(lat)) * Math.sin(rad(H)));
            return (m + dm) * 24;
        }
        double afternoon(double shadow) {
            double tangent = Math.abs(lat - s.decl);
            double inverse = shadow + Math.tan(rad(tangent));
            return hourAngle(deg(Math.atan(1.0 / inverse)), true);
        }
    }

    // TimeComponents.utcDate — ঘণ্টার দশমিক থেকে UTC মিলিসেকেন্ড
    private static double utc(int y, int m, int d, double num) {
        if (Double.isNaN(num) || Double.isInfinite(num)) return Double.NaN;
        double hours = Math.floor(num);
        double minutes = Math.floor((num - hours) * 60);
        double seconds = Math.floor((num - (hours + minutes / 60)) * 3600);
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.clear(); c.set(y, m - 1, d, 0, 0, 0);
        return c.getTimeInMillis() + (long) ((hours * 3600 + minutes * 60 + seconds) * 1000);
    }

    private static long rounded(double t, boolean up) {
        if (Double.isNaN(t)) return Long.MIN_VALUE;
        long ms = (long) t;
        long sec = Math.floorMod(Math.floorDiv(ms, 1000L), 60L);
        long off = up ? 60 - sec : (sec >= 30 ? 60 - sec : -sec);
        return ms + off * 1000;
    }

    /** y-m-d তারিখের সময় (তারিখটা স্থানীয় ক্যালেন্ডারের দিন) */
    public static Times compute(int y, int m, int d, double lat, double lng, Params p) {
        SolarTime st = new SolarTime(y, m, d, lat, lng);
        double dhuhr = utc(y, m, d, st.transit);
        double sunrise = utc(y, m, d, st.sunrise);
        double sunset = utc(y, m, d, st.sunset);
        double asr = utc(y, m, d, st.afternoon(p.hanafi ? 2 : 1));
        java.util.Calendar tc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        tc.clear(); tc.set(y, m - 1, d); tc.add(java.util.Calendar.DAY_OF_MONTH, 1);
        int ty = tc.get(java.util.Calendar.YEAR), tm = tc.get(java.util.Calendar.MONTH) + 1, td = tc.get(java.util.Calendar.DAY_OF_MONTH);
        SolarTime tomorrow = new SolarTime(ty, tm, td, lat, lng);
        double tomorrowSunrise = utc(ty, tm, td, tomorrow.sunrise);
        double night = (tomorrowSunrise - sunset) / 1000;
        double portionF = p.seventh ? 1.0 / 7 : 0.5, portionI = portionF;

        double fajr = utc(y, m, d, st.hourAngle(-p.fajrAngle, false));
        double safeFajr = sunrise - portionF * night * 1000;
        if (Double.isNaN(fajr) || safeFajr > fajr) fajr = safeFajr;

        double isha;
        if (p.ishaInterval > 0) isha = sunset + p.ishaInterval * 60000.0;
        else {
            isha = utc(y, m, d, st.hourAngle(-p.ishaAngle, true));
            double safeIsha = sunset + portionI * night * 1000;
            if (Double.isNaN(isha) || safeIsha < isha) isha = safeIsha;
        }
        double maghrib = sunset;
        Times t = new Times();
        t.fajr = rounded(fajr + (p.adj[0] + p.methodAdj[0]) * 60000.0, p.roundUp);
        t.sunrise = rounded(sunrise + (p.adj[1] + p.methodAdj[1]) * 60000.0, p.roundUp);
        t.dhuhr = rounded(dhuhr + (p.adj[2] + p.methodAdj[2]) * 60000.0, p.roundUp);
        t.asr = rounded(asr + (p.adj[3] + p.methodAdj[3]) * 60000.0, p.roundUp);
        t.maghrib = rounded(maghrib + (p.adj[4] + p.methodAdj[4]) * 60000.0, p.roundUp);
        t.isha = rounded(isha + (p.adj[5] + p.methodAdj[5]) * 60000.0, p.roundUp);
        return t;
    }
}
