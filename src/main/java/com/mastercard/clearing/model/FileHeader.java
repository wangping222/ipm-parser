package com.mastercard.clearing.model;

/**
 * Record Type 1000 — File Header (70 chars)
 *
 * <pre>
 *   0- 12  filler
 *  13- 17  fileId        M-5S0
 *  18- 47  memberName    QBITECH
 *  48- 53  processDate   YYMMDD  e.g. 260401
 *  54- 59  reserved
 *  60- 65  settlementDate YYMMDD  e.g. 260320
 *  66- 69  activityCode  e.g. AC29
 * </pre>
 */
public class FileHeader implements IpmRecord {

    private String fileId;
    private String memberName;
    private String processDate;
    private String settlementDate;
    private String activityCode;

    public static FileHeader parse(String line) {
        FileHeader h = new FileHeader();
        h.fileId = trim(line, 13, 18);
        h.memberName = trim(line, 18, 48);
        h.processDate = trim(line, 48, 54);
        h.settlementDate = trim(line, 60, 66);
        h.activityCode = trim(line, 66, 70);
        return h;
    }

    @Override public String getRecordType() { return "1000"; }
    public String getFileId() { return fileId; }
    public String getMemberName() { return memberName; }
    public String getProcessDate() { return processDate; }
    public String getSettlementDate() { return settlementDate; }
    public String getActivityCode() { return activityCode; }

    private static String trim(String s, int from, int to) {
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("FileHeader{fileId=%s, member=%s, processDate=%s, settlementDate=%s, activity=%s}",
                fileId, memberName, processDate, settlementDate, activityCode);
    }
}
