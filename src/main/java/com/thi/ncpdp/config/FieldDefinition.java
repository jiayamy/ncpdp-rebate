package com.thi.ncpdp.config;

import java.util.Map;

public class FieldDefinition {
    private String name;
    private String internalName;
    private String dataClass;
    private String type; // AN, N, DATE, TIME
    private int start;   // 1-based inclusive
    private int end;     // 1-based inclusive
    private int length;
    private int impliedDecimals;
    private boolean signed;
    private Map<String, String> usageByDataLevel;
    private String formatHint;
    private String comment;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getInternalName() { return internalName; }
    public void setInternalName(String internalName) { this.internalName = internalName; }

    public String getDataClass() { return dataClass; }
    public void setDataClass(String dataClass) { this.dataClass = dataClass; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getStart() { return start; }
    public void setStart(int start) { this.start = start; }

    public int getEnd() { return end; }
    public void setEnd(int end) { this.end = end; }

    public int getLength() { return length; }
    public void setLength(int length) { this.length = length; }

    public int getImpliedDecimals() { return impliedDecimals; }
    public void setImpliedDecimals(int impliedDecimals) { this.impliedDecimals = impliedDecimals; }

    public boolean isSigned() { return signed; }
    public void setSigned(boolean signed) { this.signed = signed; }

    public Map<String, String> getUsageByDataLevel() { return usageByDataLevel; }
    public void setUsageByDataLevel(Map<String, String> usageByDataLevel) { this.usageByDataLevel = usageByDataLevel; }

    public String getFormatHint() { return formatHint; }
    public void setFormatHint(String formatHint) { this.formatHint = formatHint; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    /**
     * Returns whether this field is Required ("R") under the given dataLevel (CP/CN/PP/PN).
     * If dataLevel is null/unknown (e.g., HD/TR records or invalid Data Level), returns true
     * only if all defined data levels mark it "R".
     */
    public boolean isRequiredForDataLevel(String dataLevel) {
        if (usageByDataLevel == null || usageByDataLevel.isEmpty()) {
            return false;
        }
        if (dataLevel != null && usageByDataLevel.containsKey(dataLevel)) {
            return "R".equalsIgnoreCase(usageByDataLevel.get(dataLevel));
        }
        return usageByDataLevel.values().stream().allMatch(v -> "R".equalsIgnoreCase(v));
    }

    public boolean isNotApplicableForDataLevel(String dataLevel) {
        if (usageByDataLevel == null || dataLevel == null || !usageByDataLevel.containsKey(dataLevel)) {
            return false;
        }
        return "N/A".equalsIgnoreCase(usageByDataLevel.get(dataLevel));
    }
}
