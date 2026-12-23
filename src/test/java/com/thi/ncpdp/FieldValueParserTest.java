package com.thi.ncpdp;

import com.thi.ncpdp.config.FieldDefinition;
import com.thi.ncpdp.parser.FieldValueParser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class FieldValueParserTest {

    private FieldDefinition numericField(int decimals, boolean signed) {
        FieldDefinition fd = new FieldDefinition();
        fd.setName("TestNum");
        fd.setType("N");
        fd.setImpliedDecimals(decimals);
        fd.setSigned(signed);
        return fd;
    }

    @Test
    void parsesTrailingSignAndImpliedDecimals() {
        var pos = FieldValueParser.parse("00000003654 ", numericField(2, true));
        assertFalse(pos.hasError());
        assertEquals(0, new BigDecimal("36.54").compareTo((BigDecimal) pos.value()));

        var neg = FieldValueParser.parse("00000003654-", numericField(2, true));
        assertFalse(neg.hasError());
        assertEquals(0, new BigDecimal("-36.54").compareTo((BigDecimal) neg.value()));

        var qty = FieldValueParser.parse("00000000100500 ", numericField(3, true));
        assertFalse(qty.hasError());
        assertEquals(0, new BigDecimal("100.500").compareTo((BigDecimal) qty.value()));

        var unitPrice = FieldValueParser.parse("00000365400 ", numericField(6, true));
        assertFalse(unitPrice.hasError());
        assertEquals(0, new BigDecimal("0.365400").compareTo((BigDecimal) unitPrice.value()));
    }

    @Test
    void parsesCobolSignedOverpunch() {
        // Positive overpunch: '{' (+0), 'A'..'I' (+1..+9)
        var pos0 = FieldValueParser.parse("000000125{", numericField(2, true));
        assertFalse(pos0.hasError());
        assertEquals(0, new BigDecimal("12.50").compareTo((BigDecimal) pos0.value()));

        var pos5 = FieldValueParser.parse("000000125E", numericField(2, true));
        assertFalse(pos5.hasError());
        assertEquals(0, new BigDecimal("12.55").compareTo((BigDecimal) pos5.value()));

        var pos9 = FieldValueParser.parse("000000125I", numericField(2, true));
        assertFalse(pos9.hasError());
        assertEquals(0, new BigDecimal("12.59").compareTo((BigDecimal) pos9.value()));

        // Negative overpunch: '}' (-0), 'J'..'R' (-1..-9)
        var neg0 = FieldValueParser.parse("000000125}", numericField(2, true));
        assertFalse(neg0.hasError());
        assertEquals(0, new BigDecimal("-12.50").compareTo((BigDecimal) neg0.value()));

        var neg1 = FieldValueParser.parse("000000125J", numericField(2, true));
        assertFalse(neg1.hasError());
        assertEquals(0, new BigDecimal("-12.51").compareTo((BigDecimal) neg1.value()));

        var neg9 = FieldValueParser.parse("000000125R", numericField(2, true));
        assertFalse(neg9.hasError());
        assertEquals(0, new BigDecimal("-12.59").compareTo((BigDecimal) neg9.value()));
    }

    @Test
    void rejectsInvalidDatesAndInvalidNumbers() {
        FieldDefinition dateField = new FieldDefinition();
        dateField.setName("Date Of Service");
        dateField.setType("DATE");

        var validDate = FieldValueParser.parse("20260715", dateField);
        assertFalse(validDate.hasError());
        assertEquals("2026-07-15", validDate.value());

        var badCalendarDate = FieldValueParser.parse("20260230", dateField);
        assertTrue(badCalendarDate.hasError());

        var badNumeric = FieldValueParser.parse("00000ABC12 ", numericField(2, true));
        assertTrue(badNumeric.hasError());
    }
}
