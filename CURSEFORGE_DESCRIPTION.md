# CurseForge description

## Short description

Resize and reshape your Vault Hunters hammer mining area from 3 × 3 up to its server-approved maximum, with custom shapes, client presets, and native Vault Options integration.

## Long description

Dynamic Hammer gives Vault Hunters players direct control over the area their hammer breaks.

Vault Hunters hammers can reach a large area as hammering jewels are added, but you do not always want to break the entire footprint. Dynamic Hammer lets you configure a smaller rectangular area or custom block shape inside the hammer's available range, save client-side presets for fast switching, and keep the original Vault Hunters center-point controls.

### Features

- **Dynamic Width, Height & Strike Point:** Configure hammer width and height independently from 3 × 3 up to the hammer's server-approved maximum (hard cap 17 × 17), and click any cell in the 17 × 17 canvas to move the strike point.
- **Custom Mining Shapes:** Toggle individual blocks inside the footprint with **Edit Custom Shape** (or **Ctrl + Click** directly, and **Right-Click** to move the strike point while editing). Active custom-shape blocks display a blue outline and persist on the hammer until its width or height is changed.
- **Saved Client Presets:** Save, load, and delete named hammer configurations directly from the hammer editor, or inspect and delete presets anytime from the standalone preset manager. Presets stay strictly client-side and respect server-enforced hammer limits when loaded.
- **Quick Controls:** Open the editor with a rebindable hotkey (**F8** by default), hold **Shift + Scroll** to resize quickly, and continue using Vault Hunters' **Sneak + Arrow Keys** strike-point controls.
- **Smart Edge-Relative Resizing:** Resizing keeps the strike point inside the configured area and preserves its offset from the nearest edge whenever the new dimensions allow.
- **Native Vault Hunters Options & Theme:** Open Dynamic Hammer's Vault-styled settings screen—which follows Vault Hunters' active GUI style—directly from **Options → Vault → QOL → Dynamic Hammer** (on Vault Hunters 3.22.2+ / 22.0.1-remastered+) or Forge's **Mods → Dynamic Hammer → Config** button.
- **Per-Hammer Storage:** Settings live on the hammer ItemStack itself, following the tool through inventories, drops, containers, trades, and transfers between players.

### Dedicated server support

Dynamic Hammer supports dedicated servers and must be installed on the server and every connecting client.

The server is authoritative over hammer limits and saved settings. Clients send configuration requests; the server verifies the selected hammer, recalculates the jewel-derived maximum, clamps the requested dimensions, offsets, and custom shape, writes the result to the hammer ItemStack, and synchronizes the updated tool back to the player.

This prevents clients from exceeding the hammer's actual available range and ensures that a configured hammer behaves consistently for whoever holds it.

### Requirements

- Minecraft 1.18.2
- Forge 40.3.11 or newer within the 1.18.2 line
- Vault Hunters 1.18.2 — **3rd Edition (`3.22.2+`)** or **Remastered (`22.0.1-remastered+`)** recommended (also compatible with earlier `3.21.5+`, `3.21.6+`, and `20.0.3-remastered+` releases; the native Vault Options `QOL` button requires `3.22.2+` / `22.0.1-remastered+`)
- Dynamic Hammer installed on both the dedicated server and clients

### Update notices

Dynamic Hammer includes an optional client-only update notifier. It checks the project's raw GitHub manifest asynchronously and fails closed if the network or manifest is unavailable. It never downloads or installs updates.

Update checks are enabled by default and show critical notices only. You can configure them in the **Dynamic Hammer** settings screen (via **Options → Vault → QOL → Dynamic Hammer** or **Mods → Dynamic Hammer → Config**), edit `config/dynamichammer-client.json`, or use client commands immediately in-game:

- `/dynamichammer updates` or `/dynamichammer updates status`
- `/dynamichammer updates on` / `/dynamichammer updates off`
- `/dynamichammer updates critical` / `/dynamichammer updates all`

Notices follow a per-launch cadence and appear on the main menu or once after a playable world frame. The notifier is client-only and does not send update requests to servers.

Dynamic Hammer is released under the GNU General Public License, version 3 (GPLv3).
