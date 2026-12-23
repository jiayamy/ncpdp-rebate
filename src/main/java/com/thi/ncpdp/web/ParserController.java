package com.thi.ncpdp.web;

import com.thi.ncpdp.config.FieldDefinition;
import com.thi.ncpdp.config.FormatLayout;
import com.thi.ncpdp.config.LayoutRegistry;
import com.thi.ncpdp.config.RecordTypeDefinition;
import com.thi.ncpdp.model.ParseResult;
import com.thi.ncpdp.model.ParsedRecord;
import com.thi.ncpdp.parser.FlatFileParser;
import com.thi.ncpdp.service.ExportService;
import com.thi.ncpdp.service.ParseResultStore;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ParserController {

    private final LayoutRegistry layoutRegistry;
    private final FlatFileParser parser;
    private final ParseResultStore resultStore;
    private final ExportService exportService;

    public ParserController(
            LayoutRegistry layoutRegistry,
            FlatFileParser parser,
            ParseResultStore resultStore,
            ExportService exportService
    ) {
        this.layoutRegistry = layoutRegistry;
        this.parser = parser;
        this.resultStore = resultStore;
        this.exportService = exportService;
    }

    @GetMapping("/formats")
    public List<Map<String, Object>> listFormats() {
        return layoutRegistry.listLayouts().stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("formatId", l.getFormatId());
            m.put("formatName", l.getFormatName());
            m.put("version", l.getVersion());
            m.put("recordLength", l.getRecordLength());
            m.put("defaultCharset", l.getCharset());
            Map<String, Integer> rtCounts = new LinkedHashMap<>();
            l.getRecordTypes().forEach((k, v) -> rtCounts.put(k, v.getFields().size()));
            m.put("recordTypes", rtCounts);
            return m;
        }).toList();
    }

    @PostMapping(value = "/parse", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> parseFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "formatId", defaultValue = "ncpdp-4.01") String formatId,
            @RequestParam(value = "charset", required = false) String charset
    ) throws IOException {
        FormatLayout layout = layoutRegistry.getLayout(formatId);
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.txt";
        ParseResult result = parser.parse(file.getInputStream(), originalName, layout, charset);
        resultStore.save(result);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("resultId", result.getResultId());
        response.put("fileName", result.getFileName());
        response.put("formatId", result.getFormatId());
        response.put("formatName", result.getFormatName());
        response.put("charset", result.getCharset());
        response.put("totalLines", result.getTotalLines());
        response.put("headerCount", result.getHeaderCount());
        response.put("detailCount", result.getDetailCount());
        response.put("trailerCount", result.getTrailerCount());
        response.put("errorCount", result.getErrorCount());
        response.put("warningCount", result.getWarningCount());
        response.put("grandCalculatedSums", result.getGrandCalculatedSums());
        response.put("batches", result.getBatches());
        response.put("errors", result.getErrors());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/results/{resultId}/details")
    public ResponseEntity<Map<String, Object>> getDetails(
            @PathVariable String resultId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String search
    ) {
        ParseResult result = resultStore.get(resultId);
        List<ParsedRecord> all = result.getDetails();

        if (search != null && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            all = all.stream().filter(r ->
                    r.getFields().values().stream()
                            .anyMatch(v -> v != null && v.toString().toLowerCase().contains(q))
            ).toList();
        }

        int total = all.size();
        int safeSize = Math.max(1, Math.min(size, 500));
        int from = Math.min(page * safeSize, total);
        int to = Math.min(from + safeSize, total);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", page);
        body.put("size", safeSize);
        body.put("totalElements", total);
        body.put("totalPages", (int) Math.ceil((double) total / safeSize));
        body.put("content", all.subList(from, to));

        // Include field metadata for detail table headers
        FormatLayout layout = layoutRegistry.getLayout(result.getFormatId());
        String rt = result.getDetails().isEmpty() ? "UD" : result.getDetails().get(0).getRecordType();
        RecordTypeDefinition def = layout.getRecordTypes().getOrDefault(rt, layout.getRecordTypes().get("UD"));
        body.put("fields", def.getFields().stream()
                .filter(f -> !"Filler".equalsIgnoreCase(f.getName()))
                .map(f -> Map.of(
                        "name", f.getName(),
                        "internalName", f.getInternalName() != null ? f.getInternalName() : "",
                        "type", f.getType()
                )).toList());

        return ResponseEntity.ok(body);
    }

    @GetMapping("/results/{resultId}/export/xlsx")
    public ResponseEntity<byte[]> exportXlsx(@PathVariable String resultId) throws IOException {
        ParseResult result = resultStore.get(resultId);
        FormatLayout layout = layoutRegistry.getLayout(result.getFormatId());
        byte[] bytes = exportService.exportExcel(result, layout);
        String dlName = URLEncoder.encode(stripExt(result.getFileName()) + "_parsed.xlsx", StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + dlName)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @GetMapping("/results/{resultId}/export/csv")
    public void exportCsv(@PathVariable String resultId, HttpServletResponse response) throws IOException {
        ParseResult result = resultStore.get(resultId);
        FormatLayout layout = layoutRegistry.getLayout(result.getFormatId());
        String dlName = URLEncoder.encode(stripExt(result.getFileName()) + "_parsed.csv", StandardCharsets.UTF_8);

        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + dlName);
        exportService.exportCsv(result, layout, response.getOutputStream());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    private String stripExt(String fileName) {
        int idx = fileName.lastIndexOf('.');
        return idx > 0 ? fileName.substring(0, idx) : fileName;
    }
}
