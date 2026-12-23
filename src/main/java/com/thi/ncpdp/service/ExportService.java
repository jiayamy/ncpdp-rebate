package com.thi.ncpdp.service;

import com.thi.ncpdp.config.FieldDefinition;
import com.thi.ncpdp.config.FormatLayout;
import com.thi.ncpdp.config.RecordTypeDefinition;
import com.thi.ncpdp.model.ParseError;
import com.thi.ncpdp.model.ParseResult;
import com.thi.ncpdp.model.ParsedRecord;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExportService {

    public byte[] exportExcel(ParseResult result, FormatLayout layout) throws IOException {
        List<FieldDefinition> detailFields = resolveDetailFields(result, layout);

        try (SXSSFWorkbook workbook = new SXSSFWorkbook(200);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Sheet 1: 明细数据
            Sheet detailSheet = workbook.createSheet("明细数据");
            Row headerRow = detailSheet.createRow(0);
            int col = 0;
            createStyledCell(headerRow, col++, "行号", headerStyle);
            createStyledCell(headerRow, col++, "批次", headerStyle);
            for (FieldDefinition fd : detailFields) {
                String title = fd.getInternalName() != null
                        ? fd.getName() + " (" + fd.getInternalName() + ")"
                        : fd.getName();
                createStyledCell(headerRow, col++, title, headerStyle);
            }

            int rowIdx = 1;
            for (ParsedRecord rec : result.getDetails()) {
                Row row = detailSheet.createRow(rowIdx++);
                int c = 0;
                row.createCell(c++).setCellValue(rec.getLineNumber());
                row.createCell(c++).setCellValue(rec.getBatchIndex());
                for (FieldDefinition fd : detailFields) {
                    Object val = rec.getField(fd.getName());
                    Cell cell = row.createCell(c++);
                    if (val instanceof BigDecimal bd) {
                        cell.setCellValue(bd.doubleValue());
                    } else if (val != null) {
                        cell.setCellValue(val.toString());
                    }
                }
            }

            // Sheet 2: 校验错误清单
            Sheet errSheet = workbook.createSheet("校验错误清单");
            Row errHeader = errSheet.createRow(0);
            String[] errCols = {"行号", "级别", "记录类型", "字段名", "原始值", "错误说明"};
            for (int i = 0; i < errCols.length; i++) {
                createStyledCell(errHeader, i, errCols[i], headerStyle);
            }
            int errRowIdx = 1;
            for (ParseError err : result.getErrors()) {
                Row row = errSheet.createRow(errRowIdx++);
                row.createCell(0).setCellValue(err.lineNumber());
                row.createCell(1).setCellValue(err.severity());
                row.createCell(2).setCellValue(err.recordType());
                row.createCell(3).setCellValue(err.fieldName());
                row.createCell(4).setCellValue(err.rawValue() != null ? err.rawValue() : "");
                row.createCell(5).setCellValue(err.message());
            }

            workbook.write(out);
            workbook.dispose();
            return out.toByteArray();
        }
    }

    public void exportCsv(ParseResult result, FormatLayout layout, OutputStream outputStream) throws IOException {
        List<FieldDefinition> detailFields = resolveDetailFields(result, layout);
        // UTF-8 BOM so Excel opens Chinese headers cleanly
        outputStream.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {
            List<String> headers = new ArrayList<>();
            headers.add("LineNumber");
            headers.add("Batch");
            for (FieldDefinition fd : detailFields) {
                headers.add(csvEscape(fd.getName()));
            }
            writer.println(String.join(",", headers));

            for (ParsedRecord rec : result.getDetails()) {
                List<String> cells = new ArrayList<>(detailFields.size() + 2);
                cells.add(String.valueOf(rec.getLineNumber()));
                cells.add(String.valueOf(rec.getBatchIndex()));
                for (FieldDefinition fd : detailFields) {
                    Object val = rec.getField(fd.getName());
                    if (val instanceof BigDecimal bd) {
                        cells.add(bd.toPlainString());
                    } else if (val != null) {
                        cells.add(csvEscape(val.toString()));
                    } else {
                        cells.add("");
                    }
                }
                writer.println(String.join(",", cells));
            }
            writer.flush();
        }
    }

    private List<FieldDefinition> resolveDetailFields(ParseResult result, FormatLayout layout) {
        String rt = result.getDetails().isEmpty() ? "UD" : result.getDetails().get(0).getRecordType();
        RecordTypeDefinition def = layout.getRecordTypes().get(rt);
        if (def == null) {
            def = layout.getRecordTypes().get("UD");
        }
        return def.getFields().stream()
                .filter(f -> !"Filler".equalsIgnoreCase(f.getName()))
                .toList();
    }

    private void createStyledCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private String csvEscape(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
