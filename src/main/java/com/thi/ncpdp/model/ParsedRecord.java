package com.thi.ncpdp.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class ParsedRecord {
    private final int lineNumber;
    private final int batchIndex;
    private final String recordType;
    private final Map<String, Object> fields = new LinkedHashMap<>();

    public ParsedRecord(int lineNumber, int batchIndex, String recordType) {
        this.lineNumber = lineNumber;
        this.batchIndex = batchIndex;
        this.recordType = recordType;
    }

    public int getLineNumber() { return lineNumber; }
    public int getBatchIndex() { return batchIndex; }
    public String getRecordType() { return recordType; }
    public Map<String, Object> getFields() { return fields; }

    public void putField(String name, Object value) {
        fields.put(name, value);
    }

    public Object getField(String name) {
        return fields.get(name);
    }
}
