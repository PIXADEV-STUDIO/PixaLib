# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versions: [Semantic Versioning](https://semver.org).

## 1.0.0-beta.5

### Changed

- `YamlNode.decimal` rejects `.NaN` and `.inf`, which passed every price check before.
- A refused cooldown no longer goes through the waits of all players.

### Fixed

- A section where the owner adds entries came back with its examples when the owner had deleted all of it. It is added empty now.
- New options are also added to sections that take others from an anchor with `<<`.
- Files of the jar were left open after a language was loaded.
- Two updates of the same file within one second no longer fail because of the backup.

## 1.0.0-beta.4

### Added

- Placeholders of PlaceholderAPI: add your own in one line and use the ones of other plugins in texts. Nothing breaks when PlaceholderAPI is missing.
- Numbers and times as players read them, such as `1 250`, `1.25M` and `2 days 3 h`, with the words taken from the language file.
- A confirmation in a menu that runs one answer only and ignores the second click of a double click.
- Cooldowns for commands and other actions.

### Changed

- A name in a config that cannot be read is reported with the file and the line.

### Fixed

- A value after a single `\` in a text could create a clickable tag.
- A close handler that fails while the plugin is disabled no longer leaves the menus of other players open.

## 1.0.0-beta.3

### Fixed

- The library can be downloaded from JitPack again. Version 1.0.0-beta.2 is only available as files on GitHub, use this one instead. Nothing else changed.

## 1.0.0-beta.2

### Added

- Commands with subcommands, permissions, checked arguments and tab completion.
- Configs that add their new options by themselves and keep everything the server owner wrote.
- Messages in several languages, from files in the `lang` folder.
- Menus with pages.
- A `debug` subcommand with a report about the server, and detailed logs that can be turned on without a restart.
- Old color codes such as `&c` and `&#ff8800` next to MiniMessage.

### Changed

- `Menu.open` throws when `MenuListener.register` was not called, because players could take the items.

## 1.0.0-beta.1

### Added

- Menus that items cannot be taken out of, with click handlers and slot ranges such as `9-12`.
- Items from Nexo, Oraxen, ItemsAdder and PhoenixPack by one id, e.g. `nexo:ruby`.
- SQLite and MySQL connection pools.
- Player sync between servers, with one proxy jar for Velocity and BungeeCord.
- MiniMessage texts with `{name}` variables.
- A strict yml reader that names the file and the path of a wrong value.
- Optional bStats metrics that count the servers using PixaLib.
