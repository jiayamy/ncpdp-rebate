package com.thi.ncpdp.config;

import java.util.List;

public class TrailerReconciliationConfig {
    private String headerRecordType;
    private String trailerRecordType;
    private List<String> detailRecordTypes;
    private String totalRecordCountField;
    private boolean includeHeaderAndTrailerInCount = true;
    private List<SumCheck> sumChecks;

    public static class SumCheck {
        private String detailField;
        private String trailerField;
        private String label;

        public String getDetailField() { return detailField; }
        public void setDetailField(String detailField) { this.detailField = detailField; }

        public String getTrailerField() { return trailerField; }
        public void setTrailerField(String trailerField) { this.trailerField = trailerField; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
    }

    public String getHeaderRecordType() { return headerRecordType; }
    public void setHeaderRecordType(String headerRecordType) { this.headerRecordType = headerRecordType; }

    public String getTrailerRecordType() { return trailerRecordType; }
    public void setTrailerRecordType(String trailerRecordType) { this.trailerRecordType = trailerRecordType; }

    public List<String> getDetailRecordTypes() { return detailRecordTypes; }
    public void setDetailRecordTypes(List<String> detailRecordTypes) { this.detailRecordTypes = detailRecordTypes; }

    public String getTotalRecordCountField() { return totalRecordCountField; }
    public void setTotalRecordCountField(String totalRecordCountField) { this.totalRecordCountField = totalRecordCountField; }

    public boolean isIncludeHeaderAndTrailerInCount() { return includeHeaderAndTrailerInCount; }
    public void setIncludeHeaderAndTrailerInCount(boolean includeHeaderAndTrailerInCount) { this.includeHeaderAndTrailerInCount = includeHeaderAndTrailerInCount; }

    public List<SumCheck> getSumChecks() { return sumChecks; }
    public void setSumChecks(List<SumCheck> sumChecks) { this.sumChecks = sumChecks; }
}
