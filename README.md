# Dynamic Hammer

Dynamic Hammer is a Forge 1.18.2 addon for Vault Hunters that lets players resize and reshape the mining footprint of Vault Hunters hammers.

The hammer's jewel-derived maximum remains the server-controlled limit. Dynamic Hammer lets you choose a smaller rectangular area or custom shape inside that limit—from 3 × 3 up to 17 × 17—and choose where the struck block sits inside the selected footprint.

## Features

- **Dynamic Width, Height & Center Offset:** Independently configure width and height from 3 × 3 up to your hammer's jewel-derived limit (hard cap 17 × 17) and place the strike point anywhere inside the footprint.
- **Custom Mining Shapes:** Toggle individual blocks inside the footprint on or off to carve custom shapes.
- **Saved Client Presets:** Save, load, and delete named hammer configurations directly from the hammer editor, or manage saved presets anytime from the standalone preset manager.
- **Quick Resize (`Shift + Scroll`):** Hold Sneak and scroll the mouse wheel while holding a hammer to resize quickly on the fly.
- **Vault Hunters Options Integration:** Open Dynamic Hammer's Vault-styled settings screen directly from **Options → Vault → QOL → Dynamic Hammer** (on Vault Hunters 3.22.2+ / 22.0.1-remastered+) or from Forge's **Mods → Dynamic Hammer → Config** button.
- **Optional Update Notices:** Client-only, fail-closed update notifier configurable through the settings screen or client commands.
- **Per-Hammer Server-Authoritative Storage:** Settings are validated by the server and stored directly on the hammer ItemStack, following the tool through inventories, drops, containers, and trades.

## Controls

