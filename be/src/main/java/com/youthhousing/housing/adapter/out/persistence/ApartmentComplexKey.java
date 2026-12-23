package com.youthhousing.housing.adapter.out.persistence;

import java.util.Locale;

/** 아파트 거래에서 단지 식별자와 정규화 주소 질의를 일관되게 생성합니다. */
public final class ApartmentComplexKey {
    private ApartmentComplexKey() {}

    public static String build(String sggCode, String umdName, String aptName, String jibun) {
        String sgg = normalize(sggCode);
        String umd = normalize(umdName);
        String apt = normalize(aptName);
        String parcel = normalize(jibun);
        return sgg + ":" + umd + ":" + apt + ":" + parcel;
    }

    public static String buildAddressQuery(
        String sidoName,
        String sigunguName,
        String umdName,
        String jibun,
        String aptName) {
        StringBuilder sb = new StringBuilder();
        appendPart(sb, sidoName);
        appendPart(sb, sigunguName);
        appendPart(sb, umdName);
        appendPart(sb, jibun);
        if (jibun == null || jibun.isBlank()) {
            appendPart(sb, aptName);
        }
        return sb.toString().strip();
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static void appendPart(StringBuilder sb, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (!sb.isEmpty()) {
            sb.append(' ');
        }
        sb.append(value.strip());
    }
}
