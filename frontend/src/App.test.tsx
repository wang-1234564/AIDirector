import { render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import App from './App';

vi.mock('@monaco-editor/react', () => ({
  default: ({ value }: { value: string }) => <textarea aria-label="YAML 编辑器" value={value} readOnly />
}));

describe('App', () => {
  it('renders the author workstation controls', () => {
    render(<App />);

    expect(screen.getByRole('heading', { name: 'AI 小说转剧本工具' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '生成' })).toBeDisabled();
    expect(screen.getByText('章节')).toBeInTheDocument();
    expect(screen.getByLabelText('YAML 编辑器')).toBeInTheDocument();
  });
});
