package com.thi.ncpdp.parser;

import com.thi.ncpdp.config.FieldDefinition;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Parses fixed-length field raw strings into typed Java values.
 * Supports:
 *  - AN (trimmed text)
 *  - DATE (strict CCYYMMDD -> YYYY-MM-DD)
 *  - TIME (strict HHMMSS -> HH:mm:ss)
 *  - N (unsigned/signed integer & implied-decimal BigDecimal, supporting both
 *       NCPDP 04.01 trailing sign ' '/'+'/'-' and COBOL signed overpunch '{',A-I / '}',J-R)
 */
public class FieldValueParser {

    private static final DateTimeFormatter STRICT_DATE =
            DateTimeFormatter.ofPattern("uuuuMMdd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter STRICT_TIME =
            DateTimeFormatter.ofPattern("HHmmss").withResolverStyle(ResolverStyle.STRICT);

    public record ParsedFieldResult(Object value, String errorMessage) {
        public boolean hasError() { return errorMessage != null; }
    }

    public static ParsedFieldResult parse(String raw, FieldDefinition def) {
        if (raw == null || raw.isBlank()) {
            return new ParsedFieldResult(null, null);
        }

        String type = def.getType() == null ? "AN" : def.getType().toUpperCase();
        return switch (type) {
            case "AN" -> new ParsedFieldResult(raw.trim(), null);
            case "DATE" -> parseDate(raw);
            case "TIME" -> parseTime(raw);
            case "N" -> parseNumeric(raw, def.getImpliedDecimals(), def.isSigned());
            default -> new ParsedFieldResult(raw.trim(), null);
        };
    }

    public static ParsedFieldResult parseDate(String raw) {
        String trimmed = raw.trim();
        if (trimmed.length() != 8 || !trimmed.chars().allMatch(Character::isDigit)) {
            return new ParsedFieldResult(trimmed, "日期格式错误，应为 8 位 CCYYMMDD，实际值: '" + trimmed + "'");
        }
        try {
            LocalDate date = LocalDate.parse(trimmed, STRICT_DATE);
            return new ParsedFieldResult(date.toString(), null);
        } catch (DateTimeParseException e) {
            return new ParsedFieldResult(trimmed, "无效日期（CCYYMMDD）: '" + trimmed + "'");
        }
    }

    public static ParsedFieldResult parseTime(String raw) {
        String trimmed = raw.trim();
        if (trimmed.length() != 6 || !trimmed.chars().allMatch(Character::isDigit)) {
            return new ParsedFieldResult(trimmed, "时间格式错误，应为 6 位 HHMMSS，实际值: '" + trimmed + "'");
        }
        try {
            LocalTime time = LocalTime.parse(trimmed, STRICT_TIME);
            return new ParsedFieldResult(time.toString(), null);
        } catch (DateTimeParseException e) {
            return new ParsedFieldResult(trimmed, "无效时间（HHMMSS）: '" + trimmed + "'");
        }
    }

    public static ParsedFieldResult parseNumeric(String raw, int impliedDecimals, boolean signedAllowed) {
        // Trim leading/trailing spaces (in NCPDP 04.01, trailing blank 'b' indicates positive)
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return new ParsedFieldResult(null, null);
        }

        boolean negative = false;
        String work = trimmed;

        // 1. Check leading sign
        if (work.startsWith("-")) {
            if (!signedAllowed) {
                return new ParsedFieldResult(trimmed, "无符号数值字段出现负号: '" + trimmed + "'");
            }
            negative = true;
            work = work.substring(1);
        } else if (work.startsWith("+")) {
            work = work.substring(1);
        }

        // 2. Check trailing sign ('-' or '+') per NCPDP 04.01 (999v99- / 999v99b)
        if (work.endsWith("-")) {
            if (!signedAllowed) {
                return new ParsedFieldResult(trimmed, "无符号数值字段出现尾置负号: '" + trimmed + "'");
            }
            negative = true;
            work = work.substring(0, work.length() - 1);
        } else if (work.endsWith("+")) {
            work = work.substring(0, work.length() - 1);
        }

        if (work.isEmpty()) {
            return new ParsedFieldResult(trimmed, "数值字段缺少数字: '" + trimmed + "'");
        }

        // 3. Check COBOL signed overpunch on the last character ('{', A-I positive; '}', J-R negative)
        char last = work.charAt(work.length() - 1);
        int overpunchDigit = decodeOverpunchDigit(last);
        if (overpunchDigit >= 0) {
            boolean isOverpunchNeg = isOverpunchNegative(last);
            if (isOverpunchNeg) {
                negative = true;
            }
            work = work.substring(0, work.length() - 1) + (char) ('0' + overpunchDigit);
        }

        // 4. Validate digits (allow optional single decimal point if explicit)
        boolean hasExplicitDot = work.indexOf('.') >= 0;
        if (hasExplicitDot) {
            try {
                BigDecimal bd = new BigDecimal(work);
                return new ParsedFieldResult(negative ? bd.negate() : bd, null);
            } catch (NumberFormatException e) {
                return new ParsedFieldResult(trimmed, "数值格式无效: '" + trimmed + "'");
            }
        }

        if (!work.chars().allMatch(Character::isDigit)) {
            return new ParsedFieldResult(trimmed, "数值字段包含非法字符: '" + trimmed + "'");
        }

        try {
            BigDecimal bd = new BigDecimal(work);
            if (impliedDecimals > 0) {
                bd = bd.movePointLeft(impliedDecimals);
            }
            if (negative && bd.compareTo(BigDecimal.ZERO) != 0) {
                bd = bd.negate();
            }
            return new ParsedFieldResult(bd, null);
        } catch (NumberFormatException e) {
            return new ParsedFieldResult(trimmed, "数值解析失败: '" + trimmed + "'");
        }
    }

    private static int decodeOverpunchDigit(char c) {
        if (c == '{' || c == '}') return 0;
        if (c >= 'A' && c <= 'I') return (c - 'A') + 1;
        if (c >= 'J' && c <= 'R') return (c - 'J') + 1;
        return -1;
    }

    private static boolean isOverpunchNegative(char c) {
        return c == '}' || (c >= 'J' && c <= 'R');
    }
}
