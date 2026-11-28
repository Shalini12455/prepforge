import { matches } from './compare.js'

// Each run gets a fresh namespace so tests cannot affect each other.
const HARNESS = `
import json, io, contextlib, traceback

def __prepforge_run(code, fn, args_json):
    scope = {"__name__": "__main__"}
    out = io.StringIO()
    reply = {}
    try:
        with contextlib.redirect_stdout(out):
            exec(code, scope)
            if fn:
                if not callable(scope.get(fn)):
                    raise NameError("Define a function named " + fn)
                reply["result"] = json.loads(json.dumps(scope[fn](*json.loads(args_json))))
    except BaseException as e:
        reply["error"] = "".join(traceback.format_exception_only(type(e), e)).strip()
    reply["stdout"] = out.getvalue()[:5000]
    return json.dumps(reply)
`

export function runPython(pyodide, { code, functionName, tests, compare }) {
  pyodide.runPython(HARNESS)
  const run = pyodide.globals.get('__prepforge_run')
  const call = (fn, args) => JSON.parse(run(code, fn, JSON.stringify(args)))
  try {
    if (!tests) {
      const reply = call('', [])
      return reply.error ? { error: `${reply.stdout}${reply.error}` } : { stdout: reply.stdout }
    }
    return {
      results: tests.map(({ args, expected }) => {
        const reply = call(functionName, args)
        return {
          args, expected,
          actual: reply.result,
          error: reply.error,
          stdout: reply.stdout,
          pass: !reply.error && matches(reply.result, expected, compare),
        }
      }),
    }
  } finally {
    run.destroy()
  }
}
