package com.thi.ncpdp.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class BatchSummary {
    private int batchIndex;
    private ParsedRecord header;
    private ParsedRecord trailer;
    private int detailCount;
    private int actualTotalRecordCount;
    private Long trailerRecordCount;
    private boolean recordCountMatched;
    private Map<String, BigDecimal> calculatedSums = new LinkedHashMap<>();
    private Map<String, BigDecimal> trailerSums = new LinkedHashMap<>();
    private Map<String, Boolean> sumMatched = new LinkedHashMap<>();

    public int getBatchIndex() { return batchIndex; }
    public void setBatchIndex(int batchIndex) { this.batchIndex = batchIndex; }

    public ParsedRecord getHeader() { return header; }
    public void setHeader(ParsedRecord header) { this.header = header; }

    public ParsedRecord getTrailer() { return trailer; }
    public void setTrailer(ParsedRecord trailer) { this.trailer = trailer; }

    public int getDetailCount() { return detailCount; }
    public void setDetailCount(int detailCount) { this.detailCount = detailCount; }

    public int getActualTotalRecordCount() { return actualTotalRecordCount; }
    public void setActualTotalRecordCount(int actualTotalRecordCount) { this.actualTotalRecordCount = actualTotalRecordCount; }

    public Long getTrailerRecordCount() { return trailerRecordCount; }
    public void setTrailerRecordCount(Long trailerRecordCount) { this.trailerRecordCount = trailerRecordCount; }

    public boolean isRecordCountMatched() { return recordCountMatched; }
    public void setRecordCountMatched(boolean recordCountMatched) { this.recordCountMatched = recordCountMatched; }

    public Map<String, BigDecimal> getCalculatedSums() { return calculatedSums; }
    public void setCalculatedSums(Map<String, BigDecimal> calculatedSums) { this.calculatedSums = calculatedSums; }

    public Map<String, BigDecimal> getTrailerSums() { return trailerSums; }
    public void setTrailerSums(Map<String, BigDecimal> trailerSums) { this.trailerSums = trailerSums; }

    public Map<String, Boolean> getSumMatched() { return sumMatched; }
    public void setSumMatched(Map<String, Boolean> sumMatched) { this.sumMatched = sumMatched; }
}
