package com.mastercard.clearing;

import java.io.File;
import java.io.IOException;

/**
 * Demo: parse a MasterCard IPM clearing file and print the result.
 *
 * Usage: java Main <path-to-clearing-file>
 */
public class Main {

    public static void main(String[] args) throws IOException {
        String filePath;
        if (args.length > 0) {
            filePath = args[0];
        } else {
            // Default path for development
            filePath = "M-5S0.M-5S0.AC00029.05192026.02171125";
        }

        File file = new File(filePath);
        if (!file.exists()) {
            System.err.println("File not found: " + filePath);
            System.exit(1);
        }

        IpmClearingParser parser = new IpmClearingParser();
        ClearingFile result = parser.parse(file);

        // Print header
        System.out.println("========== IPM Clearing File ==========");
        System.out.println("Header: " + result.getHeader());
        System.out.println();

        // Print each transaction
        for (int i = 0; i < result.getTransactions().size(); i++) {
            System.out.println("--- Transaction " + (i + 1) + " ---");
            System.out.print(result.getTransactions().get(i).summary());
        }

        // Print trailer
        System.out.println("Trailer: " + result.getTrailer());
        System.out.println("========== Parse Complete ==========");
        System.out.println("Transactions: " + result.getTransactions().size());
        System.out.println("Trailer records: " + (result.getTrailer() != null
                ? result.getTrailer().getTotalRecords() : "N/A"));
    }
}
