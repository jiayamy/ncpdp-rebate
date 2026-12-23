package com.thi.ncpdp;

import com.thi.ncpdp.config.FormatLayout;
import com.thi.ncpdp.config.LayoutRegistry;
import com.thi.ncpdp.model.ParseResult;
import com.thi.ncpdp.parser.FlatFileParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FlatFileParserTest {

    private static FormatLayout layout401;
    private static FlatFileParser parser;

    @BeforeAll
    static void setUp() {
        LayoutRegistry registry = new LayoutRegistry("classpath*:layouts/*.yaml");
        layout401 = registry.getLayout("ncpdp-4.01");
        parser = new FlatFileParser();
    }

    @Test
    void parsesCleanSampleFileWithZeroErrors() throws Exception {
        Path sample = Path.of("samples/sample-4.01-clean.txt");
        try (InputStream is = Files.newInputStream(sample)) {
            ParseResult result = parser.parse(is, "sample-4.01-clean.txt", layout401, null);

            assertEquals(7, result.getTotalLines());
            assertEquals(1, result.getHeaderCount());
            assertEquals(5, result.getDetailCount());
            assertEquals(1, result.getTrailerCount());
            assertEquals(0, result.getErrorCount(), () -> "Unexpected errors: " + result.getErrors());
            assertEquals(0, result.getWarningCount());

            assertEquals(1, result.getBatches().size());
            var batch = result.getBatches().get(0);
            assertTrue(batch.isRecordCountMatched());
            assertEquals(Boolean.TRUE, batch.getSumMatched().get("Grand Total Quantity"));
            assertEquals(Boolean.TRUE, batch.getSumMatched().get("Grand Total Requested Amount"));
            assertEquals(0, new BigDecimal("401.000").compareTo(result.getGrandCalculatedSums().get("Total Quantity")));
            assertEquals(0, new BigDecimal("93.08").compareTo(result.getGrandCalculatedSums().get("Requested Rebate Amount")));
        }
    }

    @Test
    void detectsErrorsInDemoSampleFile() throws Exception {
        Path sample = Path.of("samples/sample-4.01.txt");
        try (InputStream is = Files.newInputStream(sample)) {
            ParseResult result = parser.parse(is, "sample-4.01.txt", layout401, null);

            assertEquals(7, result.getTotalLines());
            assertEquals(5, result.getDetailCount());
            assertTrue(result.getErrorCount() >= 6, "Should detect date, required, numeric, length, and trailer errors");

            // Line 3: invalid date 20260230
            assertTrue(result.getErrors().stream().anyMatch(e ->
                    e.lineNumber() == 3 && "Date Of Service".equals(e.fieldName())));
            // Line 4: missing required Product/Service ID and Claim Number
            assertTrue(result.getErrors().stream().anyMatch(e ->
                    e.lineNumber() == 4 && "Product/Service ID".equals(e.fieldName())));
            assertTrue(result.getErrors().stream().anyMatch(e ->
                    e.lineNumber() == 4 && "Claim Number".equals(e.fieldName())));
            // Line 5: invalid numeric Requested Rebate Amount
            assertTrue(result.getErrors().stream().anyMatch(e ->
                    e.lineNumber() == 5 && "Requested Rebate Amount".equals(e.fieldName())));
            // Line 6: record length != 800
            assertTrue(result.getErrors().stream().anyMatch(e ->
                    e.lineNumber() == 6 && "Record Length".equals(e.fieldName())));
            // Line 7: TR record count & requested amount mismatch
            assertTrue(result.getErrors().stream().anyMatch(e ->
                    e.lineNumber() == 7 && "Total Record Count".equals(e.fieldName())));
            assertTrue(result.getErrors().stream().anyMatch(e ->
                    e.lineNumber() == 7 && "Grand Total Requested Amount".equals(e.fieldName())));
        }
    }
}
