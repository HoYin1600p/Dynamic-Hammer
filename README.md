# Dynamic Hammer

Dynamic Hammer lets players resize and reshape the mining footprint of a Vault Hunters hammer. It targets Minecraft 1.18.2, Forge 40.3.11, and the Vault Hunters JAR used by the VaultCrafters instance.

The hammer's jewel-derived maximum remains the server-controlled limit. Dynamic Hammer lets the player choose a smaller rectangular area inside that limit, from 3 × 3 up to 17 × 17, and choose where the struck block sits inside the selected area.

## Controls

- Hold a Vault Hunters hammer and press **F8** to open the configuration screen. The key can be rebound under the Dynamic Hammer category.
- Set width and height independently from 3 blocks up to the hammer's jewel-derived maximum, with an absolute maximum of 17 blocks.
- The GUI always shows the full 17 × 17 canvas at roughly half the screen height. Every cell is an independently boxed, opaque tile with the same integer width and height; cells outside the held hammer's jewel-derived area remain visible but dimmed.
- The highlighted mining footprint always stays centered on the 17 × 17 canvas. Changing the width or height changes its centered size and shape; moving the strike point never moves or clips the footprint preview.
- Click a cell inside the highlighted footprint to choose where the struck block sits within it. The GUI shows that block at its actual position and converts it to Vault Hunters' opposite-signed internal area offset when saving it.
- Hold Sneak and scroll to change both dimensions quickly.
- Use **Edit Custom Shape** in the GUI to toggle individual blocks in the
  footprint. Selected blocks have a blue outline. **Ctrl + Click** toggles a
  block without first enabling edit mode, and right-click moves the strike
  point while edit mode is active.
- A custom shape is stored on the hammer with its other settings. Changing the
  hammer width or height in the GUI or with Sneak + Scroll clears the custom
  shape back to the complete rectangle.
- Vault Hunters' existing Sneak + Arrow Key center controls continue to work.
- Resizing preserves the targeted block's distance from its nearest selected edges. A target on the left edge stays on the left edge, and a target one block above the bottom stays one block above the bottom whenever the resized dimensions can represent that position.
- The targeted block is always kept inside the configured footprint, including when an older Vault Hunters offset lies beyond a newly reduced size.

Settings are stored on each hammer. The server validates all changes and uses the same settings when calculating the blocks to mine.

## Update notices

Dynamic Hammer includes an optional, client-only update notifier. It checks the
project's raw GitHub `update.json` asynchronously and fails closed when the
network or manifest is unavailable. It never downloads or installs files.

The client config is stored in `config/dynamichammer-client.json`:

- `checkForUpdates` is `true` by default.
- `updateTypes` defaults to `CRITICAL`; set it to `ALL` to include normal
  notices.

Settings from the older `dynamichammer-client.toml` are carried over the first
time the JSON file is created.

The settings can also be changed immediately with client commands:

- `/dynamichammer updates` or `/dynamichammer updates status`
- `/dynamichammer updates on` and `/dynamichammer updates off`
- `/dynamichammer updates critical` and `/dynamichammer updates all`

Critical reminders use the notifier's every-fifth-eligible-launch cadence;
normal reminders use every tenth launch when `ALL` is selected. Notices are
shown in the main menu and, when eligible, once in a playable world frame.
The integration is client-only and does not require update-check support from
the server.

## Dedicated servers

- Install Dynamic Hammer on the dedicated server and on every connecting client. The network channel rejects missing or incompatible protocol versions.
- The client sends only a requested size, offset, and originating hotbar slot. It does not write authoritative hammer NBT.
- The server verifies that the same slot is still selected, verifies that the item is a hammer, recalculates its jewel-derived maximum, clamps the request, writes the settings to the hammer ItemStack, and synchronizes the inventory back to the client.
- Because the settings live on the ItemStack, they follow the hammer through drops, containers, trades, death drops, and another player picking it up. Normal copies of the stack also copy its configuration.
- This build supports the main hand and Vault Hunters `22.0.2-remastered.7275` and `3.22.2.7276` (the newest files on CurseForge), the earlier `20.0.3-remastered.6883` and `3.21.6.6884` files, which have the same hammer method, plus pack builds such as `3.21.62` that add a context overload of the hammer method. The hard maximum is 17 × 17 and the server also enforces the smaller limit supplied by the hammer's current attributes.
- Server tools or plugins that deliberately strip unknown item NBT will remove Dynamic Hammer's saved width, height, and resize-anchor tags.

## Performance

- Merely holding a hammer is idle for Dynamic Hammer: there is no client or server tick handler, per-frame tool check, NBT read, gear-data decode, or packet traffic.
- F8 and sneak-scroll inspect the held tool only when those input events occur.
- Vault Hunters itself asks for hammer positions every rendered frame while the player sneaks and previews an area. For a configured hammer, Dynamic Hammer reads `VaultGearData` once for that request and lazily yields positions without building a temporary list. An unconfigured hammer receives only a cheap NBT-tag presence check before Vault Hunters' original method runs.
- The server calculates positions once when it receives `START_DESTROY_BLOCK`. Work scales with the configured rectangle, so reducing the hammer size also reduces block lookups and Forge interaction checks.
- While the configuration screen is open, its fixed 17 × 17 display renders 289 cells from local integer state. It does not reread or deserialize the hammer every frame.

## Building

Run:

```powershell
.\gradlew.bat build
```

Vault Hunters comes from CurseForge through [CurseMaven](https://www.cursemaven.com/), so a clean clone builds with no local files. The build compiles against the newest Remastered file, and `check` also compiles against the newest regular 3rd Edition file and confirms that both hammer mixins are in the jar. The file ids are in `gradle.properties`. The output JAR is written to `build/libs`.

To build against a local Vault Hunters jar while developing, pass `-Pvault_jar=path/to/the_vault.jar`. To also compile-check a pack build that is not on CurseForge, set `asgard_vault_jar=path/to/the_vault.jar` in `~/.gradle/gradle.properties`. Never commit either setting.

If a Vault Hunters update changes the hammer method, the game still starts: Dynamic Hammer logs a warning and hammers keep Vault Hunters' default area until Dynamic Hammer is updated.

## License

Dynamic Hammer is distributed under the GNU General Public License, version 3 (GPLv3). See [LICENSE](LICENSE).
