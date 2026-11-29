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

The mod also has a gamerule gui editor! You can find it from a button in the Main Menu, Pause Menu from the Config button on the mod, or running `/diabolical_gamerules open_editor`.

## Configuration

The editor supports `rainbowOnHover`, `editorButtonTextAnimated`, `autoSaveEditorChanges`, `autoSaveEditorInterval`, `gameruleEditorButtonsVisible`, and `syncDefaultsInOldWorld`. The former `editorButtonTextGrowsAndShrinks` setting is still accepted for compatibility with existing configuration files and is migrated to `editorButtonTextAnimated` the next time the configuration is saved.

## License

This project is licensed under the MIT License.
