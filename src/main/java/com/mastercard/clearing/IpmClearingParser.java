package com.mastercard.clearing;

import com.mastercard.clearing.model.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser for MasterCard IPM (Integrated Product Messages) Clearing files.
 *
 * <p>This format is a fixed-width flat file where each line is identified by
 * a 4-digit record type prefix. The parser groups related records into
 * {@link ClearingFile.Transaction} objects.
 *
 * <h3>File Format</h3>
 * <pre>
 *  1000  File Header        ( 70 chars)
 *  1001  Clearing Record     (491 chars)  — start of transaction
 *  2001  Financial Summary   (491 chars)
 *  1002  Merchant Info       (491 chars)
 *  1003  Cardholder Info     (491 chars)
 *  1004  Address Info        (491 chars)
 *  1005  Additional Info     (491 chars)
 *  1006  Transaction Detail  (491 chars)
 *  3006  Transaction Trailer (491 chars)  — end of transaction
 *  1014  Adjustment Detail   (491 chars)  — optional, may follow 1006
 *  9999  File Trailer        (108 chars)
 * </pre>
 */
public class IpmClearingParser {

    public ClearingFile parse(File file) throws IOException {
        ClearingFile result = new ClearingFile();
        List<String> lines = readLines(file);

        int idx = 0;

        // Parse header
        if (idx < lines.size()) {
            String line = lines.get(idx);
            if (line.startsWith("1000")) {
                result.setHeader(FileHeader.parse(line));
                idx++;
            }
        }

        // Parse transaction blocks
        while (idx < lines.size()) {
            String line = lines.get(idx);
            String type = lineType(line);

            if ("1001".equals(type)) {
                ClearingFile.Transaction txn = new ClearingFile.Transaction();
                txn.setClearing(ClearingRecord.parse(line));
                idx++;

                // Consume continuation records for this transaction
                while (idx < lines.size()) {
                    String nextLine = lines.get(idx);
                    String nextType = lineType(nextLine);

                    boolean consumed = false;
                    switch (nextType) {
                        case "2001":
                            txn.setFinancialSummary(FinancialSummary.parse(nextLine));
                            idx++; consumed = true; break;
                        case "1002":
                            txn.setMerchant(MerchantInfo.parse(nextLine));
                            idx++; consumed = true; break;
                        case "1003":
                            txn.setCardholder(CardholderInfo.parse(nextLine));
                            idx++; consumed = true; break;
                        case "1004":
                            txn.setAddress(AddressInfo.parse(nextLine));
                            idx++; consumed = true; break;
                        case "1005":
                            txn.setAdditional(AdditionalInfo.parse(nextLine));
                            idx++; consumed = true; break;
                        case "1006":
                            txn.setDetail(TransactionDetail.parse(nextLine));
                            idx++; consumed = true; break;
                        case "1014":
                            txn.setAdjustment(AdjustmentDetail.parse(nextLine));
                            idx++; consumed = true; break;
                        case "3006":
                            txn.setTxTrailer(TransactionTrailer.parse(nextLine));
                            idx++; consumed = true; break;
                        default:
                            break;
                    }
                    if (!consumed) break;

                    // Transaction ends after 3006, unless there is a trailing 1014
                    if ("3006".equals(nextType)) {
                        // Check if next line is a 1014 adjustment belonging to this txn
                        if (idx < lines.size() && lines.get(idx).startsWith("1014")) {
                            continue; // consume the adjustment
                        }
                        break;
                    }
                }
                result.addTransaction(txn);
            } else if ("9999".equals(type)) {
                result.setTrailer(FileTrailer.parse(line));
                idx++;
                break;
            } else {
                // Unknown record, skip
                idx++;
            }
        }

        return result;
    }

    private String lineType(String line) {
        if (line == null || line.length() < 4) return "";
        return line.substring(0, 4);
    }

    private List<String> readLines(File file) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }
}
