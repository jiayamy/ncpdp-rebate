package com.thi.ncpdp.model;

public record ParseError(
        int lineNumber,
        String recordType,
        String fieldName,
        String rawValue,
        String severity,
        String message
) {
    public static ParseError error(int lineNumber, String recordType, String fieldName, String rawValue, String message) {
        return new ParseError(lineNumber, recordType, fieldName, rawValue, "ERROR", message);
    }

    public static ParseError warning(int lineNumber, String recordType, String fieldName, String rawValue, String message) {
        return new ParseError(lineNumber, recordType, fieldName, rawValue, "WARNING", message);
    }
}
