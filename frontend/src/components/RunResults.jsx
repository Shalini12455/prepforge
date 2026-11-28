const show = (value) => (value === undefined ? 'undefined' : JSON.stringify(value))

export default function RunResults({ outcome }) {
  if (!outcome) return null
  if (outcome.error) return <pre className="console fail">{outcome.error}</pre>
  if (!outcome.results) return <pre className="console">{outcome.stdout || '(no output)'}</pre>
  const passed = outcome.results.filter((r) => r.pass).length
  return (
    <div className="results">
      <h4>{passed} of {outcome.results.length} tests passed</h4>
      {outcome.results.map((r, i) => (
        <details key={i} className={r.pass ? 'pass' : 'fail'} open={!r.pass}>
          <summary>Test {i + 1}: {r.pass ? 'passed' : 'failed'}</summary>
          <pre className="console">
            {`input:    ${r.args.map(show).join(', ')}\nexpected: ${show(r.expected)}\n`}
            {r.error ? `error:    ${r.error}` : `got:      ${show(r.actual)}`}
            {r.stdout ? `\noutput:\n${r.stdout}` : ''}
          </pre>
        </details>
      ))}
    </div>
  )
}
