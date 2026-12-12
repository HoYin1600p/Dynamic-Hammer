# Dynamic Hammer 0.2.0

Client and dedicated server update for Minecraft 1.18.2 Forge (40.3.11+) and Vault Hunters (`3.22.2+` / `22.0.1-remastered+` recommended; backward-compatible with older `3.21.x` / `20.0.3-remastered` builds).

## Added

- **Vault Hunters Options (`QOL` category):** Access Dynamic Hammer directly from **Options → Vault → QOL → Dynamic Hammer** (right above **Optimization Mods**) on Vault Hunters `3.22.2+` / `22.0.1-remastered+`, or via Forge's **Mods → Dynamic Hammer → Config** button.
- **Vault-styled settings UI & preset manager:** Native Vault-themed settings screen following Vault Hunters' live GUI style, with held hammer controls, standalone preset management, clickable title-bar update badge, and colored `(Update)` / `(Critical Update)` badges in Vault Options.
- **Parent-aware pause handling:** Singleplayer stays paused when opening the settings, presets, or hammer editor from the pause menu.
- **Hardened client update notifier:** Stricter manifest parsing, retry/reminder parity with VH Accelerator and Vault Render Optimization, and safe fail-closed behavior.

## Fixed

- **Custom hammer shape center-cell persistence:** Turning off the window center cell in a custom hammer shape now stays disabled after reloading instead of still mining that block.

Install `dynamichammer-0.2.0.jar` on both the dedicated server and every connecting client, replacing any older version.

Full technical release details and version diff:
https://github.com/HoYin1600p/Dynamic-Hammer/releases/tag/v0.2.0
