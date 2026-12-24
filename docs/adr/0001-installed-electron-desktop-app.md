# Installed desktop app built with Electron

Tarot Twin is written on Linux and shared with friends on Windows, and it holds a personal journal of readings. We ship it as an installed, local-only desktop app built with Electron: one codebase produces a Windows installer and a Linux package, and each person's data lives as files on their own computer with no accounts, cloud or sync.

## Considered Options

- **Web app opened from a link (PWA)**: nothing to install and no Windows warning, but readings would live in browser storage, which is wiped by clearing browser data. Rejected because a journal needs durable files.
- **Tauri**: about a 10 MB download against Electron's roughly 90 MB, but it renders with a different browser engine on Linux than on Windows and adds Rust. Rejected because the app is only tested on Linux, so what is tested must be what Windows users see, especially on the drag-and-rotate spread canvas.

## Consequences

- The Windows build is not code-signed, so each person sees a one-time "Windows protected your PC" warning and must choose "More info → Run anyway".
- Local-only data means a lost computer loses everything, so backup and restore to a single file is a required feature, not an extra.
