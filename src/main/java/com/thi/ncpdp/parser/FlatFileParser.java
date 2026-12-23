package com.thi.ncpdp.parser;

import com.thi.ncpdp.config.FieldDefinition;
import com.thi.ncpdp.config.FormatLayout;
import com.thi.ncpdp.config.RecordTypeDefinition;
import com.thi.ncpdp.config.TrailerReconciliationConfig;
import com.thi.ncpdp.model.BatchSummary;
import com.thi.ncpdp.model.ParseError;
import com.thi.ncpdp.model.ParseResult;
import com.thi.ncpdp.model.ParsedRecord;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Generic, config-driven streaming line-by-line fixed-length flat file parser.
 * Adding NCPDP 7.01, 00.05, or custom PBM layouts only requires adding a YAML config.
 */
@Service
public class FlatFileParser {

    public ParseResult parse(InputStream inputStream, String fileName, FormatLayout layout, String charsetOverride) throws IOException {
        String charsetName = (charsetOverride != null && !charsetOverride.isBlank())
                ? charsetOverride.trim()
                : layout.getCharset();
        Charset charset = Charset.forName(charsetName);

        ParseResult result = new ParseResult();
        result.setResultId(UUID.randomUUID().toString());
        result.setFileName(fileName);
        result.setFormatId(layout.getFormatId());
        result.setFormatName(layout.getFormatName());
        result.setCharset(charset.name());

        TrailerReconciliationConfig recon = layout.getTrailerReconciliation();
        String headerType = recon != null ? recon.getHeaderRecordType() : "HD";
        String trailerType = recon != null ? recon.getTrailerRecordType() : "TR";
        List<String> detailTypes = recon != null && recon.getDetailRecordTypes() != null
                ? recon.getDetailRecordTypes() : List.of("UD", "US");

        // Initialize grand sums
        if (recon != null && recon.getSumChecks() != null) {
            for (TrailerReconciliationConfig.SumCheck sc : recon.getSumChecks()) {
                result.getGrandCalculatedSums().put(sc.getDetailField(), BigDecimal.ZERO);
            }
        }

        BatchSummary currentBatch = null;
        int batchIndex = 0;
        int lineNumber = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, charset))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isEmpty()) {
                    result.getErrors().add(ParseError.warning(
                            lineNumber, "?", "-", "", "跳过空行（定长文件不应包含空行）"));
                    continue;
                }

                // Extract record type
                int rtStart = layout.getRecordTypeStart() - 1;
                int rtEnd = Math.min(line.length(), rtStart + layout.getRecordTypeLength());
                String recordType = line.length() > rtStart ? line.substring(rtStart, rtEnd).trim() : "";

                RecordTypeDefinition rtDef = layout.getRecordTypes().get(recordType);
                if (rtDef == null) {
                    result.getErrors().add(ParseError.error(
                            lineNumber, recordType.isEmpty() ? "?" : recordType, "Record Type", recordType,
                            "未知记录类型 '" + recordType + "'，支持的类型: " + layout.getRecordTypes().keySet()));
                    continue;
                }

                // Record length check
                if (layout.getRecordLength() > 0 && line.length() != layout.getRecordLength()) {
                    result.getErrors().add(ParseError.error(
                            lineNumber, recordType, "Record Length", String.valueOf(line.length()),
                            "记录长度不符：期望 " + layout.getRecordLength() + " 字符，实际 " + line.length() + " 字符"));
                }

                // Determine batch context
                if (recordType.equals(headerType)) {
                    if (currentBatch != null && currentBatch.getTrailer() == null) {
                        result.getErrors().add(ParseError.error(
                                lineNumber, recordType, "Record Type", recordType,
                                "上一个批次（第 " + currentBatch.getBatchIndex() + " 批）缺少文件尾记录 (" + trailerType + ")"));
                    }
                    batchIndex++;
                    currentBatch = new BatchSummary();
                    currentBatch.setBatchIndex(batchIndex);
                    initBatchSums(currentBatch, recon);
                    result.getBatches().add(currentBatch);
                    result.setHeaderCount(result.getHeaderCount() + 1);
                } else if (detailTypes.contains(recordType)) {
                    if (currentBatch == null) {
                        batchIndex++;
                        currentBatch = new BatchSummary();
                        currentBatch.setBatchIndex(batchIndex);
                        initBatchSums(currentBatch, recon);
                        result.getBatches().add(currentBatch);
                        result.getErrors().add(ParseError.error(
                                lineNumber, recordType, "Record Type", recordType,
                                "明细记录前缺少文件头记录 (" + headerType + ")"));
                    }
                    result.setDetailCount(result.getDetailCount() + 1);
                } else if (recordType.equals(trailerType)) {
                    if (currentBatch == null) {
                        batchIndex++;
                        currentBatch = new BatchSummary();
                        currentBatch.setBatchIndex(batchIndex);
                        initBatchSums(currentBatch, recon);
                        result.getBatches().add(currentBatch);
                        result.getErrors().add(ParseError.error(
                                lineNumber, recordType, "Record Type", recordType,
                                "文件尾记录前缺少文件头记录 (" + headerType + ")"));
                    }
                    result.setTrailerCount(result.getTrailerCount() + 1);
                }

                // Parse fields of this record
                ParsedRecord record = parseRecord(line, lineNumber, batchIndex, recordType, rtDef, layout, result.getErrors());

                // Attach to batch & accumulate sums
                if (recordType.equals(headerType)) {
                    currentBatch.setHeader(record);
                } else if (detailTypes.contains(recordType)) {
                    result.getDetails().add(record);
                    currentBatch.setDetailCount(currentBatch.getDetailCount() + 1);
                    accumulateSums(record, currentBatch, result, recon);
                } else if (recordType.equals(trailerType)) {
                    currentBatch.setTrailer(record);
                    reconcileBatch(currentBatch, record, lineNumber, recon, result.getErrors());
                    currentBatch = null; // Batch closed
                }
            }
        }

        // Check unclosed batch or missing HD/TR at EOF
        if (result.getHeaderCount() == 0) {
            result.getErrors().add(ParseError.error(
                    0, headerType, "Record Type", "", "文件中未找到文件头记录 (" + headerType + ")"));
        }
        if (currentBatch != null && currentBatch.getTrailer() == null) {
            result.getErrors().add(ParseError.error(
                    lineNumber, trailerType, "Record Type", "",
                    "第 " + currentBatch.getBatchIndex() + " 批缺少文件尾记录 (" + trailerType + ")"));
        }

        result.setTotalLines(lineNumber);
        result.setErrorCount(result.getErrors().stream().filter(e -> "ERROR".equals(e.severity())).count());
        result.setWarningCount(result.getErrors().stream().filter(e -> "WARNING".equals(e.severity())).count());
        return result;
    }

    private ParsedRecord parseRecord(
            String line,
            int lineNumber,
            int batchIndex,
            String recordType,
            RecordTypeDefinition rtDef,
            FormatLayout layout,
            List<ParseError> errors
    ) {
        ParsedRecord record = new ParsedRecord(lineNumber, batchIndex, recordType);

        // Pre-read Data Level (for CP/CN/PP/PN field usage rules on detail records)
        String dataLevel = null;
        if (layout.getDataLevelField() != null) {
            for (FieldDefinition fd : rtDef.getFields()) {
                if (fd.getName().equals(layout.getDataLevelField())) {
                    String rawDl = safeSlice(line, fd.getStart(), fd.getEnd());
                    dataLevel = rawDl.trim().toUpperCase();
                    if (!dataLevel.isEmpty() && !List.of("CP", "CN", "PP", "PN").contains(dataLevel)) {
                        errors.add(ParseError.warning(
                                lineNumber, recordType, fd.getName(), dataLevel,
                                "Data Level 值 '" + dataLevel + "' 不在标准集合 (CP/CN/PP/PN) 内，按通用必填规则校验"));
                        dataLevel = null;
                    }
                    break;
                }
            }
        }

        for (FieldDefinition fd : rtDef.getFields()) {
            String raw = safeSlice(line, fd.getStart(), fd.getEnd());
            boolean isBlank = raw.isBlank();

            if (isBlank) {
                if (fd.isRequiredForDataLevel(dataLevel)) {
                    String dlHint = dataLevel != null ? "（Data Level=" + dataLevel + "）" : "";
                    errors.add(ParseError.error(
                            lineNumber, recordType, fd.getName(), "",
                            "必填字段缺失" + dlHint));
                }
                record.putField(fd.getName(), null);
                continue;
            }

            FieldValueParser.ParsedFieldResult parsed = FieldValueParser.parse(raw, fd);
            if (parsed.hasError()) {
                errors.add(ParseError.error(
                        lineNumber, recordType, fd.getName(), raw.trim(), parsed.errorMessage()));
            }
            record.putField(fd.getName(), parsed.value());

            // Check version field if configured
            if (layout.getVersionField() != null
                    && fd.getName().equals(layout.getVersionField())
                    && layout.getVersion() != null
                    && parsed.value() != null
                    && !layout.getVersion().equals(parsed.value().toString())) {
                errors.add(ParseError.warning(
                        lineNumber, recordType, fd.getName(), parsed.value().toString(),
                        "版本号与当前布局不一致：期望 '" + layout.getVersion() + "'，实际 '" + parsed.value() + "'"));
            }
        }

        return record;
    }

    private void initBatchSums(BatchSummary batch, TrailerReconciliationConfig recon) {
        if (recon != null && recon.getSumChecks() != null) {
            for (TrailerReconciliationConfig.SumCheck sc : recon.getSumChecks()) {
                batch.getCalculatedSums().put(sc.getDetailField(), BigDecimal.ZERO);
            }
        }
    }

    private void accumulateSums(ParsedRecord detail, BatchSummary batch, ParseResult result, TrailerReconciliationConfig recon) {
        if (recon == null || recon.getSumChecks() == null) return;
        for (TrailerReconciliationConfig.SumCheck sc : recon.getSumChecks()) {
            Object val = detail.getField(sc.getDetailField());
            if (val instanceof BigDecimal bd) {
                batch.getCalculatedSums().merge(sc.getDetailField(), bd, BigDecimal::add);
                result.getGrandCalculatedSums().merge(sc.getDetailField(), bd, BigDecimal::add);
            }
        }
    }

    private void reconcileBatch(
            BatchSummary batch,
            ParsedRecord trailer,
            int trailerLineNumber,
            TrailerReconciliationConfig recon,
            List<ParseError> errors
    ) {
        if (recon == null) return;

        int actualCount = batch.getDetailCount()
                + (recon.isIncludeHeaderAndTrailerInCount()
                ? (batch.getHeader() != null ? 1 : 0) + 1
                : 0);
        batch.setActualTotalRecordCount(actualCount);

        Object trCountObj = trailer.getField(recon.getTotalRecordCountField());
        if (trCountObj instanceof BigDecimal bd) {
            long trCount = bd.longValue();
            batch.setTrailerRecordCount(trCount);
            boolean matched = (trCount == actualCount);
            batch.setRecordCountMatched(matched);
            if (!matched) {
                errors.add(ParseError.error(
                        trailerLineNumber, trailer.getRecordType(), recon.getTotalRecordCountField(),
                        String.valueOf(trCount),
                        "文件尾总记录数核对不一致：TR 申报 " + trCount + " 条，实际解析 " + actualCount
                                + " 条（含 HD/TR 与 " + batch.getDetailCount() + " 条明细）"));
            }
        } else {
            batch.setRecordCountMatched(false);
        }

        if (recon.getSumChecks() != null) {
            for (TrailerReconciliationConfig.SumCheck sc : recon.getSumChecks()) {
                BigDecimal calc = batch.getCalculatedSums().getOrDefault(sc.getDetailField(), BigDecimal.ZERO);
                Object trValObj = trailer.getField(sc.getTrailerField());
                BigDecimal trVal = (trValObj instanceof BigDecimal bd) ? bd : null;
                batch.getTrailerSums().put(sc.getTrailerField(), trVal);

                if (trVal == null) {
                    if (calc.compareTo(BigDecimal.ZERO) != 0) {
                        batch.getSumMatched().put(sc.getTrailerField(), false);
                        errors.add(ParseError.error(
                                trailerLineNumber, trailer.getRecordType(), sc.getTrailerField(), "",
                                sc.getLabel() + " 核对失败：明细汇总为 " + calc.toPlainString() + "，但文件尾未填写合计"));
                    } else {
                        batch.getSumMatched().put(sc.getTrailerField(), true);
                    }
                } else {
                    boolean matched = calc.compareTo(trVal) == 0;
                    batch.getSumMatched().put(sc.getTrailerField(), matched);
                    if (!matched) {
                        errors.add(ParseError.error(
                                trailerLineNumber, trailer.getRecordType(), sc.getTrailerField(),
                                trVal.toPlainString(),
                                sc.getLabel() + " 核对不一致：TR 申报 " + trVal.toPlainString()
                                        + "，明细汇总实际为 " + calc.toPlainString()));
                    }
                }
            }
        }
    }

    private String safeSlice(String line, int start1Based, int end1Based) {
        int startIdx = start1Based - 1;
        if (startIdx >= line.length()) {
            return "";
        }
        int endIdx = Math.min(line.length(), end1Based);
        return line.substring(startIdx, endIdx);
    }
}
