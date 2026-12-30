# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versions: [Semantic Versioning](https://semver.org).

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
