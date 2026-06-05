# 剧本 YAML Schema 设计说明

本文档定义 AI 小说转剧本工具输出的 YAML 结构。系统内部先要求 DeepSeek 输出 JSON，再用同一份 JSON Schema 校验，最后序列化为 YAML，确保结果既方便作者编辑，也能被程序稳定处理。

## 设计目标

1. 可编辑：作者可以直接修改 YAML，不需要理解复杂数据库结构。
2. 可追溯：每个场景和章节来源绑定，便于回到原小说核对。
3. 可校验：固定字段和枚举值让前端能指出具体错误路径。
4. 可扩展：通过 `schema_version` 支持未来导出 PDF、FDX 或分集剧本。
5. 可控 AI 不确定性：用 `quality_report` 明确记录模型假设、遗漏和需要作者确认的问题。

## 顶层结构

```yaml
schema_version: 1.0.0
metadata: {}
source: {}
characters: []
locations: []
structure: {}
scenes: []
continuity: {}
quality_report: {}
```

## 字段定义

### `schema_version`

当前固定为 `1.0.0`。剧本工具未来调整字段时，可以通过版本号迁移旧文件。

### `metadata`

描述作品级信息。

```yaml
metadata:
  title: 雾港来信
  author: ""
  language: zh-CN
  genre: 悬疑
  adaptation_style: 影视剧本初稿
  logline: 一名年轻记者追查旧信，引出被港口掩埋多年的真相。
  themes:
    - 记忆
    - 选择
```

设计原因：标题、类型、风格和主题会影响 AI 的压缩与改编策略，也方便后续在作品列表中检索。

### `source`

记录输入章节与摘要。

```yaml
source:
  chapter_count: 3
  chapters:
    - chapter_id: ch_001
      title: 第一章 雾起
      summary: 主角抵达港口，收到一封没有署名的旧信。
      source_range: 输入章节 1
```

设计原因：剧本初稿不是孤立文本，作者需要知道某一场戏来自哪些章节。`chapter_id` 用稳定 ID，而不是章节标题，避免标题改名后引用失效。

### `characters`

统一角色库。

```yaml
characters:
  - character_id: char_lin
    name: 林夏
    aliases: [小林]
    dramatic_function: 主角
    goal: 查明旧信来源
    voice: 说话简短，习惯追问细节
    relationships:
      - target_character_id: char_zhou
        relationship: 旧案知情者
```

设计原因：长小说改编常见问题是角色前后不一致。角色 ID 能让对白、场景、关系都指向同一个人物。

### `locations`

统一地点库。

```yaml
locations:
  - location_id: loc_port
    name: 雾港码头
    type: 外景
    visual_description: 海雾厚重，旧仓库灯光昏黄。
```

设计原因：地点独立出来，便于控制视觉连续性，也方便未来按场景成本或拍摄地点统计。

### `structure`

剧作结构，当前以幕和场景 ID 列表表达。

```yaml
structure:
  acts:
    - act_id: act_1
      title: 进入谜团
      purpose: 建立主角目标和旧信悬念
      scene_ids: [sc_001, sc_002]
```

设计原因：结构层不直接塞剧本文本，而是引用场景 ID，便于拖拽重排或扩展为分集结构。

### `scenes`

核心剧本内容。

```yaml
scenes:
  - scene_id: sc_001
    title: 雾中的旧信
    source_chapter_ids: [ch_001]
    setting:
      location_id: loc_port
      time_of_day: 傍晚
      weather: 大雾
    characters_present: [char_lin]
    dramatic_purpose: 让主角获得推动故事的线索
    beats:
      - 林夏抵达码头
      - 旧信被塞进她的行李
    script_blocks:
      - type: action
        text: 雾从海面压过来，吞没半截码头。
        source_chapter_ids: [ch_001]
      - type: dialogue
        character_id: char_lin
        parenthetical: 低声
        text: 这是谁留下的？
```

