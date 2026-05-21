package com.mastercard.clearing.model;

/**
 * Record Type 1014 — Adjustment Detail (491 chars)
 *
 * Appears when there are fee adjustments, reversals, or corrections.
 * Sample: "MISC ADJUSTMENT" for $3.48
 */
public class AdjustmentDetail implements IpmRecord {

    private static final int POS_ADJ_CODE     = 11; // len  5
    private static final int POS_ADJ_DESC     = 28; // len 35
    private static final int POS_ADJ_AMOUNT   = 63; // len 26

    private String adjustmentCode;
    private String adjustmentDescription;
    private String adjustmentAmount;

    public static AdjustmentDetail parse(String line) {
        AdjustmentDetail a = new AdjustmentDetail();
        a.adjustmentCode        = sub(line, POS_ADJ_CODE,    5);
        a.adjustmentDescription = sub(line, POS_ADJ_DESC,   35);
        a.adjustmentAmount      = sub(line, POS_ADJ_AMOUNT, 26);
        return a;
    }

    @Override public String getRecordType() { return "1014"; }
    public String getAdjustmentCode() { return adjustmentCode; }
    public String getAdjustmentDescription() { return adjustmentDescription; }
    public String getAdjustmentAmount() { return adjustmentAmount; }

    /**
     * Parse adjustment amount. Format: 6-char prefix (e.g. "000001") +
     * right-justified amount with 2 implied decimal places.
     * Example: "000001000000000000348" → 348 / 100 = 3.48
     */
    public String getAdjustmentAmountAsDecimal() {
        // Skip the 6-char count prefix, then parse remaining as amount
        String body = adjustmentAmount.length() >= 6
                ? adjustmentAmount.substring(6).trim() : adjustmentAmount.trim();
        // body is right-justified, e.g. "000000000000348"
        String num = body.replaceAll("^0+", "");
        if (num.isEmpty()) return "0.00";
        if (num.length() <= 2) {
            return "0." + String.format("%2s", num).replace(' ', '0');
        }
        int cut = num.length() - 2;
        return num.substring(0, cut) + "." + num.substring(cut);
    }

    private static String sub(String s, int from, int len) {
        int to = from + len;
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("AdjustmentDetail{code=%s, desc=%s, amt=%s}",
                adjustmentCode, adjustmentDescription, getAdjustmentAmountAsDecimal());
    }
}
