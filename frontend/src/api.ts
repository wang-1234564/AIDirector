export type ChapterInput = {
  title: string;
  content: string;
};

export type ConversionOptions = {
  genre: string;
  adaptationStyle: string;
  language: string;
  useFastModel: boolean;
};

export type ConversionRequest = {
  title: string;
  chapters: ChapterInput[];
  options: ConversionOptions;
};

export type ValidationIssue = {
  path: string;
  message: string;
};

export type ValidateYamlResponse = {
  valid: boolean;
  errors: ValidationIssue[];
  normalizedYaml: string | null;
};

export type ConversionCreateResponse = {
  conversionId: string;
  status: string;
  statusUrl: string;
};

export type ConversionStatusResponse = {
  conversionId: string;
  status: 'queued' | 'running' | 'succeeded' | 'failed';
  title: string;
  stage: string;
  progress: number;
  screenplayYaml: string | null;
  validation: ValidateYamlResponse | null;
  error: string | null;
  createdAt: string;
  updatedAt: string;
};

export async function createConversion(request: ConversionRequest): Promise<ConversionCreateResponse> {
  return requestJson('/api/conversions', {
    method: 'POST',
    body: JSON.stringify(request)
  });
}

export async function getConversion(id: string): Promise<ConversionStatusResponse> {
  return requestJson(`/api/conversions/${id}`);
}

export async function validateYaml(yaml: string): Promise<ValidateYamlResponse> {
  return requestJson('/api/validate-yaml', {
    method: 'POST',
    body: JSON.stringify({ yaml })
  });
}

async function requestJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers ?? {})
    }
  });

  if (!response.ok) {
    const payload = await response.json().catch(() => null);
    const message = payload?.message ?? `请求失败：${response.status}`;
    const details = Array.isArray(payload?.details) && payload.details.length > 0 ? `\n${payload.details.join('\n')}` : '';
    throw new Error(message + details);
  }

  return response.json() as Promise<T>;
}
