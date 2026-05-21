package com.mastercard.clearing;

import com.mastercard.clearing.model.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Parsed representation of a MasterCard IPM Clearing file.
 *
 * Structure:
 *   FileHeader
 *   Transaction(s) — each spans records 1001→3006 (+ optional 1014 adjustments)
 *   FileTrailer
 */
public class ClearingFile {

    private FileHeader header;
    private List<Transaction> transactions = new ArrayList<>();
    private FileTrailer trailer;

    public FileHeader getHeader() { return header; }
    public void setHeader(FileHeader header) { this.header = header; }
    public List<Transaction> getTransactions() { return transactions; }
    public void addTransaction(Transaction txn) { transactions.add(txn); }
    public FileTrailer getTrailer() { return trailer; }
    public void setTrailer(FileTrailer trailer) { this.trailer = trailer; }

    /**
     * A single clearing transaction, composed of multiple IPM record types.
     */
    public static class Transaction {
        private ClearingRecord clearing;          // 1001
        private FinancialSummary financialSummary; // 2001
        private MerchantInfo merchant;             // 1002
        private CardholderInfo cardholder;          // 1003
        private AddressInfo address;               // 1004
        private AdditionalInfo additional;         // 1005
        private TransactionDetail detail;          // 1006
        private AdjustmentDetail adjustment;       // 1014 (optional)
        private TransactionTrailer txTrailer;     // 3006

        public ClearingRecord getClearing() { return clearing; }
        public void setClearing(ClearingRecord clearing) { this.clearing = clearing; }
        public FinancialSummary getFinancialSummary() { return financialSummary; }
        public void setFinancialSummary(FinancialSummary financialSummary) { this.financialSummary = financialSummary; }
        public MerchantInfo getMerchant() { return merchant; }
        public void setMerchant(MerchantInfo merchant) { this.merchant = merchant; }
        public CardholderInfo getCardholder() { return cardholder; }
        public void setCardholder(CardholderInfo cardholder) { this.cardholder = cardholder; }
        public AddressInfo getAddress() { return address; }
        public void setAddress(AddressInfo address) { this.address = address; }
        public AdditionalInfo getAdditional() { return additional; }
        public void setAdditional(AdditionalInfo additional) { this.additional = additional; }
        public TransactionDetail getDetail() { return detail; }
        public void setDetail(TransactionDetail detail) { this.detail = detail; }
        public AdjustmentDetail getAdjustment() { return adjustment; }
        public void setAdjustment(AdjustmentDetail adjustment) { this.adjustment = adjustment; }
        public TransactionTrailer getTxTrailer() { return txTrailer; }
        public void setTxTrailer(TransactionTrailer txTrailer) { this.txTrailer = txTrailer; }

        /** Human-readable summary of this transaction. */
        public String summary() {
            StringBuilder sb = new StringBuilder();
            if (clearing != null) {
                sb.append(String.format("  ARN: %s | PAN: %s | Card: %s%n",
                        clearing.getArn(), maskPan(clearing.getPan()), clearing.getCardBrand()));
                sb.append(String.format("  Amount: %s%s (sign=%s)%n",
                        clearing.getAmountSign(), clearing.getSettlementAmountAsDecimal(), clearing.getAmountSign()));
                sb.append(String.format("  Txn Date: %s | Settle Date: %s%n",
                        clearing.getTransactionDate(), clearing.getSettlementDate()));
                sb.append(String.format("  Auth Code: %s | Currency: %s%n",
                        clearing.getAuthCode(), clearing.getCurrency()));
            }
            if (merchant != null) {
                sb.append(String.format("  Merchant: %s (%s, %s)%n",
                        merchant.getMerchantName(), merchant.getMerchantCity(), merchant.getMerchantCountry()));
            }
            if (cardholder != null) {
                sb.append(String.format("  Cardholder: %s%n", cardholder.getFullName()));
            }
            if (detail != null) {
                sb.append(String.format("  Detail: %s / %s%n",
                        detail.getProcessingCode(), detail.getTransactionDescription()));
            }
            if (adjustment != null) {
                sb.append(String.format("  Adjustment: %s — %s%n",
                        adjustment.getAdjustmentCode(), adjustment.getAdjustmentAmountAsDecimal()));
            }
            return sb.toString();
        }

        private static String maskPan(String pan) {
            if (pan == null || pan.length() < 10) return pan;
            return pan.substring(0, 6) + "******" + pan.substring(pan.length() - 4);
        }
    }
}