- Hold a Vault Hunters hammer and press **F8** to open the configuration screen (rebindable under the **Dynamic Hammer** category in Minecraft Controls).
- Set width and height independently from 3 blocks up to the hammer's jewel-derived maximum (up to 17 × 17).
- The editor displays the full 17 × 17 canvas with uniform, opaque tiles; cells outside the held hammer's jewel-derived range remain visible but dimmed.
- The active footprint always stays centered on the 17 × 17 canvas. Click any cell inside the footprint to move the strike point (automatically converted to Vault Hunters' internal area offset on save).
- Hold **Shift** (Sneak) and **Scroll** to resize both dimensions quickly without opening the screen.
- Click **Edit Custom Shape** to toggle individual blocks in the footprint (active custom blocks are outlined in blue). **Ctrl + Click** toggles a block immediately without enabling edit mode, and **Right-Click** moves the strike point while edit mode is active.
- Custom shapes persist on the hammer alongside its dimensions and strike point. Resizing width or height via the GUI or **Shift + Scroll** resets a custom shape back to a full rectangle.
- Vault Hunters' built-in **Sneak + Arrow Keys** center controls continue to work alongside Dynamic Hammer.
- Resizing preserves edge-relative strike-point placement (for example, a strike point on the left edge or one block above the bottom stays anchored there whenever the new dimensions allow) and always keeps the strike point inside the configured footprint.

## Presets

Dynamic Hammer stores named hammer presets locally on your client in `config/dynamic_hammer_presets.json` (presets never leave the client and are clamped to the held hammer's server-approved limits when applied):

- **From the Hammer Editor:** Click **Presets** while editing a held hammer to save the current dimensions, strike point, and custom shape under a name, load any saved preset onto the hammer, or delete presets.
- **Standalone Preset Manager:** Open **Saved Presets → Manage...** from the Dynamic Hammer settings screen (accessible from Vault Options or Forge's **Mods → Dynamic Hammer → Config**) to inspect or delete saved presets even when not holding a hammer.

## Settings & Update Notices

Access Dynamic Hammer's Vault-styled settings screen—which automatically matches Vault Hunters' active GUI style—through either:

- **Options → Vault → QOL → Dynamic Hammer** (Vault Hunters 3.22.2+ / 22.0.1-remastered+)
- **Mods → Dynamic Hammer → Config** (Forge Mods menu)

From the settings screen you can inspect the currently held hammer and jump straight to its editor, open the standalone preset manager, view controls, see active update badges, and configure update notices.

Dynamic Hammer's optional update notifier is client-only. It checks this repository's raw GitHub `update.json` asynchronously, fails closed when the network or manifest is unavailable, and never downloads or installs files.

Client preferences are stored in `config/dynamichammer-client.json` (settings from the older `dynamichammer-client.toml` are migrated automatically on first load):

- `checkForUpdates`: `true` by default.
- `updateTypes`: `CRITICAL` by default; set to `ALL` to include normal release notices.

You can also adjust update notices in-game at any time with client commands:

- `/dynamichammer updates` or `/dynamichammer updates status`
- `/dynamichammer updates on` / `/dynamichammer updates off`
- `/dynamichammer updates critical` / `/dynamichammer updates all`

Critical reminders use an every-fifth-eligible-launch cadence; normal reminders use every tenth launch when `ALL` is selected. Notices appear in the main menu and, when eligible, once in a playable world frame. Update checks are completely client-side and do not require server support.

## Dedicated Servers

- Install Dynamic Hammer on both the dedicated server and every connecting client. The network channel rejects missing or incompatible protocol versions.
- Clients send only the requested dimensions, offset, custom shape, and originating hotbar slot; clients never write authoritative hammer NBT.
- The server verifies that the same slot is still selected and holds a Vault Hunters hammer, recalculates its jewel-derived maximum, clamps the request, writes the validated settings onto the hammer ItemStack, and synchronizes the updated inventory back to the client.
- Because settings are stored on the ItemStack, they follow the hammer through drops, containers, trades, death drops, and transfers between players.
- Server tools or plugins that strip unknown item NBT will clear Dynamic Hammer's saved tags on affected hammers.

## Compatibility

- **Minecraft:** 1.18.2
- **Forge:** 40.3.11 or newer (1.18.2 line)
- **Vault Hunters:** Supports both **Vault Hunters 3rd Edition** (`3.22.2+`) and **Vault Hunters Remastered** (`22.0.1-remastered+`), as well as earlier 1.18.2 releases (`3.21.5+`, `3.21.6+`, `20.0.3-remastered+`) and pack builds that add a context overload of the hammer area method.
  - The native **Options → Vault → QOL → Dynamic Hammer** button requires Vault Hunters `3.22.2+` or `22.0.1-remastered+` and degrades silently on older Vault builds (where Forge's **Mods → Dynamic Hammer → Config** button and the **F8** hotkey remain available).
  - If a future Vault Hunters update changes the hammer area method signature, the game still starts cleanly: Dynamic Hammer logs a warning and hammers fall back to Vault Hunters' default mining area.

## Performance

- Merely holding a hammer is idle for Dynamic Hammer: there is no client or server tick handler, per-frame tool check, NBT read, gear-data decode, or idle packet traffic.
- **F8** and **Shift + Scroll** inspect the held tool only when those input events occur.
- When Vault Hunters requests hammer positions (for sneak-preview rendering or block breaking), unconfigured hammers take only a cheap NBT presence check before Vault Hunters' original method runs. Configured hammers read `VaultGearData` once per request and yield positions lazily without allocating temporary lists.
- On the server, positions are calculated once on `START_DESTROY_BLOCK` and scale with the configured area, so smaller footprints also reduce block lookups and Forge interaction checks.
- The configuration screen renders its 17 × 17 grid from local integer state without rereading or deserializing hammer NBT each frame.

## Building

Run:

```powershell
.\gradlew.bat build
```

(or `./gradlew build` on Linux/macOS).

Vault Hunters is resolved automatically from CurseForge via [CurseMaven](https://www.cursemaven.com/), so a clean clone builds with no local jars required. The default build compiles against the newest Remastered release, while `check` also compiles against the newest regular 3rd Edition release and verifies that all hammer mixins are packaged in the jar. CurseForge file IDs are defined in `gradle.properties`, and output jars are written to `build/libs`.

Optional local development overrides (never commit these to the repository):

- Build against a local Vault Hunters jar: pass `-Pvault_jar=path/to/the_vault.jar` (or set `vault_jar` in `~/.gradle/gradle.properties`).
- Also compile-check a pack build not published on CurseForge: pass `-Pasgard_vault_jar=path/to/the_vault.jar` (or set `asgard_vault_jar` in `~/.gradle/gradle.properties`).

## License

Dynamic Hammer is distributed under the GNU General Public License, version 3 (GPLv3). See [LICENSE](LICENSE).
