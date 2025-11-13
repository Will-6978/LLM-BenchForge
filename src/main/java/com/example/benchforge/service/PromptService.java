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
    private final Map<String, Map<String, PromptTemplateMeta>> templateMatrix = new ConcurrentHashMap<>();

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
        templateMatrix.clear();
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
                if (meta.trapType() != null && meta.questionFormat() != null) {
                    String trapKey = normalize(meta.trapType());
                    String formatKey = normalize(meta.questionFormat());
                    templateMatrix
                            .computeIfAbsent(trapKey, k -> new ConcurrentHashMap<>())
                            .put(formatKey, meta);
                }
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
     * 获取并填充提示词（通过模板 key）
     *
     * @param key        e.g., "LOGIC_TRAP"
     * @param parameters e.g., {"topic": "哲学", "count": "5"}
     * @return 填充完毕的、准备发送给LLM的最终提示词
     */
    public String getFilledPrompt(String key, Map<String, String> parameters) {
        PromptTemplateMeta meta = templateMeta.get(key);
        return getFilledPrompt(meta, parameters);
    }

    /**
     * 通过陷阱类型与题目格式检索模板并填充提示词。
     *
     * @param trapType       例如 LOGIC_TRAP
     * @param questionFormat 例如 MULTIPLE_CHOICE
     */
    public String getFilledPrompt(String trapType, String questionFormat, Map<String, String> parameters) {
        PromptTemplateMeta meta = getTemplateMeta(trapType, questionFormat);
        return getFilledPrompt(meta, parameters);
    }

    public String getFilledPrompt(PromptTemplateMeta meta, Map<String, String> parameters) {
        if (meta == null) {
            throw new IllegalArgumentException("提示模板元数据为空，无法生成提示词");
        }
        String template = getTemplateFromCache(meta.key());
        if (template == null && meta.promptFile() != null) {
            // fallback: 尝试使用 promptFile 名称
            template = getTemplateFromCache(meta.promptFile());
            if (template == null) {
                template = getTemplateFromCache(stripExtension(meta.promptFile()));
            }
        }
        if (template == null) {
            throw new IllegalArgumentException("未找到提示模板内容: " + meta.key());
        }

        Map<String, String> mergedParameters = new HashMap<>();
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

    public Map<String, Map<String, PromptTemplateMeta>> listTemplateMatrix() {
        Map<String, Map<String, PromptTemplateMeta>> snapshot = new HashMap<>();
        templateMatrix.forEach((trap, formats) -> snapshot.put(trap, Map.copyOf(formats)));
        return snapshot;
    }

    public PromptTemplateMeta getTemplateMeta(String key) {
        return templateMeta.get(key);
    }

    public PromptTemplateMeta getTemplateMeta(String trapType, String questionFormat) {
        if (trapType == null || questionFormat == null) {
            return null;
        }
        Map<String, PromptTemplateMeta> byFormat = templateMatrix.get(normalize(trapType));
        if (byFormat == null) {
            return null;
        }
        return byFormat.get(normalize(questionFormat));
    }

    private String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }

    private String stripExtension(String fileName) {
        if (fileName == null) {
            return null;
        }
        int idx = fileName.lastIndexOf('.');
        return idx > 0 ? fileName.substring(0, idx) : fileName;
    }
}
