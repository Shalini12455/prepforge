const stringify = (value) =>
  JSON.stringify(value, (_, v) => (typeof v === 'number' && !Number.isFinite(v) ? String(v) : v))

/** Sorts arrays at every level, for answers where order does not matter. */
function canonical(value) {
  if (!Array.isArray(value)) return value
  return value.map(canonical).sort((a, b) => (stringify(a) < stringify(b) ? -1 : 1))
}

export function matches(actual, expected, mode) {
  if (actual === undefined) return false
  return mode === 'unordered'
    ? stringify(canonical(actual)) === stringify(canonical(expected))
    : stringify(actual) === stringify(expected)
}
