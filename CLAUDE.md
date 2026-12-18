# Project REMMY

Read @AGENTS.md and @HANDOFF.md before planning work. Use docs/PROJECT_REMMY.md for canon and docs/PLAYTEST.md for the current test procedure.

Check git status, fetch origin when available, and compare HEAD with origin/develop. Inspect open GitHub PRs and the owning branch's unique commits before editing. Preserve local edits and concurrent work. Feature branches may lag behind develop. Compare the implementation and tests on develop before treating any roadmap item as missing. If offline, flag that limitation.

Start with the first unfinished task in the handoff that fits Sean's request. Use the owning feature branch, coordinate shared files and target develop for review. Leave main and the sailing backup untouched. Record tests actually run and any remaining manual checks. Never infer multiplayer acceptance from server CI.
