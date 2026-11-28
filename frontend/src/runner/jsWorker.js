import { runJs } from './runJs.js'

self.onmessage = ({ data }) => {
  self.postMessage({ type: 'done', outcome: runJs(data) })
}
self.postMessage({ type: 'ready' })
