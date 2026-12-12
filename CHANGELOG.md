# Changelog

## [Unreleased]

- Added native Vault Hunters Options integration under **Options → Vault → QOL → Dynamic Hammer** (on Vault Hunters 3.22.2+ / 22.0.1-remastered+, degrading silently on older builds).
- Added a Vault-styled Dynamic Hammer settings screen accessible from Vault Options and Forge's **Mods → Config** button, following Vault Hunters' active GUI styles and exposing held hammer controls, preset management, update badges, and update notice preferences.
- Added standalone client preset management from the settings screen alongside in-editor preset saving, loading, and deletion.
- Added parent-aware singleplayer pause handling across the settings, hammer configuration, and preset screens so pause state matches how the screen was opened.
- Hardened the client-only update notifier with stricter manifest parsing, retry and reminder state handling, and safe fallback behavior.
- Fixed a bug where saved custom hammer shapes with the window center cell turned off still mined that center block after reloading.

## 0.1.1

- Added the client-only Forge Update Notifier integration.
- Added asynchronous GitHub manifest checks with Critical Only as the default.
- Added `/dynamichammer updates` status, enable/disable, and filter commands.
- Added the `updates` client configuration section and synchronized CurseForge metadata.