设计原因：场景是作者最常编辑的单位。每场保留来源章节、戏剧目的、节拍和正式剧本块，让初稿既能看，也能继续打磨。

### `script_blocks`

剧本文本块，`type` 只能是：

- `action`：动作或场面描写。
- `dialogue`：对白，必须带 `character_id`。
- `parenthetical`：对白括注。
- `transition`：转场。
- `shot`：镜头提示。
- `note`：作者或 AI 备注。

设计原因：受控类型比纯文本更利于后续导出专业格式，也能防止 AI 把对白、动作和备注混在一起。

### `continuity`

连续性信息。

```yaml
continuity:
  timeline:
    - 第一天傍晚：林夏抵达雾港。
  props:
    - 无署名旧信
  open_threads:
    - 旧信寄信人身份尚未揭示
```

设计原因：小说转剧本时容易丢失伏笔、道具和时间线，单独记录能帮助作者检查。

### `quality_report`

AI 质量报告。

```yaml
quality_report:
  chapter_coverage:
    - chapter_id: ch_001
      covered: true
      notes: 主要事件已转为场景 sc_001。
  model_assumptions:
    - 未给出明确年代，默认处理为现代背景。
  possible_omissions:
    - 次要心理描写被压缩为动作。
  author_questions:
    - 是否需要保留原文中的内心独白？
```

设计原因：AI 改编不是最终稿。该字段把不确定性变成可检查清单，让作者知道下一步应该审哪里。

## ID 约定

所有 ID 使用小写字母、数字和下划线，且以字母开头，例如 `ch_001`、`char_lin`、`loc_port`、`sc_001`。

设计原因：这类 ID 对 YAML、JSON、URL、前端状态和后续导出都友好。

## 最小有效 YAML 示例

```yaml
schema_version: 1.0.0
metadata:
  title: 示例小说
  author: ""
  language: zh-CN
  genre: 悬疑
  adaptation_style: 影视剧本初稿
  logline: 主角在三章故事中发现一个改变命运的秘密。
  themes:
    - 秘密
source:
  chapter_count: 3
  chapters:
    - chapter_id: ch_001
      title: 第一章
      summary: 主角发现异常。
    - chapter_id: ch_002
      title: 第二章
      summary: 冲突升级。
    - chapter_id: ch_003
      title: 第三章
      summary: 主角做出选择。
characters:
  - character_id: char_protagonist
    name: 主角
    aliases: []
    dramatic_function: 主角
    goal: 找到真相
    voice: 克制、直接
    relationships: []
locations:
  - location_id: loc_main
    name: 主要地点
    type: 内景
    visual_description: 可根据原文进一步细化。
structure:
  acts:
    - act_id: act_1
      title: 第一幕
      purpose: 建立人物、冲突和选择
      scene_ids:
        - sc_001
scenes:
  - scene_id: sc_001
    title: 发现秘密
    source_chapter_ids:
      - ch_001
      - ch_002
      - ch_003
    setting:
      location_id: loc_main
      time_of_day: 夜
    characters_present:
      - char_protagonist
    dramatic_purpose: 将三章小说压缩为可继续扩写的一场核心戏
    beats:
      - 主角发现线索
      - 主角面对冲突
      - 主角做出选择
    script_blocks:
      - type: action
        text: 主角站在昏暗房间里，手中线索让一切旧事重新浮现。
      - type: dialogue
        character_id: char_protagonist
        text: 我终于明白了。
continuity:
  timeline:
    - 三章内容压缩为同一晚的关键事件。
  props: []
  open_threads: []
quality_report:
  chapter_coverage:
    - chapter_id: ch_001
      covered: true
      notes: 已覆盖。
    - chapter_id: ch_002
      covered: true
      notes: 已覆盖。
    - chapter_id: ch_003
      covered: true
      notes: 已覆盖。
  model_assumptions: []
  possible_omissions: []
  author_questions: []
```
