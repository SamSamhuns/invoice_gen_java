# Agent Instructions

Rules for AI coding agents in this repository. CLAUDE.md is a local link to this file.

## Hard boundaries

- Ask before each commit and each push. Never force push.
- Add no AI co-author line and no "generated with" line to commits or pull requests.
- Never write these into tracked files: absolute workstation paths, usernames, host addresses, personal email addresses, secrets, keys, tokens, passwords, certificates. Use made-up values in tests and examples.
- Never send camera frames, crops or snapshots to a remote service without my express permission everytime. Text may leave.

## How to change code

Correct first, then simple. Prefer to delete, then to replace, then to add.

- Code is the source of truth. If a doc disagrees with the code, correct the doc in the same change.
- Search before you write. Extend the module that already has the behaviour. Make a helper only when two callers need it now. Prefer an existing file; when you add a file, give the reason in one line.
- Fix the cause: correct or delete the wrong code path. Do not add a guard, flag or `try/except` next to it. Handling for external failures (camera, network, Kafka, GPU) is permitted.
- Each bug fix in logic gets one regression test. Test lines do not count as added code.
- Do only what the task needs: no speculative flags, no compatibility layers, no handling for states that cannot occur. Keep input validation, role checks and timeouts.
- Do not add code or tests for unlikely edge cases. List them for the user, who decides.
- Remove what your change makes unused: imports, functions, files, comments. Report other dead code; do not delete it.
- Write replies, code comments, docs and commit messages in ASD-STE100 Simplified Technical English.
