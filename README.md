Diabolical Default Gamerules
=======

A Minecraft 1.21.1 NeoForge mod that lets you save changed gamerules as defaults and apply those defaults to new or existing worlds.

## Install Instructions

1. Download the repository using the green **Code** button and **Download ZIP**.
2. Extract the ZIP file.
3. Open PowerShell in the extracted project folder.
4. Run `./gradlew build`.
5. When the build finishes, find the mod JAR in `build/libs`.
6. Install the JAR in your Minecraft `mods` folder.

## Commands

All commands are under `/diabolical_gamerules` and require operator permission level 2.

- `/diabolical_gamerules` — Displays the command help.
- `/diabolical_gamerules help` — Displays the command help.
- `/diabolical_gamerules save_defaults` — Saves gamerule changes from the current world's overworld to the config file.
- `/diabolical_gamerules remove_defaults` — Removes all saved gamerule overrides from the config file.
- `/diabolical_gamerules sync_gamerules` — Applies the configured gamerule defaults to the current world.
- `/diabolical_gamerules open_editor` — Opens the Diabolical Default Gamerules editor.
- `/diabolical_gamerules open_sync_prompt` — Opens the real old-world synchronization prompt. Its responses work normally and can apply the configured defaults or update the saved prompt state.
- `/diabolical_gamerules open_debug_prompt` — Opens a visual-only version of the synchronization prompt. Its responses do not change gamerules or saved world data.

## Usage

Change gamerules in-game as usual. When you're happy with the changes, run `/diabolical_gamerules save_defaults` to save them to the config.

For an existing world, use `/diabolical_gamerules sync_gamerules` to apply the saved defaults manually. You can also enable `syncDefaultsInOldWorld` in the mod config to show a prompt when joining an unsynced world.

The editor can also be opened from the main menu, pause menu, Mods list Config button, or `/diabolical_gamerules open_editor`. The editor groups gamerules by their owning mod and includes general configuration options, autosaving, and a status display.

Editor configuration options include `rainbowOnHover` and `editorButtonTextGrowsAndShrinks` (both disabled by default), `autoSaveEditorChanges` (enabled by default), `autoSaveEditorInterval` (30 seconds by default, configurable from 1 to 300 seconds), and `gameruleEditorButtonsVisible` (enabled by default). The editor also provides a status display, mod-grouped gamerules, and controls for adding, removing, and resetting gamerule overrides. Removing defaults clears saved gamerule overrides while preserving the other config options.

## License

This project is licensed under the MIT License.
