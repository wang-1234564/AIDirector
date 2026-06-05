import Editor from '@monaco-editor/react';
import {
  CheckCircle2,
  Clipboard,
  Download,
  FileText,
  Loader2,
  Plus,
  RotateCcw,
  Trash2,
  TriangleAlert,
  Upload,
  WandSparkles
} from 'lucide-react';
import { ChangeEvent, useEffect, useMemo, useRef, useState } from 'react';
import {
  ChapterInput,
  ConversionStatusResponse,
  ValidateYamlResponse,
  createConversion,
  getConversion,
  validateYaml
} from './api';

const initialChapters: ChapterInput[] = [
  { title: '第一章', content: '' },
  { title: '第二章', content: '' },
  { title: '第三章', content: '' }
];

const sampleChapters: ChapterInput[] = [
  {
    title: '第一章 雾起',
    content:
      '林夏抵达雾港时，码头的钟刚刚敲过七下。她在行李箱夹层里发现一封没有署名的旧信，信纸边缘泛黄，只有一句话：别相信灯塔上的人。'
  },
  {
    title: '第二章 灯塔',
    content:
      '林夏沿着海堤走向灯塔，遇见守塔人周砚。周砚否认见过那封信，却在听到寄信日期时脸色骤变。他提醒林夏，港口旧案不该再被翻出来。'
  },
  {
    title: '第三章 潮声',
    content:
      '夜里潮水上涨，旧仓库传来金属撞击声。林夏找到一只刻着父亲名字的怀表，周砚赶到后承认，当年的失踪并不是意外。'
  }
];

const stageLabels: Record<string, string> = {
  queued: '排队',
  preprocessing: '整理章节',
  chapter_analysis: '分析章节',
  scene_planning: '规划场景',
  deepseek_generation: '生成剧本',
  schema_validation: '校验结构',
  completed: '已完成',
  failed: '失败'
};

