// User code runs in a Web Worker: it cannot touch the page, and an infinite
// loop can be stopped by terminating the worker.
const CONFIG = {
  javascript: { create: () => new Worker(new URL('./jsWorker.js', import.meta.url), { type: 'module' }), limit: 5000 },
  python: { create: () => new Worker(new URL('./pyWorker.js', import.meta.url), { type: 'module' }), limit: 10000 },
}
const LOAD_LIMIT = 90000
const pool = {}

function start(language) {
  const worker = CONFIG[language].create()
  const entry = { worker }
  entry.ready = new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error('The code runner took too long to load.')), LOAD_LIMIT)
    worker.onmessage = ({ data }) => {
      clearTimeout(timer)
      if (data.type === 'ready') resolve()
      else reject(new Error(`Could not load the code runner. ${data.message || ''}`))
    }
    worker.onerror = () => {
      clearTimeout(timer)
      reject(new Error('Could not load the code runner. Check your connection.'))
    }
  })
  entry.queue = Promise.resolve()
  return entry
}

function discard(language, entry) {
  entry.worker.terminate()
  if (pool[language] === entry) delete pool[language]
}

export function runCode(language, job) {
  const entry = (pool[language] ??= start(language))
  const task = entry.queue.then(async () => {
    try {
      await entry.ready
    } catch (e) {
      discard(language, entry)
      return { error: e.message }
    }
    if (pool[language] !== entry) return { error: 'The runner was restarted. Please run again.' }
    return new Promise((resolve) => {
      const timer = setTimeout(() => {
        discard(language, entry)
        resolve({ error: 'Time limit exceeded. Check for an infinite loop or a slow algorithm.' })
      }, CONFIG[language].limit)
      entry.worker.onerror = (e) => {
        clearTimeout(timer)
        discard(language, entry)
        resolve({ error: e.message || 'The code crashed the runner.' })
      }
      entry.worker.onmessage = ({ data }) => {
        clearTimeout(timer)
        resolve(data.outcome)
      }
      entry.worker.postMessage(job)
    })
  })
  entry.queue = task
  return task
}
