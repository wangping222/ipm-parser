package com.mastercard.clearing.model;

/**
 * Record Type 1002 — Merchant / Acceptor Information (491 chars)
 *
 * Merchants observed in sample: WEIXIN*MEITUAN PLATFOR (WeChat / Meituan)
 */
public class MerchantInfo implements IpmRecord {

    private static final int POS_MERCHANT_NAME     =  57; // len 30
    private static final int POS_MERCHANT_ADDRESS  =  87; // len 80
    private static final int POS_MERCHANT_CITY     = 167; // len 15
    private static final int POS_MERCHANT_POSTAL   = 182; // len 10
    private static final int POS_MERCHANT_COUNTRY  = 192; // len  3
    private static final int POS_MERCHANT_CURRENCY = 205; // len  3

    private String merchantName;
    private String merchantAddress;
    private String merchantCity;
    private String merchantPostalCode;
    private String merchantCountry;
    private String merchantCurrency;

    public static MerchantInfo parse(String line) {
        MerchantInfo m = new MerchantInfo();
        m.merchantName        = sub(line, POS_MERCHANT_NAME,     30);
        m.merchantAddress     = sub(line, POS_MERCHANT_ADDRESS,  80);
        m.merchantCity        = sub(line, POS_MERCHANT_CITY,     15);
        m.merchantPostalCode  = sub(line, POS_MERCHANT_POSTAL,   10);
        m.merchantCountry     = sub(line, POS_MERCHANT_COUNTRY,   3);
        m.merchantCurrency    = sub(line, POS_MERCHANT_CURRENCY,  3);
        return m;
    }

    @Override public String getRecordType() { return "1002"; }
    public String getMerchantName() { return merchantName; }
    public String getMerchantAddress() { return merchantAddress; }
    public String getMerchantCity() { return merchantCity; }
    public String getMerchantPostalCode() { return merchantPostalCode; }
    public String getMerchantCountry() { return merchantCountry; }
    public String getMerchantCurrency() { return merchantCurrency; }

    private static String sub(String s, int from, int len) {
        int to = from + len;
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("MerchantInfo{name=%s, city=%s, country=%s, currency=%s}",
                merchantName, merchantCity, merchantCountry, merchantCurrency);
    }
}
