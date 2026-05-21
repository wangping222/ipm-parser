package com.mastercard.clearing.model;

/**
 * Record Type 1001 — Clearing / First Presentment Record (491 chars)
 *
 * Core fields extracted from fixed-width positions.
 */
public class ClearingRecord implements IpmRecord {

    // --- positions (0-indexed, from inclusive, to exclusive) ---
    private static final int POS_ICA              =  4;  // len 8
    private static final int POS_BSA_LEVEL        = 26;  // len 5
    private static final int POS_MSG_TYPE         = 40;  // len 5
    private static final int POS_TRAN_CODE        = 54;  // len 2
    private static final int POS_ARN              = 56;  // len 16
    private static final int POS_TRANS_DATE       = 73;  // len 12  YYMMDDHHMMSS
    private static final int POS_SETTLEMENT_DATE  = 85;  // len 6
    private static final int POS_FROM_DATE        = 113; // len 6
    private static final int POS_TO_DATE          = 119; // len 6
    private static final int POS_SE_NUMBER        = 126; // len 17
    private static final int POS_AMOUNT_SIGN      = 171; // len 1
    private static final int POS_SETTLEMENT_AMT   = 172; // len 26
    private static final int POS_CARD_PRESENT     = 198; // len 1
    private static final int POS_PAN              = 199; // len 16
    private static final int POS_CARD_BRAND       = 215; // len 2
    private static final int POS_AUTH_CODE        = 237; // len 8
    private static final int POS_CURRENCY         = 447; // len 3
    private static final int POS_END_TAG          = 486; // len 5

    private String ica;
    private String bsaLevel;
    private String messageType;
    private String tranCode;
    private String arn;
    private String transactionDate;   // YYMMDDHHMMSS
    private String settlementDate;
    private String fromDate;
    private String toDate;
    private String seNumber;
    private String amountSign;        // F=credit D=debit
    private String settlementAmount;  // raw, includes implied decimals
    private String cardPresent;
    private String pan;
    private String cardBrand;
    private String authCode;
    private String currency;
    private String endTag;

    public static ClearingRecord parse(String line) {
        ClearingRecord r = new ClearingRecord();
        r.ica             = sub(line, POS_ICA,             8);
        r.bsaLevel        = sub(line, POS_BSA_LEVEL,       5);
        r.messageType     = sub(line, POS_MSG_TYPE,        5);
        r.tranCode        = sub(line, POS_TRAN_CODE,       2);
        r.arn             = sub(line, POS_ARN,            16);
        r.transactionDate = sub(line, POS_TRANS_DATE,     12);
        r.settlementDate  = sub(line, POS_SETTLEMENT_DATE, 6);
        r.fromDate        = sub(line, POS_FROM_DATE,       6);
        r.toDate          = sub(line, POS_TO_DATE,         6);
        r.seNumber        = sub(line, POS_SE_NUMBER,      17);
        r.amountSign      = sub(line, POS_AMOUNT_SIGN,     1);
        r.settlementAmount = sub(line, POS_SETTLEMENT_AMT, 26);
        r.cardPresent     = sub(line, POS_CARD_PRESENT,    1);
        r.pan             = sub(line, POS_PAN,            16);
        r.cardBrand       = sub(line, POS_CARD_BRAND,      2);
        r.authCode        = sub(line, POS_AUTH_CODE,       8);
        r.currency        = sub(line, POS_CURRENCY,        3);
        r.endTag          = sub(line, POS_END_TAG,         5);
        return r;
    }

    /**
     * Parse the settlement amount. The 26-char field structure is:
     *   12 bytes: settlement amount (right-justified, 3 implied decimal places)
     *   12 bytes: reconciliation amount
     *    2 bytes: filler
     * Example: "000000003510" with 3 implied decimals → 3510 / 1000 = 3.51
     */
    public String getSettlementAmountAsDecimal() {
        if (settlementAmount.length() < 12) return "0.000";
        String amt12 = settlementAmount.substring(0, 12);
        String num = amt12.replaceAll("^0+", "");
        if (num.isEmpty()) return "0.000";
        // 3 implied decimal places
        if (num.length() <= 3) {
            return "0." + String.format("%3s", num).replace(' ', '0');
        }
        int cut = num.length() - 3;
        return num.substring(0, cut) + "." + num.substring(cut);
    }

    /** Sign indicator: F/C = positive, D = negative */
    public boolean isCredit() {
        return "F".equals(amountSign) || "C".equals(amountSign);
    }

    @Override public String getRecordType() { return "1001"; }
    public String getIca() { return ica; }
    public String getBsaLevel() { return bsaLevel; }
    public String getMessageType() { return messageType; }
    public String getTranCode() { return tranCode; }
    public String getArn() { return arn; }
    public String getTransactionDate() { return transactionDate; }
    public String getSettlementDate() { return settlementDate; }
    public String getFromDate() { return fromDate; }
    public String getToDate() { return toDate; }
    public String getSeNumber() { return seNumber; }
    public String getAmountSign() { return amountSign; }
    public String getSettlementAmount() { return settlementAmount; }
    public String getCardPresent() { return cardPresent; }
    public String getPan() { return pan; }
    public String getCardBrand() { return cardBrand; }
    public String getAuthCode() { return authCode; }
    public String getCurrency() { return currency; }
    public String getEndTag() { return endTag; }

    private static String sub(String s, int from, int len) {
        int to = from + len;
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("ClearingRecord{ica=%s, bsa=%s, msg=%s, tranCode=%s, arn=%s, "
                        + "txnDate=%s, settleDate=%s, se=%s, amt=%s%s, pan=%s, brand=%s, auth=%s, currency=%s}",
                ica, bsaLevel, messageType, tranCode, arn,
                transactionDate, settlementDate, seNumber,
                amountSign, getSettlementAmountAsDecimal(),
                maskPan(pan), cardBrand, authCode, currency);
    }

    private static String maskPan(String pan) {
        if (pan == null || pan.length() < 10) return pan;
        return pan.substring(0, 6) + "******" + pan.substring(pan.length() - 4);
    }
}
