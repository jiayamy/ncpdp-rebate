package com.thi.ncpdp.service;

import com.thi.ncpdp.model.ParseResult;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In-memory LRU store keeping the most recent parsed files for pagination and export.
 */
@Service
public class ParseResultStore {
    private static final int MAX_ENTRIES = 20;

    private final Map<String, ParseResult> store = Collections.synchronizedMap(
            new LinkedHashMap<>(MAX_ENTRIES + 1, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, ParseResult> eldest) {
                    return size() > MAX_ENTRIES;
                }
            }
    );

    public void save(ParseResult result) {
        store.put(result.getResultId(), result);
    }

    public ParseResult get(String resultId) {
        ParseResult result = store.get(resultId);
        if (result == null) {
            throw new IllegalArgumentException("解析结果不存在或已过期，请重新上传文件: " + resultId);
        }
        return result;
    }
}
