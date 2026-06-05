# AI 小说转剧本工具

一个面向小说作者的 AI 辅助剧本创作 MVP。作者输入至少 3 个章节的小说文本，系统调用 DeepSeek 生成结构化剧本 JSON，后端校验后转换为 YAML，前端提供编辑、校验、复制和下载。

## 技术栈

- 前端：Vite + React + TypeScript + Tailwind CSS + Monaco Editor
- 后端：Java 21 + Spring Boot 4 + Maven
- AI 接入：DeepSeek OpenAI-compatible Chat Completions API
- YAML/Schema：Jackson YAML + JSON Schema Validator

## 目录

```text
backend/                     Java Spring Boot 后端
frontend/                    React 前端
docs/SCREENPLAY_YAML_SCHEMA.md
schemas/screenplay.schema.json
```

## 环境变量

```bash
DEEPSEEK_API_KEY=sk-...
DEEPSEEK_BASE_URL=https://api.deepseek.com
DEEPSEEK_MODEL=deepseek-v4-pro
DEEPSEEK_FAST_MODEL=deepseek-v4-flash
AI_REQUEST_TIMEOUT_SECONDS=120
CONVERSION_MAX_PARALLELISM=2
```

## 启动

后端：

```bash
cd backend
mvn spring-boot:run
```

前端：

```bash
cd frontend
npm install
npm run dev
```

前端默认代理 `/api` 到 `http://localhost:8080`。

## API

- `POST /api/conversions`：创建转换任务，章节数必须不少于 3。
- `GET /api/conversions/{id}`：查询任务状态、进度和 YAML 结果。
- `POST /api/validate-yaml`：校验用户编辑后的 YAML。
- `GET /api/schema`：返回当前剧本 JSON Schema。

## DeepSeek 实现要点

后端不会要求模型直接输出 YAML，而是要求 DeepSeek 输出 JSON：

```json
{
  "response_format": {
    "type": "json_object"
  }
}
```

程序对 JSON 做 Schema 校验，必要时发起结构修复调用，最后用 Jackson 转成 YAML。这能降低模型输出格式漂移的风险，也方便前端给出精确字段错误。