export default function App() {
  const [title, setTitle] = useState('雾港来信');
  const [genre, setGenre] = useState('悬疑');
  const [adaptationStyle, setAdaptationStyle] = useState('影视剧本初稿');
  const [language, setLanguage] = useState('zh-CN');
  const [useFastModel, setUseFastModel] = useState(false);
  const [chapters, setChapters] = useState<ChapterInput[]>(initialChapters);
  const [conversion, setConversion] = useState<ConversionStatusResponse | null>(null);
  const [conversionId, setConversionId] = useState<string | null>(null);
  const [yaml, setYaml] = useState('');
  const [validation, setValidation] = useState<ValidateYamlResponse | null>(null);
  const [error, setError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isValidating, setIsValidating] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const canSubmit = useMemo(
    () => title.trim().length > 0 && chapters.length >= 3 && chapters.every((chapter) => chapter.title.trim() && chapter.content.trim().length >= 20),
    [chapters, title]
  );

  const completed = conversion?.status === 'succeeded';
  const running = isSubmitting || conversion?.status === 'queued' || conversion?.status === 'running';

  useEffect(() => {
    if (!conversionId) {
      return;
    }

    let cancelled = false;
    const timer = window.setInterval(async () => {
      try {
        const next = await getConversion(conversionId);
        if (cancelled) {
          return;
        }
        setConversion(next);
        if (next.screenplayYaml && !yaml) {
          setYaml(next.screenplayYaml);
        }
        if (next.validation) {
          setValidation(next.validation);
        }
        if (next.status === 'succeeded' || next.status === 'failed') {
          window.clearInterval(timer);
          setIsSubmitting(false);
        }
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : '查询任务失败');
          setIsSubmitting(false);
          window.clearInterval(timer);
        }
      }
    }, 1200);

    return () => {
      cancelled = true;
      window.clearInterval(timer);
    };
  }, [conversionId, yaml]);

  async function handleSubmit() {
    setError('');
    setConversion(null);
    setConversionId(null);
    setValidation(null);
    setYaml('');
    setIsSubmitting(true);

    try {
      const response = await createConversion({
        title,
        chapters,
        options: {
          genre,
          adaptationStyle,
          language,
          useFastModel
        }
      });
      setConversionId(response.conversionId);
    } catch (err) {
      setError(err instanceof Error ? err.message : '创建转换任务失败');
      setIsSubmitting(false);
    }
  }

  async function handleValidate() {
    if (!yaml.trim()) {
      return;
    }
    setIsValidating(true);
    setError('');
    try {
      const response = await validateYaml(yaml);
      setValidation(response);
      if (response.normalizedYaml) {
        setYaml(response.normalizedYaml);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : '校验失败');
    } finally {
      setIsValidating(false);
    }
  }

  function updateChapter(index: number, patch: Partial<ChapterInput>) {
    setChapters((current) => current.map((chapter, itemIndex) => (itemIndex === index ? { ...chapter, ...patch } : chapter)));
  }

  function addChapter() {
    setChapters((current) => [...current, { title: `第${current.length + 1}章`, content: '' }]);
  }

  function removeChapter(index: number) {
    setChapters((current) => (current.length <= 3 ? current : current.filter((_, itemIndex) => itemIndex !== index)));
  }

  function loadSample() {
    setTitle('雾港来信');
    setGenre('悬疑');
    setAdaptationStyle('影视剧本初稿');
    setChapters(sampleChapters);
    setError('');
  }

  async function copyYaml() {
    if (yaml) {
      await navigator.clipboard.writeText(yaml);
    }
  }

  function downloadYaml() {
    if (!yaml) {
      return;
    }
    const blob = new Blob([yaml], { type: 'application/yaml;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${sanitizeFileName(title || 'screenplay')}.yaml`;
    link.click();
    URL.revokeObjectURL(url);
  }

  async function handleFileChange(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file) {
      return;
    }
    const text = await file.text();
    const parsed = splitChapters(text);
    setChapters(parsed.length >= 3 ? parsed : [{ title: file.name.replace(/\.[^.]+$/, ''), content: text }, ...initialChapters.slice(1)]);
    event.target.value = '';
  }

  return (
    <main className="min-h-screen bg-[#f5f7f4] text-[#172018]">
      <div className="mx-auto flex min-h-screen w-full max-w-[1680px] flex-col">
        <header className="flex flex-col gap-4 border-b border-[#d8dfd4] px-5 py-4 lg:flex-row lg:items-center lg:justify-between">
          <div>
            <h1 className="text-2xl font-semibold tracking-normal">AI 小说转剧本工具</h1>
            <p className="mt-1 max-w-3xl text-sm text-[#566256]">文本会发送到配置的 DeepSeek API；未配置密钥时，后端会返回本地演示 YAML。</p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <button
              className="button-focus inline-flex h-10 items-center gap-2 rounded-md border border-[#b8c4b4] bg-white px-3 text-sm font-medium hover:bg-[#eef3ec]"
              onClick={loadSample}
              type="button"
            >
              <FileText size={17} />
              示例
            </button>
            <input ref={fileInputRef} className="hidden" type="file" accept=".txt,.md,.text" onChange={handleFileChange} />
            <button
              className="button-focus inline-flex h-10 items-center gap-2 rounded-md border border-[#b8c4b4] bg-white px-3 text-sm font-medium hover:bg-[#eef3ec]"
              onClick={() => fileInputRef.current?.click()}
              type="button"
            >
              <Upload size={17} />
              上传
            </button>
            <button
              className="button-focus inline-flex h-10 items-center gap-2 rounded-md bg-[#2563eb] px-4 text-sm font-semibold text-white hover:bg-[#1d4ed8] disabled:cursor-not-allowed disabled:bg-[#95a5c8]"
              disabled={!canSubmit || running}
              onClick={handleSubmit}
              type="button"
            >
              {running ? <Loader2 className="animate-spin" size={17} /> : <WandSparkles size={17} />}
              生成
            </button>
          </div>
        </header>

        <section className="grid flex-1 grid-cols-1 lg:grid-cols-[minmax(360px,480px)_1fr]">
          <aside className="border-b border-[#d8dfd4] bg-[#fbfcfa] lg:border-b-0 lg:border-r">
            <div className="space-y-5 p-5">
              <div className="grid gap-3">
                <label className="grid gap-1.5 text-sm font-medium">
                  作品标题
                  <input
                    className="h-10 rounded-md border border-[#bdc8b8] bg-white px-3 text-sm outline-none focus:border-[#2563eb]"
                    value={title}
                    onChange={(event) => setTitle(event.target.value)}
                  />
                </label>
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <label className="grid gap-1.5 text-sm font-medium">
                    类型
                    <input
                      className="h-10 rounded-md border border-[#bdc8b8] bg-white px-3 text-sm outline-none focus:border-[#2563eb]"
                      value={genre}
                      onChange={(event) => setGenre(event.target.value)}
                    />
                  </label>
                  <label className="grid gap-1.5 text-sm font-medium">
                    语言
                    <select
                      className="h-10 rounded-md border border-[#bdc8b8] bg-white px-3 text-sm outline-none focus:border-[#2563eb]"
                      value={language}
                      onChange={(event) => setLanguage(event.target.value)}
                    >
                      <option value="zh-CN">zh-CN</option>
                      <option value="en-US">en-US</option>
                      <option value="ja-JP">ja-JP</option>
                    </select>
                  </label>
                </div>
                <label className="grid gap-1.5 text-sm font-medium">
                  改编风格
                  <input
                    className="h-10 rounded-md border border-[#bdc8b8] bg-white px-3 text-sm outline-none focus:border-[#2563eb]"
                    value={adaptationStyle}
                    onChange={(event) => setAdaptationStyle(event.target.value)}
                  />
                </label>
                <label className="flex items-center justify-between rounded-md border border-[#d8dfd4] bg-white px-3 py-2 text-sm font-medium">
                  快速模式
                  <input
                    className="h-5 w-5 accent-[#2563eb]"
                    type="checkbox"
                    checked={useFastModel}
                    onChange={(event) => setUseFastModel(event.target.checked)}
                  />
                </label>
              </div>

              <div className="flex items-center justify-between">
                <h2 className="text-base font-semibold">章节</h2>
                <button
                  className="button-focus inline-flex h-9 items-center gap-2 rounded-md border border-[#b8c4b4] bg-white px-3 text-sm font-medium hover:bg-[#eef3ec]"
                  onClick={addChapter}
                  type="button"
                >
                  <Plus size={16} />
                  添加
                </button>
              </div>

              <div className="space-y-4">
                {chapters.map((chapter, index) => (
                  <section className="rounded-md border border-[#d8dfd4] bg-white" key={`${index}-${chapter.title}`}>
                    <div className="flex items-center gap-2 border-b border-[#e3e9df] px-3 py-2">
                      <input
                        className="min-w-0 flex-1 bg-transparent text-sm font-semibold outline-none"
                        value={chapter.title}
                        onChange={(event) => updateChapter(index, { title: event.target.value })}
                      />
                      <button
                        aria-label="删除章节"
                        className="button-focus inline-flex h-8 w-8 items-center justify-center rounded-md text-[#6b766a] hover:bg-[#f0f3ee] disabled:opacity-35"
                        disabled={chapters.length <= 3}
                        onClick={() => removeChapter(index)}
                        type="button"
                      >
                        <Trash2 size={16} />
                      </button>
                    </div>
                    <textarea
                      className="h-32 w-full resize-y border-0 bg-white p-3 text-sm leading-6 outline-none"
                      value={chapter.content}
                      onChange={(event) => updateChapter(index, { content: event.target.value })}
                    />
                  </section>
                ))}
              </div>
            </div>
          </aside>

          <section className="flex min-h-[720px] flex-col">
            <div className="flex flex-col gap-3 border-b border-[#d8dfd4] bg-white px-5 py-3 xl:flex-row xl:items-center xl:justify-between">
              <div className="flex min-w-0 flex-1 items-center gap-3">
                <StatusBadge conversion={conversion} running={running} />
                <div className="min-w-0 flex-1">
                  <div className="h-2 overflow-hidden rounded-full bg-[#e6ece3]">
                    <div
                      className="h-full rounded-full bg-[#2563eb] transition-all"
                      style={{ width: `${conversion?.progress ?? (running ? 8 : 0)}%` }}
                    />
                  </div>
                </div>
                <span className="w-12 text-right text-sm tabular-nums text-[#566256]">{conversion?.progress ?? 0}%</span>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <button
                  className="button-focus inline-flex h-9 items-center gap-2 rounded-md border border-[#b8c4b4] bg-white px-3 text-sm font-medium hover:bg-[#eef3ec] disabled:opacity-40"
                  disabled={!yaml || isValidating}
                  onClick={handleValidate}
                  type="button"
                >
                  {isValidating ? <Loader2 className="animate-spin" size={16} /> : <CheckCircle2 size={16} />}
                  校验
                </button>
                <button
                  className="button-focus inline-flex h-9 items-center gap-2 rounded-md border border-[#b8c4b4] bg-white px-3 text-sm font-medium hover:bg-[#eef3ec] disabled:opacity-40"
                  disabled={!yaml}
                  onClick={copyYaml}
                  type="button"
                >
                  <Clipboard size={16} />
                  复制
                </button>
                <button
                  className="button-focus inline-flex h-9 items-center gap-2 rounded-md border border-[#b8c4b4] bg-white px-3 text-sm font-medium hover:bg-[#eef3ec] disabled:opacity-40"
                  disabled={!yaml}
                  onClick={downloadYaml}
                  type="button"
                >
                  <Download size={16} />
                  下载
                </button>
                <button
                  className="button-focus inline-flex h-9 items-center justify-center rounded-md border border-[#b8c4b4] bg-white px-3 text-sm font-medium hover:bg-[#eef3ec] disabled:opacity-40"
                  disabled={!conversion?.screenplayYaml}
                  onClick={() => setYaml(conversion?.screenplayYaml ?? '')}
                  type="button"
                  aria-label="恢复生成结果"
                >
                  <RotateCcw size={16} />
                </button>
              </div>
            </div>

            {(error || conversion?.error || validation) && (
              <div className="border-b border-[#d8dfd4] bg-[#fbfcfa] px-5 py-3">
                {error && <Alert tone="error" text={error} />}
                {conversion?.error && <Alert tone="error" text={conversion.error} />}
                {validation && (
                  <Alert
                    tone={validation.valid ? 'success' : 'error'}
                    text={validation.valid ? 'YAML 已通过 Schema 校验。' : `发现 ${validation.errors.length} 个 Schema 问题。`}
                  />
                )}
                {validation && !validation.valid && (
                  <div className="mt-2 max-h-32 overflow-auto rounded-md border border-[#e2b7a6] bg-white">
                    {validation.errors.map((issue, index) => (
                      <div className="grid grid-cols-[minmax(120px,220px)_1fr] gap-3 border-b border-[#f1ded7] px-3 py-2 text-xs last:border-b-0" key={`${issue.path}-${index}`}>
                        <span className="font-mono text-[#9a3412]">{issue.path}</span>
                        <span className="text-[#633427]">{issue.message}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            <div className="min-h-0 flex-1">
              <Editor
                height="100%"
                language="yaml"
                theme="vs-light"
                value={yaml}
                onChange={(value) => {
                  setYaml(value ?? '');
                  setValidation(null);
                }}
                options={{
                  minimap: { enabled: false },
                  fontSize: 14,
                  lineHeight: 22,
                  wordWrap: 'on',
                  scrollBeyondLastLine: false,
                  automaticLayout: true,
                  tabSize: 2,
                  padding: { top: 16, bottom: 16 }
                }}
              />
            </div>

            {!completed && !yaml && (
              <div className="pointer-events-none absolute bottom-6 right-6 hidden max-w-sm rounded-md border border-[#d8dfd4] bg-white/95 p-4 text-sm text-[#566256] shadow-sm lg:block">
                生成完成后，结构化 YAML 会出现在编辑器中。
              </div>
            )}
          </section>
        </section>
      </div>
    </main>
  );
}

function StatusBadge({ conversion, running }: { conversion: ConversionStatusResponse | null; running: boolean }) {
  const status = conversion?.status;
  const stage = conversion?.stage ?? (running ? 'queued' : 'idle');
  const label = stageLabels[stage] ?? stage;

  if (status === 'failed') {
    return (
      <span className="inline-flex h-8 shrink-0 items-center gap-2 rounded-md bg-[#fff1eb] px-3 text-sm font-semibold text-[#9a3412]">
        <TriangleAlert size={16} />
        失败
      </span>
    );
  }

  if (status === 'succeeded') {
    return (
      <span className="inline-flex h-8 shrink-0 items-center gap-2 rounded-md bg-[#ecfdf3] px-3 text-sm font-semibold text-[#166534]">
        <CheckCircle2 size={16} />
        已完成
      </span>
    );
  }

  return (
    <span className="inline-flex h-8 shrink-0 items-center gap-2 rounded-md bg-[#eef4ff] px-3 text-sm font-semibold text-[#1d4ed8]">
      {running && <Loader2 className="animate-spin" size={16} />}
      {running ? label : '待生成'}
    </span>
  );
}

function Alert({ tone, text }: { tone: 'success' | 'error'; text: string }) {
  const className =
    tone === 'success'
      ? 'border-[#b8dec0] bg-[#effaf1] text-[#166534]'
      : 'border-[#e2b7a6] bg-[#fff7ed] text-[#9a3412]';
  return (
    <div className={`flex items-start gap-2 rounded-md border px-3 py-2 text-sm ${className}`}>
      {tone === 'success' ? <CheckCircle2 className="mt-0.5 shrink-0" size={16} /> : <TriangleAlert className="mt-0.5 shrink-0" size={16} />}
      <span className="whitespace-pre-wrap">{text}</span>
    </div>
  );
}

function splitChapters(text: string): ChapterInput[] {
  const normalized = text.replace(/\r\n/g, '\n').trim();
  const matches = [...normalized.matchAll(/^(第[一二三四五六七八九十百千万0-9]+章[^\n]*)$/gm)];
  if (matches.length < 3) {
    return [];
  }

  return matches.map((match, index) => {
    const start = (match.index ?? 0) + match[0].length;
    const end = index + 1 < matches.length ? matches[index + 1].index ?? normalized.length : normalized.length;
    return {
      title: match[0].trim(),
      content: normalized.slice(start, end).trim()
    };
  });
}

function sanitizeFileName(value: string) {
  return value.trim().replace(/[\\/:*?"<>|]/g, '_') || 'screenplay';
}
