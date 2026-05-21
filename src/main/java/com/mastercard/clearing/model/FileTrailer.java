package com.mastercard.clearing.model;

/**
 * Record Type 9999 — File Trailer (108 chars)
 *
 * <pre>
 *   0- 12  filler
 *  13- 17  fileId
 *  18- 47  memberName
 *  48- 53  processDate
 *  54- 59  reserved
 *  60- 65  settlementDate
 *  66- 69  activityCode
 *  70- 76  totalRecords    (7)
 *  77- 83  totalLines      (7)
 *  ...
 * </pre>
 */
public class FileTrailer implements IpmRecord {

    private String fileId;
    private String memberName;
    private String processDate;
    private String settlementDate;
    private String activityCode;
    private String totalRecords;
    private String totalLines;

    public static FileTrailer parse(String line) {
        FileTrailer t = new FileTrailer();
        t.fileId         = trim(line, 13, 18);
        t.memberName     = trim(line, 18, 48);
        t.processDate    = trim(line, 48, 54);
        t.settlementDate = trim(line, 60, 66);
        t.activityCode   = trim(line, 66, 70);
        t.totalRecords   = trim(line, 70, 77);
        t.totalLines     = trim(line, 77, 84);
        return t;
    }

    @Override public String getRecordType() { return "9999"; }
    public String getFileId() { return fileId; }
    public String getMemberName() { return memberName; }
    public String getProcessDate() { return processDate; }
    public String getSettlementDate() { return settlementDate; }
    public String getActivityCode() { return activityCode; }
    public String getTotalRecords() { return totalRecords; }
    public String getTotalLines() { return totalLines; }

    private static String trim(String s, int from, int to) {
        if (s.length() < to) return "";
        return s.substring(from, to).trim();
    }

    @Override
    public String toString() {
        return String.format("FileTrailer{fileId=%s, member=%s, totalRecords=%s, totalLines=%s}",
                fileId, memberName, totalRecords, totalLines);
    }
}
