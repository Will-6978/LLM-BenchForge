# Project structure — BenchForge scaffold

这是为将当前项目迁移/扩展为 LLM BenchForge 而创建的后端占位目录与说明，位于 `src/main/java/com/example/benchforge`。

目录建议（已创建占位文件）：

```
/src/main/java/com/example/benchforge
├── BenchforgeApplication.java
├── config/
│   └── WebClientConfig.java
├── controller/
│   └── GenerationController.java
├── dto/
│   ├── GenerationRequest.java
│   └── QuestionDTO.java
├── model/
│   └── PromptTemplate.java
├── service/
│   ├── PromptService.java
│   ├── LLMService.java
│   └── GenerationService.java
└── util/
    └── FileUtil.java
```

简要说明：
- `BenchforgeApplication.java`：Spring Boot 启动入口。
- `WebClientConfig.java`：集中配置用于调用外部 LLM 服务的 HTTP client。
- `GenerationController.java`：REST 接口示例（`POST /api/generate`）。
- `dto`：API 请求/响应契约（使用 Java 17 record 简化消息对象）。
- `service`：占位业务类，示例包含提示模板管理、LLM 调用与编排服务。

运行 & 本地恢复建议：

1. 后端（项目根）

```powershell
mvn clean install
mvn spring-boot:run
```

2. 前端（`frontend/llmsdemo`）

```powershell
cd frontend/llmsdemo
npm install
npm run dev
```

下一步建议：
- 根据 BenchForge 的 MVP 清单，实现 `LLMService` 的具体适配（OpenAI/Gemini/Claude）。
- 设计并实现持久化（数据库）用于保存 benchmark 任务、结果与提示模板。
- 在前端添加任务创建界面与结果展示视图。
