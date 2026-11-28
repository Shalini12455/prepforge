import { runPython } from './pyHarness.js'

// Pyodide (Python compiled to WebAssembly) is downloaded on first use.
const BASE = 'https://cdn.jsdelivr.net/npm/pyodide@314.0.8/'

const ready = import(/* @vite-ignore */ `${BASE}pyodide.mjs`)
  .then(({ loadPyodide }) => loadPyodide({ indexURL: BASE }))

ready.then(
  () => self.postMessage({ type: 'ready' }),
  (e) => self.postMessage({ type: 'failed', message: String(e) }),
)

self.onmessage = async ({ data }) => {
  try {
    self.postMessage({ type: 'done', outcome: runPython(await ready, data) })
  } catch (e) {
    self.postMessage({ type: 'done', outcome: { error: String(e) } })
  }
}
