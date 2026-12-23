package com.thi.ncpdp.config;

import java.util.Map;

public class FormatLayout {
    private String formatId;
    private String formatName;
    private String version;
    private String charset = "UTF-8";
    private int recordLength;
    private int recordTypeStart = 1;
    private int recordTypeLength = 2;
    private String dataLevelField;
    private String versionField;
    private TrailerReconciliationConfig trailerReconciliation;
    private Map<String, RecordTypeDefinition> recordTypes;

    public String getFormatId() { return formatId; }
    public void setFormatId(String formatId) { this.formatId = formatId; }

    public String getFormatName() { return formatName; }
    public void setFormatName(String formatName) { this.formatName = formatName; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getCharset() { return charset; }
    public void setCharset(String charset) { this.charset = charset; }

    public int getRecordLength() { return recordLength; }
    public void setRecordLength(int recordLength) { this.recordLength = recordLength; }

    public int getRecordTypeStart() { return recordTypeStart; }
    public void setRecordTypeStart(int recordTypeStart) { this.recordTypeStart = recordTypeStart; }

    public int getRecordTypeLength() { return recordTypeLength; }
    public void setRecordTypeLength(int recordTypeLength) { this.recordTypeLength = recordTypeLength; }

    public String getDataLevelField() { return dataLevelField; }
    public void setDataLevelField(String dataLevelField) { this.dataLevelField = dataLevelField; }

    public String getVersionField() { return versionField; }
    public void setVersionField(String versionField) { this.versionField = versionField; }

    public TrailerReconciliationConfig getTrailerReconciliation() { return trailerReconciliation; }
    public void setTrailerReconciliation(TrailerReconciliationConfig trailerReconciliation) { this.trailerReconciliation = trailerReconciliation; }

    public Map<String, RecordTypeDefinition> getRecordTypes() { return recordTypes; }
    public void setRecordTypes(Map<String, RecordTypeDefinition> recordTypes) { this.recordTypes = recordTypes; }
}
