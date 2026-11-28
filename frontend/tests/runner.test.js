import { test } from 'node:test'
import assert from 'node:assert/strict'
import { runJs } from '../src/runner/runJs.js'
import { matches } from '../src/runner/compare.js'

const job = (code) => ({ code, functionName: 'add', tests: [{ args: [1, 2], expected: 3 }] })

test('passes a correct solution', () => {
  assert.equal(runJs(job('function add(a, b) { return a + b }')).results[0].pass, true)
})

test('reports wrong answers, errors and missing functions', () => {
  assert.equal(runJs(job('function add() { return 0 }')).results[0].pass, false)
  assert.match(runJs(job('function add() { throw new Error("boom") }')).results[0].error, /boom/)
  assert.match(runJs(job('const x = 1')).results[0].error, /Define a function/)
})

test('captures console output in script mode', () => {
  assert.equal(runJs({ code: 'console.log("hi", 2)' }).stdout, 'hi 2')
})

test('ignores order only when asked to', () => {
  assert.equal(matches([[2, 1], [3]], [[3], [1, 2]], 'unordered'), true)
  assert.equal(matches([2, 1], [1, 2], 'exact'), false)
})
