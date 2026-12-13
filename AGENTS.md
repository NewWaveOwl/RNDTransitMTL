# Source organization

- Keep handwritten source files, including tests, at or below 500 lines. Split by responsibility before crossing the limit. Exclude generated code, vendored libraries and static data. Preserve migration history.
- Review functions over 60 lines. Extract independent decisions, effects and UI sections into named helpers. Keep a cohesive declarative layout or sequential test together when splitting would obscure its behavior.
- Give each file a clear purpose. Document ownership, inputs, results and important side effects with concise KDoc or equivalent comments. Explain non-obvious constraints such as cancellation, saved state and account boundaries inline.
- Preserve existing behavior and public APIs during structural changes. Run the affected builds and tests, including newly separated suites, and check file lengths before finishing.
