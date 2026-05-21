package com.mastercard.clearing.model;

/**
 * Record Type 1003 — Cardholder / Member Information (491 chars)
 *
 * Cardholder sample: EIVY LIANG
 */
public class CardholderInfo implements IpmRecord {

    private static final int POS_FIRST_NAME = 11; // len 15
    private static final int POS_LAST_NAME  = 27; // len 15

    private String firstName;
    private String lastName;

    public static CardholderInfo parse(String line) {
        CardholderInfo c = new CardholderInfo();
        c.firstName = sub(line, POS_FIRST_NAME, 15);
        c.lastName  = sub(line, POS_LAST_NAME,  15);
        return c;
    }

    @Override public String getRecordType() { return "1003"; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getFullName() { return firstName + " " + lastName; }

    private static String sub(String s, int from, int len) {
        int to = from + len;
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("CardholderInfo{name=%s %s}", firstName, lastName);
    }
}
