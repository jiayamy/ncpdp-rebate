package com.thi.ncpdp.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class LayoutRegistry {
    private final Map<String, FormatLayout> layouts = new LinkedHashMap<>();
    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    @Value("${ncpdp.layouts-location:classpath*:layouts/*.yaml}")
    private String layoutsLocation;

    public LayoutRegistry() {}

    public LayoutRegistry(String layoutsLocation) {
        this.layoutsLocation = layoutsLocation;
        loadLayouts();
    }

    @PostConstruct
    public void loadLayouts() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources(layoutsLocation);
            for (Resource resource : resources) {
                try (InputStream is = resource.getInputStream()) {
                    FormatLayout layout = yamlMapper.readValue(is, FormatLayout.class);
                    if (layout.getFormatId() != null) {
                        layouts.put(layout.getFormatId(), layout);
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("加载布局配置失败: " + layoutsLocation, e);
        }
    }

    public FormatLayout getLayout(String formatId) {
        FormatLayout layout = layouts.get(formatId);
        if (layout == null) {
            throw new IllegalArgumentException("未找到格式配置: " + formatId);
        }
        return layout;
    }

    public Collection<FormatLayout> listLayouts() {
        return Collections.unmodifiableCollection(layouts.values());
    }
}
