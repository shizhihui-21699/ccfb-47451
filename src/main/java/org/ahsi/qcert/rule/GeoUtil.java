package org.ahsi.qcert.rule;

/** 地理距离工具（Haversine 大圆距离，公里）。 */
public final class GeoUtil {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private GeoUtil() {
    }

    public static double haversineKm(double lng1, double lat1, double lng2, double lat2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** 行政区划代码 → 省级代码（前 2 位 + 0000）。 */
    public static String provinceCode(String regionCode) {
        if (regionCode == null || regionCode.length() < 2) {
            return regionCode;
        }
        return regionCode.substring(0, 2) + "0000";
    }

    /** 行政区划代码 → 县级代码（前 6 位）。 */
    public static String countyCode(String regionCode) {
        if (regionCode == null || regionCode.length() < 6) {
            return regionCode;
        }
        return regionCode.substring(0, 6);
    }
}
