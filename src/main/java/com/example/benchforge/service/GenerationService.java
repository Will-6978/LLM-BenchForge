package com.example.benchforge.service;

import com.example.benchforge.dto.GenerationRequest;
import com.example.benchforge.dto.QuestionDTO;
import com.example.benchforge.model.PromptTemplateMeta;
import com.example.benchforge.model.PromptTemplateMeta.OutputSchema;
import com.example.benchforge.util.FileUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class GenerationService {

    private static final Logger log = LoggerFactory.getLogger(GenerationService.class);
    private static final TypeReference<List<QuestionDTO>> QUESTION_LIST_TYPE = new TypeReference<>() {
    };

    private final PromptService promptService;
    private final LLMService llmService;
    private final ObjectMapper objectMapper; // Spring Boot auto-configures Jackson

    public GenerationService(PromptService promptService,
            LLMService llmService,
            ObjectMapper objectMapper) {
        this.promptService = promptService;
        this.llmService = llmService;
        this.objectMapper = objectMapper;
    }

    public List<QuestionDTO> generate(GenerationRequest request) throws JsonProcessingException {
        validateRequest(request);

        PromptTemplateMeta meta = resolveTemplateMeta(request);
        Map<String, String> params = ensureParameters(request, meta);

        // 注入 outputSchema 提示，帮助 LLM 输出规范 JSON
        if (meta != null && meta.outputSchema() != null) {
            OutputSchema schema = meta.outputSchema();
            if (!CollectionUtils.isEmpty(schema.requiredFields())) {
                params.putIfAbsent("required_fields", String.join(", ", schema.requiredFields()));
            }
            if (schema.guidance() != null && !schema.guidance().isBlank()) {
                params.putIfAbsent("schema_guidance", schema.guidance());
            }
        }

        if (request.getContext() != null && !request.getContext().isBlank()) {
            params.putIfAbsent("context", request.getContext());
        }

        // 2. 获取最终提示词
        String finalPrompt = promptService.getFilledPrompt(meta, params);

        // 3. 调用 LLM
        String rawJsonResponse = llmService.getCompletion(request.getModel(), finalPrompt);
        if (rawJsonResponse == null || rawJsonResponse.isBlank()) {
            throw new IllegalStateException("LLM 无返回结果");
        }

        // 4. 反序列化为 QuestionDTO 列表（提示词约束 LLM 返回此结构）
        List<QuestionDTO> questions = parseQuestions(rawJsonResponse);

        enrichQuestions(questions, request, meta);
        return questions;
    }

    public List<QuestionDTO> generateFromFile(MultipartFile file, GenerationRequest request) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }
        String context = FileUtil.readMultipartFile(file);
        if (context == null || context.isBlank()) {
            throw new IllegalArgumentException("未能从文件中提取有效文本内容，请检查文件是否包含可识别的文字信息");
        }
        request.setContext(context);
        return generate(request);
    }

    private void validateRequest(GenerationRequest request) {
        Objects.requireNonNull(request, "GenerationRequest 不能为空");
        if (isBlank(request.getPromptTemplateKey())
                && (isBlank(request.getTrapType()) || isBlank(request.getQuestionFormat()))) {
            throw new IllegalArgumentException("请提供 promptTemplateKey 或同时提供 trapType 与 questionFormat");
        }
    }

    private PromptTemplateMeta resolveTemplateMeta(GenerationRequest request) {
        PromptTemplateMeta meta = null;
        if (!isBlank(request.getPromptTemplateKey())) {
            meta = promptService.getTemplateMeta(request.getPromptTemplateKey());
            if (meta == null) {
                throw new IllegalArgumentException("未找到提示模板: " + request.getPromptTemplateKey());
            }
            if (isBlank(request.getTrapType())) {
                request.setTrapType(meta.trapType());
            }
            if (isBlank(request.getQuestionFormat())) {
                request.setQuestionFormat(meta.questionFormat());
            }
        } else {
            meta = promptService.getTemplateMeta(request.getTrapType(), request.getQuestionFormat());
            if (meta == null) {
                throw new IllegalArgumentException("未找到陷阱类型 " + request.getTrapType()
                        + " 与题目格式 " + request.getQuestionFormat() + " 的提示模板");
            }
            request.setPromptTemplateKey(meta.key());
        }

        // 校验必填参数
        if (meta != null && !CollectionUtils.isEmpty(meta.parameters())) {
            Map<String, String> params = request.getParameters();
            for (var parameter : meta.parameters()) {
                if (parameter.required()) {
                    if (params == null || isBlank(params.get(parameter.name()))) {
                        throw new IllegalArgumentException("缺少必填参数: " + (parameter.label() != null ? parameter.label() : parameter.name()));
                    }
                }
            }
        }

        return meta;
    }

    private Map<String, String> ensureParameters(GenerationRequest request, PromptTemplateMeta meta) {
        Map<String, String> parameters = request.getParameters();
        if (parameters == null) {
            parameters = new HashMap<>();
            request.setParameters(parameters);
        } else {
            parameters = new HashMap<>(parameters); // copy to avoid side effect
            request.setParameters(parameters);
        }
        parameters.put("count", String.valueOf(request.getCount()));
        parameters.putIfAbsent("trap_type", request.getTrapType());
        parameters.putIfAbsent("question_format", request.getQuestionFormat());
        if (meta != null && !CollectionUtils.isEmpty(meta.parameters())) {
            for (var parameter : meta.parameters()) {
                if (!parameters.containsKey(parameter.name()) && parameter.defaultValue() != null) {
                    parameters.put(parameter.name(), parameter.defaultValue());
                }
            }
        }
        return parameters;
    }

    private List<QuestionDTO> parseQuestions(String rawJsonResponse) throws JsonProcessingException {
        try {
            List<QuestionDTO> questions = objectMapper.readValue(rawJsonResponse, QUESTION_LIST_TYPE);
            if (!CollectionUtils.isEmpty(questions)) {
                return questions;
            }
        } catch (JsonProcessingException e) {
            // 尝试处理不同模型返回结构
            return tryParseFromLLMWrap(rawJsonResponse, e);
        }
        return new ArrayList<>();
    }

    private List<QuestionDTO> tryParseFromLLMWrap(String rawJsonResponse, JsonProcessingException originalException)
            throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(rawJsonResponse);

        if (root.isArray()) {
            return objectMapper.convertValue(root, QUESTION_LIST_TYPE);
        }

        // DeepSeek/OpenAI 格式
        if (root.has("choices")) {
            for (JsonNode choice : root.path("choices")) {
                JsonNode messageNode = choice.path("message");
                JsonNode contentNode = messageNode.path("content");
                if (contentNode.isTextual()) {
                    String cleaned = stripCodeBlock(contentNode.asText());
                    try {
                        return objectMapper.readValue(cleaned, QUESTION_LIST_TYPE);
                    } catch (JsonProcessingException ex) {
                        log.warn("无法解析 choice.message.content: {}", ex.getMessage());
                    }
                } else if (contentNode.isArray()) {
                    // 某些模型以数组形式返回 JSON
                    return objectMapper.convertValue(contentNode, QUESTION_LIST_TYPE);
                }
            }
        }

        if (root.has("data")) {
            JsonNode dataNode = root.path("data");
            if (dataNode.isTextual()) {
                return objectMapper.readValue(stripCodeBlock(dataNode.asText()), QUESTION_LIST_TYPE);
            } else if (dataNode.isArray()) {
                return objectMapper.convertValue(dataNode, QUESTION_LIST_TYPE);
            }
        }

        log.error("无法解析 LLM 响应: {}", rawJsonResponse);
        throw originalException;
    }

    private String stripCodeBlock(String content) {
        if (content == null) {
            return null;
        }
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            int firstLineBreak = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstLineBreak >= 0 && lastFence > firstLineBreak) {
                return trimmed.substring(firstLineBreak + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private void enrichQuestions(List<QuestionDTO> questions, GenerationRequest request, PromptTemplateMeta meta) {
        if (CollectionUtils.isEmpty(questions)) {
            throw new IllegalStateException("LLM 返回的题目列表为空");
        }
        for (QuestionDTO q : questions) {
            if (q.getId() == null || q.getId().isBlank()) {
                q.setId(UUID.randomUUID().toString());
            }
            q.setModelUsed(request.getModel());
            q.setCategory(nonBlank(q.getCategory()) ? q.getCategory() : request.getTrapType());
            q.setFormat(nonBlank(q.getFormat()) ? q.getFormat() : request.getQuestionFormat());
            if (q.getExtra() != null && !(q.getExtra() instanceof LinkedHashMap)) {
                q.setExtra(new LinkedHashMap<>(q.getExtra()));
            }
            if (meta != null && q.getExtra() != null && meta.trapType() != null) {
                q.getExtra().putIfAbsent("trapType", meta.trapType());
            }
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean nonBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
