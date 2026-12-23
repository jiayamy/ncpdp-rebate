package com.thi.ncpdp.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ParseResult {
    private String resultId;
    private String fileName;
    private String formatId;
    private String formatName;
    private String charset;
    private Instant parsedAt = Instant.now();
    private int totalLines;
    private int headerCount;
    private int detailCount;
    private int trailerCount;
    private long errorCount;
    private long warningCount;
    private Map<String, BigDecimal> grandCalculatedSums = new LinkedHashMap<>();
    private List<BatchSummary> batches = new ArrayList<>();
    private List<ParsedRecord> details = new ArrayList<>();
    private List<ParseError> errors = new ArrayList<>();

    public String getResultId() { return resultId; }
    public void setResultId(String resultId) { this.resultId = resultId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFormatId() { return formatId; }
    public void setFormatId(String formatId) { this.formatId = formatId; }

    public String getFormatName() { return formatName; }
    public void setFormatName(String formatName) { this.formatName = formatName; }

    public String getCharset() { return charset; }
    public void setCharset(String charset) { this.charset = charset; }

    public Instant getParsedAt() { return parsedAt; }
    public void setParsedAt(Instant parsedAt) { this.parsedAt = parsedAt; }

    public int getTotalLines() { return totalLines; }
    public void setTotalLines(int totalLines) { this.totalLines = totalLines; }

    public int getHeaderCount() { return headerCount; }
    public void setHeaderCount(int headerCount) { this.headerCount = headerCount; }

    public int getDetailCount() { return detailCount; }
    public void setDetailCount(int detailCount) { this.detailCount = detailCount; }

    public int getTrailerCount() { return trailerCount; }
    public void setTrailerCount(int trailerCount) { this.trailerCount = trailerCount; }

    public long getErrorCount() { return errorCount; }
    public void setErrorCount(long errorCount) { this.errorCount = errorCount; }

    public long getWarningCount() { return warningCount; }
    public void setWarningCount(long warningCount) { this.warningCount = warningCount; }

    public Map<String, BigDecimal> getGrandCalculatedSums() { return grandCalculatedSums; }
    public void setGrandCalculatedSums(Map<String, BigDecimal> grandCalculatedSums) { this.grandCalculatedSums = grandCalculatedSums; }

    public List<BatchSummary> getBatches() { return batches; }
    public void setBatches(List<BatchSummary> batches) { this.batches = batches; }

    public List<ParsedRecord> getDetails() { return details; }
    public void setDetails(List<ParsedRecord> details) { this.details = details; }

    public List<ParseError> getErrors() { return errors; }
    public void setErrors(List<ParseError> errors) { this.errors = errors; }
}
