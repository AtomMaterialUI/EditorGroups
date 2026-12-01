# Agent Guidelines

## Coding style

- Replace `if`/`else` with `when`.
- Add braces to function bodies that span more than one line.
- Add braces to a single `if`, unless its body is a `return` or `continue`.
- Add a blank line after a `return`, a `when`, a `try`/`catch`, or a group of variable declarations.
- Add concise comments describing what the next line(s) do (the maintainer removes them later).
- When you detect logic that could be reused, recommend extracting it to a helper. Write the recommendation in the chat for approval; do not extract without approval.
