package com.example.benchforge.service;

import com.example.benchforge.model.PromptParameter;
import com.example.benchforge.model.PromptTemplateMeta;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PromptService {

    private static final String PROMPT_DIRECTORY_PATTERN = "classpath:prompts/*.txt";
    private static final String PROMPT_META_RESOURCE = "classpath:prompts/templates-meta.json";

    // 缓存: key -> 模板内容
    private final Map<String, String> templates = new ConcurrentHashMap<>();
    // 元数据缓存: key -> meta
    private final Map<String, PromptTemplateMeta> templateMeta = new ConcurrentHashMap<>();

    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
    private final ObjectMapper objectMapper;

    public PromptService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void loadTemplates() {
        refreshTemplates();
    }

    /**
     * 手动触发刷新，用于后续扩展后台控制台热加载。
     */
    public synchronized void refreshTemplates() {
        templates.clear();
        templateMeta.clear();
        loadPromptFiles();
        loadPromptMetadata();
    }

    private void loadPromptFiles() {
        try {
            Resource[] resources = resolver.getResources(PROMPT_DIRECTORY_PATTERN);
            for (Resource r : resources) {
                String filename = r.getFilename();
                if (filename == null) {
                    continue;
                }
                String key = filename.contains(".") ? filename.substring(0, filename.lastIndexOf('.')) : filename;
                String content = readResourceAsString(r);
                templates.put(key, content);
            }
        } catch (IOException e) {
            System.err.println("Failed to load prompt templates: " + e.getMessage());
        }
    }

    private void loadPromptMetadata() {
        try {
            Resource resource = resolver.getResource(PROMPT_META_RESOURCE);
            if (!resource.exists()) {
                return;
            }
            List<PromptTemplateMeta> metas = objectMapper.readValue(resource.getInputStream(),
                    new TypeReference<List<PromptTemplateMeta>>() {
                    });
            for (PromptTemplateMeta meta : metas) {
                if (meta == null || meta.key() == null || meta.key().isBlank()) {
                    continue;
                }
                templateMeta.put(meta.key(), meta);
                // meta 中指定 promptFile 时，优先使用 promptFile 的内容覆盖默认内容
                if (meta.promptFile() != null && !meta.promptFile().isBlank()) {
                    String content = loadPromptByName(meta.promptFile());
                    if (content != null) {
                        templates.put(meta.key(), content);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load prompt metadata: " + e.getMessage());
        }
    }

    private String loadPromptByName(String fileName) {
        try {
            Resource resource = resolver.getResource("classpath:prompts/" + fileName);
            if (resource.exists()) {
                return readResourceAsString(resource);
            }
        } catch (IOException e) {
            System.err.println("Failed to load prompt by name " + fileName + ": " + e.getMessage());
        }
        return null;
    }

    private String readResourceAsString(Resource r) throws IOException {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(r.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString().trim();
        }
    }

    private String getTemplateFromCache(String key) {
        return templates.get(key);
    }

    /**
     * 获取并填充提示词
     *
     * @param key        e.g., "LOGIC_TRAP"
     * @param parameters e.g., {"topic": "哲学", "count": "5"}
     * @return 填充完毕的、准备发送给LLM的最终提示词
     */
    public String getFilledPrompt(String key, Map<String, String> parameters) {
        String template = getTemplateFromCache(key);
        if (template == null) {
            throw new IllegalArgumentException("未找到提示模板: " + key);
        }

        Map<String, String> mergedParameters = new HashMap<>();
        PromptTemplateMeta meta = templateMeta.get(key);
        if (meta != null && !CollectionUtils.isEmpty(meta.parameters())) {
            for (PromptParameter parameter : meta.parameters()) {
                if (parameter.defaultValue() != null && !parameter.defaultValue().isBlank()) {
                    mergedParameters.put(parameter.name(), parameter.defaultValue());
                }
            }
        }

        if (parameters != null && !parameters.isEmpty()) {
            mergedParameters.putAll(parameters);
        }

        String resolved = template;
        for (Map.Entry<String, String> entry : mergedParameters.entrySet()) {
            String placeholder = "{" + entry.getKey() + "}";
            String value = entry.getValue() == null ? "" : entry.getValue();
            resolved = resolved.replace(placeholder, value);
        }

        return resolved;
    }

    public Map<String, String> listTemplates() {
        return Map.copyOf(templates);
    }

    public List<PromptTemplateMeta> listTemplateMeta() {
        return new ArrayList<>(templateMeta.values());
    }

    public PromptTemplateMeta getTemplateMeta(String key) {
        return templateMeta.get(key);
    }
}
