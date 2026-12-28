---
name: share
description: Send finished work on NOCLIP to the other developer - build, commit, push a branch and open a pull request. Use when the user says share, send or upload it.
---
1. On `main`? `git switch -c <short-name>` first. Never commit on `main`.
2. `git fetch origin`, then `git merge origin/main`. On a conflict keep what BOTH sides meant. If the two contradict each other, ask the user.
3. `./gradlew build` and `python3 tools/check.py --base origin/main`. Fix what fails.
4. Look at `git status` and `git diff --stat`: only files that belong to the change. `git add` them by name, commit with one plain sentence.
5. `git push -u origin HEAD`, then `gh pr create`: what changed, how it was tested, what was not tested. Mark spoilers.
6. `gh pr checks --watch`. If it is red: `gh run view --log-failed`, fix, push again.
7. Give the user the link. A person reads and merges it, not you, unless the user asks you to merge that one.

Not finished yet: `gh pr create --draft`.
Release: only when the user asks for one. Raise the version in `build.gradle` AND `src/main/resources/META-INF/neoforge.mods.toml` and the jar name in `README.md`. After the merge the jar appears under Releases. Modrinth stays manual.
