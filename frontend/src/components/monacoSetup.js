// Bundles Monaco with the app (instead of a CDN) so the collaboration binding
// and the editor share one copy.
import * as monaco from 'monaco-editor'
import { loader } from '@monaco-editor/react'
import EditorWorker from 'monaco-editor/esm/vs/editor/editor.worker?worker'
import TsWorker from 'monaco-editor/esm/vs/language/typescript/ts.worker?worker'

self.MonacoEnvironment = {
  getWorker: (_, label) => (label === 'javascript' || label === 'typescript' ? new TsWorker() : new EditorWorker()),
}
loader.config({ monaco })
