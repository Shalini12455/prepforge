import Editor from '@monaco-editor/react'
import './monacoSetup.js'

export default function CodeEditor({ language, value, onChange, onMount, height = '420px' }) {
  return (
    <div className="editor">
      <Editor
        height={height}
        theme="vs-dark"
        language={language}
        value={value}
        onChange={(v) => onChange?.(v ?? '')}
        onMount={onMount}
        loading="Loading editor…"
        options={{ minimap: { enabled: false }, fontSize: 14, tabSize: language === 'python' ? 4 : 2, scrollBeyondLastLine: false, automaticLayout: true }}
      />
    </div>
  )
}
