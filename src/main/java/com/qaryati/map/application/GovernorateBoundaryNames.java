package com.qaryati.map.application;

import java.util.Map;

public final class GovernorateBoundaryNames {

    private GovernorateBoundaryNames() {
    }

    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("PS-JRH", "Jericho and Al-Aghwar"),
            Map.entry("PS-RFH", "Rafah"),
            Map.entry("PS-NGZ", "North Gaza"),
            Map.entry("PS-TKM", "Tulkarm"),
            Map.entry("PS-JEM", "Jerusalem"),
            Map.entry("PS-GZA*", "Gaza"),
            Map.entry("PS-KYS", "Khan Yunis"),
            Map.entry("PS-QQA", "Qalqilya"),
            Map.entry("PS_JEN", "Jenin"),
            Map.entry("PS-DEB", "Deir al-Balah"),
            Map.entry("PS-SLT", "Salfit"),
            Map.entry("PS-HBN", "Hebron"),
            Map.entry("PS-RBH*", "Ramallah and Al-Bireh"),
            Map.entry("PS-TBS", "Tubas"),
            Map.entry("PS-NBS", "Nablus"),
            Map.entry("PS-BTH", "Bethlehem")
    );

    public static String databaseName(String shapeIso) {
        return NAMES.get(shapeIso);
    }
}
