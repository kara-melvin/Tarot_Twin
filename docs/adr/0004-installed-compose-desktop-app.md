# Installed desktop app built with Compose Multiplatform

Tarot Twin is written on Linux and shared with friends on Windows, and it holds a personal journal of Readings. We ship it as an installed, local-only desktop app written in Kotlin with Compose Multiplatform: one codebase produces a Windows installer and a Linux package, and each person's data lives as files on their own computer with no accounts, cloud or sync. It replaces Electron because Kara does not want the app built on a browser engine and is wary of npm's supply-chain attacks. A trial (branch `prototype/compose-trial`) matched the mockup closely and showed that formatted Notes work.

## Considered Options

- **Electron**: we built ticket #2 with it (PR #19) and dropped it for the two reasons above. It gave us a built-in rich-text editing surface, a sandboxed interface, and one place to block all network requests.
- **Qt with Python**: no browser engine, and a formatted text editor is built in. It was the fallback if Notes failed in Compose, and was never tried because they did not.
- **Tauri**: small, but it renders with a different browser engine on Linux than on Windows, and the app is only tested on Linux. It is also still a browser engine.
- **Web app opened from a link (PWA)**: nothing to install, but Readings would live in browser storage, which clearing browser data wipes.

## Consequences

- Nothing blocks the network for us. The app keeps ADR-0002's promise by containing no networking code, and an end-to-end test must prove that it opens no connection.
- We own the Notes editor. Compose's text field shows formatting, but its undo and clipboard keep only plain text, so ours replace them. `docs/compose.md` says how.
- Fewer strangers' code, not fewer files: the trial's app contains 43 library files, nearly all from JetBrains and Google, and building it can involve up to 179. Versions are pinned and Gradle checks every download's checksum.
- Each installer has to be built on its own operating system, so the Windows one comes from GitHub Actions.
- The Windows build is not code-signed, so each person sees a one-time "Windows protected your PC" warning and must choose "More info → Run anyway".
- Local-only data means a lost computer loses everything, so backup and restore to a single file is a required feature, not an extra.
