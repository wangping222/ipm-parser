package com.mastercard.clearing.model;

/**
 * Record Type 2001 — Financial Summary (491 chars)
 *
 * Continuation record linked to a 1001.
 */
public class FinancialSummary implements IpmRecord {

    private String rawData;

    public static FinancialSummary parse(String line) {
        FinancialSummary s = new FinancialSummary();
        s.rawData = trim(line, 4, 486);
        return s;
    }

    @Override public String getRecordType() { return "2001"; }
    public String getRawData() { return rawData; }

    private static String trim(String s, int from, int to) {
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return "FinancialSummary{data=" + (rawData != null ? rawData.substring(0, Math.min(40, rawData.length())) + "..." : "") + "}";
    }
}
