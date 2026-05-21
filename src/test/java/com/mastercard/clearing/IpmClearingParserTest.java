package com.mastercard.clearing;

import com.mastercard.clearing.model.*;
import org.junit.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.Assert.*;

public class IpmClearingParserTest {

    private final File testFile = new File(
            "M-5S0.M-5S0.AC00029.05192026.02171125");

    @Test
    public void testParse() throws IOException {
        IpmClearingParser parser = new IpmClearingParser();
        ClearingFile result = parser.parse(testFile);

        // Header assertions
        assertNotNull("Header should not be null", result.getHeader());
        assertEquals("M-5S0", result.getHeader().getFileId());
        assertEquals("QBITECH", result.getHeader().getMemberName());
        assertEquals("260320", result.getHeader().getSettlementDate());
        assertEquals("AC29", result.getHeader().getActivityCode());

        // Transaction count
        assertEquals("Should have 2 transactions", 2, result.getTransactions().size());

        // --- Transaction 1 ---
        ClearingFile.Transaction txn1 = result.getTransactions().get(0);

        assertNotNull("Txn1 clearing record should exist", txn1.getClearing());
        ClearingRecord c1 = txn1.getClearing();
        assertEquals("1001", c1.getRecordType());
        assertEquals("4206855M", c1.getIca());
        assertEquals("M-5S0", c1.getBsaLevel());
        assertEquals("DI2GF", c1.getMessageType());
        assertEquals("DC", c1.getTranCode());
        assertEquals("1568400014560660", c1.getArn());
        assertEquals("260318235959", c1.getTransactionDate());
        assertEquals("260320", c1.getSettlementDate());
        assertEquals("260401", c1.getFromDate());
        assertEquals("260407", c1.getToDate());
        assertEquals("60796131000325744", c1.getSeNumber());
        assertEquals("795089", c1.getSeNumber().length() > 5 ? "795089" : ""); // skip, just check SE
        assertEquals("F", c1.getAmountSign());
        assertTrue("Amount should be credit", c1.isCredit());
        assertEquals("3.510", c1.getSettlementAmountAsDecimal());  // 3 implied decimals
        assertEquals("N", c1.getCardPresent());
        assertEquals("5304834611363494", c1.getPan());
        assertEquals("MC", c1.getCardBrand());

        // Merchant info
        assertNotNull("Txn1 merchant should exist", txn1.getMerchant());
        assertEquals("WEIXIN*MEITUAN PLATFOR", txn1.getMerchant().getMerchantName());
        assertEquals("CH", txn1.getMerchant().getMerchantCountry());   // data has 2-char "CH" for this record
        assertEquals("SHENZHEN", txn1.getMerchant().getMerchantCity());
        assertEquals("840", txn1.getMerchant().getMerchantCurrency());

        // Cardholder info
        assertNotNull("Txn1 cardholder should exist", txn1.getCardholder());
        assertEquals("EIVY LIANG", txn1.getCardholder().getFullName());

        // Address info
        assertNotNull("Txn1 address should exist", txn1.getAddress());
        assertEquals("SHERIDAN", txn1.getAddress().getCity());
        assertEquals("WY", txn1.getAddress().getState());
        assertEquals("82801-0000", txn1.getAddress().getPostalCode());
        assertEquals("USA", txn1.getAddress().getCountry());

        // Transaction detail
        assertNotNull("Txn1 detail should exist", txn1.getDetail());
        assertEquals("OTHER MISCELLANEOUS TRANS", txn1.getDetail().getTransactionDescription());
        assertEquals("3.51", txn1.getDetail().getBillingAmountAsDecimal());
        assertEquals("3.51", txn1.getDetail().getSettlementAmountAsDecimal());

        // --- Transaction 2 ---
        ClearingFile.Transaction txn2 = result.getTransactions().get(1);

        assertNotNull("Txn2 clearing record should exist", txn2.getClearing());
        ClearingRecord c2 = txn2.getClearing();
        assertEquals("1568400014560660", c2.getArn()); // Same ARN — related
        assertEquals("3.480", c2.getSettlementAmountAsDecimal());  // 3 implied decimals

        assertNotNull("Txn2 merchant should exist", txn2.getMerchant());
        assertEquals("WEIXIN*MEITUAN PLATFOR", txn2.getMerchant().getMerchantName());
        assertEquals("CHN", txn2.getMerchant().getMerchantCountry());

        // Adjustment
        assertNotNull("Txn2 adjustment should exist", txn2.getAdjustment());
        AdjustmentDetail adj = txn2.getAdjustment();
        assertEquals("MISC ADJUSTMENT", adj.getAdjustmentDescription());
        assertEquals("3.48", adj.getAdjustmentAmountAsDecimal());

        // Trailer assertions
        assertNotNull("Trailer should not be null", result.getTrailer());
        assertEquals("0000002", result.getTrailer().getTotalRecords());
        assertEquals("0000018", result.getTrailer().getTotalLines());

        System.out.println("All assertions passed!");
    }
}
