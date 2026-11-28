import { matches } from './compare.js'

const format = (v) => (typeof v === 'string' ? v : JSON.stringify(v))

function execute(code, functionName, logs) {
  const log = (...args) => { if (logs.length < 100) logs.push(args.map(format).join(' ')) }
  const sandboxConsole = { log, info: log, warn: log, error: log, debug: log }
  const suffix = functionName ? `\n;return typeof ${functionName} === 'function' ? ${functionName} : undefined` : ''
  return new Function('console', code + suffix)(sandboxConsole)
}

/** Runs JavaScript against the tests, or as a plain script when there are none. */
export function runJs({ code, functionName, tests, compare }) {
  if (!tests) {
    const logs = []
    try {
      execute(code, null, logs)
      return { stdout: logs.join('\n') }
    } catch (e) {
      return { error: [...logs, String(e)].join('\n') }
    }
  }
  return {
    results: tests.map(({ args, expected }) => {
      const logs = []
      try {
        const fn = execute(code, functionName, logs)
        if (!fn) throw new Error(`Define a function named ${functionName}`)
        const actual = fn(...structuredClone(args))
        // Round trip through JSON so the value can be sent between threads.
        const plain = actual === undefined ? undefined : JSON.parse(JSON.stringify(actual) ?? 'null')
        return { args, expected, actual: plain, pass: matches(actual, expected, compare), stdout: logs.join('\n') }
      } catch (e) {
        return { args, expected, pass: false, error: String(e), stdout: logs.join('\n') }
      }
    }),
  }
}
