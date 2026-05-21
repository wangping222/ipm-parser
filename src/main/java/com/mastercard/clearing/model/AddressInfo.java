package com.mastercard.clearing.model;

/**
 * Record Type 1004 — Address Information (491 chars)
 *
 * Sample: 30 N GOULD ST, STE N, SHERIDAN, WY 82801-0000 USA
 * This appears to be the cardholder's billing address.
 */
public class AddressInfo implements IpmRecord {

    private static final int POS_ADDRESS_LINE =  11; // len 80
    private static final int POS_CITY         =  91; // len 30
    private static final int POS_STATE        = 121; // len  2
    private static final int POS_POSTAL       = 124; // len 10
    private static final int POS_COUNTRY      = 134; // len  3

    private String addressLine;
    private String city;
    private String state;
    private String postalCode;
    private String country;

    public static AddressInfo parse(String line) {
        AddressInfo a = new AddressInfo();
        a.addressLine = sub(line, POS_ADDRESS_LINE, 80);
        a.city        = sub(line, POS_CITY,        30);
        a.state       = sub(line, POS_STATE,        2);
        a.postalCode  = sub(line, POS_POSTAL,      10);
        a.country     = sub(line, POS_COUNTRY,      3);
        return a;
    }

    @Override public String getRecordType() { return "1004"; }
    public String getAddressLine() { return addressLine; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getPostalCode() { return postalCode; }
    public String getCountry() { return country; }

    private static String sub(String s, int from, int len) {
        int to = from + len;
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("AddressInfo{addr=%s, city=%s, state=%s, postal=%s, country=%s}",
                addressLine, city, state, postalCode, country);
    }
}
