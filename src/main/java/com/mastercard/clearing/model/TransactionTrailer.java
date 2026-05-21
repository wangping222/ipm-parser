package com.mastercard.clearing.model;

/**
 * Record Type 3006 — Transaction Trailer (491 chars)
 *
 * Marks the end of a transaction block (1001-1006 series).
 */
public class TransactionTrailer implements IpmRecord {

    private String rawData;

    public static TransactionTrailer parse(String line) {
        TransactionTrailer t = new TransactionTrailer();
        t.rawData = trim(line, 4, 486);
        return t;
    }

    @Override public String getRecordType() { return "3006"; }
    public String getRawData() { return rawData; }

    private static String trim(String s, int from, int to) {
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return "TransactionTrailer{}";
    }
}
