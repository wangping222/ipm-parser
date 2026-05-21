package com.mastercard.clearing.model;

/**
 * Record Type 1006 — Transaction Financial Detail (491 chars)
 *
 * Contains the transaction-level amounts and processing codes.
 * The amount field at position 64 has format: 6-char count prefix +
 * 13-char billing amount (right-justified, 2 implied decimals) +
 * 12-char settlement amount (right-justified, 2 implied decimals).
 */
public class TransactionDetail implements IpmRecord {

    private static final int POS_PROCESSING_CODE =  11; // len  6
    private static final int POS_TXN_DESC        =  29; // len 35
    private static final int POS_AMOUNT_BLOCK    =  64; // len 32  (6 prefix + 13 billing + 13 settlement)

    private String processingCode;
    private String transactionDescription;
    private String billingAmount;    // first amount (cardholder billed)
    private String settlementAmount; // second amount (interchange settlement)

    public static TransactionDetail parse(String line) {
        TransactionDetail d = new TransactionDetail();
        d.processingCode        = sub(line, POS_PROCESSING_CODE,  6);
        d.transactionDescription = sub(line, POS_TXN_DESC,       35);

        // Amount block: 6 prefix + 13 billing + 13 settlement = 32 chars
        String block = line.length() >= POS_AMOUNT_BLOCK + 32
                ? line.substring(POS_AMOUNT_BLOCK, POS_AMOUNT_BLOCK + 32) : "";
        if (block.length() >= 32) {
            d.billingAmount    = block.substring(6, 19).trim();   // 13 chars
            d.settlementAmount = block.substring(19, 32).trim();   // 13 chars
        }
        return d;
    }

    /** Billing amount with 2 implied decimal places (e.g. "0000000000351" → "3.51") */
    public String getBillingAmountAsDecimal() {
        return parseAmount(billingAmount, 2);
    }

    /** Settlement amount with 2 implied decimal places */
    public String getSettlementAmountAsDecimal() {
        return parseAmount(settlementAmount, 2);
    }

    private static String parseAmount(String raw, int decimals) {
        if (raw == null) return "0.00";
        String num = raw.replaceAll("^0+", "");
        if (num.isEmpty()) return "0.00";
        if (num.length() <= decimals) {
            String fmt = "%" + decimals + "s";
            return "0." + String.format(fmt, num).replace(' ', '0');
        }
        int cut = num.length() - decimals;
        return num.substring(0, cut) + "." + num.substring(cut);
    }

    @Override public String getRecordType() { return "1006"; }
    public String getProcessingCode() { return processingCode; }
    public String getTransactionDescription() { return transactionDescription; }
    public String getBillingAmount() { return billingAmount; }
    public String getSettlementAmount() { return settlementAmount; }

    private static String sub(String s, int from, int len) {
        int to = from + len;
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("TransactionDetail{procCode=%s, desc=%s, billing=%s, settle=%s}",
                processingCode, transactionDescription,
                getBillingAmountAsDecimal(), getSettlementAmountAsDecimal());
    }
}
