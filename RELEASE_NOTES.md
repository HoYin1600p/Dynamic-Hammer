# Dynamic Hammer 0.1.0

Dynamic Hammer is an initial release for Vault Hunters on Minecraft 1.18.2 with Forge 40.3.11.

## Features

- Resize a Vault Hunters hammer's mining area from 3 × 3 up to its available maximum, including the 17 × 17 maximum provided by a fully upgraded hammer.
- Set width and height independently for rectangular mining areas.
- Choose the struck block's position inside the mining area.
- Open the configuration screen with **F8**. The key can be rebound in the Dynamic Hammer controls category.
- Hold Sneak and scroll to resize the hammer quickly.
- Keep Vault Hunters' existing Sneak + Arrow Key controls for moving the struck block.
- Preserve the struck block's distance from the nearest selected edge when resizing.
- Display the full 17 × 17 configuration canvas with a centered footprint preview.
- Store configuration on each hammer so it follows the item through inventories, containers, drops, trades, and player transfers.
- Validate resize requests on the server and enforce the hammer's jewel-derived maximum.

## Compatibility

- Minecraft 1.18.2
- Forge 40.3.11
- Vault Hunters variants based on 3.21.5.6573, 3.21.6.6884, 3.21.62, and 20.0.3-remastered.6909

## Installation

Install Dynamic Hammer on both the client and dedicated server. All players connecting to a server must use the same mod version.

## Known limitations

- The absolute maximum is 17 × 17, and the hammer cannot exceed the jewel-derived limit supplied by Vault Hunters.
- Server tools or plugins that strip unknown item NBT can remove the saved Dynamic Hammer configuration.
- This is the first public release; additional compatibility and performance testing is ongoing.
