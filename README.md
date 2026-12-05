Diabolical Default Gamerules
=======

A Minecraft 1.21.1 Neoforge mod that lets you save changed gamerules as defaults and apply those defaults to new or existing worlds.

## Install Instructions

1. Download the repository using the green **Code** button and **Download ZIP**.
2. Extract the ZIP file.
3. Open PowerShell in the extracted folder. (Ctrl + Shift and Right Click)
4. Run `./gradlew build`.
5. When the mod has finished building, find the mod in `build/libs`.
6. Move the mod into your `mods` folder.

## Commands

Every command is under the main command `diabolical_gamerules`.

- `help` — Displays the command help. Alternatively just run the main command by itself.
- `save_defaults` — Saves gamerule changes from the current world to the config file.
- `remove_defaults` — Removes all gamerule changes from the config file.
- `sync_gamerules` — Applies gamerule changes from the config to the current world.
- `open_editor` — Opens the gamerules editor.
- `open_sync_prompt` — Opens a gamerule sync prompt that will sync gamerules from the config to the current world.
- `open_debug_prompt` — Opens a debug sync prompt for testing.

## Usage

Change your world's gamerules like usual. When you're done, run `/diabolical_gamerules save_defaults` to save them to the config.

For an existing world, run `/diabolical_gamerules sync_gamerules` to apply the saved gamerules manually.
You can also enable `syncDefaultsInOldWorld` in the config to show a prompt when joining an old world.

The mod also includes a gamerule editor. Open it from the Editor button on the Main Menu or Pause Menu, from the mod's Config button in the Mods list, or by running `/diabolical_gamerules open_editor`.

## Configuration

The editor supports these settings:

- `syncDefaultsInOldWorld` — Ask before applying configured gamerules to existing worlds (default: `false`).
- `rainbowOnHover` — Animate the Editor button's text and outline on hover (default: `false`).
- `editorButtonTextAnimated` — Animate the Editor button text on hover (default: `false`).
- `autoSaveEditorChanges` — Automatically save editor changes (default: `true`).
- `autoSaveEditorInterval` — Autosave interval in seconds (default: `30`, range: `1`–`300`).
- `autoSyncChangedGamerules` — Apply saved gamerule changes to the current world automatically (default: `false`).
- `gameruleEditorButtonsVisible` — Show the Editor buttons in the Main Menu and Pause Menu (default: `true`).
- `editorHeadersColor` — Hexadecimal color for the Config and Gamerules headers (default: `6DD5BB`).
- `editorModHeadersColor` — Hexadecimal color for mod headers (default: `FFD700`).

The former `editorButtonTextGrowsAndShrinks` and `rainbowOutlineOnHover` setting names are still accepted for compatibility with existing configuration files.

Configuration is stored in `config/diabolical_default_gamerules/`. General settings are in `config.toml`, while saved gamerule overrides are stored separately in `default_gamerules.toml`. Existing `diabolical_gamerule_defaults.toml` files are automatically migrated on first launch, with the original retained as a `.migrated` backup.

## License

This project is licensed under the MIT License.
