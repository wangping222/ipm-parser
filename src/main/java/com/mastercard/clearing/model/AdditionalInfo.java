package com.mastercard.clearing.model;

/**
 * Record Type 1005 — Additional Member Information (491 chars)
 */
public class AdditionalInfo implements IpmRecord {

    private String rawData;

    public static AdditionalInfo parse(String line) {
        AdditionalInfo a = new AdditionalInfo();
        a.rawData = trim(line, 4, 486);
        return a;
    }

    @Override public String getRecordType() { return "1005"; }
    public String getRawData() { return rawData; }

    private static String trim(String s, int from, int to) {
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return "AdditionalInfo{data=" + rawData + "}";
    }
}
